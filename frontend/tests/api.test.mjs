import { csrfCookieFixture } from './csrf-fixture.mjs';
csrfCookieFixture();
import test from 'node:test';
import assert from 'node:assert/strict';
import { apiFetch, ApiError } from '../src/services/api.ts';
import { rooms } from '../src/services/studyRooms.ts';
test('empty 204 and non-JSON errors are handled safely', async t => {
  const fetch = t.mock.method(globalThis, 'fetch', async () => new Response(null, { status: 204 }));
  assert.equal(await rooms.leave(3), undefined);
  for (const status of [401, 403, 404, 409]) {
    fetch.mock.mockImplementation(async () => new Response('', { status }));
    await assert.rejects(apiFetch('/study-rooms'), err => err instanceof ApiError && err.status === status);
  }
});
test('ProblemDetail preserves business message', async t => {
  t.mock.method(globalThis, 'fetch', async () => Response.json({ title: 'ROOM_FULL', detail: '정원이 초과되었습니다.' }, { status: 409 }));
  await assert.rejects(rooms.join(3), err => err.code === 'ROOM_FULL' && err.message === '정원이 초과되었습니다.');
});
test('updates send only confirmed fields and cookies', async t => {
  t.mock.method(globalThis, 'fetch', async (url, init) => {
    assert.equal(url, '/api/study-rooms/3'); assert.equal(init.method, 'PATCH'); assert.equal(init.credentials, 'include');
    assert.deepEqual(JSON.parse(init.body), { name: 'Study', description: 'Together' }); return Response.json({ id: 3 });
  });
  await rooms.update(3, { name: 'Study', description: 'Together', capacity: 20 });
});
test('deployed nested page metadata and last page are normalized', async t => {
  t.mock.method(globalThis, 'fetch', async () => Response.json({ content: [], page: { number: 1, totalPages: 2, totalElements: 25, size: 20 } }));
  const page = await rooms.list(1);
  assert.equal(page.number, 1); assert.equal(page.totalElements, 25); assert.equal(page.first, false); assert.equal(page.last, true);
});

test('malformed JSON error bodies preserve HTTP status and ApiError', async t => {
  const cases = [
    { status: 400, body: null, message: '입력값을 확인해 주세요.' },
    { status: 401, body: [], message: '로그인이 필요하거나 세션이 만료되었습니다.' },
    { status: 403, body: 'invalid', message: '이 작업을 수행할 권한이 없습니다.' },
    { status: 409, body: null, message: '현재 상태에서는 이 작업을 수행할 수 없습니다.' },
    { status: 500, body: { title: 123, detail: {} }, message: '요청 실패 (500)' },
  ];

  const fetchMock = t.mock.method(globalThis, 'fetch', async () =>
    Response.json(null, { status: 409 })
  );

  for (const { status, body, message } of cases) {
    fetchMock.mock.mockImplementation(async () =>
      Response.json(body, { status })
    );

    await assert.rejects(
      apiFetch('/study-rooms'),
      error => {
        assert.ok(error instanceof ApiError);
        assert.equal(error.status, status);
        assert.equal(error.code, '');
        assert.equal(error.message, message);
        return true;
      }
    );
  }
});

test('CSRF error keeps its safe message with valid ProblemDetail', async t => {
  t.mock.method(globalThis, 'fetch', async () =>
    Response.json({
      title: 'CSRF_INVALID',
      detail: 'internal-sensitive-detail'
    }, { status: 403 })
  );

  await assert.rejects(
    apiFetch('/study-rooms'),
    error => {
      assert.ok(error instanceof ApiError);
      assert.equal(error.status, 403);
      assert.equal(error.code, 'CSRF_INVALID');
      assert.match(error.message, /새로고침/);
      assert.doesNotMatch(error.message, /internal-sensitive-detail/);
      return true;
    }
  );
});
