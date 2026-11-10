import { apiFetch } from "./api.ts";
// Matches Java StudyRoomResponse and the deployed Spring Page serialization.
export type StudyRoom = {
  id: number; ownerId: string; name: string; description: string | null;
  capacity: number; memberCount: number; status: "ACTIVE" | "CLOSED"; createdAt: string;
  visibility?: RoomVisibility; passwordRequired?: boolean;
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
export type RoomVisibility = "PUBLIC" | "PRIVATE";
export type RoomVisibilityInput = { visibility: "PUBLIC" } | { visibility: "PRIVATE"; password: string };
export type RoomCreateInput = RoomInput & { visibility?: RoomVisibility; password?: string };
export function privateRoomPasswordError(password: string): string | null {
  if (!password.trim()) return "비공개방 비밀번호를 입력해 주세요. 공백만 사용할 수 없습니다.";
  if (Array.from(password).length < 8) return "비밀번호는 최소 8자여야 합니다. (유니코드 문자 기준)";
  if (new TextEncoder().encode(password).length > 72) return "비밀번호는 UTF-8 기준 72바이트 이하여야 합니다.";
  return null;
}
export function isPrivateRoom(room: Pick<StudyRoom, "visibility">): boolean {
  return room.visibility === "PRIVATE";
}
export function isRoomAvailable(room: StudyRoom): boolean {
  return room.status === "ACTIVE" && room.memberCount < room.capacity;
}
export function requiresRoomPassword(room: Pick<StudyRoom, "visibility" | "passwordRequired">): boolean {
  return isPrivateRoom(room) || room.passwordRequired === true;
}
export const rooms = {
  changeVisibility: (id: number, input: RoomVisibilityInput) => apiFetch<StudyRoom>(`/study-rooms/${id}/visibility`, {
    method: "PATCH", body: JSON.stringify(input.visibility === "PUBLIC" ? { visibility: "PUBLIC" } : { visibility: "PRIVATE", password: input.password }),
  }, 200),
  changePassword: (id: number, newPassword: string) => apiFetch<void>(`/study-rooms/${id}/password`, {
    method: "PATCH", body: JSON.stringify({ newPassword }),
  }, 204),
  list: async (page: number, signal?: AbortSignal) => normalizePage(await apiFetch<PageResponse>(`/study-rooms?page=${page}&size=20`, { signal })),
  get: (id: string, signal?: AbortSignal) => apiFetch<StudyRoom>(`/study-rooms/${id}`, { signal }),
  create: (input: RoomCreateInput) => {
    const { name, description, capacity, visibility, password } = input;
    return apiFetch<StudyRoom>("/study-rooms", { method: "POST", body: JSON.stringify({ name, description, capacity, visibility, ...(visibility === "PRIVATE" ? { password } : {}) }) }, 201);
  },
  update: (id: number, input: RoomInput) => apiFetch<StudyRoom>(`/study-rooms/${id}`, { method: "PATCH", body: JSON.stringify({ name: input.name, description: input.description }) }),
  join: (id: number, password?: string) => apiFetch<StudyRoom>(`/study-rooms/${id}/join`, { method: "POST", ...(password !== undefined ? { body: JSON.stringify({ password }) } : {}) }, 200),
  leave: (id: number) => apiFetch<void>(`/study-rooms/${id}/members/me`, { method: "DELETE" }, 204),
  close: (id: number) => apiFetch<void>(`/study-rooms/${id}`, { method: "DELETE" }, 204),
};

