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
