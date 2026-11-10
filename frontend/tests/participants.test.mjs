import test from 'node:test';
import assert from 'node:assert/strict';
import { ApiError } from '../src/services/api.ts';
import { parseRoster, getRoomMembers, onlineParticipants, createRoomRoster } from '../src/services/roomParticipants.ts';
import { createChatBubbles, BUBBLE_SEEN_LIMIT } from '../src/services/chatBubbles.ts';
import { createChat } from '../src/services/studyRoomChat.ts';
import { createChatHistory } from '../src/services/studyRoomChatHistory.ts';
const profile = (memberId, name = memberId) => ({ memberId, name, profileImage: null });
const roster = members => ({ roomId: 3, members });
const flush = async () => { for (let i = 0; i < 12; i++) await Promise.resolve(); };
const message = (id, senderId = 'a', content = `message ${id}`) => ({ id, roomId: 3, senderId, senderName: 'sender', content, createdAt: '2026-10-27T00:00:00Z' });

test('one existing STOMP client feeds history and live bubbles; REST pages and send never trigger bubbles', async () => {
  let bubbleState = new Map(), historyState, clients = 0, loads = 0, receive;
  const bubbles = createChatBubbles(3, state => { bubbleState = state; });
  const history = createChatHistory(3, state => { historyState = state; }, () => assert.fail(), async () => {
    loads++;
    return loads === 1 ? { messages: [message(10)], hasNext: true, nextCursor: 10 } : { messages: [message(9)], hasNext: false, nextCursor: null };
  });
  const client = {
    connected: false,
    configure(config) { this.config = config; },
    activate() { this.connected = true; this.config.onConnect(); },
    subscribe(destination, callback) { assert.equal(destination, '/topic/rooms/3/chat'); receive = callback; return { unsubscribe() {} }; },
    publish() {},
    async deactivate() { this.connected = false; },
  };
  const chat = createChat(3, 'a', { message: m => { history.receive(m); bubbles.receive(m); }, status() {} }, {
    makeClient: () => { clients++; return client; }, authorize: async () => true, location: { protocol: 'https:', host: 'example.test' },
  });
  try {
    await flush(); await history.load(); await history.load();
    assert.equal(historyState.messages.length, 2); assert.equal(bubbleState.size, 0);
    chat.send('hello'); assert.equal(bubbleState.size, 0);
    receive({ body: JSON.stringify(message(11, 'a', 'hello')) });
    const expiry = bubbleState.get('a').expiresAt;
    receive({ body: JSON.stringify(message(11, 'a', 'hello')) });
    assert.equal(bubbleState.size, 1); assert.equal(bubbleState.get('a').expiresAt, expiry);
    assert.equal(historyState.messages.length, 3); assert.equal(clients, 1);
    await chat.disconnect(); bubbles.clear();
    receive({ body: JSON.stringify(message(12)) }); assert.equal(bubbleState.size, 0);
  } finally { await chat.disconnect(); bubbles.dispose(); history.dispose(); }
});

test('roster validates room, identity and duplicate IDs; keeps only profile fields', async t => {
  const value = roster([{ ...profile('a'), email: 'private', passwordHash: 'private' }]);
  assert.deepEqual(parseRoster(value, 3), roster([profile('a')]));
  for (const bad of [null, { ...value, roomId: 4 }, roster([profile('a'), profile('a')]), roster([{ ...profile('a'), name: '' }]), roster([{ ...profile('a'), profileImage: 12 }])]) {
    assert.throws(() => parseRoster(bad, 3));
  }
  const signal = new AbortController().signal;
  t.mock.method(globalThis, 'fetch', async (url, init) => {
    assert.equal(url, '/api/study-rooms/3/members');
    assert.equal(init.credentials, 'include'); assert.equal(init.cache, 'no-store'); assert.equal(init.signal, signal);
    return Response.json(value);
  });
  assert.deepEqual(await getRoomMembers(3, signal), roster([profile('a')]));
});

test('cards use only unique online IDs, sort me then owner then name, and never invent unknown identities', () => {
  const members = new Map([profile('me', 'Z'), profile('owner', 'Y'), profile('a', '가'), profile('b', '나'), profile('offline')].map(m => [m.memberId, m]));
  const cards = onlineParticipants(['b', 'owner', 'a', 'me', 'me'], members, 'me', 'owner');
  assert.deepEqual(cards.map(c => c.memberId), ['me', 'owner', 'a', 'b']);
  assert.equal(onlineParticipants(['unknown'], members, 'me', 'owner')[0].profile, undefined);
  assert.equal(onlineParticipants(['me', 'a'], members, 'me', 'owner').length, 2);
  for (const count of [1, 2, 10, 50]) {
    const all = Array.from({ length: count }, (_, i) => profile(String(i)));
    assert.equal(onlineParticipants(all.map(m => m.memberId), new Map(all.map(m => [m.memberId, m])), '0', '1').length, count);
  }
});

