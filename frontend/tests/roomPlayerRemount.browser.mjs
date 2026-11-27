// POST-06: real Chrome + local STOMP fixture + deterministic YouTube IFrame API mock
// Verifies zero unnecessary remounts across STOMP status/reconnect transitions while preserving
// room/member isolation, in-flight mutation abort, and auth/exit cleanup.
// Note: uses a mock window.YT.Player (not real YouTube playback E2E).
import test from 'node:test';
import assert from 'node:assert/strict';
import { createServer as httpServer } from 'node:http';
import { createServer as viteServer } from 'vite';
import { resolve } from 'node:path';
import { pathToFileURL } from 'node:url';
import { attachChatFixture } from './stomp-fixture.mjs';

const OWNER_A = '11111111-2222-3333-4444-555555555555';
const MEMBER_B = '22222222-2222-3333-4444-555555555555';

const deferred = () => {
  let release;
  const promise = new Promise(r => { release = r; });
  return { promise, release };
};

const until = async fn => {
  const deadline = Date.now() + 10000;
  while (!fn()) {
    if (Date.now() > deadline) throw new Error('fixture condition timeout');
    await new Promise(r => setTimeout(r, 25));
  }
};

const entry = `import React, { useState } from 'react';
import { createRoot } from 'react-dom/client';
import { createMemoryRouter, RouterProvider } from 'react-router-dom';
import { RoomChat } from '/src/components/RoomChat.tsx';

function Harness() {
  const [roomId, setRoomId] = useState(1);
  const [memberId, setMemberId] = useState('${OWNER_A}');
  return <>
    <button type="button" onClick={() => setRoomId(2)}>fixture room 2</button>
    <button type="button" onClick={() => setMemberId('${MEMBER_B}')}>fixture member B</button>
    <RoomChat roomId={roomId} memberId={memberId} ownerId={'${OWNER_A}'} timer={<span>fixture timer</span>} />
  </>;
}

const router = createMemoryRouter([
  { path: '/', loader: () => null, element: <Harness /> },
  { path: '/study-rooms', element: <p data-testid="exited">fixture exited room</p> },
]);
window.__post06Router = router;
createRoot(document.getElementById('root')).render(<RouterProvider router={router} />);`;

