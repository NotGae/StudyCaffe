import test from 'node:test';
import assert from 'node:assert/strict';
import { csrfCookieFixture } from './csrf-fixture.mjs';
import { ensureCsrf } from '../src/services/csrf.ts';
import { apiFetch, ApiError } from '../src/services/api.ts';
import { getAuth, logout } from '../src/services/auth.ts';
csrfCookieFixture();
const member = { id: 'fixture-member' };
const deferred = () => { let resolve; const promise = new Promise(r => { resolve = r; }); return { promise, resolve }; };

test('concurrent first mutations share bootstrap and preserve headers, body and signal', async t => {
  document.cookie = '';
  const gate = deferred();
  let bootstraps = 0; let mutations = 0;
  const signal = new AbortController().signal;
  t.mock.method(globalThis, 'fetch', async (url, init) => {
    if (url === '/api/csrf') {
      bootstraps++;
      assert.equal(init.credentials, 'include'); assert.equal(init.cache, 'no-store');
      assert.equal(init.mode, 'same-origin'); assert.equal(init.redirect, 'error');
      await gate.promise; document.cookie = 'other=x; XSRF-TOKEN=new%2Dtoken';
      return new Response(null, { status: 204 });
    }
    mutations++;
    assert.equal(init.headers.get('X-XSRF-TOKEN'), 'new-token');
    assert.equal(init.headers.get('X-Playback-Revision'), '7');
    assert.equal(init.headers.get('X-Auto-Playback-Revision'), '9');
    assert.equal(init.headers.get('Content-Type'), 'application/json');
    assert.equal(init.body, '{"value":1}'); assert.equal(init.signal, signal);
    assert.equal(init.credentials, 'include'); assert.equal(init.cache, 'no-store');
    return new Response(null, { status: 204 });
  });
  const requests = ['POST', 'PUT', 'PATCH', 'DELETE'].map(method => apiFetch('/probe', {
    method, signal, body: '{"value":1}', headers: new Headers({ 'X-Playback-Revision': '7', 'X-Auto-Playback-Revision': '9' }),
  }));
  assert.equal(bootstraps, 1); assert.equal(mutations, 0);
  gate.resolve(); await Promise.all(requests); assert.equal(mutations, 4);
});

test('GET and HEAD require neither bootstrap nor CSRF headers', async t => {
  document.cookie = '';
  t.mock.method(globalThis, 'fetch', async (url, init) => {
    assert.equal(url, '/api/probe'); assert.equal(init.headers.has('X-XSRF-TOKEN'), false);
    return new Response(null, { status: 204 });
  });
  await apiFetch('/probe'); await apiFetch('/probe', { method: 'HEAD' });
});

test('bootstrap failures and missing or malformed cookies block mutations and allow later initialization', async t => {
  document.cookie = '';
  const fetch = t.mock.method(globalThis, 'fetch', async url => {
    assert.equal(url, '/api/csrf'); return new Response(null, { status: 500 });
  });
  await assert.rejects(apiFetch('/probe', { method: 'POST' }), /초기화/);
  fetch.mock.mockImplementation(async url => {
    assert.equal(url, '/api/csrf'); return new Response(null, { status: 204 });
  });
  await assert.rejects(apiFetch('/probe', { method: 'POST' }), /토큰/);
  fetch.mock.mockImplementation(async url => {
    assert.equal(url, '/api/csrf'); document.cookie = 'XSRF-TOKEN=%broken'; return new Response(null, { status: 204 });
  });
  await assert.rejects(apiFetch('/probe', { method: 'POST' }), /토큰/);
  fetch.mock.mockImplementation(async url => {
    assert.equal(url, '/api/csrf'); document.cookie = 'XSRF-TOKEN=recovered'; return new Response(null, { status: 204 });
  });
  await ensureCsrf();
});

test('aborting one waiter does not cancel shared bootstrap or send its mutation', async t => {
  document.cookie = '';
  const gate = deferred(); const controller = new AbortController(); let writes = 0;
  t.mock.method(globalThis, 'fetch', async (url, init) => {
    if (url === '/api/csrf') {
      assert.equal(init.signal, undefined); await gate.promise;
      document.cookie = 'XSRF-TOKEN=shared'; return new Response(null, { status: 204 });
    }
    writes++; return new Response(null, { status: 204 });
  });
  const cancelled = apiFetch('/probe', { method: 'POST', signal: controller.signal });
  const survivor = apiFetch('/probe', { method: 'POST' });
  controller.abort(); await assert.rejects(cancelled, { name: 'AbortError' });
  gate.resolve(); await survivor; assert.equal(writes, 1);
});

test('pre-aborted requests never bootstrap or mutate', async t => {
  document.cookie = ''; const controller = new AbortController(); controller.abort();
  const fetch = t.mock.method(globalThis, 'fetch');
  await assert.rejects(apiFetch('/probe', { method: 'POST', signal: controller.signal }), { name: 'AbortError' });
  assert.equal(fetch.mock.callCount(), 0);
});

test('cookie changes and deletion never reuse a cached token', async t => {
  const sent = []; let bootstraps = 0;
  t.mock.method(globalThis, 'fetch', async (url, init) => {
    if (url === '/api/csrf') { bootstraps++; document.cookie = 'XSRF-TOKEN=third'; }
    else sent.push(init.headers.get('X-XSRF-TOKEN'));
    return new Response(null, { status: 204 });
  });
  await apiFetch('/probe', { method: 'POST' });
  document.cookie = 'XSRF-TOKEN=second'; await apiFetch('/probe', { method: 'POST' });
  document.cookie = ''; await apiFetch('/probe', { method: 'POST' });
  assert.deepEqual(sent, ['fixture-token', 'second', 'third']); assert.equal(bootstraps, 1);
});

