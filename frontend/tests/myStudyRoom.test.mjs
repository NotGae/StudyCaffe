import { csrfCookieFixture } from './csrf-fixture.mjs';
csrfCookieFixture();
import test from 'node:test';
import assert from 'node:assert/strict';
import { fetchMyStudyRoom, loadRootData } from '../src/services/myStudyRoom.ts';
import { rooms } from '../src/services/studyRooms.ts';
const member = { id: 'member-uuid', name: '테스트' };

test('membership sends only a session GET and accepts numeric ID or explicit null', async t => {
  for (const roomId of [3, null]) {
    const mock = t.mock.method(globalThis, 'fetch', async (url, init) => {
      assert.equal(url, '/api/study-rooms/members/me');
      assert.equal(init.method, 'GET'); assert.equal(init.credentials, 'include');
      assert.equal(init.cache, 'no-store'); assert.equal(init.body, undefined);
      return Response.json({ roomId });
    });
    assert.deepEqual(await fetchMyStudyRoom(), { roomId });
    mock.mock.restore();
  }
});
test('anonymous or unavailable authentication never queries membership', async t => {
  for (const status of [401, 503]) {
    const mock = t.mock.method(globalThis, 'fetch', async url => {
      assert.equal(url, '/api/me'); return new Response(null, { status });
    });
    const data = await loadRootData();
    assert.equal(data.membership.status, 'unchecked');
    assert.equal(mock.mock.callCount(), 1);
    mock.mock.restore();
  }
});
test('expired session during membership lookup clears identity, not membership-null', async t => {
  t.mock.method(globalThis, 'fetch', async url => url === '/api/me' ? Response.json(member) : new Response(null, { status: 401 }));
  assert.deepEqual(await loadRootData(), { authStatus: 'anonymous', member: null, membership: { status: 'unauthorized' } });
});
test('missing, malformed, and failed membership never imply no membership', async t => {
  for (const response of [Response.json({}), Response.json({ roomId: '3' }), Response.json({ roomId: -1 }), new Response(null, { status: 500 }), new Response(null, { status: 404 })]) {
    const mock = t.mock.method(globalThis, 'fetch', async url => url === '/api/me' ? Response.json(member) : response);
    const data = await loadRootData();
    assert.equal(data.authStatus, 'authenticated');
    assert.equal(data.membership.status, 'unavailable');
    mock.mock.restore();
  }
});
test('navigation reload restores server membership after create, join, leave, and close', async t => {
  let roomId = null;
  t.mock.method(globalThis, 'fetch', async (url, init) => {
    if (url === '/api/me') return Response.json(member);
    if (url === '/api/study-rooms/members/me') return Response.json({ roomId });
    if (init.method === 'DELETE') { roomId = null; return new Response(null, { status: 204 }); }
    roomId = 3; return Response.json({ id: 3 }, { status: url === '/api/study-rooms' ? 201 : 200 });
  });
  assert.deepEqual((await loadRootData()).membership, { status: 'ready', roomId: null });
  for (const enter of [() => rooms.create({ name: 'test', capacity: 5 }), () => rooms.join(3)]) {
    await enter();
    assert.deepEqual((await loadRootData()).membership, { status: 'ready', roomId: 3 });
    assert.equal((await loadRootData()).membership.roomId, 3);
    await rooms.leave(3);
    assert.equal((await loadRootData()).membership.roomId, null);
  }
  await rooms.create({ name: 'test', capacity: 5 });
  await rooms.close(3);
  assert.equal((await loadRootData()).membership.roomId, null);
});
test('aborted navigation propagates cancellation', async t => {
  const controller = new AbortController();
  t.mock.method(globalThis, 'fetch', async url => {
    if (url === '/api/me') return Response.json(member);
    controller.abort(); throw new DOMException('Aborted', 'AbortError');
  });
  await assert.rejects(loadRootData(controller.signal), { name: 'AbortError' });
});
