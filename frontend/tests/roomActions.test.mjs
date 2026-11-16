import { csrfCookieFixture } from './csrf-fixture.mjs';
csrfCookieFixture();
import test from 'node:test';
import assert from 'node:assert/strict';
import { ApiError } from '../src/services/api.ts';
import { rooms } from '../src/services/studyRooms.ts';
import { exitStudyRoom, roomActionFeedback } from '../src/services/roomActions.ts';
test('studying and paused sessions block exit before any DELETE', async t => {
  for (const status of ['STUDYING', 'PAUSED']) {
    const calls = [];
    const fetch = t.mock.method(globalThis, 'fetch', async url => { calls.push(url); return Response.json({ status, roomId: 1 }); });
    await assert.rejects(exitStudyRoom(1, 'leave'), err => err.code === 'ACTIVE_SESSION_EXISTS');
    await assert.rejects(exitStudyRoom(1, 'close'), err => err.code === 'ACTIVE_SESSION_EXISTS');
    assert.deepEqual(calls, ['/api/study-sessions/me/active', '/api/study-sessions/me/active']);
    fetch.mock.restore();
  }
});
test('exit waits for active lookup, requires 204, and never joins another room', async t => {
  const calls = [];
  t.mock.method(globalThis, 'fetch', async (url, init) => {
    calls.push(url); assert.equal(init.credentials, 'include');
    if (url.endsWith('/active')) return Response.json({ title: 'SESSION_NOT_FOUND' }, { status: 404 });
    assert.equal(init.method, 'DELETE'); return new Response(null, { status: 204 });
  });
  await exitStudyRoom(1, 'leave');
  assert.deepEqual(calls, ['/api/study-sessions/me/active', '/api/study-rooms/1/members/me']);
  calls.length = 0;
  await exitStudyRoom(1, 'close');
  assert.deepEqual(calls, ['/api/study-sessions/me/active', '/api/study-rooms/1']);
});
test('failed preflight never issues exit; failed exit is not retried', async t => {
  const calls = [];
  const fetch = t.mock.method(globalThis, 'fetch', async url => { calls.push(url); return new Response(null, { status: 500 }); });
  await assert.rejects(exitStudyRoom(1, 'leave'));
  assert.equal(calls.length, 1);
  calls.length = 0;
  fetch.mock.mockImplementation(async url => {
    calls.push(url);
    return url.endsWith('/active') ? Response.json({ title: 'SESSION_NOT_FOUND' }, { status: 404 }) : Response.json({ title: 'ACTIVE_SESSION_EXISTS' }, { status: 409 });
  });
  await assert.rejects(exitStudyRoom(1, 'leave'), err => err.code === 'ACTIVE_SESSION_EXISTS');
  assert.equal(calls.length, 2);
});
test('leave and close cannot treat arbitrary 2xx as confirmed 204', async t => {
  t.mock.method(globalThis, 'fetch', async () => Response.json({}));
  await assert.rejects(rooms.leave(1), /처리 결과/);
  await assert.rejects(rooms.close(1), /처리 결과/);
});
test('single-room conflict uses verified ProblemDetail title and never auto-moves', async t => {
  let attempts = 0;
  t.mock.method(globalThis, 'fetch', async () => { attempts++; return Response.json({ title: 'ROOM_ALREADY_IN_ANOTHER_ROOM', detail: '이미 다른 스터디룸에 소속되어 있습니다.' }, { status: 409 }); });
  await assert.rejects(rooms.join(2), err => err.code === 'ROOM_ALREADY_IN_ANOTHER_ROOM');
  await assert.rejects(rooms.create({ name: 'test', description: '' }), err => err.code === 'ROOM_ALREADY_IN_ANOTHER_ROOM');
  assert.equal(attempts, 2);
  const feedback = roomActionFeedback(new ApiError(409, 'ROOM_ALREADY_IN_ANOTHER_ROOM', ''));
  assert.match(feedback.message, /먼저 기존 방/); assert.equal(feedback.link, '/');
});
test('each policy error provides actionable guidance without invented membership', () => {
  for (const code of ['ROOM_ALREADY_IN_ANOTHER_ROOM', 'ROOM_ALREADY_JOINED', 'ACTIVE_SESSION_EXISTS', 'ROOM_OWNER_CANNOT_LEAVE', 'ROOM_HAS_MEMBERS', 'ROOM_FULL', 'ROOM_NOT_JOINED', 'ROOM_NOT_ACTIVE', 'ROOM_OWNER_ONLY']) {
    assert.ok(roomActionFeedback(new ApiError(409, code, ''), 1).message.length > 0);
  }
  assert.equal(roomActionFeedback(new ApiError(409, 'ACTIVE_SESSION_EXISTS', '')).link, undefined);
  assert.match(roomActionFeedback(new ApiError(409, 'ACTIVE_SESSION_EXISTS', '')).message, /방 안의 타이머/);
  assert.equal(roomActionFeedback(new ApiError(401, '', '')).link, '/login?reason=session-expired');
  assert.match(roomActionFeedback(new Error('offline')).message, /offline/);
});
