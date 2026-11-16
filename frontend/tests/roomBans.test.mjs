import { csrfCookieFixture } from './csrf-fixture.mjs';
csrfCookieFixture();
import test from 'node:test';
import assert from 'node:assert/strict';
import { banRoomMember, unbanRoomMember, fetchRoomBans, parseRoomBans, createRoomBanList, banFeedback } from '../src/services/roomBans.ts';
import { roomJoinFeedback } from '../src/services/roomActions.ts';
import { ApiError } from '../src/services/api.ts';
import { createRoomStudyStatus } from '../src/services/roomStudyStatus.ts';
const member = { memberId: 'member', name: '민수', bannedAt: '2026-10-28T04:30:00Z' };

test('ban and unban send cookie requests with no body and never parse 204; unban never joins', async t => {
  const requests = [];
  t.mock.method(globalThis, 'fetch', async (url, init) => {
    requests.push([url, init.method]); assert.equal(init.credentials, 'include'); assert.equal(init.body, undefined);
    return { ok: true, status: 204, json: () => assert.fail('no 204 JSON') };
  });
  await banRoomMember(3, 'member/1'); await unbanRoomMember(3, 'member/1');
  assert.deepEqual(requests, [['/api/study-rooms/3/bans/member%2F1', 'POST'], ['/api/study-rooms/3/bans/member%2F1', 'DELETE']]);
});
test('ban list validates room and members and strips unrelated private fields', async t => {
  const abort = new AbortController();
  t.mock.method(globalThis, 'fetch', async (url, init) => {
    assert.equal(url, '/api/study-rooms/3/bans'); assert.equal(init.credentials, 'include'); assert.equal(init.signal, abort.signal);
    return Response.json({ roomId: 3, members: [{ ...member, email: 'private@example.test' }] });
  });
  assert.deepEqual(await fetchRoomBans(3, abort.signal), { roomId: 3, members: [member] });
  assert.deepEqual(parseRoomBans({ roomId: 3, members: [] }, 3).members, []);
  for (const invalid of [null, { roomId: 4, members: [] }, { roomId: 3 }, { roomId: 3, members: [member, member] }, { roomId: 3, members: [{ ...member, bannedAt: 'bad' }] }]) assert.throws(() => parseRoomBans(invalid, 3));
});
test('unexpected success, missing records and denial remain errors', async t => {
  const fetch = t.mock.method(globalThis, 'fetch');
  for (const status of [200, 400, 401, 403, 404, 409, 500]) {
    fetch.mock.mockImplementation(async () => Response.json({}, { status }));
    await assert.rejects(banRoomMember(3, 'target')); await assert.rejects(unbanRoomMember(3, 'target'));
  }
  assert.match(banFeedback(new ApiError(403, 'ROOM_OWNER_ONLY', ''), 3, 'list').message, /방장만/);
  assert.match(banFeedback(new ApiError(409, '', ''), 3, 'ban').message, /이미 차단/);
  assert.match(banFeedback(new ApiError(404, '', ''), 3, 'unban').message, /차단 기록/);
});
test('confirmed ban join denial is not mistaken for wrong private-room password', () => {
  for (const privateRoom of [false, true]) assert.deepEqual(roomJoinFeedback(new ApiError(403, 'Forbidden', '이 스터디룸에 입장할 수 없습니다.'), privateRoom, 3), { message: '이 스터디룸에 입장할 수 없습니다.' });
});
test('list ignores out-of-order responses and disposal aborts previous room requests', async () => {
  const pending = []; const states = [];
  const list = createRoomBanList(3, state => states.push(state), (_, signal) => new Promise(resolve => pending.push({ resolve, signal })));
  const first = list.refresh(), second = list.refresh();
  assert.equal(pending[0].signal.aborted, true);
  pending[1].resolve({ roomId: 3, members: [] }); await second;
  pending[0].resolve({ roomId: 3, members: [member] }); await first;
  assert.deepEqual(states.at(-1).members, []);
  const late = list.refresh(); list.dispose(); const count = states.length;
  assert.equal(pending[2].signal.aborted, true);
  pending[2].resolve({ roomId: 3, members: [member] }); await late; await list.refresh(); assert.equal(states.length, count);
});
test('list refresh failure clears previously loaded private identities', async () => {
  let state, denied = false;
  const list = createRoomBanList(3, next => { state = next; }, async () => {
    if (denied) throw new ApiError(403, 'ROOM_OWNER_ONLY', 'denied');
    return { roomId: 3, members: [member] };
  });
  await list.refresh(); assert.equal(state.members.length, 1); denied = true;
  await list.refresh(); assert.deepEqual(state.members, []); assert.match(state.error, /방장만/); list.dispose();
});
test('study snapshot refresh after moderation is queued behind in-flight GET', async () => {
  let finish, calls = 0;
  const snapshot = { roomId: 3, serverTime: '2026-10-28T04:30:00Z', members: [] };
  const status = createRoomStudyStatus(3, () => {}, () => assert.fail(), async () => ++calls === 1 ? new Promise(resolve => { finish = resolve; }) : snapshot);
  status.start(); await status.refresh(true); finish(snapshot); await new Promise(resolve => setTimeout(resolve, 0));
  assert.equal(calls, 2); status.dispose();
});
