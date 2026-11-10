import test from 'node:test';
import assert from 'node:assert/strict';
import { createChat } from '../src/services/studyRoomChat.ts';
import { createRoomRoster } from '../src/services/roomParticipants.ts';
const flush = async () => { for (let i = 0; i < 30; i++) await Promise.resolve(); };

test('roster invalidation uses the existing client, batches all snapshots and ignores disposed frames/responses', async t => {
  const handlers = new Map(), pending = new Map(), calls = new Map(), unsubscribed = [];
  let rosterState, studyState, presenceState, clients = 0;
  t.mock.method(globalThis, 'fetch', (url, init) => {
    assert.equal(init.credentials, 'include');
    const key = url.split('/').at(-1);
    calls.set(key, (calls.get(key) ?? 0) + 1);
    return new Promise(resolve => pending.set(key, body => resolve(Response.json(body))));
  });
  const roster = createRoomRoster(3, s => { rosterState = s; }, () => assert.fail('unexpected denial'));
  const client = {
    connected: true,
    configure(config) { this.config = config; },
    activate() { this.config.onConnect(); },
    subscribe(topic, receive) { handlers.set(topic, receive); return { unsubscribe() { unsubscribed.push(topic); } }; },
    async deactivate() {},
  };
  const chat = createChat(3, 'me', {
    message() {}, refreshRoster: () => { void roster.refresh(); },
    presence: s => { presenceState = s; }, studyStatus: s => { studyState = s; },
    status: status => { if (status === 'connected') roster.start(); },
  }, { makeClient: () => { clients++; return client; }, authorize: async () => true, location: { protocol: 'https:', host: 'example.test' } });
  await flush();
  assert.equal(clients, 1);
  assert.equal(handlers.size, 4);
  const event = body => handlers.get('/topic/rooms/3/members')({ body });
  for (const body of ['broken', 'null', JSON.stringify({roomId: 4, type: 'ROSTER_CHANGED'}), JSON.stringify({roomId: 3, type: 'OTHER'})]) event(body);
  for (let i = 0; i < 20; i++) event(JSON.stringify({roomId: 3, type: 'ROSTER_CHANGED'}));
  assert.deepEqual([...calls.values()], [1, 1, 1]);
  const resolveSnapshots = (removed, version) => {
    pending.get('members')({roomId: 3, members: removed ? [] : [{memberId: 'me', name: 'Me', profileImage: null}]});
    pending.get('study-status')({roomId: 3, serverTime: new Date().toISOString(), members: removed ? [] : [{memberId:'me', sessionId:null, status:'IDLE', accumulatedSeconds:0, lastResumedAt:null}]});
    pending.get('presence')({roomId:3, version, onlineMemberIds:removed ? [] : ['me'], onlineCount:removed ? 0 : 1});
  };
  resolveSnapshots(false, 1); await flush();
  assert.deepEqual([...calls.values()], [2, 2, 2]);
  resolveSnapshots(true, 2); await flush();
  assert.equal(rosterState.initialized, true);
  assert.equal(rosterState.members.size, 0);
  assert.equal(studyState.members.size, 0);
  assert.equal(presenceState.snapshot.onlineCount, 0);
  event(JSON.stringify({roomId:3,type:'ROSTER_CHANGED'}));
  await chat.disconnect(); roster.dispose();
  resolveSnapshots(false, 3); await flush();
  assert.equal(rosterState.members.size, 0);
  assert.equal(studyState.members.size, 0);
  assert.equal(presenceState.snapshot, null);
  assert.equal(unsubscribed.length, 4);
  event(JSON.stringify({roomId:3,type:'ROSTER_CHANGED'}));
  assert.deepEqual([...calls.values()], [3, 3, 3]);
});
