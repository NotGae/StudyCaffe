// POST-12: real Chrome verification for:
// (A) RoomChat STOMP reconnectCount reset on successful CONNECTED (independent outages vs consecutive limit)
// (B) useStudySession focus/pageshow/visibilitychange resume burst GET coalescing
import test from 'node:test';
import assert from 'node:assert/strict';
import { createServer as httpServer } from 'node:http';
import { createServer as viteServer } from 'vite';
import { resolve } from 'node:path';
import { pathToFileURL } from 'node:url';
import { attachChatFixture } from './stomp-fixture.mjs';

const OWNER_A = '11111111-2222-3333-4444-555555555555';

const deferred = () => {
  let release;
  const promise = new Promise(r => { release = r; });
  return { promise, release };
};

const until = async (fn, timeoutMs = 10000) => {
  const deadline = Date.now() + timeoutMs;
  while (!fn()) {
    if (Date.now() > deadline) throw new Error('fixture condition timeout');
    await new Promise(r => setTimeout(r, 25));
  }
};

const entry = `import React from 'react';
import { createRoot } from 'react-dom/client';
import { createBrowserRouter, RouterProvider } from 'react-router-dom';
import { ThemeProvider } from '/src/features/theme/ThemeProvider.tsx';
import App from '/src/App.tsx';
import { RoomChat } from '/src/components/RoomChat.tsx';
import { useStudySession } from '/src/features/study/useStudySession.ts';
import { SessionHistory } from '/src/features/study/SessionHistory.tsx';
import { StudyStatistics } from '/src/features/study/StudyStatistics.tsx';
import { sessions } from '/src/services/studySessions.ts';
import { loadRootData } from '/src/services/myStudyRoom.ts';

function RoomHarness() {
  return <RoomChat roomId={1} memberId={'${OWNER_A}'} ownerId={'${OWNER_A}'} timer={<span>timer</span>} />;
}

function StudyHarness() {
  const s = useStudySession();
  const active = s.snapshot?.session;
  return <>
    <output data-testid="study-status">{s.loading ? 'loading' : active?.status ?? 'NONE'}</output>
    <output data-testid="history-version">{String(s.historyVersion)}</output>
    <output data-testid="statistics-version">{String(s.statisticsVersion)}</output>
    <button onClick={() => void s.mutate(() => sessions.start(1))}>fixture start</button>
    {!s.expired && <>
      <SessionHistory revision={s.historyVersion} />
      <StudyStatistics revision={s.statisticsVersion} studying={active?.status === 'STUDYING'} />
    </>}
  </>;
}

const router = createBrowserRouter([
  {
    id: 'root',
    loader: ({ request }) => loadRootData(request.signal),
    shouldRevalidate: () => true,
    element: <App />,
    children: [
      { path: '/room', element: <RoomHarness /> },
      { path: '/study', element: <StudyHarness /> },
      { path: '/study-rooms', element: <p data-testid="exited">exited</p> },
    ],
  },
]);
createRoot(document.getElementById('root')).render(
  <ThemeProvider><RouterProvider router={router} /></ThemeProvider>
);`;

