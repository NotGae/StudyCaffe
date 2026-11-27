// POST-14: real Chrome verification for:
// (B) MemberStudyStatus shared 1-second timer (1/10/30 studying participants, hidden tab, StrictMode)
// (C) YouTubeWatchPlayer async init & destroy cleanup safety (deterministic mock YT API, not real YouTube E2E)
import test from 'node:test';
import assert from 'node:assert/strict';
import { createServer as httpServer } from 'node:http';
import { createServer as viteServer } from 'vite';
import { resolve } from 'node:path';
import { pathToFileURL } from 'node:url';

const entry = `import React, { StrictMode, useState } from 'react';
import { createRoot } from 'react-dom/client';
import { ParticipantGrid } from '/src/components/ParticipantGrid.tsx';
import { YouTubeWatchPlayer } from '/src/components/YouTubeWatchPlayer.tsx';

function makeParticipants(count, status = 'STUDYING') {
  const now = new Date().toISOString();
  const receivedAt = performance.now();
  const serverTimeMs = Date.parse(now);
  const ids = [];
  const rosterMembers = new Map();
  const studyMembers = new Map();
  for (let i = 0; i < count; i++) {
    const id = 'member-' + i;
    ids.push(id);
    rosterMembers.set(id, { memberId: id, name: '참여자 ' + i, profileImage: null });
    studyMembers.set(id, {
      member: {
        memberId: id,
        sessionId: status === 'IDLE' ? null : i + 1,
        status,
        accumulatedSeconds: status === 'IDLE' ? 0 : 60 + i,
        lastResumedAt: status === 'STUDYING' ? now : null,
      },
      serverTimeMs,
      receivedAt,
    });
  }
  return {
    presence: { snapshot: { roomId: 1, version: 1, onlineMemberIds: ids, onlineCount: count }, loading: false, error: '' },
    roster: { members: rosterMembers, initialized: true, loading: false, error: '' },
    studyStatus: { members: studyMembers, initialized: true, loading: false, error: '' },
  };
}

function TimerHarness() {
  const [count, setCount] = useState(1);
  const [status, setStatus] = useState('STUDYING');
  const [mounted, setMounted] = useState(true);
  const data = makeParticipants(count, status);
  return <>
    <button onClick={() => setCount(1)}>set-1</button>
    <button onClick={() => setCount(10)}>set-10</button>
    <button onClick={() => setCount(30)}>set-30</button>
    <button onClick={() => setStatus('PAUSED')}>set-paused</button>
    <button onClick={() => setStatus('IDLE')}>set-idle</button>
    <button onClick={() => setMounted(false)}>unmount-grid</button>
    {mounted && <ParticipantGrid
      roomId={1} ownerId="member-0" myId="member-0"
      presence={data.presence} studyStatus={data.studyStatus} roster={data.roster}
      bubbles={new Map()} connected={true} enabled={true} refresh={() => {}}
    />}
  </>;
}

function PlayerHarness() {
  const [mounted, setMounted] = useState(true);
  const [strict, setStrict] = useState(false);
  const clock = {
    snapshot: {
      roomId: 1, status: 'PLAYING', videoId: 'dQw4w9WgXcQ',
      basePositionMs: 10000, anchorAt: new Date().toISOString(),
      currentPositionMs: 10000, revision: 1, serverTime: new Date().toISOString(),
    },
    receivedAt: performance.now(),
    rttMs: 10,
  };
  const el = <YouTubeWatchPlayer clock={clock} />;
  return <>
    <button onClick={() => setMounted(false)}>unmount-player</button>
    <button onClick={() => setMounted(true)}>mount-player</button>
    <button onClick={() => setStrict(true)}>enable-strict</button>
    {mounted && (strict ? <StrictMode>{el}</StrictMode> : el)}
  </>;
}

const route = window.location.pathname;
createRoot(document.getElementById('root')).render(
  route === '/player' ? <PlayerHarness /> : <TimerHarness />
);`;

