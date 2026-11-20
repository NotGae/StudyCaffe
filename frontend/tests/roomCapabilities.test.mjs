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
