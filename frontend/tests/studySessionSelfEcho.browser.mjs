// POST-05: real Chrome + native BroadcastChannel verification for self-echo removal & StrictMode safety.
import test from 'node:test';
import assert from 'node:assert/strict';
import { createServer as httpServer } from 'node:http';
import { createServer as viteServer } from 'vite';
import { resolve } from 'node:path';
import { pathToFileURL } from 'node:url';

const deferred = () => {
  let release;
  const promise = new Promise(r => { release = r; });
  return { promise, release };
};

const until = async fn => {
  const deadline = Date.now() + 10000;
  while (!fn()) {
    if (Date.now() > deadline) throw new Error('fixture condition timeout');
    await new Promise(r => setTimeout(r, 20));
  }
};

const entry = `import React, { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { createBrowserRouter, RouterProvider, useRouteLoaderData } from 'react-router-dom';
import { ThemeProvider } from '/src/features/theme/ThemeProvider.tsx';
import App from '/src/App.tsx';
import StudyPage from '/src/pages/StudyPage.tsx';
import { useStudySession } from '/src/features/study/useStudySession.ts';
import { SessionHistory } from '/src/features/study/SessionHistory.tsx';
import { StudyStatistics } from '/src/features/study/StudyStatistics.tsx';
import { sessions } from '/src/services/studySessions.ts';
import { loadRootData } from '/src/services/myStudyRoom.ts';

function Harness() {
  const s = useStudySession();
  const active = s.snapshot?.session;
  return <>
    <output data-testid="status">{s.loading ? 'loading' : active?.status ?? 'NONE'}</output>
    <output data-testid="pending">{String(s.pending)}</output>
    <output data-testid="history-version">{String(s.historyVersion)}</output>
    <output data-testid="statistics-version">{String(s.statisticsVersion)}</output>
    <output data-testid="notice">{s.notice}</output>
    <button onClick={() => void s.mutate(() => sessions.start(1))}>fixture start</button>
    <button onClick={() => void s.mutate(() => sessions.pause(active.id))}>fixture pause</button>
    <button onClick={() => void s.mutate(() => sessions.resume(active.id))}>fixture resume</button>
    <button onClick={() => void s.mutate(() => sessions.finish(active.id))}>fixture finish</button>
    <button onClick={() => void s.refresh()}>fixture refresh</button>
    {!s.expired && <>
      <SessionHistory revision={s.historyVersion} />
      <StudyStatistics revision={s.statisticsVersion} studying={active?.status === 'STUDYING'} />
    </>}
  </>;
}

function StrictHarness() {
  return <StrictMode><Harness /></StrictMode>;
}

const router = createBrowserRouter([
  {
    id: 'root',
    loader: ({ request }) => loadRootData(request.signal),
    shouldRevalidate: () => true,
    element: <App />,
    children: [
      { path: '/harness', element: <Harness /> },
      { path: '/strict', element: <StrictHarness /> },
      { path: '/my-study', element: <StudyPage /> },
      { path: '/away', element: <p>fixture away</p> },
    ],
  },
]);
window.__post05Router = router;
createRoot(document.getElementById('root')).render(
  <ThemeProvider><RouterProvider router={router} /></ThemeProvider>
);`;

