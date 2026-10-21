import test from 'node:test';
import assert from 'node:assert/strict';
import { ApiError } from '../src/services/api.ts';
import { createRoomStudyStatus, getRoomStudyStatus, parseStudySnapshot, parseStudyEvent, displayedStudySeconds, timedStudySeconds } from '../src/services/roomStudyStatus.ts';
import { createChat } from '../src/services/studyRoomChat.ts';
const time = '2026-10-20T02:30:00Z';
const member = (status = 'STUDYING', memberId = 'a') => ({ memberId, sessionId: status === 'IDLE' ? null : 41, status, accumulatedSeconds: status === 'IDLE' ? 0 : 600, lastResumedAt: status === 'STUDYING' ? '2026-10-20T02:25:00Z' : null });
const snapshot = (members = [member()]) => ({ roomId: 3, serverTime: time, members });
const event = (status, id = 'a') => ({ roomId: 3, occurredAt: time, member: member(status, id) });
const flush = async () => { for (let i = 0; i < 16; i++) await Promise.resolve(); };

test('validates snapshot/event fields and rejects wrong room, duplicate members and invalid states', () => {
  assert.deepEqual(parseStudySnapshot(snapshot(), 3), snapshot());
  assert.deepEqual(parseStudyEvent(event('IDLE'), 3), event('IDLE'));
  for (const bad of [null, { ...snapshot(), roomId: 4 }, { ...snapshot(), serverTime: 'invalid' }, snapshot([member(), member()]),
    snapshot([{ ...member(), status: 'COMPLETED' }]), snapshot([{ ...member('IDLE'), sessionId: 1 }]),
    snapshot([{ ...member(), accumulatedSeconds: -1 }]), snapshot([{ ...member(), lastResumedAt: null }])]) {
    assert.throws(() => parseStudySnapshot(bad, 3));
  }
  assert.throws(() => parseStudyEvent({ ...event('PAUSED'), roomId: 4 }, 3));
});

test('REST uses session credentials and abort signal, errors do not mean IDLE', async t => {
  let call, status = 200;
  t.mock.method(globalThis, 'fetch', async (url, init) => {
    call = { url, init }; return new Response(JSON.stringify(snapshot()), { status, headers: { 'content-type': 'application/json' } });
  });
  const signal = new AbortController().signal;
  assert.deepEqual(await getRoomStudyStatus(3, signal), snapshot());
  assert.equal(call.url, '/api/study-rooms/3/study-status'); assert.equal(call.init.credentials, 'include'); assert.equal(call.init.signal, signal);
  for (const code of [401, 403, 404, 500]) { status = code; await assert.rejects(getRoomStudyStatus(3), e => e.status === code); }
});

test('buffers initial events and merges per member; subsequent events only replace that member', async () => {
  let resolve, latest, calls = 0;
  const controller = createRoomStudyStatus(3, s => { latest = s; }, () => assert.fail(), () => { calls++; return new Promise(r => { resolve = r; }); }, () => 1000);
  controller.receive(JSON.stringify(event('STUDYING')));
  controller.start(); controller.start(); await controller.refresh(); assert.equal(calls, 1);
  controller.receive(JSON.stringify(event('PAUSED')));
  resolve(snapshot([member(), member('IDLE', 'b')])); await flush();
  assert.equal(latest.members.get('a').member.status, 'PAUSED'); assert.equal(latest.members.get('b').member.status, 'IDLE');
  controller.receive(JSON.stringify(event('STUDYING'))); assert.equal(latest.members.get('a').member.status, 'STUDYING');
  controller.receive(JSON.stringify(event('IDLE'))); assert.equal(latest.members.get('a').member.sessionId, null);
  assert.equal(latest.members.size, 2);
  const reload = controller.refresh(); controller.receive(JSON.stringify(event('PAUSED', 'b')));
  resolve(snapshot([member('IDLE', 'b')])); await reload;
  assert.equal(latest.members.has('a'), false); assert.equal(latest.members.get('b').member.status, 'PAUSED');
  controller.dispose();
});

