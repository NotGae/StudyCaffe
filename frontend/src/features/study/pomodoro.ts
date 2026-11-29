export type PomodoroMode = "free" | "25-5" | "50-10";

export const POMODORO_PRESETS: Record<PomodoroMode, { label: string; focusSec: number; breakSec: number }> = {
  free: { label: "자유", focusSec: 0, breakSec: 0 },
  "25-5": { label: "25 / 5", focusSec: 25 * 60, breakSec: 5 * 60 },
  "50-10": { label: "50 / 10", focusSec: 50 * 60, breakSec: 10 * 60 },
};

export interface PomodoroState {
  phase: "focus" | "break";
  remainingSec: number;
  completedSets: number;
}

export function pomodoroProgress(elapsedSec: number, mode: PomodoroMode): PomodoroState | null {
  const preset = POMODORO_PRESETS[mode];
  if (!preset || preset.focusSec <= 0) return null;
  const safe = Math.max(0, Math.floor(elapsedSec));
  const cycleSec = preset.focusSec + preset.breakSec;
  const completedSets = Math.floor(safe / cycleSec);
  const inCycle = safe % cycleSec;
  if (inCycle < preset.focusSec) {
    return { phase: "focus", remainingSec: preset.focusSec - inCycle, completedSets };
  }
  return { phase: "break", remainingSec: cycleSec - inCycle, completedSets: completedSets + 1 };
}

export function playFocusChime() {
  try {
    const AudioCtx = window.AudioContext || (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext;
    if (!AudioCtx) return;
    const ctx = new AudioCtx();
    const now = ctx.currentTime;
    [523.25, 659.25].forEach((freq, i) => {
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = "sine";
      osc.frequency.setValueAtTime(freq, now + i * 0.18);
      gain.gain.setValueAtTime(0.001, now + i * 0.18);
      gain.gain.exponentialRampToValueAtTime(0.08, now + i * 0.18 + 0.04);
      gain.gain.exponentialRampToValueAtTime(0.0001, now + i * 0.18 + 0.45);
      osc.connect(gain);
      gain.connect(ctx.destination);
      osc.start(now + i * 0.18);
      osc.stop(now + i * 0.18 + 0.48);
    });
    window.setTimeout(() => { void ctx.close(); }, 1000);
  } catch {
    // Web Audio may be unavailable or blocked before user gesture.
  }
}
