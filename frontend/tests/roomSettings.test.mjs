import { csrfCookieFixture } from './csrf-fixture.mjs';
csrfCookieFixture();
import test from 'node:test';
import assert from 'node:assert/strict';
import { rooms } from '../src/services/studyRooms.ts';
import { ApiError } from '../src/services/api.ts';
import { roomSettingsFeedback } from '../src/services/roomActions.ts';

test('visibility PATCH uses session cookies, strips PUBLIC password and preserves PRIVATE password', async t => {
  const calls = [];
  t.mock.method(globalThis, 'fetch', async (url, init) => {
    assert.equal(url, '/api/study-rooms/3/visibility');
    assert.equal(init.method, 'PATCH');
    assert.equal(init.credentials, 'include');
    assert.equal(init.headers.get('Content-Type'), 'application/json');
    const body = JSON.parse(init.body); calls.push(body);
    return Response.json({ id: 3, visibility: body.visibility, passwordRequired: body.visibility === 'PRIVATE' });
  });
  const privateRoom = await rooms.changeVisibility(3, { visibility: 'PRIVATE', password: ' 한글😀 secret ' });
  assert.equal(privateRoom.visibility, 'PRIVATE');
  assert.equal(privateRoom.passwordRequired, true);
  const publicRoom = await rooms.changeVisibility(3, { visibility: 'PUBLIC', password: 'must-not-send' });
  assert.equal(publicRoom.passwordRequired, false);
  assert.deepEqual(calls, [{ visibility: 'PRIVATE', password: ' 한글😀 secret ' }, { visibility: 'PUBLIC' }]);
});

test('password PATCH sends only newPassword unchanged and accepts empty 204', async t => {
  t.mock.method(globalThis, 'fetch', async (url, init) => {
    assert.equal(url, '/api/study-rooms/3/password');
    assert.equal(init.method, 'PATCH');
    assert.equal(init.credentials, 'include');
    assert.equal(init.headers.get('Content-Type'), 'application/json');
    assert.deepEqual(JSON.parse(init.body), { newPassword: ' abcdef ' });
    return new Response(null, { status: 204 });
  });
  assert.equal(await rooms.changePassword(3, ' abcdef '), undefined);
});

test('settings require exact success status and never automatically retry failed mutations', async t => {
  const fetch = t.mock.method(globalThis, 'fetch');
  for (const action of [() => rooms.changeVisibility(3, { visibility: 'PUBLIC' }), () => rooms.changePassword(3, 'abcdefgh')]) {
    for (const status of [400, 401, 403, 404, 409, 429, 500, 503]) {
      fetch.mock.mockImplementation(async () => Response.json({}, { status }));
      const before = fetch.mock.callCount();
      await assert.rejects(action(), error => error.status === status);
      assert.equal(fetch.mock.callCount(), before + 1);
    }
  }
  fetch.mock.mockImplementation(async () => new Response(null, { status: 204 }));
  await assert.rejects(rooms.changeVisibility(3, { visibility: 'PUBLIC' }), /처리 결과/);
  fetch.mock.mockImplementation(async () => Response.json({}));
  await assert.rejects(rooms.changePassword(3, 'abcdefgh'), /처리 결과/);
});

test('settings errors distinguish validation, authority, unavailable endpoint and service failure', () => {
  const feedback = (status, code = '') => roomSettingsFeedback(new ApiError(status, code, 'untrusted detail'), 3);
  assert.match(feedback(400).message, /비밀번호 형식과 현재 공개 범위/);
  assert.equal(feedback(401).link, '/login?reason=session-expired');
  assert.match(feedback(403).message, /방장만/);
  assert.match(feedback(404).message, /방 또는 설정 기능/);
  assert.match(feedback(400, 'ROOM_NOT_ACTIVE').message, /폐쇄/);
  assert.match(feedback(409, 'ROOM_NOT_ACTIVE').message, /폐쇄/);
  for (const status of [500, 502, 503]) assert.match(feedback(status).message, /서비스에 연결/);
  assert.match(roomSettingsFeedback(new TypeError('Failed to fetch'), 3).message, /서비스에 연결/);
});