test('POST-06 YouTube player and playlist remount elimination', { timeout: 240000 }, async t => {
  const { chromium } = await import(pathToFileURL(process.env.PLAYWRIGHT_MODULE).href);
  const vite = await viteServer({
    configFile: false,
    root: resolve(import.meta.dirname, '..'),
    server: { middlewareMode: true, hmr: false },
    appType: 'custom',
    plugins: [{
      name: 'post06',
      resolveId(id) {
        if (id.endsWith('/__post06.tsx')) return resolve(import.meta.dirname, '__post06.tsx');
      },
      load(id) {
        if (id.endsWith('/__post06.tsx')) return entry;
      },
    }],
  });

  let state;
  const server = httpServer(async (req, res) => {
    const path = new URL(req.url, 'http://localhost').pathname;
    if (path === '/') {
      res.setHeader('content-type', 'text/html');
      res.end('<div id="root"></div><script type="module" src="/__post06.tsx"></script>');
      return;
    }
    if (!path.startsWith('/api/')) return vite.middlewares(req, res);

    state.requests.push({ method: req.method, path });
    const json = (data, status = 200) => {
      if (!res.destroyed) {
        res.writeHead(status, { 'content-type': 'application/json', 'cache-control': 'no-store' });
        res.end(JSON.stringify(data));
      }
    };

    if (path === '/api/csrf') {
      res.writeHead(204, { 'set-cookie': 'XSRF-TOKEN=post06; Path=/' });
      res.end();
      return;
    }
    if (path === '/api/me') {
      return state.auth ? json({ id: state.memberId, name: '테스트 회원' }) : json({ title: 'AUTH_REQUIRED' }, 401);
    }
    if (path === '/api/study-rooms/members/me') {
      if (!state.auth) return json({ title: 'AUTH_REQUIRED' }, 401);
      return json({ roomId: state.joined ? state.roomId : null });
    }

    const roomMatch = path.match(/^\/api\/study-rooms\/(\d+)(\/.*)?$/);
    if (!roomMatch) return json({ title: 'NOT_FOUND' }, 404);
    const roomId = Number(roomMatch[1]);
    const sub = roomMatch[2] ?? '';

    if (sub === '') {
      return json({ id: roomId, ownerId: OWNER_A, name: `방 ${roomId}`, status: 'ACTIVE', capacity: 10, memberCount: 1 });
    }
    if (sub === '/members') {
      return json({ roomId, members: [{ memberId: state.memberId, name: '테스트 회원', profileImage: null }] });
    }
    if (sub === '/presence') {
      return json({ roomId, version: 1, onlineMemberIds: [state.memberId], onlineCount: 1 });
    }
    if (sub === '/study-status') {
      return json({ roomId, serverTime: new Date().toISOString(), members: [] });
    }
    if (sub === '/chat-messages') {
      return json({ messages: [], hasNext: false, nextCursor: null });
    }
    if (sub === '/playlist' && req.method === 'GET') {
      return json({ roomId, watchEnabled: true, items: state.playlistItems });
    }
    if (sub === '/playlist/items' && req.method === 'POST') {
      if (state.addHold) await state.addHold.promise;
      const item = { id: ++state.nextItemId, videoId: 'dQw4w9WgXcQ', sortOrder: state.playlistItems.length, addedBy: state.memberId, createdAt: new Date().toISOString() };
      state.playlistItems = [...state.playlistItems, item];
      return json(item, 201);
    }
    if (sub === '/playback' && req.method === 'GET') {
      const now = new Date().toISOString();
      return json({
        roomId,
        videoId: state.videoId,
        status: state.playbackStatus,
        basePositionMs: state.positionMs,
        anchorAt: state.playbackStatus === 'PLAYING' ? now : null,
        currentPositionMs: state.positionMs,
        serverTime: now,
        revision: state.playbackRevision,
      });
    }
    if (sub === '/auto-playback' && req.method === 'GET') {
      return json({
        roomId,
        autoPlaybackEnabled: true,
        stopReason: 'NONE',
        status: state.playbackStatus,
        playbackItemId: state.playlistItems[0]?.id ?? null,
        videoId: state.videoId,
        currentPositionMs: state.positionMs,
        revision: state.playbackRevision,
        autoPlaybackRevision: state.autoRevision,
        serverTime: new Date().toISOString(),
      });
    }
    return json({ title: 'UNHANDLED' }, 404);
  });

  const chatFixture = attachChatFixture(server, () => state.roomId);
  await new Promise(r => server.listen(0, '127.0.0.1', r));
  const base = `http://127.0.0.1:${server.address().port}`;
  let browser;

  async function installProbes(page) {
    await page.addInitScript(() => {
      window.__dom = {
        playbackMounts: 0, playbackUnmounts: 0,
        playlistMounts: 0, playlistUnmounts: 0,
        playerMounts: 0, playerUnmounts: 0,
      };
      window.__yt = {
        constructed: 0, destroyed: 0, stopped: 0,
        loadedVideos: [], volumes: [], mutedCalls: 0, unmutedCalls: 0,
      };
      window.__abortedPosts = 0;

      const nativeFetch = window.fetch;
      window.fetch = (url, init) => {
        if (init?.method === 'POST' && init?.signal) {
          init.signal.addEventListener('abort', () => { window.__abortedPosts++; }, { once: true });
        }
        return nativeFetch(url, init);
      };

      // Deterministic mock YouTube IFrame API (not real YouTube playback E2E)
      window.YT = {
        Player: class MockPlayer {
          constructor(_el, options) {
            window.__yt.constructed++;
            this._state = -1;
            this._time = 0;
            this._volume = 50;
            this._muted = true;
            setTimeout(() => {
              options?.events?.onReady?.({ target: this });
            }, 0);
          }
          loadVideoById({ videoId, startSeconds }) {
            this._state = 1;
            this._time = startSeconds ?? 0;
            window.__yt.loadedVideos.push({ videoId, startSeconds });
          }
          cueVideoById({ videoId, startSeconds }) {
            this._state = 5;
            this._time = startSeconds ?? 0;
            window.__yt.loadedVideos.push({ videoId, startSeconds, cued: true });
          }
          playVideo() { this._state = 1; }
          pauseVideo() { this._state = 2; }
          stopVideo() { this._state = 0; window.__yt.stopped++; }
          seekTo(seconds) { this._time = seconds; }
          getCurrentTime() { return this._time; }
          getDuration() { return 300; }
          getPlayerState() { return this._state; }
          setVolume(v) { this._volume = v; window.__yt.volumes.push(v); }
          mute() { this._muted = true; window.__yt.mutedCalls++; }
          unMute() { this._muted = false; window.__yt.unmutedCalls++; }
          destroy() { window.__yt.destroyed++; }
        },
      };

      const countNode = (node, kind) => {
        if (!(node instanceof Element)) return;
        const check = el => {
          if (el.matches('section[aria-label="같이보기 재생 상태"]')) window.__dom[`playback${kind}`]++;
          if (el.matches('section[aria-label="YouTube 공동 재생목록"]')) window.__dom[`playlist${kind}`]++;
          if (el.matches('.watch-player')) window.__dom[`player${kind}`]++;
        };
        check(node);
        node.querySelectorAll('section[aria-label="같이보기 재생 상태"], section[aria-label="YouTube 공동 재생목록"], .watch-player').forEach(check);
      };

      document.addEventListener('DOMContentLoaded', () => {
        const root = document.getElementById('root');
        if (!root) return;
        const obs = new MutationObserver(records => {
          for (const rec of records) {
            rec.addedNodes.forEach(n => countNode(n, 'Mounts'));
            rec.removedNodes.forEach(n => countNode(n, 'Unmounts'));
          }
        });
        obs.observe(root, { childList: true, subtree: true });
      });
    });
  }

  async function scenario(name, fn) {
    await t.test(name, async st => {
      state = {
        roomId: 1, memberId: OWNER_A, auth: true, joined: true,
        videoId: 'initial1234', playbackStatus: 'PLAYING', positionMs: 12000,
        playbackRevision: 1, autoRevision: 1, nextItemId: 10,
        playlistItems: [{ id: 10, videoId: 'initial1234', sortOrder: 0, addedBy: OWNER_A, createdAt: new Date().toISOString() }],
        requests: [], addHold: null,
      };
      const context = await browser.newContext();
      await context.addCookies([{ name: 'JSESSIONID', value: 'post06-session', url: base }]);
      const page = await context.newPage();
      page.setDefaultTimeout(10000);
      const errors = [];
      page.on('pageerror', e => errors.push(e.message));
      await installProbes(page);
      const gates = [];
      try {
        await page.goto(base + '/');
        await page.getByText('● 연결됨', { exact: true }).waitFor();
        await fn(page, st, gates);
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

    await scenario('1. Initial connect, auto-reconnect, and manual error-reconnect never remount player/playlist and preserve volume/URL', async (page, st) => {
      // Wait for mock YT player ready and initial video loaded
      await page.waitForFunction(() => window.__yt.loadedVideos.some(v => v.videoId === 'initial1234'));

      const afterInit = await page.evaluate(() => ({ dom: { ...window.__dom }, yt: { ...window.__yt, loadedCount: window.__yt.loadedVideos.length } }));
      st.diagnostic(JSON.stringify({ phase: 'initial-connected', ...afterInit }));

      assert.equal(afterInit.dom.playbackMounts, 1, 'initial connect must mount RoomPlayback once');
      assert.equal(afterInit.dom.playbackUnmounts, 0, 'initial connect must not unmount RoomPlayback');
      assert.equal(afterInit.dom.playlistMounts, 1, 'initial connect must mount RoomPlaylist once');
      assert.equal(afterInit.dom.playlistUnmounts, 0, 'initial connect must not unmount RoomPlaylist');
      assert.equal(afterInit.dom.playerMounts, 1, 'initial connect must mount YouTubeWatchPlayer once');
      assert.equal(afterInit.dom.playerUnmounts, 0, 'initial connect must not unmount YouTubeWatchPlayer');
      assert.equal(afterInit.yt.constructed, 1, 'initial connect initializes YT player once');
      assert.equal(afterInit.yt.destroyed, 0, 'initial connect never destroys YT player');

      // User customizes local volume, unmutes, and types a URL in playlist input
      const volumeSlider = page.locator('.watch-player-audio input[type="range"]');
      await volumeSlider.fill('80');
      await page.getByRole('button', { name: '내 기기 소리 켜기', exact: true }).click();
      await page.getByRole('button', { name: '내 기기 음소거', exact: true }).waitFor();

      const draftUrl = 'https://www.youtube.com/watch?v=dQw4w9WgXcQ';
      const urlInput = page.getByLabel('YouTube 영상 URL');
      await urlInput.fill(draftUrl);
      assert.equal(await urlInput.inputValue(), draftUrl);

      // Trigger disconnect -> auto-reconnect with new server playback snapshot
      state.videoId = 'reconn22222';
      state.positionMs = 45000;
      state.playbackRevision = 2;
      state.autoRevision = 2;
      for (const client of chatFixture.wss.clients) client.close(1012);

      // Verify disconnected state: playback stopped & controls disabled
      await page.getByText('연결 끊김', { exact: true }).first().waitFor();
      await page.waitForFunction(() => window.__yt.stopped >= 1);
      assert.equal(await page.getByRole('button', { name: '신청', exact: true }).isDisabled(), true, 'playlist submit disabled while disconnected');

      // Wait for automatic reconnect (2s delay) and latest server snapshot convergence
      await page.getByText('● 연결됨', { exact: true }).waitFor({ timeout: 8000 });
      await page.waitForFunction(() => window.__yt.loadedVideos.some(v => v.videoId === 'reconn22222'));

      const afterAutoReconnect = await page.evaluate(() => ({ dom: { ...window.__dom }, yt: { ...window.__yt } }));
      st.diagnostic(JSON.stringify({ phase: 'after-auto-reconnect', dom: afterAutoReconnect.dom, ytConstructed: afterAutoReconnect.yt.constructed, ytDestroyed: afterAutoReconnect.yt.destroyed }));

      assert.equal(afterAutoReconnect.dom.playbackMounts, 1, 'auto-reconnect must not remount RoomPlayback');
      assert.equal(afterAutoReconnect.dom.playbackUnmounts, 0);
      assert.equal(afterAutoReconnect.dom.playlistMounts, 1, 'auto-reconnect must not remount RoomPlaylist');
      assert.equal(afterAutoReconnect.dom.playlistUnmounts, 0);
      assert.equal(afterAutoReconnect.dom.playerMounts, 1, 'auto-reconnect must not remount YouTubeWatchPlayer');
      assert.equal(afterAutoReconnect.dom.playerUnmounts, 0);
      assert.equal(afterAutoReconnect.yt.constructed, 1, 'auto-reconnect must not recreate YT IFrame');
      assert.equal(afterAutoReconnect.yt.destroyed, 0, 'auto-reconnect must not destroy YT IFrame');
      assert.equal(await volumeSlider.inputValue(), '80', 'volume preserved across auto-reconnect');
      assert.equal(await page.getByRole('button', { name: '내 기기 음소거', exact: true }).getAttribute('aria-pressed'), 'false', 'unmuted state preserved across auto-reconnect');
      assert.equal(await urlInput.inputValue(), draftUrl, 'playlist URL draft preserved across auto-reconnect');

      // Trigger STOMP ERROR -> manual reconnect
      state.videoId = 'manual33333';
      state.positionMs = 90000;
      state.playbackRevision = 3;
      state.autoRevision = 3;
      for (const client of chatFixture.wss.clients) {
        client.send('ERROR\nmessage:simulated stomp error\n\n\0');
        client.close(1008);
      }
      await page.getByRole('button', { name: '소속 확인 후 다시 연결', exact: true }).click();
      await page.getByText('● 연결됨', { exact: true }).waitFor({ timeout: 8000 });
      await page.waitForFunction(() => window.__yt.loadedVideos.some(v => v.videoId === 'manual33333'));

      const afterManualReconnect = await page.evaluate(() => ({ dom: { ...window.__dom }, yt: { ...window.__yt } }));
      st.diagnostic(JSON.stringify({ phase: 'after-manual-reconnect', dom: afterManualReconnect.dom, ytConstructed: afterManualReconnect.yt.constructed, ytDestroyed: afterManualReconnect.yt.destroyed }));

      assert.equal(afterManualReconnect.dom.playbackMounts, 1, 'manual reconnect must not remount RoomPlayback');
      assert.equal(afterManualReconnect.dom.playbackUnmounts, 0);
      assert.equal(afterManualReconnect.dom.playlistMounts, 1, 'manual reconnect must not remount RoomPlaylist');
      assert.equal(afterManualReconnect.dom.playlistUnmounts, 0);
      assert.equal(afterManualReconnect.dom.playerMounts, 1, 'manual reconnect must not remount YouTubeWatchPlayer');
      assert.equal(afterManualReconnect.dom.playerUnmounts, 0);
      assert.equal(afterManualReconnect.yt.constructed, 1);
      assert.equal(afterManualReconnect.yt.destroyed, 0);
      assert.equal(await volumeSlider.inputValue(), '80', 'volume preserved across manual reconnect');
      assert.equal(await urlInput.inputValue(), draftUrl, 'playlist URL draft preserved across manual reconnect');
    });

    await scenario('2. In-flight playlist mutation is aborted on disconnect and late response cannot corrupt state', async (page, _st, gates) => {
      await page.waitForFunction(() => window.__yt.loadedVideos.some(v => v.videoId === 'initial1234'));
      const addGate = deferred();
      gates.push(addGate);
      state.addHold = addGate;

      const urlInput = page.getByLabel('YouTube 영상 URL');
      await urlInput.fill('https://www.youtube.com/watch?v=dQw4w9WgXcQ');
      await page.getByRole('button', { name: '신청', exact: true }).click();
      await until(() => state.requests.some(r => r.method === 'POST' && r.path.endsWith('/playlist/items')));

      // Drop STOMP connection while POST is still in-flight
      for (const client of chatFixture.wss.clients) client.close(1012);
      await page.getByText('연결 끊김', { exact: true }).first().waitFor();

      // Release server response late after abort
      addGate.release();
      state.addHold = null;
      await page.waitForFunction(() => window.__abortedPosts >= 1);

      // Reconnects cleanly without stale success notice and input remains usable
      await page.getByText('● 연결됨', { exact: true }).waitFor({ timeout: 8000 });
      assert.equal(await page.getByText('영상을 신청했습니다.', { exact: true }).count(), 0, 'aborted mutation must not show stale success notice');
      assert.equal(await urlInput.isDisabled(), false, 'playlist input unlocked after reconnect');
    });

    await scenario('3. Switching roomId or memberId cleanly remounts and isolates player/playlist state', async (page, st) => {
      await page.waitForFunction(() => window.__yt.loadedVideos.some(v => v.videoId === 'initial1234'));
      const volumeSlider = page.locator('.watch-player-audio input[type="range"]');
      await volumeSlider.fill('85');
      await page.getByRole('button', { name: '내 기기 소리 켜기', exact: true }).click();
      await page.getByLabel('YouTube 영상 URL').fill('https://www.youtube.com/watch?v=dQw4w9WgXcQ');

      // Switch to Room 2
      state.roomId = 2;
      state.videoId = 'room2video1';
      await page.getByRole('button', { name: 'fixture room 2', exact: true }).click();
      await page.getByText('● 연결됨', { exact: true }).waitFor();
      await page.waitForFunction(() => window.__yt.loadedVideos.some(v => v.videoId === 'room2video1'));

      const afterRoom2 = await page.evaluate(() => ({ dom: { ...window.__dom }, yt: { constructed: window.__yt.constructed, destroyed: window.__yt.destroyed } }));
      st.diagnostic(JSON.stringify({ phase: 'after-room-change', ...afterRoom2 }));
      assert.equal(afterRoom2.dom.playbackUnmounts, 1, 'room change unmounts old RoomPlayback');
      assert.equal(afterRoom2.dom.playbackMounts, 2, 'room change mounts new RoomPlayback');
      assert.equal(afterRoom2.yt.destroyed, 1, 'room change destroys old YT player');
      assert.equal(afterRoom2.yt.constructed, 2, 'room change creates new YT player');
      assert.equal(await volumeSlider.inputValue(), '50', 'room change resets volume');
      assert.equal(await page.getByRole('button', { name: '내 기기 소리 켜기', exact: true }).getAttribute('aria-pressed'), 'true', 'room change resets mute');
      assert.equal(await page.getByLabel('YouTube 영상 URL').inputValue(), '', 'room change clears URL draft');

      // Customize again, then switch memberId to MEMBER_B
      await volumeSlider.fill('70');
      await page.getByLabel('YouTube 영상 URL').fill('https://www.youtube.com/watch?v=aaaaaaaaaaa');
      state.memberId = MEMBER_B;
      await page.getByRole('button', { name: 'fixture member B', exact: true }).click();
      await page.getByText('● 연결됨', { exact: true }).waitFor();

      const afterMemberB = await page.evaluate(() => ({ dom: { ...window.__dom }, yt: { constructed: window.__yt.constructed, destroyed: window.__yt.destroyed } }));
      st.diagnostic(JSON.stringify({ phase: 'after-member-change', ...afterMemberB }));
      assert.equal(afterMemberB.dom.playbackUnmounts, 2, 'member change unmounts old RoomPlayback');
      assert.equal(afterMemberB.dom.playbackMounts, 3, 'member change mounts new RoomPlayback');
      assert.equal(afterMemberB.yt.destroyed, 2, 'member change destroys old YT player');
      assert.equal(afterMemberB.yt.constructed, 3, 'member change creates new YT player');
      assert.equal(await volumeSlider.inputValue(), '50', 'member change resets volume');
      assert.equal(await page.getByLabel('YouTube 영상 URL').inputValue(), '', 'member change clears URL draft');
    });

    await scenario('4. Auth expiration and room exit clear playback/playlist state and stop player', async (page) => {
      await page.waitForFunction(() => window.__yt.loadedVideos.some(v => v.videoId === 'initial1234'));

      // Auth expiration event clears playback/playlist snapshots and stops player
      await page.evaluate(() => { window.dispatchEvent(new Event('auth-expired')); });
      await page.getByText('로그인이 만료되었습니다. 다시 로그인해 주세요.', { exact: true }).waitFor();
      await page.waitForFunction(() => window.__yt.stopped >= 1);
      assert.equal(await page.getByText('재생 상세 정보', { exact: true }).count(), 0, 'auth-expired clears playback snapshot');
      assert.equal(await page.locator('.playlist-item').count(), 0, 'auth-expired clears playlist items');

      // Reconnect then simulate membership revocation on disconnect
      await page.getByRole('button', { name: '소속 확인 후 다시 연결', exact: true }).click();
      await page.getByText('● 연결됨', { exact: true }).waitFor();
      state.joined = false;
      for (const client of chatFixture.wss.clients) client.close(1008);
      await page.getByTestId('exited').waitFor();
      await page.waitForFunction(() => window.__yt.destroyed >= 1);
    });
  } finally {
    await browser?.close();
    await chatFixture.close();
    await new Promise(r => server.close(r));
    await vite.close();
  }
});
