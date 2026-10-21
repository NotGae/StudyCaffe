import test from 'node:test';
import assert from 'node:assert/strict';
import { createRoomPresence, getRoomPresence, parsePresence } from '../src/services/studyRoomPresence.ts';
import { ApiError } from '../src/services/api.ts';
import { createChat } from '../src/services/studyRoomChat.ts';
const snapshot = (version, ids = ['me'], roomId = 3) => ({ roomId, version, onlineMemberIds: ids, onlineCount: ids.length });
const flush = async () => { for (let i = 0; i < 12; i++) await Promise.resolve(); };

test('presence validates room, version, unique members and matching count', () => {
  assert.deepEqual(parsePresence(snapshot(0, []), 3), snapshot(0, []));
  for (const value of [null, snapshot(-1), snapshot(1, [], 4), snapshot(1, ['me', 'me']),
    { ...snapshot(1), onlineCount: 2 }, { ...snapshot(1), version: 1.5 }, snapshot(1, [''])]) {
    assert.throws(() => parsePresence(value, 3));
  }
});

test('cookie REST uses same-origin endpoint and cancellation signal', async t => {
  let call;
  t.mock.method(globalThis, 'fetch', async (url, init) => {
    call = { url, init };
    return new Response(JSON.stringify(snapshot(7)), { headers: { 'content-type': 'application/json' } });
  });
  const signal = new AbortController().signal;
  assert.deepEqual(await getRoomPresence(3, signal), snapshot(7));
  assert.equal(call.url, '/api/study-rooms/3/presence');
  assert.equal(call.init.credentials, 'include'); assert.equal(call.init.signal, signal);
  await assert.rejects(getRoomPresence(0));
});

test('newer full snapshots replace members; stale REST and equal events cannot roll back state', async () => {
  let resolve, latest;
  const presence = createRoomPresence(3, 'me', s => { latest = s; }, () => assert.fail(), () => new Promise(r => { resolve = r; }));
  presence.start();
  presence.receive(JSON.stringify(snapshot(12, ['me', 'other'])));
  resolve(snapshot(10)); await flush();
  assert.equal(latest.snapshot.version, 12);
  presence.receive(JSON.stringify(snapshot(12, []))); assert.equal(latest.snapshot.onlineCount, 2);
  presence.receive(JSON.stringify(snapshot(20, ['other']))); assert.deepEqual(latest.snapshot.onlineMemberIds, ['other']);
  presence.receive(JSON.stringify(snapshot(21, []))); assert.equal(latest.snapshot.onlineCount, 0);
  presence.receive('{'); assert.ok(latest.error); assert.equal(latest.snapshot.version, 21);
  presence.dispose();
});

test('late registration gets one bounded resync; dispose cancels timer and new connection accepts lower version', async t => {
  t.mock.timers.enable({ apis: ['setTimeout'] });
  let calls = 0, latest;
  const presence = createRoomPresence(3, 'me', s => { latest = s; }, () => assert.fail(), async () => ++calls === 1 ? snapshot(90, []) : snapshot(91));
  presence.start(); presence.start(); await flush();
  t.mock.timers.tick(1000); await flush();
  assert.equal(calls, 2); assert.equal(latest.snapshot.version, 91);
  t.mock.timers.tick(10000); await flush(); assert.equal(calls, 2);
  presence.dispose();
  const next = createRoomPresence(3, 'me', s => { latest = s; }, () => assert.fail(), async () => snapshot(0));
  next.start(); await flush(); assert.equal(latest.snapshot.version, 0);
  next.dispose(); t.mock.timers.tick(10000); await flush(); assert.equal(latest.snapshot, null);
});

test('dispose aborts REST and ignores delayed REST/socket events', async () => {
  let resolve, signal, latest, changes = 0;
  const presence = createRoomPresence(3, 'me', s => { latest = s; changes++; }, () => assert.fail(), (_, s) => {
    signal = s; return new Promise(r => { resolve = r; });
  });
  presence.start(); presence.dispose(); const count = changes;
  resolve(snapshot(100)); await flush(); presence.receive(JSON.stringify(snapshot(101)));
  assert.equal(signal.aborted, true); assert.equal(changes, count); assert.equal(latest.snapshot, null);
});

test('401/403 stop resync; 404 never means zero online; network failures preserve version', async () => {
  for (const status of [401, 403, 404]) {
    let denied = 0, calls = 0, latest;
    const presence = createRoomPresence(3, 'me', s => { latest = s; }, () => denied++, async () => {
      calls++; throw new ApiError(status, '', 'failed');
    });
    presence.start(); await flush(); assert.equal(latest.snapshot, null); assert.ok(latest.error);
    await presence.refresh(); assert.equal(denied, status === 404 ? 0 : 1);
    assert.equal(calls, status === 404 ? 2 : 1); presence.dispose();
  }
  let fail = false, latest;
  const presence = createRoomPresence(3, 'me', s => { latest = s; }, () => assert.fail(), async () => {
    if (fail) throw new Error('offline'); return snapshot(15);
  });
  presence.start(); await flush(); fail = true; await presence.refresh();
  presence.receive(JSON.stringify(snapshot(10, []))); assert.equal(latest.snapshot.version, 15);
  presence.dispose();
});

test('chat reuses one authorized socket, subscribes before REST, unsubscribes both and never SENDs presence', async t => {
  const order = [], subscriptions = [], removed = [], sent = [];
  let latest;
  t.mock.method(globalThis, 'fetch', async url => {
    order.push(url); return new Response(JSON.stringify(snapshot(5)), { headers: { 'content-type': 'application/json' } });
  });
  const client = {
    connected: false,
    configure(config) { this.config = config; },
    activate() { this.connected = true; this.config.onConnect(); },
    subscribe(destination, callback) {
      order.push(destination); subscriptions.push({ destination, callback });
      return { unsubscribe() { removed.push(destination); } };
    },
    publish(frame) { sent.push(frame); },
    async deactivate() { this.connected = false; },
  };
  const chat = createChat(3, 'me', { message() {}, status() {}, presence(s) { latest = s; } },
    { makeClient: () => client, authorize: async () => true, location: { protocol: 'https:', host: 'test' } });
  await flush();
  assert.deepEqual(order.slice(0, 3), ['/topic/rooms/3/presence', '/topic/rooms/3/chat', '/api/study-rooms/3/presence']);
  assert.equal(client.config.reconnectDelay, 0); assert.equal(client.config.heartbeatIncoming, 10000);
  chat.send('hello'); assert.deepEqual(sent.map(f => f.destination), ['/app/rooms/3/chat.send']);
  await chat.disconnect(); assert.deepEqual(removed, ['/topic/rooms/3/presence', '/topic/rooms/3/chat']);
  subscriptions[0].callback({ body: JSON.stringify(snapshot(100)) }); assert.equal(latest.snapshot, null);
});
