import { csrfCookieFixture } from './csrf-fixture.mjs';
csrfCookieFixture();
import test from 'node:test';
import assert from 'node:assert/strict';
import { isGuestMember } from '../src/services/auth.ts';
import { rooms } from '../src/services/studyRooms.ts';
import { parseRoster } from '../src/services/roomParticipants.ts';

test('isGuestMember detects GUEST provider only', () => {
  assert.equal(isGuestMember({ id: '1', email: 'g@guest.local', name: '게스트', profileImage: null, provider: 'GUEST' }), true);
  assert.equal(isGuestMember({ id: '2', email: 'u@example.com', name: '회원', profileImage: null, provider: 'NAVER' }), false);
  assert.equal(isGuestMember(null), false);
});

test('rooms.guestJoin sends POST /api/study-rooms/:id/guest-join with CSRF and nickname', async t => {
  const room = { id: 7, ownerId: 'o', name: '게스트 방', description: null, capacity: 10, memberCount: 2, status: 'ACTIVE', createdAt: '2026-12-24T00:00:00Z', allowGuests: true };
  t.mock.method(globalThis, 'fetch', async (url, options) => {
    assert.equal(url, '/api/study-rooms/7/guest-join');
    assert.equal(options.method, 'POST');
    assert.equal(options.headers.get('X-XSRF-TOKEN'), 'fixture-token');
    assert.deepEqual(JSON.parse(options.body), { nickname: '열공게스트', password: 'secret-password' });
    return Response.json(room);
  });
  assert.deepEqual(await rooms.guestJoin(7, '열공게스트', 'secret-password'), room);
});

test('rooms.create and rooms.update forward allowGuests flag', async t => {
  const bodies = [];
  t.mock.method(globalThis, 'fetch', async (url, options) => {
    bodies.push({ url, method: options.method, body: JSON.parse(options.body) });
    return Response.json({ id: 1 }, { status: options.method === 'POST' ? 201 : 200 });
  });
  await rooms.create({ name: '방1', description: '', capacity: 10, visibility: 'PUBLIC', allowGuests: true });
  await rooms.update(1, { name: '방1', description: '', allowGuests: false });
  assert.equal(bodies[0].body.allowGuests, true);
  assert.equal(bodies[1].body.allowGuests, false);
});

test('parseRoster marks guest members without breaking regular members', () => {
  const roster = parseRoster({
    roomId: 7,
    members: [
      { memberId: 'm1', name: '회원', profileImage: null, guest: false },
      { memberId: 'g1', name: '게스트', profileImage: null, guest: true },
    ],
  }, 7);
  assert.deepEqual(roster.members, [
    { memberId: 'm1', name: '회원', profileImage: null },
    { memberId: 'g1', name: '게스트', profileImage: null, guest: true },
  ]);
});
