import test from 'node:test';
import assert from 'node:assert/strict';
import { computeStudyStreak, dailyGoalProgress, fetchStudyStatistics, formatStudyDuration, heatmapLevel } from '../src/services/studyStatistics.ts';
const response = {
  startDate: '2026-10-12', endDate: '2026-10-18', totalStudySeconds: 9000,
  dailyStudyTimes: [1800, 0, 3600, 1800, 1800, 0, 0].map((studySeconds, i) => ({ date: `2026-10-${12 + i}`, studySeconds })),
};
test('each statistics range uses a cookie GET without member ID, body or query', async t => {
  for (const range of ['today', 'week', 'month']) {
    const controller = new AbortController();
    const fetch = t.mock.method(globalThis, 'fetch', async (url, init) => {
      assert.equal(url, `/api/study-sessions/statistics/${range}`);
      assert.equal(init.method, 'GET'); assert.equal(init.credentials, 'include');
      assert.equal(init.body, undefined); assert.equal(init.signal, controller.signal);
      assert.equal(init.headers.has('Authorization'), false);
      return Response.json(response);
    });
    assert.deepEqual(await fetchStudyStatistics(range, controller.signal), response);
    fetch.mock.restore();
  }
});
test('zero days and server Korean dates are preserved without client aggregation', async t => {
  const zero = { startDate: '2026-10-16', endDate: '2026-10-16', totalStudySeconds: 0, dailyStudyTimes: [{ date: '2026-10-16', studySeconds: 0 }] };
  t.mock.method(globalThis, 'fetch', async () => Response.json(zero));
  assert.deepEqual(await fetchStudyStatistics('today'), zero);
});
test('401, 404 and server failures never become empty statistics', async t => {
  const fetch = t.mock.method(globalThis, 'fetch');
  for (const status of [401, 403, 404, 500]) {
    fetch.mock.mockImplementation(async () => new Response(null, { status }));
    await assert.rejects(fetchStudyStatistics('today'), error => error.status === status);
  }
  fetch.mock.mockImplementation(async () => { throw new TypeError('offline'); });
  await assert.rejects(fetchStudyStatistics('today'), /offline/);
});
test('cancelled range requests propagate cancellation', async t => {
  const controller = new AbortController(); controller.abort();
  t.mock.method(globalThis, 'fetch', async () => { throw controller.signal.reason; });
  await assert.rejects(fetchStudyStatistics('month', controller.signal), { name: 'AbortError' });
});
test('duration handles zero, partial minutes and multi-day totals', () => {
  assert.equal(formatStudyDuration(0), '0분');
  assert.equal(formatStudyDuration(1), '1분 미만');
  assert.equal(formatStudyDuration(59), '1분 미만');
  assert.equal(formatStudyDuration(60), '1분');
  assert.equal(formatStudyDuration(3599), '59분');
  assert.equal(formatStudyDuration(9000), '2시간 30분');
  assert.equal(formatStudyDuration(90061), '25시간 1분');
});

test('streak, heatmap level, and daily goal progress compute accurately', () => {
  const days = [
    { date: '2026-11-25', studySeconds: 3600 },
    { date: '2026-11-26', studySeconds: 0 },
    { date: '2026-11-27', studySeconds: 1800 },
    { date: '2026-11-28', studySeconds: 3600 },
    { date: '2026-11-29', studySeconds: 0 },
  ];
  assert.deepEqual(computeStudyStreak(days, '2026-11-29'), { currentStreak: 2, longestStreak: 2, activeDays: 3 });
  assert.deepEqual(computeStudyStreak([...days.slice(0, 4), { date: '2026-11-29', studySeconds: 600 }], '2026-11-29'), { currentStreak: 3, longestStreak: 3, activeDays: 4 });

  assert.equal(heatmapLevel(0, 7200), 0);
  assert.equal(heatmapLevel(600, 7200), 1);
  assert.equal(heatmapLevel(1800, 7200), 2);
  assert.equal(heatmapLevel(3600, 7200), 3);
  assert.equal(heatmapLevel(7200, 7200), 4);

  assert.deepEqual(dailyGoalProgress(3600, 120), { goalSeconds: 7200, percent: 50, achieved: false, remainingSeconds: 3600 });
  assert.deepEqual(dailyGoalProgress(9000, 120), { goalSeconds: 7200, percent: 100, achieved: true, remainingSeconds: 0 });
});