test('401, CSRF failure and business 403 stay distinct without mutation retries', async t => {
  const events = []; const previous = Object.getOwnPropertyDescriptor(globalThis, 'window');
  Object.defineProperty(globalThis, 'window', { configurable: true, value: { dispatchEvent: event => events.push(event.type) } });
  t.after(() => { if (previous) Object.defineProperty(globalThis, 'window', previous); else delete globalThis.window; });
  const fetch = t.mock.method(globalThis, 'fetch');
  for (const [status, code] of [[401, ''], [403, 'CSRF_INVALID'], [403, 'ROOM_OWNER_ONLY']]) {
    fetch.mock.mockImplementation(async () => Response.json({ title: code, detail: 'fixture detail' }, { status }));
    const before = fetch.mock.callCount();
    await assert.rejects(apiFetch('/probe', { method: 'POST' }), error => error instanceof ApiError && error.status === status && error.code === code);
    assert.equal(fetch.mock.callCount(), before + 1);
  }
  assert.deepEqual(events, ['auth-expired']);
});

test('OAuth-return initialization, logout and subsequent initialization use current cookies', async t => {
  document.cookie = ''; let bootstraps = 0; let loggedIn = true;
  t.mock.method(globalThis, 'fetch', async (url, init) => {
    if (url === '/api/csrf') { document.cookie = `XSRF-TOKEN=generation-${++bootstraps}`; return new Response(null, { status: 204 }); }
    if (url === '/api/logout') {
      assert.equal(init.headers.get('X-XSRF-TOKEN'), 'generation-1');
      loggedIn = false; document.cookie = ''; return new Response(null, { status: 204 });
    }
    assert.equal(url, '/api/me'); return loggedIn ? Response.json(member) : new Response(null, { status: 401 });
  });
  assert.equal((await getAuth()).authStatus, 'authenticated'); await logout();
  assert.equal(bootstraps, 2);
  loggedIn = true; document.cookie = ''; // provider login cleared the previous CSRF cookie
  assert.equal((await getAuth()).authStatus, 'authenticated'); assert.equal(bootstraps, 3);
});

test('bootstrap failure is unavailable, not anonymous, and blocks logout', async t => {
  document.cookie = '';
  t.mock.method(globalThis, 'fetch', async url => { assert.equal(url, '/api/csrf'); throw new TypeError('offline'); });
  assert.equal((await getAuth()).authStatus, 'unavailable'); await assert.rejects(logout(), /offline/);
});

test('caller supplied CSRF header cannot override current cookie', async t => {
  // 현재 브라우저 쿠키에 저장된 토큰
  document.cookie = 'XSRF-TOKEN=trusted%2Dtoken';

  let requestCount = 0;

  t.mock.method(globalThis, 'fetch', async (url, init) => {
    requestCount++;

    assert.equal(url, '/api/probe');
    assert.equal(init.method, 'POST');

    // 호출자가 전달한 forged-token이 아닌
    // 실제 쿠키에서 읽은 값이어야 한다.
    assert.equal(
      init.headers.get('X-XSRF-TOKEN'),
      'trusted-token'
    );

    // 다른 revision 헤더는 그대로 유지한다.
    assert.equal(
      init.headers.get('X-Playback-Revision'),
      '7'
    );

    assert.equal(init.credentials, 'include');

    return new Response(null, { status: 204 });
  });

  await apiFetch('/probe', {
    method: 'POST',
    headers: {
      'X-XSRF-TOKEN': 'forged-token',
      'X-Playback-Revision': '7'
    }
  }, 204);

  // 불필요한 토큰 초기화나 중복 요청이 없어야 한다.
  assert.equal(requestCount, 1);
});

test('CSRF failure never auto-retries and explicit retry uses rotated cookie', async t => {
  document.cookie = 'XSRF-TOKEN=expired-token';

  const sentTokens = [];

  t.mock.method(globalThis, 'fetch', async (url, init) => {
    assert.equal(url, '/api/probe');

    sentTokens.push(
      init.headers.get('X-XSRF-TOKEN')
    );

    if (sentTokens.length === 1) {
      return Response.json({
        title: 'CSRF_INVALID',
        detail: 'server-sensitive-detail'
      }, { status: 403 });
    }

    return new Response(null, { status: 204 });
  });

  // 첫 번째 변경 요청은 CSRF 오류로 실패
  await assert.rejects(
    apiFetch('/probe', { method: 'POST' }),
    error => {
      assert.ok(error instanceof ApiError);
      assert.equal(error.status, 403);
      assert.equal(error.code, 'CSRF_INVALID');

      assert.match(error.message, /새로고침/);

      // 서버가 전달한 불필요한 상세 정보를
      // 사용자 오류 메시지에 노출하지 않는다.
      assert.doesNotMatch(
        error.message,
        /server-sensitive-detail/
      );

      return true;
    }
  );

  // 자동 재전송은 없어야 한다.
  assert.deepEqual(sentTokens, ['expired-token']);

  // 새로운 쿠키가 설정된 상황을 모의
  document.cookie = 'XSRF-TOKEN=fresh-token';

  // 사용자가 별도로 요청을 다시 실행하는 상황
  await apiFetch(
    '/probe',
    { method: 'POST' },
    204
  );

  assert.deepEqual(sentTokens, [
    'expired-token',
    'fresh-token'
  ]);
});
