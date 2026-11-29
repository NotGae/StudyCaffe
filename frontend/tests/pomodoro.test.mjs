import test from 'node:test';
import assert from 'node:assert/strict';
import { pomodoroProgress } from '../src/features/study/pomodoro.ts';

test('pomodoroProgress returns null for free mode and computes focus/break cycles accurately', () => {
  assert.equal(pomodoroProgress(600, 'free'), null);

  assert.deepEqual(pomodoroProgress(0, '25-5'), { phase: 'focus', remainingSec: 1500, completedSets: 0 });
  assert.deepEqual(pomodoroProgress(1499, '25-5'), { phase: 'focus', remainingSec: 1, completedSets: 0 });
  assert.deepEqual(pomodoroProgress(1500, '25-5'), { phase: 'break', remainingSec: 300, completedSets: 1 });
  assert.deepEqual(pomodoroProgress(1800, '25-5'), { phase: 'focus', remainingSec: 1500, completedSets: 1 });

  assert.deepEqual(pomodoroProgress(2999, '50-10'), { phase: 'focus', remainingSec: 1, completedSets: 0 });
  assert.deepEqual(pomodoroProgress(3000, '50-10'), { phase: 'break', remainingSec: 600, completedSets: 1 });
});
