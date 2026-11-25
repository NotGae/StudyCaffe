import test from 'node:test';
import assert from 'node:assert/strict';
import { ApiError } from '../src/services/api.ts';
import {
  createRoomStudyStatus,
  displayedStudySeconds,
} from '../src/services/roomStudyStatus.ts';

const T0 = '2026-11-25T10:00:00Z';
const T1 = '2026-11-25T10:00:01Z';
const T2 = '2026-11-25T10:00:02Z';

const memberStatus = (
  status,
  {
    memberId = 'm1',
    sessionId = status === 'IDLE' ? null : 41,
    accumulatedSeconds = status === 'IDLE' ? 0 : 600,
    lastResumedAt = status === 'STUDYING' ? T1 : null,
  } = {}
) => ({
  memberId,
  sessionId,
  status,
  accumulatedSeconds,
  lastResumedAt,
});

const snapshotOf = (members, serverTime = T2, roomId = 3) => ({
  roomId,
  serverTime,
  members,
});

const eventOf = (member, occurredAt = T1, roomId = 3) => ({
  roomId,
  occurredAt,
  member,
});

const flush = async () => {
  for (let i = 0; i < 20; i++) await Promise.resolve();
};

test('2A/2B: late stale PAUSED event after newer STUDYING snapshot must not overwrite client state', async () => {
  let latest;
  let dbState = [memberStatus('STUDYING', { sessionId: 41, accumulatedSeconds: 610, lastResumedAt: T2 })];
  let fetchCalls = 0;

  const controller = createRoomStudyStatus(
    3,
    s => { latest = s; },
    () => assert.fail('must not deny'),
    async () => {
      fetchCalls++;
      return snapshotOf(dbState, T2);
    },
    () => 1000
  );

  controller.start();
  await flush();
  assert.equal(latest.members.get('m1').member.status, 'STUDYING');

  // Late stale PAUSED event from Tx A arrives AFTER Tx B (STUDYING) already committed in DB
  controller.receive(JSON.stringify(
    eventOf(memberStatus('PAUSED', { sessionId: 41, accumulatedSeconds: 600, lastResumedAt: null }), T0)
  ));
  await flush();

  // Client must reflect authoritative DB state (STUDYING), NOT stale PAUSED
  assert.equal(
    latest.members.get('m1').member.status,
    'STUDYING',
    `Expected STUDYING matching DB (fetchCalls=${fetchCalls}), got stale PAUSED`
  );
  controller.dispose();
});

test('2A: inverted STOMP events [STUDYING, PAUSED] must converge to DB STUDYING', async () => {
  let latest;
  const dbState = [memberStatus('STUDYING', { sessionId: 41, accumulatedSeconds: 610, lastResumedAt: T2 })];

  const controller = createRoomStudyStatus(
    3,
    s => { latest = s; },
    () => assert.fail('must not deny'),
    async () => snapshotOf(dbState, T2),
    () => 1000
  );

  controller.start();
  await flush();

  // Tx B (STUDYING) arrives first, then delayed Tx A (PAUSED) arrives second
  controller.receive(JSON.stringify(
    eventOf(memberStatus('STUDYING', { sessionId: 41, accumulatedSeconds: 610, lastResumedAt: T2 }), T2)
  ));
  controller.receive(JSON.stringify(
    eventOf(memberStatus('PAUSED', { sessionId: 41, accumulatedSeconds: 600, lastResumedAt: null }), T1)
  ));
  await flush();

  assert.equal(
    latest.members.get('m1').member.status,
    'STUDYING',
    'Inverted STOMP delivery [STUDYING -> PAUSED] must not leave client stuck at PAUSED'
  );
  controller.dispose();
});

test('2B: stale event buffered during in-flight GET must not overwrite newer REST snapshot', async () => {
  let latest;
  let resolveSnapshot;
  let fetchCalls = 0;

  const controller = createRoomStudyStatus(
    3,
    s => { latest = s; },
    () => assert.fail('must not deny'),
    () => {
      fetchCalls++;
      if (fetchCalls === 1) {
        return new Promise(r => { resolveSnapshot = r; });
      }
      return Promise.resolve(snapshotOf(
        [memberStatus('STUDYING', { sessionId: 41, accumulatedSeconds: 620, lastResumedAt: T2 })],
        T2
      ));
    },
    () => 1000
  );

  // Initial GET is in flight
  controller.start();

  // Stale PAUSED event from an earlier transaction arrives while GET is in flight
  controller.receive(JSON.stringify(
    eventOf(memberStatus('PAUSED', { sessionId: 41, accumulatedSeconds: 600, lastResumedAt: null }), T0)
  ));

  // Initial GET resolves with newer DB snapshot (STUDYING)
  resolveSnapshot(snapshotOf(
    [memberStatus('STUDYING', { sessionId: 41, accumulatedSeconds: 620, lastResumedAt: T2 })],
    T2
  ));
  await flush();

  assert.equal(
    latest.members.get('m1').member.status,
    'STUDYING',
    'Buffered stale PAUSED event must not overwrite newer STUDYING REST snapshot'
  );
  controller.dispose();
});