test('unknown ID during initial fetch triggers one bounded resync and then resolves from roster', async t => {
  t.mock.timers.enable({ apis: ['setTimeout'] });
  let resolve, state, calls = 0;
  const controller = createRoomRoster(3, s => { state = s; }, () => assert.fail(), () => { calls++; return new Promise(r => { resolve = r; }); });
  controller.start(); controller.start(); controller.online(['a', 'b']);
  assert.equal(calls, 1);
  resolve(roster([profile('a')])); await flush();
  t.mock.timers.tick(150);
  assert.equal(calls, 2);
  resolve(roster([profile('a'), profile('b')])); await flush();
  assert.equal(state.members.get('b').name, 'b');
  controller.online(['a', 'b']); assert.equal(calls, 2);
  controller.online(['missing']); t.mock.timers.tick(150); assert.equal(calls, 3);
  resolve(roster([])); await flush();
  controller.online(['missing']); assert.equal(calls, 3);
  controller.dispose();
});

test('roster batches a burst of unknown online IDs and cancels pending resync on disposal', async t => {
  t.mock.timers.enable({ apis: ['setTimeout'] });
  let calls = 0;
  const controller = createRoomRoster(3, () => {}, () => assert.fail(), async () => { calls++; return roster([]); });
  controller.start(); await flush();
  controller.online(['a']); t.mock.timers.tick(50);
  controller.online(['a', 'b']); t.mock.timers.tick(50);
  controller.online(['a', 'b', 'c']); assert.equal(calls, 1);
  t.mock.timers.tick(50); await flush(); assert.equal(calls, 2);
  t.mock.timers.tick(1000); assert.equal(calls, 2);
  controller.online(['d']); controller.dispose(); t.mock.timers.tick(1000); assert.equal(calls, 2);
});

test('invalid room IDs never request a roster and malformed echoes never create bubbles', async t => {
  const fetch = t.mock.method(globalThis, 'fetch', () => assert.fail('must not request'));
  for (const id of [0, -1, NaN, 1.2, '3']) await assert.rejects(getRoomMembers(id));
  assert.equal(fetch.mock.callCount(), 0);
  let changes = 0;
  const bubbles = createChatBubbles(3, () => changes++);
  for (const invalid of [{ id: 0 }, { id: NaN }, { id: 1.2 }, { senderId: '' }, { senderId: ' ' }, { content: null }]) bubbles.receive({ ...message(1), ...invalid });
  assert.equal(changes, 0); bubbles.dispose();
});

test('missing roster never polls; forbidden access clears identities and stops; disposal ignores late responses', async () => {
  for (const status of [404, 501, 401, 403, 409]) {
    let calls = 0, denied = 0, state;
    const controller = createRoomRoster(3, s => { state = s; }, () => denied++, async () => { calls++; throw new ApiError(status, status === 409 ? 'ROOM_NOT_ACTIVE' : '', 'detail'); });
    controller.start(); await flush(); controller.online(['unknown']); await controller.refresh();
    assert.equal(calls, 1); assert.equal(state.members.size, 0); assert.ok(state.error);
    assert.equal(denied, [401, 403, 409].includes(status) ? 1 : 0); controller.dispose();
  }
  let resolve, signal, state;
  const controller = createRoomRoster(3, s => { state = s; }, () => assert.fail(), (_, s) => { signal = s; return new Promise(r => { resolve = r; }); });
  controller.start(); controller.dispose(); assert.equal(signal.aborted, true);
  resolve(roster([profile('late')])); await flush(); assert.equal(state.members.size, 0);
});

test('bubbles expire at 4s, duplicates do not extend expiry, new messages replace only their sender', t => {
  t.mock.timers.enable({ apis: ['setTimeout', 'Date'], now: 0 });
  let state;
  const controller = createChatBubbles(3, s => { state = s; }, new Set(), Date.now);
  controller.receive(message(1)); t.mock.timers.tick(2000);
  controller.receive(message(1)); assert.equal(state.get('a').expiresAt, 4000);
  controller.receive(message(2, 'b')); t.mock.timers.tick(2000);
  assert.equal(state.has('a'), false); assert.equal(state.has('b'), true);
  controller.receive(message(3, 'b', '<script>plain text</script>'));
  assert.equal(state.size, 1); assert.equal(state.get('b').content, '<script>plain text</script>');
  t.mock.timers.tick(3999); assert.equal(state.has('b'), true);
  t.mock.timers.tick(1); assert.equal(state.size, 0); controller.dispose();
});

test('bubbles isolate rooms, bound memory and clear on reconnect/disposal without replaying seen echoes', t => {
  t.mock.timers.enable({ apis: ['setTimeout', 'Date'], now: 0 });
  const seen = new Set(); let state;
  const controller = createChatBubbles(3, s => { state = s; }, seen, Date.now);
  controller.receive({ ...message(1), roomId: 4 }); assert.equal(seen.size, 0);
  for (let i = 1; i <= 600; i++) controller.receive(message(i, String(i)));
  assert.equal(seen.size, BUBBLE_SEEN_LIMIT); assert.equal(state.size, 50);
  controller.clear(); assert.equal(state.size, 0);
  controller.receive(message(600)); assert.equal(state.size, 0);
  controller.dispose(); controller.receive(message(601)); t.mock.timers.tick(4000); assert.equal(state.size, 0);
  const next = createChatBubbles(3, s => { state = s; }, seen, Date.now);
  next.receive(message(600)); assert.equal(state.size, 0);
  next.receive(message(602)); assert.equal(state.size, 1); next.dispose();
});
