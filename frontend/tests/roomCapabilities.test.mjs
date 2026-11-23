import test from 'node:test';
import assert from 'node:assert/strict';
import { detectRoomCapabilities } from '../src/services/roomCapabilities.ts';
import { timerClock } from '../src/services/studySessions.ts';

test('temporary failures remain retryable while unsupported endpoints stay disabled', async t => {
  let code = 500;
  let calls = 0;
  let networkFailure = false;

  t.mock.method(globalThis, 'fetch', async url => {
    calls++;

    if (networkFailure) {
      throw new TypeError('network unavailable');
    }

    const data = url.includes('chat-messages')
      ? { messages: [], nextCursor: null, hasNext: false }
      : url.endsWith('/presence')
        ? { roomId: 3, version: 0, onlineMemberIds: [], onlineCount: 0 }
        : {
            roomId: 3,
            serverTime: '2026-10-20T01:00:00Z',
            members: []
          };

    return new Response(JSON.stringify(data), {
      status: code,
      headers: { 'content-type': 'application/json' }
    });
  });

  const signal = new AbortController().signal;
  const enabled = { presence: true, studyStatus: true, history: true };
  const disabled = { presence: false, studyStatus: false, history: false };

  // 500은 미지원으로 저장하면 안 된다.
  await assert.rejects(
    detectRoomCapabilities(3, signal),
    error => error instanceof Error && error.status === 500
  );

  code = 200;
  assert.deepEqual(
    await detectRoomCapabilities(3, signal),
    enabled
  );

  // 네트워크 장애 후에도 정상 복구되어야 한다.
  networkFailure = true;

  await assert.rejects(
    detectRoomCapabilities(3, signal),
    TypeError
  );

  networkFailure = false;
  assert.deepEqual(
    await detectRoomCapabilities(3, signal),
    enabled
  );

  // 403은 미지원이 아니라 접근 거부다.
  code = 403;

  await assert.rejects(
    detectRoomCapabilities(3, signal),
    error => error.status === 403
  );

  // 404는 현재 미지원 캐시 정책을 유지한다.
  code = 404;
  assert.deepEqual(
    await detectRoomCapabilities(3, signal),
    disabled
  );

  const before = calls;

  assert.deepEqual(
    await detectRoomCapabilities(3, signal),
    disabled
  );

  assert.equal(calls, before);
});

test('timer clock supports zero, partial seconds and more than 100 hours', () => {
  assert.equal(timerClock(0), '00:00:00'); assert.equal(timerClock(3661.9), '01:01:01'); assert.equal(timerClock(360001), '100:00:01');
});


test('unsupported capability cache is isolated by room for both 404 and 501', async t => {
  for (const code of [404, 501]) {
    const room = code + 1000;
    let calls = 0;
    t.mock.method(globalThis, 'fetch', async url => {
      calls++;
      const id = Number(url.match(/study-rooms\/(\d+)/)[1]);
      const data = url.includes('chat-messages')
        ? { messages: [], nextCursor: null, hasNext: false }
        : url.endsWith('/presence')
          ? { roomId: id, version: 0, onlineMemberIds: [], onlineCount: 0 }
          : { roomId: id, serverTime: '2026-11-23T00:00:00Z', members: [] };
      return new Response(JSON.stringify(data), { status: id === room ? code : 200, headers: { 'content-type': 'application/json' } });
    });
    const signal = new AbortController().signal;
    assert.deepEqual(await detectRoomCapabilities(room, signal), { presence: false, studyStatus: false, history: false });
    assert.equal(calls, 3);
    assert.deepEqual(await detectRoomCapabilities(room, signal), { presence: false, studyStatus: false, history: false });
    assert.equal(calls, 3);
    assert.deepEqual(await detectRoomCapabilities(room + 1, signal), { presence: true, studyStatus: true, history: true });
    assert.equal(calls, 6);
    t.mock.restoreAll();
  }
});

test('unsupported cache stays bounded and evicted entries are probed again', async t => {
  let calls = 0;
  t.mock.method(globalThis, 'fetch', async () => { calls++; return new Response('{}', { status: 501 }); });
  const signal = new AbortController().signal;
  for (let room = 3000; room < 3051; room++) await detectRoomCapabilities(room, signal);
  const before = calls;
  await detectRoomCapabilities(3050, signal);
  assert.equal(calls, before, 'recent unsupported room remains cached');
  await detectRoomCapabilities(3000, signal);
  assert.equal(calls, before + 3, 'oldest room is probed after bounded eviction');
});

test('aborted detection rejects even when all capabilities are cached', async t => {
  let calls = 0;
  t.mock.method(globalThis, 'fetch', async () => { calls++; return new Response('{}', { status: 404 }); });
  await detectRoomCapabilities(4000, new AbortController().signal);
  assert.equal(calls, 3);
  const controller = new AbortController(); controller.abort();
  await assert.rejects(detectRoomCapabilities(4000, controller.signal), error => error.name === 'AbortError');
  assert.equal(calls, 3);
});
