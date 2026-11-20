
import test from 'node:test';
import assert from 'node:assert/strict';
import { createStudySessionSync } from '../src/features/study/studySessionSync.ts';

test('external changes invalidate history and statistics once', async () => {
  let refreshes = 0;
  let invalidations = 0;

  const sync = createStudySessionSync(
    () => true,
    () => { refreshes++; },
    () => { invalidations++; }
  );

  // 일반적인 상태 확인은 기록과 통계를 무효화하지 않는다.
  sync.sync();

  assert.equal(refreshes, 1);
  assert.equal(invalidations, 0);

  // 같은 이벤트 루프의 중복 알림은 한 번으로 합친다.
  sync.externalChanged();
  sync.externalChanged();

  await Promise.resolve();

  assert.equal(refreshes, 2);
  assert.equal(invalidations, 1);

  sync.dispose();
});

test('hidden tabs and pending mutations retain external changes', async () => {
  let visible = false;
  let locked = false;

  let refreshes = 0;
  let invalidations = 0;

  const sync = createStudySessionSync(
    () => visible && !locked,
    () => { refreshes++; },
    () => { invalidations++; }
  );

  // 숨겨진 탭에 알림 도착
  sync.externalChanged();
  await Promise.resolve();

  assert.equal(refreshes, 0);
  assert.equal(invalidations, 0);

  // 다시 화면을 열면 기록·통계를 갱신
  visible = true;
  sync.sync();

  assert.equal(refreshes, 1);
  assert.equal(invalidations, 1);

  // 변경 요청 처리 중 알림이 와도 보존
  locked = true;
  sync.externalChanged();
  await Promise.resolve();

  assert.equal(invalidations, 1);

  locked = false;
  sync.afterMutation();

  assert.equal(refreshes, 2);
  assert.equal(invalidations, 2);

  sync.dispose();
});

test('disposed sync handler never refreshes after queued notification', async () => {
  let refreshes = 0;

  const sync = createStudySessionSync(
    () => true,
    () => { refreshes++; },
    () => {}
  );

  sync.externalChanged();
  sync.dispose();

  await Promise.resolve();

  assert.equal(refreshes, 0);
});
