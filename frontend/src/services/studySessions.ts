import { apiFetch, ApiError } from "./api.ts";
export type StudySession = {
  id: number; roomId: number; memberId: string;
  status: "STUDYING" | "PAUSED" | "COMPLETED";
  startedAt: string; lastResumedAt: string | null; endedAt: string | null;
  accumulatedSeconds: number; currentStudySeconds: number;
};
export type SessionPage = { content: StudySession[]; number: number; totalElements: number; totalPages: number };
type PageResponse = { content: StudySession[]; page?: Omit<SessionPage, "content"> } & Partial<Omit<SessionPage, "content">>;
export function sessionPage(response: PageResponse): SessionPage {
  const page = response.page ?? response;
  if (!Array.isArray(response.content) || !Number.isInteger(page.number) || !Number.isInteger(page.totalPages) || !Number.isInteger(page.totalElements)) throw new Error("공부 기록 응답 형식을 확인할 수 없습니다.");
  return { content: response.content, number: page.number!, totalPages: page.totalPages!, totalElements: page.totalElements! };
}
export const sessions = {
  active: async (signal?: AbortSignal): Promise<StudySession | null> => {
    try { return await apiFetch<StudySession>("/study-sessions/me/active", { signal }); }
    catch (error) {
      if (error instanceof ApiError && error.status === 404 && error.code === "SESSION_NOT_FOUND") return null;
      throw error;
    }
  },
  history: async (page: number, signal?: AbortSignal) => sessionPage(await apiFetch<PageResponse>(`/study-sessions/me?page=${page}&size=20`, { signal })),
  start: (roomId: number) => apiFetch<StudySession>("/study-sessions", { method: "POST", body: JSON.stringify({ roomId }) }),
  pause: (id: number) => apiFetch<StudySession>(`/study-sessions/${id}/pause`, { method: "POST" }),
  resume: (id: number) => apiFetch<StudySession>(`/study-sessions/${id}/resume`, { method: "POST" }),
  finish: (id: number) => apiFetch<StudySession>(`/study-sessions/${id}/finish`, { method: "POST" }),
};
// Anchor the server duration to a monotonic client clock, never to client wall time.
export function studySeconds(session: StudySession, receivedAt: number, now: number): number {
  return Math.max(0, Math.floor(session.currentStudySeconds + (session.status === "STUDYING" ? Math.max(0, now - receivedAt) / 1000 : 0)));
}
export function formatDuration(seconds: number): string {
  const value = Math.max(0, Math.floor(seconds));
  return `${Math.floor(value / 3600)}시간 ${Math.floor(value % 3600 / 60)}분 ${value % 60}초`;
}
export function timerClock(seconds: number) {
  const n = Math.max(0, Math.floor(seconds));
  return `${String(Math.floor(n / 3600)).padStart(2, "0")}:${String(Math.floor(n % 3600 / 60)).padStart(2, "0")}:${String(n % 60).padStart(2, "0")}`;
}

