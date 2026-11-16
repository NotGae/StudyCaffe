import { csrfCookieFixture } from './csrf-fixture.mjs';
csrfCookieFixture();
import test from 'node:test';
import assert from 'node:assert/strict';
import { canKickMember, kickStudyRoomMember, kickFeedback, checkRoomMembership } from '../src/services/roomKick.ts';
import { ApiError } from '../src/services/api.ts';
import { createRoomRoster } from '../src/services/roomParticipants.ts';
import { createRoomPresence } from '../src/services/studyRoomPresence.ts';

test('kick posts encoded target with cookies and no body; never parses 204', async t => {
  t.mock.method(globalThis, 'fetch', async (url, init) => {
    assert.equal(url, '/api/study-rooms/3/members/member%2Ftarget/kick');
    assert.equal(init.method, 'POST'); assert.equal(init.credentials, 'include');
    assert.equal(init.body, undefined);
    return { ok: true, status: 204, json() { assert.fail('204 has no JSON'); } };
  });
  await kickStudyRoomMember(3, 'member/target');
});
test('only owner can target another ordinary member', () => {
  assert.equal(canKickMember('owner', 'owner', 'member'), true);
  assert.equal(canKickMember('owner', 'owner', 'owner'), false);
  assert.equal(canKickMember('member', 'owner', 'other'), false);
  assert.equal(canKickMember('member', 'owner', 'member'), false);
});
test('kick rejects unexpected success and preserves server business errors', async t => {
  t.mock.method(globalThis, 'fetch', async () => new Response('{}', { status: 200 }));
  await assert.rejects(kickStudyRoomMember(3, 'target'), /200/);
  t.mock.method(globalThis, 'fetch', async () => new Response(JSON.stringify({ title: 'ROOM_OWNER_ONLY' }), { status: 403, headers: { 'content-type': 'application/json' } }));
  await assert.rejects(kickStudyRoomMember(3, 'target'), e => e instanceof ApiError && e.code === 'ROOM_OWNER_ONLY');
  assert.match(kickFeedback(new ApiError(409, 'ROOM_NOT_JOINED', ''), 3).message, /이미/);
  assert.match(kickFeedback(new ApiError(403, 'ROOM_OWNER_ONLY', ''), 3).message, /방장만 참여자를/);
});
test('closure membership check distinguishes retained, removed and moved membership', async t => {
  for (const roomId of [3, null, 4]) {
    t.mock.method(globalThis, 'fetch', async (url, init) => {
      assert.equal(url, '/api/study-rooms/members/me');
      assert.equal(init.credentials, 'include');
      return new Response(JSON.stringify({ roomId }), { status: 200 });
    });
    assert.equal(await checkRoomMembership(3), roomId === 3);
  }
});
test('network failures and invalid membership are not treated as kicks', async t => {
  for (const response of [new Response('', { status: 401 }), new Response('{}', { status: 200 })]) {
    t.mock.method(globalThis, 'fetch', async () => response);
    await assert.rejects(checkRoomMembership(3));
  }
  t.mock.method(globalThis, 'fetch', async () => { throw new TypeError('offline'); });
  await assert.rejects(checkRoomMembership(3), /offline/);
});
test('refresh after kick queues fresh roster and presence behind in-flight snapshot', async () => {
  const tick = () => new Promise(resolve => setTimeout(resolve, 0));
  for (const kind of ['roster', 'presence']) {
    let resolveFirst; let calls = 0;
    const snapshot = kind === 'roster' ? { roomId: 3, members: [] } : { roomId: 3, version: 1, onlineMemberIds: [], onlineCount: 0 };
    const fetcher = async () => { calls++; return calls === 1 ? new Promise(resolve => { resolveFirst = resolve; }) : snapshot; };
    const controller = kind === 'roster' ? createRoomRoster(3, () => {}, () => {}, fetcher) : createRoomPresence(3, 'me', () => {}, () => {}, fetcher);
    controller.start(); await controller.refresh(); resolveFirst(snapshot); await tick();
    assert.equal(calls, 2); controller.dispose();
  }
});