test('2C: finish then new session — late IDLE or old sessionId event must not overwrite new active session', async () => {
  let latest;
  const newSession = memberStatus('STUDYING', {
    memberId: 'm1',
    sessionId: 42,
    accumulatedSeconds: 15,
    lastResumedAt: T2,
  });

  const controller = createRoomStudyStatus(
    3,
    s => { latest = s; },
    () => assert.fail('must not deny'),
    async () => snapshotOf([newSession], T2),
    () => 1000
  );

  controller.start();
  await flush();

  // Late IDLE from finished session 41 arrives after new session 42 is STUDYING
  controller.receive(JSON.stringify(
    eventOf(memberStatus('IDLE', { memberId: 'm1' }), T1)
  ));
  await flush();

  assert.equal(latest.members.get('m1').member.sessionId, 42);
  assert.equal(latest.members.get('m1').member.status, 'STUDYING');
  assert.equal(displayedStudySeconds(latest.members.get('m1').member, Date.parse(T2) + 5000), 20);

  // Late PAUSED from old session 41 arrives
  controller.receive(JSON.stringify(
    eventOf(memberStatus('PAUSED', { memberId: 'm1', sessionId: 41, accumulatedSeconds: 999, lastResumedAt: null }), T0)
  ));
  await flush();

  assert.equal(latest.members.get('m1').member.sessionId, 42);
  assert.equal(latest.members.get('m1').member.status, 'STUDYING');
  controller.dispose();
});

test('2B: burst of events during in-flight GET coalesces refreshes and preserves final state', async () => {
  let latest;
  let resolveFirst;
  let fetchCalls = 0;
  let dbStatus = 'PAUSED';

  const controller = createRoomStudyStatus(
    3,
    s => { latest = s; },
    () => assert.fail('must not deny'),
    () => {
      fetchCalls++;
      if (fetchCalls === 1) {
        return new Promise(r => { resolveFirst = r; });
      }
      return Promise.resolve(snapshotOf(
        [memberStatus(dbStatus, { sessionId: 41, accumulatedSeconds: 630, lastResumedAt: dbStatus === 'STUDYING' ? T2 : null })],
        T2
      ));
    },
    () => 1000
  );

  controller.start();
  // Burst of 5 events while initial GET is in flight
  for (let i = 0; i < 4; i++) {
    controller.receive(JSON.stringify(
      eventOf(memberStatus(i % 2 === 0 ? 'PAUSED' : 'STUDYING'), T1)
    ));
  }
  dbStatus = 'STUDYING';
  controller.receive(JSON.stringify(eventOf(memberStatus('STUDYING'), T2)));

  // First GET returns older snapshot (PAUSED) captured before final change
  resolveFirst(snapshotOf([memberStatus('PAUSED', { sessionId: 41, accumulatedSeconds: 600, lastResumedAt: null })], T1));
  await flush();

  assert.equal(latest.members.get('m1').member.status, 'STUDYING');
  assert.ok(fetchCalls <= 2, `Burst of 5 events during GET must coalesce (expected <= 2 fetches, got ${fetchCalls})`);
  controller.dispose();
});

test('2B/2C/3: wrong-room events ignored, different members isolated, 403 stops state application', async () => {
  let latest;
  let denied = 0;
  let failForbidden = false;

  const controller = createRoomStudyStatus(
    3,
    s => { latest = s; },
    () => { denied++; },
    async () => {
      if (failForbidden) throw new ApiError(403, '', 'forbidden');
      return snapshotOf([
        memberStatus('STUDYING', { memberId: 'm1', sessionId: 41 }),
        memberStatus('PAUSED', { memberId: 'm2', sessionId: 51, accumulatedSeconds: 120, lastResumedAt: null }),
      ], T2);
    },
    () => 1000
  );

  controller.start();
  await flush();

  assert.equal(latest.members.get('m1').member.status, 'STUDYING');
  assert.equal(latest.members.get('m2').member.status, 'PAUSED');

  // Wrong-room event must be rejected and not corrupt members
  controller.receive(JSON.stringify(
    eventOf(memberStatus('IDLE', { memberId: 'm1' }), T2, 999)
  ));
  assert.equal(latest.members.get('m1').member.status, 'STUDYING');
  assert.equal(latest.members.get('m2').member.status, 'PAUSED');

  // Access revoked -> 403 clears state and prevents late events from re-applying
  failForbidden = true;
  await controller.refresh(true);
  assert.equal(denied, 1);
  assert.equal(latest.members.size, 0);

  controller.receive(JSON.stringify(eventOf(memberStatus('STUDYING', { memberId: 'm1' }), T2, 3)));
  await flush();
  assert.equal(latest.members.size, 0);
  controller.dispose();
});

test('2B: GET failure followed by new STOMP event recovers cleanly without hammering', async () => {
  let latest;
  let calls = 0;
  const controller = createRoomStudyStatus(
    3,
    s => { latest = s; },
    () => assert.fail('must not deny'),
    async () => {
      calls++;
      if (calls === 1) throw new Error('temporary 500');
      return snapshotOf([memberStatus('STUDYING', { memberId: 'm1', sessionId: 42 })], T2);
    },
    () => 1000
  );

  controller.start();
  await flush();
  assert.equal(calls, 1);
  assert.ok(latest.error);

  // New STOMP event arrives after failure -> triggers fresh GET and recovers
  controller.receive(JSON.stringify(eventOf(memberStatus('PAUSED', { memberId: 'm1', sessionId: 41 }), T1)));
  await flush();
  assert.equal(calls, 2);
  assert.equal(latest.error, '');
  assert.equal(latest.members.get('m1').member.sessionId, 42);
  assert.equal(latest.members.get('m1').member.status, 'STUDYING');
  controller.dispose();
});