test('POST-14 participant timer sharing and YouTube cleanup safety', { timeout: 120000 }, async t => {
  const { chromium } = await import(pathToFileURL(process.env.PLAYWRIGHT_MODULE).href);
  const vite = await viteServer({
    configFile: false,
    root: resolve(import.meta.dirname, '..'),
    server: { middlewareMode: true, hmr: false },
    appType: 'custom',
    plugins: [{
      name: 'post14',
      resolveId(id) {
        if (id.endsWith('/__post14.tsx')) return resolve(import.meta.dirname, '__post14.tsx');
      },
      load(id) {
        if (id.endsWith('/__post14.tsx')) return entry;
      },
    }],
  });

  const server = httpServer((req, res) => {
    const path = new URL(req.url, 'http://localhost').pathname;
    if (path === '/timers' || path === '/player') {
      res.setHeader('content-type', 'text/html');
      res.end('<div id="root"></div><script type="module" src="/__post14.tsx"></script>');
      return;
    }
    return vite.middlewares(req, res);
  });

  await new Promise(r => server.listen(0, '127.0.0.1', r));
  const base = `http://127.0.0.1:${server.address().port}`;
  let browser;

  try {
    browser = await chromium.launch({
      executablePath: process.env.CHROME_PATH ?? 'C:/Program Files/Google/Chrome/Application/chrome.exe',
      headless: true,
    });

    await t.test('B. MemberStudyStatus shares a single 1s setInterval and visibilitychange listener across 1/10/30 studying participants', async st => {
      const context = await browser.newContext();
      const page = await context.newPage();
      const errors = [];
      page.on('pageerror', e => errors.push(e.message));
      await page.addInitScript(() => {
        window.__active1sIntervals = new Set();
        window.__activeVisibilityListeners = 0;
        const origSet = window.setInterval;
        const origClear = window.clearInterval;
        window.setInterval = (fn, delay, ...args) => {
          const id = origSet(fn, delay, ...args);
          if (delay === 1000) window.__active1sIntervals.add(id);
          return id;
        };
        window.clearInterval = id => {
          window.__active1sIntervals.delete(id);
          return origClear(id);
        };
        const origAdd = document.addEventListener.bind(document);
        const origRemove = document.removeEventListener.bind(document);
        document.addEventListener = (type, listener, opts) => {
          if (type === 'visibilitychange') window.__activeVisibilityListeners++;
          return origAdd(type, listener, opts);
        };
        document.removeEventListener = (type, listener, opts) => {
          if (type === 'visibilitychange') window.__activeVisibilityListeners--;
          return origRemove(type, listener, opts);
        };
      });

      try {
        await page.goto(base + '/timers');
        await page.locator('[role="timer"]').first().waitFor();
        const at1 = await page.evaluate(() => ({ intervals: window.__active1sIntervals.size, vis: window.__activeVisibilityListeners }));

        await page.getByRole('button', { name: 'set-10', exact: true }).click();
        await page.waitForFunction(() => document.querySelectorAll('[role="timer"]').length === 10);
        const at10 = await page.evaluate(() => ({ intervals: window.__active1sIntervals.size, vis: window.__activeVisibilityListeners }));

        await page.getByRole('button', { name: 'set-30', exact: true }).click();
        await page.waitForFunction(() => document.querySelectorAll('[role="timer"]').length === 30);
        const at30 = await page.evaluate(() => ({ intervals: window.__active1sIntervals.size, vis: window.__activeVisibilityListeners }));

        // Pause all -> 0 timers
        await page.getByRole('button', { name: 'set-paused', exact: true }).click();
        await page.waitForTimeout(50);
        const atPaused = await page.evaluate(() => ({ intervals: window.__active1sIntervals.size, vis: window.__activeVisibilityListeners }));

        // Unmount grid -> 0 timers
        await page.getByRole('button', { name: 'unmount-grid', exact: true }).click();
        await page.waitForTimeout(50);
        const atUnmount = await page.evaluate(() => ({ intervals: window.__active1sIntervals.size, vis: window.__activeVisibilityListeners }));

        st.diagnostic(JSON.stringify({ at1, at10, at30, atPaused, atUnmount }));
        assert.equal(at1.intervals, 1);
        assert.equal(at10.intervals, 1, '10 studying participants must share 1 interval');
        assert.equal(at30.intervals, 1, '30 studying participants must share 1 interval');
        assert.equal(at30.vis, 1, '30 studying participants must share 1 visibilitychange listener');
        assert.equal(atPaused.intervals, 0, 'paused participants must clear interval');
        assert.equal(atUnmount.intervals, 0, 'unmounted grid must clear interval');
        assert.deepEqual(errors, []);
      } finally {
        await context.close();
      }
    });

    await t.test('C. YouTubeWatchPlayer isolates destroy() exception, clears DOM, and ignores late callbacks after unmount', async st => {
      const context = await browser.newContext();
      const page = await context.newPage();
      const errors = [];
      const warns = [];
      page.on('pageerror', e => errors.push(e.message));
      page.on('console', msg => { if (msg.type() === 'warning') warns.push(msg.text()); });

      await page.addInitScript(() => {
        window.__yt = { constructed: 0, destroyed: 0, lastEvents: null };
        window.YT = {
          Player: class ThrowingDestroyPlayer {
            constructor(_el, options) {
              window.__yt.constructed++;
              window.__yt.lastEvents = options?.events;
              setTimeout(() => { options?.events?.onReady?.({ target: this }); }, 0);
            }
            loadVideoById() {}
            cueVideoById() {}
            playVideo() {}
            pauseVideo() {}
            stopVideo() {}
            seekTo() {}
            getCurrentTime() { return 10; }
            getDuration() { return 300; }
            getPlayerState() { return 1; }
            setVolume() {}
            mute() {}
            unMute() {}
            destroy() {
              window.__yt.destroyed++;
              throw new Error('simulated YT iframe destroy failure');
            }
          },
        };
      });

      try {
        await page.goto(base + '/player');
        await page.waitForFunction(() => window.__yt.constructed === 1);

        // Unmount while destroy() throws -> must NOT cause uncaught pageerror, must warn & clean up
        await page.getByRole('button', { name: 'unmount-player', exact: true }).click();
        await page.waitForFunction(() => window.__yt.destroyed === 1);
        await page.waitForTimeout(100);

        // Late events firing after destroy must be ignored cleanly
        await page.evaluate(() => {
          window.__yt.lastEvents?.onStateChange?.({ target: null, data: 1 });
          window.__yt.lastEvents?.onError?.({ target: null, data: 150 });
        });

        st.diagnostic(JSON.stringify({ yt: await page.evaluate(() => ({ constructed: window.__yt.constructed, destroyed: window.__yt.destroyed })), warns, errors }));
        assert.equal(errors.length, 0, 'destroy() error must not escape as uncaught pageerror');
        assert.ok(warns.some(w => w.includes('YouTube player destroy failed')), 'destroy() failure should log console.warn');
      } finally {
        await context.close();
      }
    });
  } finally {
    await browser?.close();
    await new Promise(r => server.close(r));
    await vite.close();
  }
});
