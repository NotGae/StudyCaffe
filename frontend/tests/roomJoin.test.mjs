import { csrfCookieFixture } from './csrf-fixture.mjs';
csrfCookieFixture();
import test from 'node:test';
import assert from 'node:assert/strict';
import { rooms, requiresRoomPassword } from '../src/services/studyRooms.ts';
import { ApiError } from '../src/services/api.ts';
import { roomJoinFeedback } from '../src/services/roomActions.ts';

test('public join sends no body; private join sends only the unchanged password with session cookies', async t => {
  const calls = [];
  t.mock.method(globalThis, 'fetch', async (url, init) => {
    calls.push(init);
    assert.equal(url, '/api/study-rooms/3/join');
    assert.equal(init.credentials, 'include');
    assert.equal(init.method, 'POST');
    return Response.json({ id: 3, visibility: 'PRIVATE', passwordRequired: true });
  });
  await rooms.join(3);
  assert.equal(calls[0].body, undefined);
  assert.equal(calls[0].headers.has('Content-Type'), false);
  const result = await rooms.join(3, ' 한글😀 password ');
  assert.deepEqual(JSON.parse(calls[1].body), { password: ' 한글😀 password ' });
  assert.equal(calls[1].headers.get('Content-Type'), 'application/json');
  assert.equal(result.id, 3);
});

test('join waits for the server, requires 200 and never retries failures', async t => {
  let release;
  let settled = false;
  const fetch = t.mock.method(globalThis, 'fetch', () => new Promise(resolve => { release = resolve; }));
  const joining = rooms.join(3, 'password').then(() => { settled = true; });
  await Promise.resolve();
  assert.equal(settled, false);
  release(Response.json({ id: 3 }));
  await joining;
  assert.equal(settled, true);
  for (const status of [201, 204, 401, 403, 409, 429, 500]) {
    fetch.mock.mockImplementation(async () => status === 204 ? new Response(null, { status }) : Response.json({}, { status }));
    const before = fetch.mock.callCount();
    await assert.rejects(rooms.join(3, 'password'));
    assert.equal(fetch.mock.callCount(), before + 1);
  }
});

test('private 403 guidance does not depend on server error body shape or expose its detail', async t => {
  const fetch = t.mock.method(globalThis, 'fetch', async () => new Response(null, { status: 403 }));
  for (const response of [new Response(null, { status: 403 }), Response.json({ title: 'Forbidden', detail: 'unverified server text' }, { status: 403 }), Response.json({ error: 'Forbidden', message: 'unverified server text' }, { status: 403 })]) {
    fetch.mock.mockImplementation(async () => response);
    try { await rooms.join(3, 'wrong'); assert.fail('must reject'); }
    catch (error) {
      assert.equal(error.status, 403);
      const feedback = roomJoinFeedback(error, true, 3);
      assert.match(feedback.message, /비밀번호/);
      assert.doesNotMatch(feedback.message, /unverified/);
    }
  }
});

test('login, full room, another membership and explicit access policies retain distinct guidance', () => {
  assert.equal(roomJoinFeedback(new ApiError(401, '', ''), true, 3).link, '/login?reason=session-expired');
  assert.match(roomJoinFeedback(new ApiError(409, 'ROOM_FULL', ''), true, 3).message, /정원/);
  assert.match(roomJoinFeedback(new ApiError(409, 'ROOM_ALREADY_IN_ANOTHER_ROOM', ''), true, 3).message, /다른 스터디룸/);
  assert.equal(roomJoinFeedback(new ApiError(403, 'ROOM_BANNED', '가입이 제한되었습니다.'), true, 3).message, '가입이 제한되었습니다.');
  assert.equal(roomJoinFeedback(new ApiError(403, '', '접근 거부'), false, 3).message, '접근 거부');
});

test('password requirement reads both response flags while supporting legacy public rooms', () => {
  assert.equal(requiresRoomPassword({ visibility: 'PRIVATE', passwordRequired: true }), true);
  assert.equal(requiresRoomPassword({ visibility: 'PRIVATE' }), true);
  assert.equal(requiresRoomPassword({ passwordRequired: true }), true);
  assert.equal(requiresRoomPassword({ visibility: 'PUBLIC', passwordRequired: false }), false);
  assert.equal(requiresRoomPassword({}), false);
});

test('429 uses rate-limit guidance regardless of response body and only retries on another explicit call', async t => {
  const fetch = t.mock.method(globalThis, 'fetch');
  for (const response of [
    new Response(null, { status: 429 }),
    Response.json({ title: 'ROOM_JOIN_RATE_LIMITED', detail: 'internal detail' }, { status: 429 }),
    new Response('<html>Too Many Requests</html>', { status: 429, headers: { 'Content-Type': 'text/html' } }),
  ]) {
    fetch.mock.mockImplementation(async () => response);
    const before = fetch.mock.callCount();
    await assert.rejects(rooms.join(3, 'wrong'), error => {
      for (const privateAttempt of [true, false]) {
        assert.deepEqual(roomJoinFeedback(error, privateAttempt, 3), {
          message: '너무 많은 가입 시도입니다. 잠시 후 다시 시도해주세요.',
        });
      }
      return true;
    });
    assert.equal(fetch.mock.callCount(), before + 1);
  }
  fetch.mock.mockImplementation(async () => Response.json({ id: 3 }));
  assert.equal((await rooms.join(3, 'correct')).id, 3);
  assert.equal(fetch.mock.callCount(), 4);
});

test('server and network failures show service guidance without exposing backend details', async t => {
  const fetch = t.mock.method(globalThis, 'fetch');
  for (const status of [500, 502, 503, 504]) {
    fetch.mock.mockImplementation(async () => Response.json({ title: 'ROOM_FULL', detail: 'Redis internal detail' }, { status }));
    await assert.rejects(rooms.join(3, 'password'), error => {
      assert.deepEqual(roomJoinFeedback(error, true, 3), { message: '서비스에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요.' });
      return true;
    });
  }
  fetch.mock.mockImplementation(async () => { throw new TypeError('Failed to fetch'); });
  await assert.rejects(rooms.join(3, 'password'), error => {
    assert.deepEqual(roomJoinFeedback(error, true, 3), { message: '서비스에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요.' });
    return true;
  });
  assert.equal(fetch.mock.callCount(), 5);
});