test('failed initial fetch retries without losing events; permission errors stop and clear state', async () => {
  let latest, calls = 0, denied = 0;
  const controller = createRoomStudyStatus(3, s => { latest = s; }, () => denied++, async () => {
    calls++; if (calls === 1) throw new Error('network'); if (calls === 2) return snapshot(); throw new ApiError(403, '', 'denied');
  });
  controller.start(); controller.receive(JSON.stringify(event('PAUSED'))); await flush();
  assert.equal(latest.initialized, false); assert.ok(latest.error);
  await controller.refresh(); assert.equal(latest.members.get('a').member.status, 'PAUSED');
  await controller.refresh(); assert.equal(denied, 1); assert.equal(latest.members.size, 0);
  await controller.refresh(); assert.equal(calls, 3);
});

test('late responses and events cannot cross connection lifetime; reconnect obtains fresh snapshot', async () => {
  let resolve, signal, latest;
  const controller = createRoomStudyStatus(3, s => { latest = s; }, () => assert.fail(), (_, abort) => { signal = abort; return new Promise(r => { resolve = r; }); });
  controller.start(); controller.dispose(); resolve(snapshot()); await flush(); controller.receive(JSON.stringify(event('PAUSED')));
  assert.equal(signal.aborted, true); assert.equal(latest.members.size, 0);
  const next = createRoomStudyStatus(3, s => { latest = s; }, () => assert.fail(), async () => snapshot([member('IDLE')]));
  next.start(); await flush(); assert.equal(latest.members.get('a').member.status, 'IDLE'); next.dispose();
});

test('server time plus monotonic elapsed catches up without client clock skew; paused and idle do not tick', () => {
  const base = Date.parse(time);
  assert.equal(displayedStudySeconds(member(), base), 900);
  assert.equal(displayedStudySeconds(member(), base - 600000), 600);
  assert.equal(timedStudySeconds({ member: member(), serverTimeMs: base, receivedAt: 1000 }, 121000), 1020);
  assert.equal(timedStudySeconds({ member: member('PAUSED'), serverTimeMs: base, receivedAt: 1000 }, 999999), 600);
  assert.equal(displayedStudySeconds(member('IDLE'), base), 0);
});

test('all topics subscribe on one socket before REST; study status never sends and cleans up', async t => {
  const order = [], removed = [], sent = [], callbacks = new Map(); let latest;
  t.mock.method(globalThis, 'fetch', async url => {
    order.push(url); return new Response(JSON.stringify(url.endsWith('/presence') ? { roomId: 3, version: 1, onlineCount: 1, onlineMemberIds: ['a'] } : snapshot()), { headers: { 'content-type': 'application/json' } });
  });
  const client = {
    connected: false, configure(config) { this.config = config; }, activate() { this.connected = true; this.config.onConnect(); },
    subscribe(topic, callback) { order.push(topic); callbacks.set(topic, callback); return { unsubscribe() { removed.push(topic); } }; },
    publish(frame) { sent.push(frame); }, async deactivate() { this.connected = false; },
  };
  const chat = createChat(3, 'a', { message() {}, status() {}, presence() {}, studyStatus(s) { latest = s; } },
    { makeClient: () => client, authorize: async () => true, location: { protocol: 'http:', host: 'test' } });
  await flush();
  assert.deepEqual(order.slice(0, 3), ['/topic/rooms/3/presence', '/topic/rooms/3/study-status', '/topic/rooms/3/chat']);
  assert.ok(order.includes('/api/study-rooms/3/study-status'));
  callbacks.get('/topic/rooms/3/study-status')({ body: JSON.stringify(event('PAUSED')) });
  assert.equal(latest.members.get('a').member.status, 'PAUSED');
  await chat.refreshStudyStatus(); assert.equal(latest.members.get('a').member.status, 'STUDYING');
  await chat.disconnect(); assert.equal(removed.length, 3); assert.equal(sent.length, 0);
  callbacks.get('/topic/rooms/3/study-status')({ body: JSON.stringify(event('STUDYING')) }); assert.equal(latest.members.size, 0);
});

test('failed refresh cannot replay old buffered events over a later successful snapshot', async () => {
  let latest, calls = 0, reject;
  const controller = createRoomStudyStatus(3, s => { latest = s; }, () => assert.fail(), async () => {
    calls++; if (calls === 2) return new Promise((_, r) => { reject = r; }); return snapshot([member('IDLE')]);
  });
  controller.start(); await flush();
  const pending = controller.refresh(); controller.receive(JSON.stringify(event('STUDYING')));
  reject(new Error('offline')); await pending;
  assert.equal(latest.members.get('a').member.status, 'STUDYING');
  await controller.refresh(); assert.equal(latest.members.get('a').member.status, 'IDLE'); controller.dispose();
});
