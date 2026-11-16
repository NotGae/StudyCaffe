import { csrfCookieFixture } from './csrf-fixture.mjs';
csrfCookieFixture();
import test from 'node:test';
import assert from 'node:assert/strict';
import { sessions, sessionPage, studySeconds, formatDuration } from '../src/services/studySessions.ts';
const session = { id: 12, roomId: 7, memberId: 'uuid', status: 'STUDYING', startedAt: '2026-10-15T01:00:00Z', lastResumedAt: '2026-10-15T01:00:00Z', endedAt: null, accumulatedSeconds: 60, currentStudySeconds: 100 };
test('only active SESSION_NOT_FOUND is an empty state', async t => {
  const fetch = t.mock.method(globalThis, 'fetch', async () => Response.json({ title: 'SESSION_NOT_FOUND' }, { status: 404 }));
  assert.equal(await sessions.active(), null);
  for (const [status, title] of [[404, 'MEMBER_NOT_FOUND'], [404, ''], [401, ''], [403, 'SESSION_ACCESS_DENIED'], [500, '']]) {
    fetch.mock.mockImplementation(async () => Response.json({ title }, { status }));
    await assert.rejects(sessions.active(), error => error.status === status);
  }
});
test('completed history supports deployed nested and legacy flat pages; empty is normal', () => {
  const metadata = { number: 0, totalPages: 0, totalElements: 0 };
  assert.deepEqual(sessionPage({ content: [], page: metadata }), { content: [], ...metadata });
  assert.deepEqual(sessionPage({ content: [], ...metadata }), { content: [], ...metadata });
  assert.throws(() => sessionPage({ content: [] }), /응답 형식/);
});
test('history 404 is never mistaken for empty history', async t => {
  t.mock.method(globalThis, 'fetch', async () => Response.json({ title: 'SESSION_NOT_FOUND' }, { status: 404 }));
  await assert.rejects(sessions.history(0), error => error.status === 404);
});
test('timer uses server seconds; only studying advances, including delayed ticks', () => {
  assert.equal(studySeconds(session, 1000, 6500), 105);
  assert.equal(studySeconds(session, 1000, 61000), 160);
  assert.equal(studySeconds({ ...session, status: 'PAUSED' }, 1000, 61000), 100);
  assert.equal(studySeconds({ ...session, status: 'COMPLETED' }, 1000, 61000), 100);
  assert.equal(studySeconds(session, 1000, 0), 100);
  assert.equal(studySeconds({ ...session, currentStudySeconds: 200 }, 61000, 62000), 201);
  assert.equal(formatDuration(90061), '25시간 1분 1초');
});
test('mutations use same-origin cookie endpoints and returned DTOs without retrying conflicts', async t => {
  const calls = [];
  const fetch = t.mock.method(globalThis, 'fetch', async (url, init) => {
    calls.push(url); assert.equal(init.credentials, 'include'); assert.equal(init.method, 'POST');
    assert.equal(init.headers.has('Authorization'), false);
    if (url === '/api/study-sessions') assert.deepEqual(JSON.parse(init.body), { roomId: 7 });
    return Response.json(session);
  });
  assert.deepEqual(await sessions.start(7), session);
  await sessions.pause(12); await sessions.resume(12); await sessions.finish(12);
  assert.deepEqual(calls, ['/api/study-sessions', '/api/study-sessions/12/pause', '/api/study-sessions/12/resume', '/api/study-sessions/12/finish']);
  for (const title of ['SESSION_INVALID_STATE', 'SESSION_ALREADY_ACTIVE', 'SESSION_CONCURRENT_MODIFICATION']) {
    let attempts = 0;
    fetch.mock.mockImplementation(async () => { attempts++; return Response.json({ title }, { status: 409 }); });
    await assert.rejects(sessions.start(7), error => error.code === title);
    assert.equal(attempts, 1);
  }
});
test('history sends zero-based page and cancellation signal', async t => {
  const controller = new AbortController();
  t.mock.method(globalThis, 'fetch', async (url, init) => {
    assert.equal(url, '/api/study-sessions/me?page=2&size=20');
    assert.equal(init.signal, controller.signal);
    return Response.json({ content: [], page: { number: 2, totalPages: 3, totalElements: 41 } });
  });
  assert.equal((await sessions.history(2, controller.signal)).number, 2);
});
