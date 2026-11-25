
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

const tick = async () => { for (let i=0;i<5;i++) await Promise.resolve(); };
const gate = () => { let resolve; const promise=new Promise(r=>resolve=r); return {promise,resolve}; };
test('in-flight changes and resume bursts collapse into a trailing read, including changes during trailing', async () => {
  const reads=[];let invalidations=0;
  const sync=createStudySessionSync(()=>true,()=>{const g=gate();reads.push(g);return g.promise;},()=>invalidations++);
  sync.externalChanged();await tick();
  for(let i=0;i<5;i++){sync.externalChanged();await tick();}
  sync.sync();sync.sync();sync.sync();
  assert.equal(reads.length,1);assert.equal(invalidations,1);
  reads[0].resolve();await tick();assert.equal(reads.length,2);assert.equal(invalidations,2);
  sync.externalChanged();await tick();assert.equal(reads.length,2);
  reads[1].resolve();await tick();assert.equal(reads.length,3);assert.equal(invalidations,3);
  reads[2].resolve();await tick();assert.equal(reads.length,3);sync.dispose();
});
test('hidden or locked completion retains trailing invalidation until allowed', async () => {
  let allowed=true;const reads=[];let invalidations=0;
  const sync=createStudySessionSync(()=>allowed,()=>{const g=gate();reads.push(g);return g.promise;},()=>invalidations++);
  sync.sync();allowed=false;sync.externalChanged();await tick();reads[0].resolve();await tick();
  assert.equal(reads.length,1);assert.equal(invalidations,0);
  allowed=true;sync.afterMutation();assert.equal(reads.length,2);assert.equal(invalidations,1);
  reads[1].resolve();await tick();sync.dispose();
});
test('disposed in-flight handler never starts its pending trailing read', async () => {
  const g=gate();let reads=0;
  const sync=createStudySessionSync(()=>true,()=>{reads++;return g.promise;},()=>{});
  sync.sync();sync.externalChanged();await tick();sync.dispose();g.resolve();await tick();assert.equal(reads,1);
});
test('rejected read releases the flight without losing a pending change', async () => {
  let reject;let reads=0;
  const sync=createStudySessionSync(()=>true,()=>{reads++;return reads===1?new Promise((_,r)=>reject=r):Promise.resolve();},()=>{});
  sync.sync();sync.externalChanged();await tick();reject(new Error('fixture'));await tick();assert.equal(reads,2);sync.dispose();
});

test('ordinary sync during mutation does not queue a redundant read', async () => {
  let locked=true;let reads=0;
  const sync=createStudySessionSync(()=>!locked,()=>{reads++;},()=>{});
  sync.sync();locked=false;sync.afterMutation();assert.equal(reads,0);
  sync.externalChanged();await tick();assert.equal(reads,1);sync.dispose();
});
