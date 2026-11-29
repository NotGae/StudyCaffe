import { apiFetch } from "./api.ts";
export type StudyRange = "today" | "week" | "month";
export interface DailyStudyTimeResponse { date: string; studySeconds: number }
export interface StudySessionStatisticsResponse {
  startDate: string;
  endDate: string;
  totalStudySeconds: number;
  dailyStudyTimes: DailyStudyTimeResponse[];
}
export function fetchStudyStatistics(range: StudyRange, signal?: AbortSignal): Promise<StudySessionStatisticsResponse> {
  return apiFetch<StudySessionStatisticsResponse>(`/study-sessions/statistics/${range}`, { method: "GET", signal });
}
export function formatStudyDuration(seconds: number): string {
  const whole = Math.floor(Math.max(0, seconds));
  const hours = Math.floor(whole / 3600);
  const minutes = Math.floor(whole % 3600 / 60);
  if (whole > 0 && whole < 60) return "1분 미만";
  return hours > 0 ? `${hours}시간 ${minutes}분` : `${minutes}분`;
}

export interface StudyStreakSummary {
  currentStreak: number;
  longestStreak: number;
  activeDays: number;
}

export function computeStudyStreak(daily: DailyStudyTimeResponse[], todayDate?: string): StudyStreakSummary {
  const sorted = [...daily].sort((a, b) => a.date.localeCompare(b.date));
  let longest = 0;
  let run = 0;
  let activeDays = 0;
  for (const day of sorted) {
    if (day.studySeconds > 0) {
      activeDays++;
      run++;
      if (run > longest) longest = run;
    } else {
      run = 0;
    }
  }
  const upto = todayDate ? sorted.filter(d => d.date <= todayDate) : sorted;
  let end = upto.length - 1;
  // If today has 0 seconds so far, allow an ongoing streak through yesterday.
  if (end >= 1 && upto[end].studySeconds === 0 && upto[end - 1].studySeconds > 0) {
    end -= 1;
  }
  let current = 0;
  for (let i = end; i >= 0; i--) {
    if (upto[i].studySeconds > 0) current++;
    else break;
  }
  return { currentStreak: current, longestStreak: longest, activeDays };
}

export function heatmapLevel(studySeconds: number, goalSeconds: number): 0 | 1 | 2 | 3 | 4 {
  if (studySeconds <= 0) return 0;
  const target = Math.max(60, goalSeconds);
  const ratio = studySeconds / target;
  if (ratio >= 1) return 4;
  if (ratio >= 0.5) return 3;
  if (ratio >= 0.25) return 2;
  return 1;
}

export function dailyGoalProgress(todaySeconds: number, goalMinutes: number) {
  const goalSeconds = Math.max(60, Math.floor(goalMinutes) * 60);
  const safe = Math.max(0, Math.floor(todaySeconds));
  const percent = Math.min(100, Math.round((safe / goalSeconds) * 100));
  return {
    goalSeconds,
    percent,
    achieved: safe >= goalSeconds,
    remainingSeconds: Math.max(0, goalSeconds - safe),
  };
}
