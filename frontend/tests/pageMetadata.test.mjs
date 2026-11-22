
import test from "node:test";
import assert from "node:assert/strict";

import { readPageMetadata } from "../src/services/pageMetadata.ts";
import { normalizePage } from "../src/services/studyRooms.ts";
import { sessionPage } from "../src/services/studySessions.ts";

test("nested and flat metadata are supported", () => {
  const metadata = {
    number: 1,
    totalPages: 3,
    totalElements: 41,
  };

  const expected = { content: [], ...metadata };

  assert.deepEqual(
    readPageMetadata({ content: [], page: metadata }, "invalid"),
    expected
  );

  assert.deepEqual(
    readPageMetadata(expected, "invalid"),
    expected
  );
});

test("nested metadata takes precedence", () => {
  const response = {
    content: [],
    number: 99,
    totalPages: 99,
    totalElements: 99,
    page: {
      number: 1,
      totalPages: 3,
      totalElements: 41,
    },
  };

  assert.equal(sessionPage(response).number, 1);
  assert.equal(normalizePage(response).totalPages, 3);
});

test("invalid metadata preserves domain error messages", () => {
  assert.throws(
    () => sessionPage({ content: [] }),
    /공부 기록 응답 형식/
  );

  assert.throws(
    () => normalizePage({ content: [] }),
    /스터디룸 페이지 응답/
  );
});

test("room pagination flags remain unchanged", () => {
  const first = normalizePage({
    content: [],
    page: { number: 0, totalPages: 3, totalElements: 41 },
  });

  const last = normalizePage({
    content: [],
    page: { number: 2, totalPages: 3, totalElements: 41 },
  });

  assert.equal(first.first, true);
  assert.equal(first.last, false);
  assert.equal(last.first, false);
  assert.equal(last.last, true);
});
