import test from 'node:test';
import assert from 'node:assert/strict';
import { detectRoomCapabilities } from '../src/services/roomCapabilities.ts';
import { timerClock } from '../src/services/studySessions.ts';
test('optional APIs are validated before enabling topics; missing endpoints are not repeatedly requested', async t => {
  let code = 500, calls = 0;
  t.mock.method(globalThis, 'fetch', async url => {
    calls++;
    const data = url.includes('chat-messages') ? { messages: [], nextCursor: null, hasNext: false } : url.endsWith('/presence') ? { roomId: 3, version: 0, onlineMemberIds: [], onlineCount: 0 } : { roomId: 3, serverTime: '2026-10-20T01:00:00Z', members: [] };
    return new Response(JSON.stringify(data), { status: code, headers: { 'content-type': 'application/json' } });
  });
  const signal = new AbortController().signal;
  assert.deepEqual(await detectRoomCapabilities(3, signal), { presence: false, studyStatus: false, history: false });
  code = 200; assert.deepEqual(await detectRoomCapabilities(3, signal), { presence: true, studyStatus: true, history: true });
  code = 403; await assert.rejects(detectRoomCapabilities(3, signal), e => e.status === 403);
  code = 404; assert.deepEqual(await detectRoomCapabilities(3, signal), { presence: false, studyStatus: false, history: false });
  const before = calls; await detectRoomCapabilities(3, signal); assert.equal(calls, before);
});
test('timer clock supports zero, partial seconds and more than 100 hours', () => {
  assert.equal(timerClock(0), '00:00:00'); assert.equal(timerClock(3661.9), '01:01:01'); assert.equal(timerClock(360001), '100:00:01');
});
