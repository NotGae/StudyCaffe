import { csrfCookieFixture } from './csrf-fixture.mjs';
csrfCookieFixture();
import test from 'node:test';
import assert from 'node:assert/strict';
import { getAuth, getAuthStatus, logout, updateNickname, withdrawAccount } from '../src/services/auth.ts';
const member = { id: '6f9e676b-4f76-45d2-a72c-d7d44d86712e', name: 'Member' };
test('UUID session sends cookies and bypasses cache', async t => {
  t.mock.method(globalThis, 'fetch', async (url, options) => {
    assert.equal(url, '/api/me'); assert.equal(options.credentials, 'include'); assert.equal(options.cache, 'no-store');
    return Response.json(member);
  });
  assert.deepEqual(await getAuth(), { authStatus: 'authenticated', member });
});
test('only 401 means anonymous; malformed and server errors remain unavailable', async t => {
  const fetch = t.mock.method(globalThis, 'fetch');
  for (const [response, expected] of [[new Response(null, { status: 401 }), 'anonymous'], [new Response(null, { status: 500 }), 'unavailable'], [new Response('<html/>'), 'unavailable'], [Response.json({ id: 1 }), 'unavailable']]) {
    fetch.mock.mockImplementation(async () => response); assert.equal(await getAuthStatus(), expected);
  }
  fetch.mock.mockImplementation(async () => { throw new TypeError('offline'); });
  assert.equal(await getAuthStatus(), 'unavailable');
});
test('cancelled navigation propagates abort', async t => {
  const controller = new AbortController(); controller.abort();
  t.mock.method(globalThis, 'fetch', async () => { throw controller.signal.reason; });
  await assert.rejects(getAuthStatus(controller.signal), { name: 'AbortError' });
});
test('logout posts cookies, accepts empty 204, and verifies session termination', async t => {
  const calls = [];
  t.mock.method(globalThis, 'fetch', async (url, options) => {
    calls.push(url); assert.equal(options.credentials, 'include');
    if (url === '/api/logout') { assert.equal(options.method, 'POST'); return new Response(null, { status: 204 }); }
    return new Response(null, { status: 401 });
  });
  await logout(); assert.deepEqual(calls, ['/api/logout', '/api/me']);
});
test('logout rejects failure and a still-authenticated session', async t => {
  const fetch = t.mock.method(globalThis, 'fetch', async () => new Response(null, { status: 403 }));
  await assert.rejects(logout(), /403/);
  fetch.mock.mockImplementation(async url => url === '/api/logout' ? new Response(null, { status: 204 }) : Response.json(member));
  await assert.rejects(logout(), /세션 종료/);
});

test('logout does not report verified success when auth check is unavailable', async t => {
  const calls = [];

  t.mock.method(globalThis, 'fetch', async url => {
    calls.push(url);

    // 로그아웃 요청 자체는 성공
    if (url === '/api/logout') {
      return new Response(null, { status: 204 });
    }

    // 이후 인증 상태 확인이 서버 오류로 실패
    if (url === '/api/me') {
      return new Response(null, { status: 503 });
    }

    throw new Error('Unexpected request: ' + url);
  });

  await assert.rejects(
    logout(),
    /세션 종료를 확인하지 못했습니다/
  );

  assert.deepEqual(calls, [
    '/api/logout',
    '/api/me'
  ]);
});

test('updateNickname sends PATCH /api/me with CSRF token and returns updated member', async t => {
  const updated = { ...member, name: '새닉네임' };
  t.mock.method(globalThis, 'fetch', async (url, options) => {
    assert.equal(url, '/api/me');
    assert.equal(options.method, 'PATCH');
    assert.equal(options.credentials, 'include');
    assert.equal(options.headers.get('X-XSRF-TOKEN'), 'fixture-token');
    assert.deepEqual(JSON.parse(options.body), { name: '새닉네임' });
    return Response.json(updated);
  });
  assert.deepEqual(await updateNickname('새닉네임'), updated);
});

test('withdrawAccount sends DELETE /api/me with CSRF token and expects 204', async t => {
  t.mock.method(globalThis, 'fetch', async (url, options) => {
    assert.equal(url, '/api/me');
    assert.equal(options.method, 'DELETE');
    assert.equal(options.credentials, 'include');
    assert.equal(options.headers.get('X-XSRF-TOKEN'), 'fixture-token');
    return new Response(null, { status: 204 });
  });
  await withdrawAccount();
});
