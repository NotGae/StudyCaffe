import { csrfCookieFixture } from './csrf-fixture.mjs';
csrfCookieFixture();
import test from 'node:test';
import assert from 'node:assert/strict';
import { rooms, privateRoomPasswordError, isRoomAvailable, isPrivateRoom } from '../src/services/studyRooms.ts';

test('private passwords count code points and UTF-8 bytes without trimming', () => {
  for (const value of ['', '        ', 'abcdefg', '😀'.repeat(7), 'a'.repeat(73), '한'.repeat(25), '😀'.repeat(19)]) {
    assert.ok(privateRoomPasswordError(value), `should reject ${JSON.stringify(value)}`);
  }
  for (const value of ['abcdefgh', ' abcdef ', '😀'.repeat(8), 'a'.repeat(72), '한'.repeat(24), '😀'.repeat(18)]) {
    assert.equal(privateRoomPasswordError(value), null);
  }
});

test('creation uses cookie POST and sends the private password unchanged only for PRIVATE', async t => {
  const calls = [];
  t.mock.method(globalThis, 'fetch', async (url, init) => {
    calls.push(JSON.parse(init.body));
    assert.equal(url, '/api/study-rooms');
    assert.equal(init.method, 'POST');
    assert.equal(init.credentials, 'include');
    assert.equal(init.headers.get('Content-Type'), 'application/json');
    return Response.json({ id: 1, visibility: 'PRIVATE', passwordRequired: true }, { status: 201 });
  });
  const base = { name: '스터디', description: '', capacity: 5 };
  await rooms.create(base);
  await rooms.create({ ...base, visibility: 'PUBLIC', password: 'stale-secret' });
  const result = await rooms.create({ ...base, visibility: 'PRIVATE', password: ' abcdef ' });
  assert.deepEqual(calls, [base, { ...base, visibility: 'PUBLIC' }, { ...base, visibility: 'PRIVATE', password: ' abcdef ' }]);
  assert.equal(result.visibility, 'PRIVATE');
  assert.equal(result.passwordRequired, true);
});

test('create propagates server validation errors and requires 201', async t => {
  const fetch = t.mock.method(globalThis, 'fetch', async () => Response.json({ title: 'Bad Request' }, { status: 400 }));
  await assert.rejects(rooms.create({ name: 'test', description: '' }), err => err.status === 400);
  fetch.mock.mockImplementation(async () => Response.json({ id: 1 }));
  await assert.rejects(rooms.create({ name: 'test', description: '' }), /처리 결과/);
});

test('available filter includes private rooms and excludes closed and full rooms', () => {
  const room = { status: 'ACTIVE', capacity: 10, memberCount: 1 };
  assert.equal(isRoomAvailable(room), true);
  assert.equal(isRoomAvailable({ ...room, visibility: 'PUBLIC' }), true);
  assert.equal(isRoomAvailable({ ...room, visibility: 'PRIVATE' }), true);
  assert.equal(isRoomAvailable({ ...room, status: 'CLOSED' }), false);
  assert.equal(isRoomAvailable({ ...room, memberCount: 10 }), false);
  assert.equal(isPrivateRoom({ ...room, visibility: 'PRIVATE' }), true);
  assert.equal(isPrivateRoom(room), false);
});
