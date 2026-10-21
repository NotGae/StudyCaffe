import { apiFetch } from "./api.ts";
// Matches Java StudyRoomResponse and the deployed Spring Page serialization.
export type StudyRoom = {
  id: number; ownerId: string; name: string; description: string | null;
  capacity: number; memberCount: number; status: "ACTIVE" | "CLOSED"; createdAt: string;
};
export type RoomPage = { content: StudyRoom[]; totalElements: number; totalPages: number; number: number; first: boolean; last: boolean };
type PageMetadata = Pick<RoomPage, "totalElements" | "totalPages" | "number">;
type PageResponse = { content: StudyRoom[]; page?: PageMetadata } & Partial<PageMetadata>;
export function normalizePage(response: PageResponse): RoomPage {
  const metadata = response.page ?? response;
  if (!Array.isArray(response.content) || !Number.isInteger(metadata.number) || !Number.isInteger(metadata.totalPages) || !Number.isInteger(metadata.totalElements)) throw new Error("스터디룸 페이지 응답을 확인할 수 없습니다.");
  const { number, totalPages, totalElements } = metadata as PageMetadata;
  return { content: response.content, number, totalPages, totalElements, first: number === 0, last: number + 1 >= totalPages };
}
export type RoomInput = { name: string; description: string; capacity?: number };
export const rooms = {
  list: async (page: number, signal?: AbortSignal) => normalizePage(await apiFetch<PageResponse>(`/study-rooms?page=${page}&size=20`, { signal })),
  get: (id: string, signal?: AbortSignal) => apiFetch<StudyRoom>(`/study-rooms/${id}`, { signal }),
  create: (input: RoomInput) => apiFetch<StudyRoom>("/study-rooms", { method: "POST", body: JSON.stringify(input) }),
  update: (id: number, input: RoomInput) => apiFetch<StudyRoom>(`/study-rooms/${id}`, { method: "PATCH", body: JSON.stringify({ name: input.name, description: input.description }) }),
  join: (id: number) => apiFetch<StudyRoom>(`/study-rooms/${id}/join`, { method: "POST" }),
  leave: (id: number) => apiFetch<void>(`/study-rooms/${id}/members/me`, { method: "DELETE" }, 204),
  close: (id: number) => apiFetch<void>(`/study-rooms/${id}`, { method: "DELETE" }, 204),
};