test('POST-05 BroadcastChannel self-echo elimination and multi-tab sync', { timeout: 240000 }, async t => {
  const { chromium } = await import(pathToFileURL(process.env.PLAYWRIGHT_MODULE).href);
  const vite = await viteServer({
    configFile: false,
    root: resolve(import.meta.dirname, '..'),
    server: { middlewareMode: true, hmr: false },
    appType: 'custom',
    plugins: [{
      name: 'post05',
      resolveId(id) {
        if (id.endsWith('/__post05.tsx')) return resolve(import.meta.dirname, '__post05.tsx');
      },
      load(id) {
        if (id.endsWith('/__post05.tsx')) return entry;
      },
    }],
  });

  let state;
  const server = httpServer(async (req, res) => {
    const path = new URL(req.url, 'http://localhost').pathname;
    if (!path.startsWith('/api/')) {
      if (['/harness', '/strict', '/my-study', '/away'].includes(path)) {
        res.setHeader('content-type', 'text/html');
        res.end('<div id="root"></div><script type="module" src="/__post05.tsx"></script>');
        return;
      }
      return vite.middlewares(req, res);
    }
    const tab = req.headers['x-audit-tab'] ?? '?';
    const row = { tab, path, method: req.method };
    state.requests.push(row);
    const json = (data, status = 200) => {
      if (!res.destroyed) {
        res.writeHead(status, { 'content-type': 'application/json', 'cache-control': 'no-store' });
        res.end(JSON.stringify(data));
      }
    };
    if (path === '/api/csrf') {
      res.writeHead(204, { 'set-cookie': 'XSRF-TOKEN=post05; Path=/' });
      res.end();
      return;
    }
    if (path === '/api/me') return json({ id: state.user, name: state.user }, state.auth ? 200 : 401);
    if (path === '/api/study-rooms/members/me') return json({ roomId: 1 });

    const session = state.session?.memberId === state.user ? state.session : null;
    if (req.method === 'POST') {
      let action = path.split('/').at(-1);
      if (path === '/api/study-sessions') action = 'start';
      row.action = action;
      if (!state.auth) return json({ title: 'AUTH_REQUIRED' }, 401);
      if (action !== 'start' && (!session || session.status === 'COMPLETED')) {
        return json({ title: 'SESSION_NOT_ACTIVE' }, 409);
      }
      const now = new Date().toISOString();
      if (action === 'start') {
        state.session = {
          id: ++state.nextId, roomId: 1, memberId: state.user, status: 'STUDYING',
          startedAt: now, lastResumedAt: now, endedAt: null, accumulatedSeconds: 0, currentStudySeconds: 0,
        };
      }
      if (action === 'pause') {
        state.session = { ...session, status: 'PAUSED', lastResumedAt: null, accumulatedSeconds: 120, currentStudySeconds: 120 };
      }
      if (action === 'resume') {
        state.session = { ...session, status: 'STUDYING', lastResumedAt: now, currentStudySeconds: 120 };
      }
      if (action === 'finish') {
        state.session = { ...session, status: 'COMPLETED', lastResumedAt: null, endedAt: now, accumulatedSeconds: 240, currentStudySeconds: 240 };
      }
      const body = structuredClone(state.session);
      const hold = state.mutationHold?.tab === tab && state.mutationHold.action === action ? state.mutationHold : null;
      if (hold) await hold.gate.promise;
      if (state.mutationFailure?.tab === tab && state.mutationFailure.action === action) {
        return json({ title: 'AFTER_COMMIT_FAILURE' }, 500);
      }
      return json(body);
    }

    let body;
    let status = 200;
    if (!state.auth) {
      body = { title: 'AUTH_REQUIRED' };
      status = 401;
    } else if (path.endsWith('/me/active')) {
      body = session?.status !== 'COMPLETED' ? session : null;
      if (!body) {
        body = { title: 'SESSION_NOT_FOUND' };
        status = 404;
      }
    } else if (path === '/api/study-sessions/me') {
      const content = session?.status === 'COMPLETED' ? [session] : [];
      body = { content, page: { number: 0, totalElements: content.length, totalPages: content.length ? 1 : 0 } };
    } else if (path.includes('/statistics/')) {
      const seconds = session?.currentStudySeconds ?? 0;
      body = {
        startDate: '2026-11-26', endDate: '2026-11-26', totalStudySeconds: seconds,
        dailyStudyTimes: [{ date: '2026-11-26', studySeconds: seconds }],
      };
    } else {
      return json({ title: 'UNEXPECTED_ENDPOINT' }, 404);
    }

    body = structuredClone(body);
    const hold = state.readHold?.tab === tab && (!state.readHold.path || path.includes(state.readHold.path))
      ? state.readHold : null;
    if (hold) await hold.gate.promise;
    return json(body, status);
  });

  await new Promise(r => server.listen(0, '127.0.0.1', r));
  const base = `http://127.0.0.1:${server.address().port}`;
  let browser;

  const counts = tab => ({
    active: state.requests.filter(r => r.tab === tab && r.path.endsWith('/me/active')).length,
    history: state.requests.filter(r => r.tab === tab && r.path === '/api/study-sessions/me').length,
    statistics: state.requests.filter(r => r.tab === tab && r.path.includes('/statistics/')).length,
    posts: state.requests.filter(r => r.tab === tab && r.method === 'POST').length,
  });
  const delta = (after, before) => Object.fromEntries(Object.keys(after).map(k => [k, after[k] - before[k]]));

  async function installProbes(page) {
    await page.addInitScript(() => {
      window.__bc = { constructed: 0, sent: 0, received: 0, closed: 0 };
      window.__localEvents = 0;
      window.addEventListener('study-session-changed', () => { window.__localEvents++; });
      const Native = window.BroadcastChannel;
      window.BroadcastChannel = class extends Native {
        constructor(name) {
          super(name);
          window.__bc.constructed++;
          this.addEventListener('message', () => { window.__bc.received++; });
        }
        postMessage(value) {
          window.__bc.sent++;
          super.postMessage(value);
        }
        close() {
          window.__bc.closed++;
          super.close();
        }
      };
    });
  }

  async function scenario(name, fn) {
    await t.test(name, async st => {
      state = { user: 'user-1', auth: true, session: null, nextId: 0, requests: [], readHold: null, mutationHold: null, mutationFailure: null };
      const context = await browser.newContext();
      await context.addCookies([{ name: 'JSESSIONID', value: 'post05-session', url: base }]);
      const errors = [];
      const openPage = async (tab, route) => {
        const p = await context.newPage();
        await p.setExtraHTTPHeaders({ 'x-audit-tab': tab });
        p.setDefaultTimeout(10000);
        p.on('pageerror', e => errors.push(`${tab}: ${e.message}`));
        await installProbes(p);
        await p.goto(base + route);
        return p;
      };
      const gates = [];
      try {
        await fn(openPage, st, gates);
        assert.deepEqual(errors, []);
      } finally {
        for (const g of gates) g.release();
        await context.close();
      }
    });
  }

  try {
    browser = await chromium.launch({
      executablePath: process.env.CHROME_PATH ?? 'C:/Program Files/Google/Chrome/Application/chrome.exe',
      headless: true,
    });

    await scenario('1. Single tab: start/pause/resume/finish do not self-echo BroadcastChannel or duplicate GETs/revisions', async (openPage, st) => {
      const a = await openPage('A', '/harness');
      await a.getByTestId('status').filter({ hasText: 'NONE' }).waitFor();
      await a.waitForTimeout(150);

      const initialCounts = counts('A');
      const readMetrics = async () => ({
        bc: await a.evaluate(() => ({ ...window.__bc })),
        localEvents: await a.evaluate(() => window.__localEvents),
        historyVersion: Number(await a.getByTestId('history-version').innerText()),
        statisticsVersion: Number(await a.getByTestId('statistics-version').innerText()),
      });

      // START
      const beforeStart = counts('A');
      await a.getByRole('button', { name: 'fixture start', exact: true }).click();
      await a.getByTestId('status').filter({ hasText: 'STUDYING' }).waitFor();
      await a.waitForTimeout(200);
      const afterStart = delta(counts('A'), beforeStart);
      const mStart = await readMetrics();
      st.diagnostic(JSON.stringify({ step: 'start', getDelta: afterStart, metrics: mStart }));
      assert.equal(mStart.bc.sent, 1, 'start sends 1 BroadcastChannel message');
      assert.equal(mStart.bc.received, 0, 'start must NOT echo to self tab');
      assert.equal(mStart.localEvents, 1, 'local study-session-changed event still fires');
      assert.equal(mStart.historyVersion, 0, 'start must NOT increment historyVersion');
      assert.equal(mStart.statisticsVersion, 1, 'start increments statisticsVersion once');
      assert.equal(afterStart.active, 0, 'start must NOT trigger extra GET /me/active');
      assert.equal(afterStart.history, 0, 'start must NOT trigger extra GET /me');
      assert.equal(afterStart.statistics, 1, 'start triggers statistics GET once');

      // PAUSE
      const beforePause = counts('A');
      await a.getByRole('button', { name: 'fixture pause', exact: true }).click();
      await a.getByTestId('status').filter({ hasText: 'PAUSED' }).waitFor();
      await a.waitForTimeout(200);
      const afterPause = delta(counts('A'), beforePause);
      const mPause = await readMetrics();
      st.diagnostic(JSON.stringify({ step: 'pause', getDelta: afterPause, metrics: mPause }));
      assert.equal(mPause.bc.sent, 2);
      assert.equal(mPause.bc.received, 0, 'pause must NOT echo to self tab');
      assert.equal(mPause.localEvents, 2);
      assert.equal(mPause.historyVersion, 0, 'pause must NOT increment historyVersion');
      assert.equal(mPause.statisticsVersion, 2, 'pause increments statisticsVersion once');
      assert.equal(afterPause.active, 0, 'pause must NOT trigger extra GET /me/active');
      assert.equal(afterPause.history, 0, 'pause must NOT trigger extra GET /me');
      assert.equal(afterPause.statistics, 1, 'pause triggers statistics GET once');

      // RESUME
      const beforeResume = counts('A');
      await a.getByRole('button', { name: 'fixture resume', exact: true }).click();
      await a.getByTestId('status').filter({ hasText: 'STUDYING' }).waitFor();
      await a.waitForTimeout(200);
      const afterResume = delta(counts('A'), beforeResume);
      const mResume = await readMetrics();
      st.diagnostic(JSON.stringify({ step: 'resume', getDelta: afterResume, metrics: mResume }));
      assert.equal(mResume.bc.sent, 3);
      assert.equal(mResume.bc.received, 0, 'resume must NOT echo to self tab');
      assert.equal(mResume.localEvents, 3);
      assert.equal(mResume.historyVersion, 0, 'resume must NOT increment historyVersion');
      assert.equal(mResume.statisticsVersion, 3, 'resume increments statisticsVersion once');
      assert.equal(afterResume.active, 0, 'resume must NOT trigger extra GET /me/active');
      assert.equal(afterResume.history, 0, 'resume must NOT trigger extra GET /me');
      assert.equal(afterResume.statistics, 1, 'resume triggers statistics GET once');

      // FINISH
      const beforeFinish = counts('A');
      await a.getByRole('button', { name: 'fixture finish', exact: true }).click();
      await a.getByTestId('status').filter({ hasText: 'COMPLETED' }).waitFor();
      await a.waitForTimeout(200);
      const afterFinish = delta(counts('A'), beforeFinish);
      const mFinish = await readMetrics();
      st.diagnostic(JSON.stringify({ step: 'finish', getDelta: afterFinish, metrics: mFinish, totalFromInitial: delta(counts('A'), initialCounts) }));
      assert.equal(mFinish.bc.sent, 4);
      assert.equal(mFinish.bc.received, 0, 'finish must NOT echo to self tab');
      assert.equal(mFinish.bc.constructed, 1, 'reuses the single BroadcastChannel instance');
      assert.equal(mFinish.localEvents, 4);
      assert.equal(mFinish.historyVersion, 1, 'finish increments historyVersion exactly once');
      assert.equal(mFinish.statisticsVersion, 4, 'finish increments statisticsVersion exactly once');
      assert.equal(afterFinish.active, 0, 'finish must NOT trigger extra GET /me/active');
      assert.equal(afterFinish.history, 1, 'finish triggers history GET exactly once');
      assert.equal(afterFinish.statistics, 1, 'finish triggers statistics GET exactly once');
    });

    await scenario('2. Two tabs: cross-tab BroadcastChannel sync works for start/pause/resume/finish without sender self-echo', async (openPage, st) => {
      const a = await openPage('A', '/my-study');
      await a.getByText('이 페이지에 완료한 공부 기록이 없습니다.').waitFor();
      const b = await openPage('B', '/harness');
      await b.getByTestId('status').filter({ hasText: 'NONE' }).waitFor();
      await b.waitForTimeout(150);

      const beforeB = counts('B');

      await b.getByRole('button', { name: 'fixture start', exact: true }).click();
      await a.getByText('지금 공부 중이에요.', { exact: true }).waitFor();

      await b.getByRole('button', { name: 'fixture pause', exact: true }).click();
      await a.getByText('잠시 쉬고 있어요.', { exact: true }).waitFor();

      await b.getByRole('button', { name: 'fixture resume', exact: true }).click();
      await a.getByText('지금 공부 중이에요.', { exact: true }).waitFor();

      await b.getByRole('button', { name: 'fixture finish', exact: true }).click();
      await a.getByRole('cell', { name: '0시간 4분 0초', exact: true }).waitFor();
      await b.waitForTimeout(200);

      const bDelta = delta(counts('B'), beforeB);
      const bcA = await a.evaluate(() => ({ ...window.__bc }));
      const bcB = await b.evaluate(() => ({ ...window.__bc }));
      st.diagnostic(JSON.stringify({ bcA, bcB, bDelta, countsA: counts('A') }));

      assert.equal(bcB.sent, 4);
      assert.equal(bcB.received, 0, 'sender tab must not receive its own messages');
      assert.equal(bDelta.active, 0, 'sender tab must not make redundant GET /me/active');
      assert.equal(bcA.received, 4, 'other tab must receive all 4 BroadcastChannel messages');
    });

    await scenario('3. Mutation failure preserves REST refresh recovery without broadcasting', async (openPage) => {
      const a = await openPage('A', '/harness');
      await a.getByTestId('status').filter({ hasText: 'NONE' }).waitFor();
      await a.getByRole('button', { name: 'fixture start', exact: true }).click();
      await a.getByTestId('status').filter({ hasText: 'STUDYING' }).waitFor();
      await a.waitForTimeout(150);

      const before = counts('A');
      const sentBefore = await a.evaluate(() => window.__bc.sent);
      state.mutationFailure = { tab: 'A', action: 'pause' };

      await a.getByRole('button', { name: 'fixture pause', exact: true }).click();
      await a.getByTestId('status').filter({ hasText: 'PAUSED' }).waitFor();
      await a.getByTestId('notice').filter({ hasText: '최신 공부 상태를 다시 조회했습니다.' }).waitFor();

      const after = delta(counts('A'), before);
      assert.equal(after.active, 1, 'failed mutation recovers via GET /me/active');
      assert.equal(await a.evaluate(() => window.__bc.sent), sentBefore, 'failed mutation does not broadcast');
    });

    await scenario('4. Stale GET response blocked and consecutive mutation clicks prevented', async (openPage, _st, gates) => {
      const a = await openPage('A', '/harness');
      await a.getByTestId('status').filter({ hasText: 'NONE' }).waitFor();
      await a.waitForTimeout(150);

      // Hold a sync-driven GET /me/active while server still has NONE, then let Tab B start a session
      // so the stale 404 GET cannot win and Tab A's trailing read converges to STUDYING.
      const b = await openPage('B', '/harness');
      await b.getByTestId('status').filter({ hasText: 'NONE' }).waitFor();

      const staleReadGate = deferred();
      gates.push(staleReadGate);
      state.readHold = { tab: 'A', path: '/me/active', gate: staleReadGate };
      await b.evaluate(() => { const c = new BroadcastChannel('notgae-study'); c.postMessage('changed'); c.close(); });
      await until(() => counts('A').active >= 2);

      // Server transitions to STUDYING via Tab B; release readHold for subsequent reads while staleReadGate stays held.
      state.readHold = null;
      await b.getByRole('button', { name: 'fixture start', exact: true }).click();
      await b.getByTestId('status').filter({ hasText: 'STUDYING' }).waitFor();

      // Release stale 404 GET; Tab A's trailing read must converge to STUDYING.
      staleReadGate.release();
      await a.getByTestId('status').filter({ hasText: 'STUDYING' }).waitFor();
      await a.waitForTimeout(150);
      assert.equal(await a.getByTestId('status').innerText(), 'STUDYING');

      // Rapid consecutive clicks on pause during in-flight mutation must only send 1 POST.
      const mutGate = deferred();
      gates.push(mutGate);
      state.mutationHold = { tab: 'A', action: 'pause', gate: mutGate };
      await a.getByRole('button', { name: 'fixture pause', exact: true }).evaluate(el => {
        for (let i = 0; i < 5; i++) el.click();
      });
      await until(() => state.session?.status === 'PAUSED');
      assert.equal(counts('A').posts, 1, 'consecutive clicks must not send duplicate POST');
      mutGate.release();
      state.mutationHold = null;
      await a.getByTestId('status').filter({ hasText: 'PAUSED' }).waitFor();
      await a.waitForTimeout(150);
      assert.equal(counts('A').posts, 1);
    });

    await scenario('5. Unmount closes BroadcastChannel and ignores subsequent messages', async (openPage) => {
      const a = await openPage('A', '/harness');
      await a.getByTestId('status').filter({ hasText: 'NONE' }).waitFor();
      const b = await openPage('B', '/harness');
      await b.getByTestId('status').filter({ hasText: 'NONE' }).waitFor();

      await a.evaluate(() => { void window.__post05Router.navigate('/away'); });
      await a.getByText('fixture away').waitFor();
      await a.waitForTimeout(100);

      const beforeA = counts('A');
      const bcClosedBefore = await a.evaluate(() => window.__bc.closed);
      assert.ok(bcClosedBefore >= 1, 'unmount closes BroadcastChannel');

      await b.getByRole('button', { name: 'fixture start', exact: true }).click();
      await b.getByTestId('status').filter({ hasText: 'STUDYING' }).waitFor();
      await a.waitForTimeout(200);

      assert.deepEqual(counts('A'), beforeA, 'unmounted tab performs 0 GETs after external broadcast');
      assert.equal(await a.evaluate(() => window.__bc.received), 0, 'closed channel receives 0 messages');
    });

    await scenario('6. React StrictMode mount/unmount/remount keeps active channel working without self-echo', async (openPage, st) => {
      const a = await openPage('A', '/strict');
      await a.getByTestId('status').filter({ hasText: 'NONE' }).waitFor();
      // Also exercise explicit unmount -> remount cycle under StrictMode.
      await a.evaluate(() => { void window.__post05Router.navigate('/away'); });
      await a.getByText('fixture away').waitFor();
      await a.evaluate(() => { void window.__post05Router.navigate('/strict'); });
      await a.getByTestId('status').filter({ hasText: 'NONE' }).waitFor();

      const b = await openPage('B', '/my-study');
      await b.getByText('이 페이지에 완료한 공부 기록이 없습니다.').waitFor();
      await a.waitForTimeout(150);

      const beforeA = counts('A');
      const bcBefore = await a.evaluate(() => ({ ...window.__bc }));
      assert.ok(bcBefore.constructed >= 2, 'mount/unmount/remount constructs new channel');
      assert.equal(bcBefore.constructed - bcBefore.closed, 1, 'exactly 1 active channel remains open');

      await a.getByRole('button', { name: 'fixture start', exact: true }).click();
      await a.getByTestId('status').filter({ hasText: 'STUDYING' }).waitFor();
      await b.getByText('지금 공부 중이에요.', { exact: true }).waitFor();
      await a.waitForTimeout(200);

      const afterA = delta(counts('A'), beforeA);
      const bcAfter = await a.evaluate(() => ({ ...window.__bc }));
      st.diagnostic(JSON.stringify({ bcBefore, bcAfter, afterA }));

      assert.equal(bcAfter.sent, 1, 'StrictMode active channel sends message');
      assert.equal(bcAfter.received, 0, 'StrictMode tab does not self-echo');
      assert.equal(bcAfter.constructed, bcBefore.constructed, 'mutation reuses active channel without creating a new one');
      assert.equal(afterA.active, 0, 'StrictMode tab makes 0 extra GET /me/active');
      assert.equal(await b.evaluate(() => window.__bc.received), 1, 'other tab receives message from StrictMode tab');
    });
  } finally {
    await browser?.close();
    await new Promise(r => server.close(r));
    await vite.close();
  }
});
