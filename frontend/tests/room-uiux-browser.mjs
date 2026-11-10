// Isolated UI regression: real React + STOMP fixture, mocked REST and YouTube.
// Usage: PLAYWRIGHT_MODULE=<absolute playwright index.mjs> node tests/room-uiux-browser.mjs
import assert from 'node:assert/strict';
import { spawn } from 'node:child_process';
import { mkdir, writeFile } from 'node:fs/promises';
import { resolve } from 'node:path';
import { pathToFileURL } from 'node:url';
const { chromium } = await import(pathToFileURL(process.env.PLAYWRIGHT_MODULE).href);
const output = resolve(import.meta.dirname, '../../exports/uiux-20261108');
await mkdir(output, { recursive: true });
const results = [];
const servers = [];
const browser = await chromium.launch({ executablePath: process.env.CHROME_PATH ?? 'C:/Program Files/Google/Chrome/Application/chrome.exe', headless: true });
const me = '11111111-2222-3333-4444-555555555555';
const other = '22222222-2222-3333-4444-555555555555';
async function serve(port, root) {
  const child = spawn(process.execPath, [resolve(import.meta.dirname, 'room-policy-preview.mjs')], {
    env: { ...process.env, PREVIEW_PORT: String(port), PREVIEW_PLAYLIST: 'owner', PREVIEW_ROOT: root }, stdio: ['ignore', 'pipe', 'pipe'], windowsHide: true,
  });
  servers.push(child);
  await new Promise((resolveReady, reject) => {
    const timeout = setTimeout(() => reject(new Error('Fixture startup timeout')), 30000);
    child.stdout.on('data', bytes => { if (bytes.toString().includes('Fixture UI:')) { clearTimeout(timeout); resolveReady(); } });
    child.on('error', reject);
    child.stderr.on('data', bytes => process.stderr.write(bytes));
  });
}
async function scenario(port, version, role, width, mode = 'playing', actions = false) {
  const context = await browser.newContext({ viewport: { width, height: 1000 }, reducedMotion: 'reduce' });
  const page = await context.newPage();
  const errors = [];
  page.on('pageerror', error => errors.push(error.message));
  await page.addInitScript(() => {
    window.__qaSockets = [];
    const NativeSocket = window.WebSocket;
    window.WebSocket = class extends NativeSocket { constructor(...args) { super(...args); window.__qaSockets.push(this); } };
    window.YT = { Player: class {
      constructor(host, options) {
        this.position = 0; this.state = 2;
        host.textContent = 'YouTube 플레이어 · UI 검증용';
        host.style.cssText = 'display:grid;place-items:center;min-height:240px;height:100%;color:#d6e5dd;background:#15251f;font:14px sans-serif';
        setTimeout(() => options.events.onReady({ target: this }), 0);
      }
      setVolume() {} mute() {} unMute() {} destroy() {}
      loadVideoById(value) { this.position = value.startSeconds; this.state = 1; }
      cueVideoById(value) { this.position = value.startSeconds; this.state = 2; }
      playVideo() { this.state = 1; } pauseVideo() { this.state = 2; }
      stopVideo() { this.state = 0; } seekTo(value) { this.position = value; }
      getCurrentTime() { return this.position; } getDuration() { return 300; } getPlayerState() { return this.state; }
    } };
  });
  await page.route('https://**/*', route => route.abort());
  let items = ['dQw4w9WgXcQ', 'abcdefghijk', 'aqz-KE-bpKQ'].map((videoId, index) => ({ id: index + 1, videoId, sortOrder: index, addedBy: index === 1 ? other : me, createdAt: '2026-11-08T00:00:00Z' }));
  let enabled = mode !== 'off';
  let auto = { roomId: 1, autoPlaybackEnabled: !['paused', 'off'].includes(mode), stopReason: mode === 'paused' ? 'OWNER_OFFLINE' : 'NONE', status: ['empty', 'off'].includes(mode) ? 'STOPPED' : mode === 'paused' ? 'PAUSED' : 'PLAYING', playbackItemId: ['empty', 'off'].includes(mode) ? null : 1, videoId: ['empty', 'off'].includes(mode) ? null : items[0].videoId, currentPositionMs: ['empty', 'off'].includes(mode) ? 0 : 12000, revision: 8, autoPlaybackRevision: 3, serverTime: new Date().toISOString() };
  if (mode === 'empty') items = [];
  const requests = [];
  let conflict = false;
  await page.route('**/api/study-rooms/1**', async route => {
    const req = route.request(), path = new URL(req.url()).pathname;
    const reply = (body, status = 200) => route.fulfill({ status, contentType: 'application/json', body: JSON.stringify(body) });
    if (path === '/api/study-rooms/1') return reply({ id: 1, ownerId: role === 'owner' ? me : other, name: '함께 집중하는 스터디룸', description: '오늘도 각자의 목표를 향해 함께 공부해요.', memberCount: 2, capacity: 5, status: 'ACTIVE', visibility: 'PUBLIC', createdAt: '2026-11-08T00:00:00Z' });
    if (path.endsWith('/members')) return reply({ roomId: 1, members: [{ memberId: me, name: '나', profileImage: null }, { memberId: other, name: '함께 공부하는 회원', profileImage: null }] });
    if (path.includes('/auto-playback')) {
      if (req.method() === 'POST') {
        requests.push({ path, headers: req.headers() });
        assert.equal(req.headers()['x-playback-revision'], String(auto.revision));
        assert.equal(req.headers()['x-auto-playback-revision'], String(auto.autoPlaybackRevision));
        if (conflict) return reply({ detail: 'State changed' }, 409);
        const action = path.split('/').at(-1);
        if (action === 'stop') auto = { ...auto, autoPlaybackEnabled: false, status: 'PAUSED', stopReason: 'MANUAL' };
        if (action === 'start') auto = { ...auto, autoPlaybackEnabled: true, status: 'PLAYING', stopReason: 'NONE' };
        if (action === 'skip') { items = items.filter(i => i.id !== auto.playbackItemId); auto = { ...auto, playbackItemId: items[0].id, videoId: items[0].videoId }; }
        auto.revision++; auto.autoPlaybackRevision++;
      }
      return reply({ ...auto, serverTime: new Date().toISOString() });
    }
    if (path.endsWith('/playback')) return reply({ roomId: 1, status: auto.status, videoId: auto.videoId, revision: auto.revision, basePositionMs: auto.currentPositionMs, currentPositionMs: auto.currentPositionMs, anchorAt: auto.status === 'PLAYING' ? new Date().toISOString() : null, serverTime: new Date().toISOString() });
    if (path.endsWith('/watch-settings')) { enabled = req.postDataJSON().enabled; return reply({ roomId: 1, watchEnabled: enabled }); }
    if (path.includes('/playlist')) {
      if (req.method() === 'POST') {
        const videoId = new URL(req.postDataJSON().url).searchParams.get('v');
        const item = { id: 4, videoId, sortOrder: Math.max(-1, ...items.map(item => item.sortOrder)) + 1, addedBy: me, createdAt: new Date().toISOString() };
        items.push(item); return reply(item, 201);
      }
      if (req.method() === 'DELETE') {
        const id = Number(path.split('/').at(-1)); assert.notEqual(id, auto.playbackItemId);
        items = items.filter(i => i.id !== id); return route.fulfill({ status: 204 });
      }
      if (req.method() === 'PATCH') {
        const ids = req.postDataJSON().itemIds;
        assert.deepEqual([...ids].sort(), items.map(i => i.id).sort());
        assert.equal(ids.indexOf(auto.playbackItemId), items.findIndex(i => i.id === auto.playbackItemId));
        items = ids.map((id, sortOrder) => ({ ...items.find(i => i.id === id), sortOrder }));
      }
      return reply({ roomId: 1, watchEnabled: enabled, items });
    }
    return route.continue();
  });
  try {
    await page.goto(`http://127.0.0.1:${port}/study-rooms/1`);
    await page.getByText('● 연결됨', { exact: true }).waitFor({ timeout: 30000 });
    const queue = page.getByRole('region', { name: 'YouTube 공동 재생목록' });
    const player = page.getByRole('region', { name: '같이보기 재생 상태' });
    await queue.locator('li').first().waitFor({ state: mode === 'empty' ? 'hidden' : 'visible' });
    if (role === 'member') {
      assert.equal(await player.getByRole('group', { name: '방장 자동재생 제어' }).count(), 0);
      assert.equal(await queue.getByRole('button', { name: /이동/ }).count(), 0);
      if (mode === 'playing') assert.equal(await queue.getByRole('button', { name: '삭제', exact: true }).count(), 1);
    }
    if (mode === 'playing' || mode === 'paused') assert.equal(await queue.locator('li').first().getByRole('button', { name: '삭제', exact: true }).count(), 0);
    if (version === 'after') {
      await page.getByRole('heading', { name: '현재 영상', exact: true }).waitFor();
      assert.equal(await player.getByText(/서버 확인 시각|등록된 영상은 서버가 FIFO/).count(), 0);
      assert.equal(await page.locator('body').evaluate(el => el.scrollWidth > innerWidth), false, `${role} ${width} overflow`);
      if (mode === 'off') assert.equal(await queue.getByRole('button', { name: '신청', exact: true }).isDisabled(), true);
      if (mode === 'paused') await player.getByText('방장 부재', { exact: true }).waitFor();
      if (mode === 'empty') { await player.getByText('신청 대기 중', { exact: true }).waitFor(); assert.equal(await player.getByRole('button', { name: '자동재생 시작', exact: true }).count(), 0); }
    }
    await page.screenshot({ path: resolve(output, `${version}-${role}-${width}-${mode}.png`), fullPage: true });
    if (width === 1440) await player.screenshot({ path: resolve(output, `${version}-${role}-player.png`) });
    if (actions) {
      await queue.getByRole('button', { name: 'aqz-KE-bpKQ 위로 이동', exact: true }).click();
      await queue.locator('li').nth(1).getByRole('link', { name: /aqz-KE-bpKQ/ }).waitFor();
      assert.deepEqual(items.map(item => item.id), [1, 3, 2]);
      await player.getByRole('button', { name: '자동재생 중지', exact: true }).click();
      await player.getByRole('button', { name: '이어서 재생', exact: true }).click();
      await player.getByRole('button', { name: '건너뛰기', exact: true }).click();
      assert.deepEqual(requests.map(r => r.path.split('/').at(-1)), ['stop', 'start', 'skip']);
      conflict = true;
      await player.getByRole('button', { name: '자동재생 중지', exact: true }).click();
      await player.getByRole('alert').filter({ hasText: /revision|변경/ }).waitFor();
      await page.waitForTimeout(400);
      assert.equal(requests.length, 4, '409 must not replay POST');
      await page.screenshot({ path: resolve(output, 'after-owner-conflict.png'), fullPage: true });
      const remove = queue.getByRole('button', { name: '삭제', exact: true }).first();
      await remove.click();
      await page.getByRole('dialog').getByRole('button', { name: '취소', exact: true }).click();
      assert.equal(await remove.evaluate(el => el === document.activeElement), true, 'dialog restores focus');
      await remove.click();
      await page.getByRole('dialog').getByRole('button', { name: '삭제', exact: true }).click();
      await page.getByRole('dialog').waitFor({ state: 'hidden' });
      assert.deepEqual(items.map(item => item.id), [3]);
      await queue.getByRole('textbox', { name: 'YouTube 영상 URL' }).fill('https://www.youtube.com/watch?v=abcdefghijk');
      await queue.getByRole('button', { name: '신청', exact: true }).click();
      await queue.getByRole('link', { name: /abcdefghijk/ }).waitFor();
      assert.equal(items.length, 2);
      const help = page.getByText('대기열 안내', { exact: true });
      await help.focus(); await page.keyboard.press('Enter');
      assert.equal(await help.evaluate(el => el.parentElement.open), true, 'keyboard disclosure');
      await page.getByRole('textbox', { name: '메시지', exact: true }).fill('UI 회귀 확인');
      await page.getByRole('button', { name: '전송', exact: true }).click();
      await page.getByRole('log').getByText('UI 회귀 확인', { exact: true }).waitFor();
      await page.getByRole('button', { name: '채팅 접기', exact: true }).click();
      await page.evaluate(() => window.__qaSockets.forEach(socket => socket.close()));
      await page.getByText('연결이 끊겼어요. 채팅을 열어 다시 연결해 주세요.', { exact: true }).waitFor();
      await page.screenshot({ path: resolve(output, 'after-collapsed-disconnected.png'), fullPage: true });
    }
    assert.deepEqual(errors, []);
    results.push({ version, role, width, mode, actions, passed: true });
  } catch (error) {
    await page.screenshot({ path: resolve(output, 'failure.png'), fullPage: true });
    await writeFile(resolve(output, 'failure.txt'), `${error.stack}\n${await page.locator('body').innerText()}`);
    throw error;
  } finally { await context.close(); }
}
try {
  await serve(4186, resolve(output, 'before/dist'));
  await serve(4187, resolve(import.meta.dirname, '../dist'));
  for (const version of ['before', 'after']) for (const role of ['owner', 'member']) for (const width of [1440, 390]) {
    await scenario(version === 'before' ? 4186 : 4187, version, role, width, 'playing', version === 'after' && role === 'owner' && width === 1440);
  }
  for (const mode of ['empty', 'off', 'paused']) await scenario(4187, 'after', 'owner', 390, mode);
  await scenario(4187, 'after', 'member', 320);
  await scenario(4187, 'after', 'owner', 900);
  console.log(JSON.stringify(results, null, 2));
} finally {
  await writeFile(resolve(output, 'browser-results.json'), JSON.stringify(results, null, 2));
  await browser.close();
  for (const child of servers) child.kill();
}