test('POST-12 reconnectCount reset and resume burst GET deduplication', { timeout: 240000 }, async t => {
  const { chromium } = await import(pathToFileURL(process.env.PLAYWRIGHT_MODULE).href);
  const vite = await viteServer({
    configFile: false,
    root: resolve(import.meta.dirname, '..'),
    server: { middlewareMode: true, hmr: false },
    appType: 'custom',
    plugins: [{
      name: 'post12',
      resolveId(id) {
        if (id.endsWith('/__post12.tsx')) return resolve(import.meta.dirname, '__post12.tsx');
      },
      load(id) {
        if (id.endsWith('/__post12.tsx')) return entry;
      },
    }],
  });

  let state;
  const server = httpServer(async (req, res) => {
    const path = new URL(req.url, 'http://localhost').pathname;
    if (!path.startsWith('/api/')) {
      if (['/room', '/study', '/study-rooms'].includes(path)) {
        res.setHeader('content-type', 'text/html');
        res.end('<div id="root"></div><script type="module" src="/__post12.tsx"></script>');
        return;
      }
      return vite.middlewares(req, res);
    }

    const tab = req.headers['x-audit-tab'] ?? 'A';
    state.requests.push({ tab, method: req.method, path });
    const json = (data, status = 200) => {
      if (!res.destroyed) {
        res.writeHead(status, { 'content-type': 'application/json', 'cache-control': 'no-store' });
        res.end(JSON.stringify(data));
      }
    };

    if (path === '/api/csrf') {
      res.writeHead(204, { 'set-cookie': 'XSRF-TOKEN=post12; Path=/' });
      res.end();
      return;
    }
    if (path === '/api/me') return json({ id: OWNER_A, name: '테스트 회원' }, state.auth ? 200 : 401);
    if (path === '/api/study-rooms/members/me') return json({ roomId: state.joined ? 1 : null });

    if (path === '/api/study-rooms/1') {
      return json({ id: 1, ownerId: OWNER_A, name: '방 1', status: 'ACTIVE', capacity: 10, memberCount: 1 });
    }
    if (path === '/api/study-rooms/1/members') {
      return json({ roomId: 1, members: [{ memberId: OWNER_A, name: '테스트 회원', profileImage: null }] });
    }
    if (path === '/api/study-rooms/1/presence') {
      return json({ roomId: 1, version: 1, onlineMemberIds: [OWNER_A], onlineCount: 1 });
    }
    if (path === '/api/study-rooms/1/study-status') {
      return json({ roomId: 1, serverTime: new Date().toISOString(), members: [] });
    }
    if (path === '/api/study-rooms/1/chat-messages') {
      return json({ messages: [], hasNext: false, nextCursor: null });
    }
    if (path === '/api/study-rooms/1/playlist') {
      return json({ roomId: 1, watchEnabled: false, items: [] });
    }
    if (path === '/api/study-rooms/1/playback') {
      return json({ roomId: 1, status: 'STOPPED', videoId: null, basePositionMs: 0, anchorAt: null, currentPositionMs: 0, revision: 0, serverTime: new Date().toISOString() });
    }
    if (path === '/api/study-rooms/1/auto-playback') {
      return json({ roomId: 1, autoPlaybackEnabled: false, stopReason: 'NONE', status: 'STOPPED', playbackItemId: null, videoId: null, currentPositionMs: 0, revision: 0, autoPlaybackRevision: 0, serverTime: new Date().toISOString() });
    }

    // Study session endpoints
    if (req.method === 'POST' && path === '/api/study-sessions') {
      const now = new Date().toISOString();
      state.session = { id: 1, roomId: 1, memberId: OWNER_A, status: 'STUDYING', startedAt: now, lastResumedAt: now, endedAt: null, accumulatedSeconds: 0, currentStudySeconds: 0 };
      return json(state.session);
    }
    if (path === '/api/study-sessions/me/active') {
      if (state.activeReadHold && tab === 'A') await state.activeReadHold.promise;
      return state.session ? json(state.session) : json({ title: 'SESSION_NOT_FOUND' }, 404);
    }
    if (path === '/api/study-sessions/me') {
      return json({ content: [], page: { number: 0, totalElements: 0, totalPages: 0 } });
    }
    if (path.includes('/statistics/')) {
      return json({ startDate: '2026-11-27', endDate: '2026-11-27', totalStudySeconds: 0, dailyStudyTimes: [{ date: '2026-11-27', studySeconds: 0 }] });
    }
    return json({ title: 'NOT_FOUND' }, 404);
  });

  const chatFixture = attachChatFixture(server, () => 1);
  await new Promise(r => server.listen(0, '127.0.0.1', r));
  const base = `http://127.0.0.1:${server.address().port}`;
  let browser;

  const activeGets = (tab = 'A') =>
    state.requests.filter(r => r.tab === tab && r.method === 'GET' && r.path === '/api/study-sessions/me/active').length;

  try {
    browser = await chromium.launch({
      executablePath: process.env.CHROME_PATH ?? 'C:/Program Files/Google/Chrome/Application/chrome.exe',
      headless: true,
    });

    await t.test('A. RoomChat resets reconnectCount after successful CONNECTED across 4 independent outages', async st => {
      state = { auth: true, joined: true, session: null, requests: [], activeReadHold: null };
      const context = await browser.newContext();
      await context.addCookies([{ name: 'JSESSIONID', value: 'post12-a', url: base }]);
      const page = await context.newPage();
      page.setDefaultTimeout(10000);
      const errors = [];
      page.on('pageerror', e => errors.push(e.message));
      // Speed up 2000ms reconnect delay to 150ms in browser timer so 4 full cycles run deterministically & fast,
      // while preserving exact delay ratio (2s vs 4s vs 8s) inspection!
      await page.addInitScript(() => {
        window.__reconnectDelays = [];
        const nativeSetTimeout = window.setTimeout;
        window.setTimeout = (fn, delay, ...args) => {
          if (delay === 2000 || delay === 4000 || delay === 8000) {
            window.__reconnectDelays.push(delay);
            return nativeSetTimeout(fn, 150, ...args);
          }
          return nativeSetTimeout(fn, delay, ...args);
        };
      });

      try {
        await page.goto(base + '/room');
        await page.getByText('● 연결됨', { exact: true }).waitFor();

        // Trigger 4 independent disconnect -> auto-reconnect cycles
        for (let cycle = 1; cycle <= 4; cycle++) {
          for (const client of chatFixture.wss.clients) client.close(1012);
          await page.getByText('연결 끊김', { exact: true }).first().waitFor();
          await page.getByText('● 연결됨', { exact: true }).waitFor({ timeout: 4000 });
        }

        const delays = await page.evaluate(() => [...window.__reconnectDelays]);
        st.diagnostic(JSON.stringify({ independentOutages: 4, recordedDelaysMs: delays }));
        // Every independent outage must start fresh at 2000ms (reconnectCount reset on CONNECTED)!
        assert.deepEqual(delays, [2000, 2000, 2000, 2000], 'each independent outage must reset reconnectCount to 0 (2000ms delay)');
        assert.deepEqual(errors, []);
      } finally {
        await context.close();
      }
    });

    await t.test('B. useStudySession coalesces focus/pageshow/visibilitychange resume bursts into 1 GET while preserving BroadcastChannel & long-hidden restore', async st => {
      state = { auth: true, joined: true, session: null, requests: [], activeReadHold: null };
      const context = await browser.newContext();
      await context.addCookies([{ name: 'JSESSIONID', value: 'post12-b', url: base }]);
      const a = await context.newPage();
      const b = await context.newPage();
      await a.setExtraHTTPHeaders({ 'x-audit-tab': 'A' });
      await b.setExtraHTTPHeaders({ 'x-audit-tab': 'B' });
      a.setDefaultTimeout(10000);
      b.setDefaultTimeout(10000);
      const errors = [];
      a.on('pageerror', e => errors.push(e.message));
      b.on('pageerror', e => errors.push(e.message));

      const gates = [];
      try {
        await a.goto(base + '/study');
        await a.getByTestId('study-status').filter({ hasText: 'NONE' }).waitFor();
        await b.goto(base + '/study');
        await b.getByTestId('study-status').filter({ hasText: 'NONE' }).waitFor();
        await a.waitForTimeout(300);

        // 1. Burst while 1st GET is still in-flight (visibilitychange + focus + pageshow)
        const beforeInFlight = activeGets('A');
        const gate = deferred();
        gates.push(gate);
        state.activeReadHold = gate;
        await a.evaluate(() => {
          document.dispatchEvent(new Event('visibilitychange'));
          window.dispatchEvent(new Event('focus'));
          window.dispatchEvent(new Event('pageshow'));
        });
        await until(() => activeGets('A') > beforeInFlight);
        state.activeReadHold = null;
        gate.release();
        await a.waitForTimeout(150);
        const inFlightBurstDelta = activeGets('A') - beforeInFlight;

        // 2. Burst with small spacing after 1st GET already finished (30ms apart inside browser)
        await a.waitForTimeout(300);
        const beforeSpaced = activeGets('A');
        await a.evaluate(() => new Promise(resolve => {
          document.dispatchEvent(new Event('visibilitychange'));
          setTimeout(() => window.dispatchEvent(new Event('focus')), 30);
          setTimeout(() => {
            window.dispatchEvent(new Event('pageshow'));
            resolve();
          }, 60);
        }));
        await a.waitForTimeout(150);
        const spacedBurstDelta = activeGets('A') - beforeSpaced;

        st.diagnostic(JSON.stringify({ inFlightBurstDelta, spacedBurstDelta }));
        assert.equal(inFlightBurstDelta, 1, 'in-flight resume burst must produce exactly 1 GET /me/active');
        assert.equal(spacedBurstDelta, 1, 'shortly-spaced resume burst must produce exactly 1 GET /me/active');

        // 3. Real BroadcastChannel change right after resume is NEVER suppressed
        await b.getByRole('button', { name: 'fixture start', exact: true }).click();
        await a.getByTestId('study-status').filter({ hasText: 'STUDYING' }).waitFor();

        // 4. Long-hidden restore (>300ms) always refreshes
        await a.evaluate(() => {
          Object.defineProperty(document, 'visibilityState', { configurable: true, get: () => 'hidden' });
          document.dispatchEvent(new Event('visibilitychange'));
        });
        await a.waitForTimeout(300);
        const beforeLongRestore = activeGets('A');
        await a.evaluate(() => {
          Object.defineProperty(document, 'visibilityState', { configurable: true, get: () => 'visible' });
          document.dispatchEvent(new Event('visibilitychange'));
          window.dispatchEvent(new Event('focus'));
        });
        await until(() => activeGets('A') > beforeLongRestore);
        await a.waitForTimeout(150);
        assert.equal(activeGets('A') - beforeLongRestore, 1, 'long-hidden restore must refresh exactly once');
        assert.deepEqual(errors, []);
      } finally {
        for (const g of gates) g.release();
        await context.close();
      }
    });
  } finally {
    await browser?.close();
    await chatFixture.close();
    await new Promise(r => server.close(r));
    await vite.close();
  }
});
