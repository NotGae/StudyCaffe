import test from 'node:test';
import assert from 'node:assert/strict';
import { createChatHistory, getRoomChatHistory } from '../src/services/studyRoomChatHistory.ts';
import { ApiError } from '../src/services/api.ts';
const message = id => ({ id, roomId: 3, senderId: 'member', senderName: '회원', content: 'hello', createdAt: '2026-10-19T00:30:00Z' });
const page = (ids, hasNext = false) => ({ messages: ids.map(message), hasNext, nextCursor: hasNext ? Math.min(...ids) : null });

test('initial REST race buffers live events, deduplicates and sorts; older pages stop at end', async () => {
  let resolve;
  const requests = [], snapshots = [];
  const history = createChatHistory(3, (s, older) => snapshots.push({ ...s, older }), () => assert.fail(), async (room, opts) => {
    requests.push({ room, ...opts });
    return new Promise(r => { resolve = r; });
  });
  const initial = history.load();
  history.receive(message(32)); history.receive(message(31));
  await history.load(); assert.equal(requests.length, 1);
  resolve(page([30, 31], true)); await initial;
  assert.deepEqual(snapshots.at(-1).messages.map(m => m.id), [30, 31, 32]);
  const older = history.load(); assert.equal(requests[1].cursor, 30);
  history.receive(message(33)); resolve(page([28, 29])); await older;
  assert.deepEqual(snapshots.at(-1).messages.map(m => m.id), [28, 29, 30, 31, 32, 33]);
  assert.equal(snapshots.at(-1).older, true);
  await history.load(); assert.equal(requests.length, 2);
  history.dispose();
});

test('disposal aborts request and ignores late history and live messages', async () => {
  let resolve, signal;
  const snapshots = [];
  const history = createChatHistory(3, s => snapshots.push(s), () => assert.fail(), async (_, opts) => {
    signal = opts.signal; return new Promise(r => { resolve = r; });
  });
  const pending = history.load(); history.dispose();
  assert.equal(signal.aborted, true);
  const count = snapshots.length;
  resolve(page([1])); await pending; history.receive(message(2));
  assert.equal(snapshots.length, count);
});

test('failed initial history retries without losing buffered events; permission errors clear and stop', async () => {
  let attempt = 0, latest, denied = 0;
  const history = createChatHistory(3, s => { latest = s; }, () => denied++, async () => {
    if (++attempt === 1) throw new Error('offline');
    if (attempt === 2) return page([2], true);
    throw new ApiError(403, '', 'denied');
  });
  history.receive(message(3)); await history.load();
  assert.equal(latest.initialized, false); assert.ok(latest.error);
  assert.deepEqual(latest.messages.map(m => m.id), [3]);
  history.receive(message(4)); assert.deepEqual(latest.messages.map(m => m.id), [3, 4]);
  await history.load(); assert.deepEqual(latest.messages.map(m => m.id), [2, 3, 4]);
  await history.load(); assert.equal(denied, 1); assert.deepEqual(latest.messages, []);
  await history.load(); assert.equal(attempt, 3);
});

test('history API uses credentials, size/cursor/signal and validates contracts', async t => {
  const calls = [];
  let response = page([1]);
  t.mock.method(globalThis, 'fetch', async (url, init) => {
    calls.push({ url, init });
    return new Response(JSON.stringify(response), { headers: { 'content-type': 'application/json' } });
  });
  const signal = new AbortController().signal;
  await getRoomChatHistory(3, { signal });
  assert.equal(calls[0].url, '/api/study-rooms/3/chat-messages?size=30');
  assert.equal(calls[0].init.credentials, 'include'); assert.equal(calls[0].init.signal, signal);
  for (const size of [1, 30, 50]) await getRoomChatHistory(3, { size, cursor: 5 });
  assert.match(calls.at(-1).url, /size=50&cursor=5/);
  for (const size of [0, 51, 1.5]) await assert.rejects(getRoomChatHistory(3, { size }));
  for (const cursor of [-1, 0, 1.5]) await assert.rejects(getRoomChatHistory(3, { cursor }));
  response = page([]); assert.deepEqual(await getRoomChatHistory(3), response);
  response = { ...page([1], true), nextCursor: 2 }; await assert.rejects(getRoomChatHistory(3));
  response = page([5]); await assert.rejects(getRoomChatHistory(3, { cursor: 5 }));
  response = { ...page([1]), messages: [{ ...message(1), roomId: 4 }] }; await assert.rejects(getRoomChatHistory(3));
});

test('reconnect preserves older messages without UI remerge', async () => {
  let latest;

  const retained = [10, 11, 15].map(message);

  const history = createChatHistory(
    3,
    state => { latest = state; },
    () => assert.fail('unexpected access denial'),
    async () => page([14, 15, 16], true),
    retained
  );

  await history.load();

  assert.deepEqual(
    latest.messages.map(m => m.id),
    [10, 11, 14, 15, 16]
  );

  history.receive(message(17));
  history.receive(message(13));
  history.receive(message(16));

  assert.deepEqual(
    latest.messages.map(m => m.id),
    [10, 11, 13, 14, 15, 16, 17]
  );

  assert.deepEqual(
    retained.map(m => m.id),
    [10, 11, 15]
  );

  history.dispose();
});

test('reconnected history clears retained messages on forbidden', async () => {
  let latest;
  let denied = 0;

  const history = createChatHistory(
    3,
    state => { latest = state; },
    () => { denied++; },
    async () => {
      throw new ApiError(403, '', 'forbidden');
    },
    [message(5), message(6)]
  );

  await history.load();

  assert.equal(denied, 1);
  assert.deepEqual(latest.messages, []);

  history.dispose();
});


