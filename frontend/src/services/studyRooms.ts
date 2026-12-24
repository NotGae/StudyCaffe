import { readPageMetadata } from "./pageMetadata.ts";
import type { PaginatedResponse } from "./pageMetadata.ts";
import { apiFetch } from "./api.ts";
// Matches Java StudyRoomResponse and the deployed Spring Page serialization.
export const ROOM_CATEGORIES = ["개발", "어학", "자격증", "취준", "독서", "밤샘"] as const;
export type StudyRoom = {
  id: number; ownerId: string; name: string; description: string | null;
  capacity: number; memberCount: number; status: "ACTIVE" | "CLOSED"; createdAt: string;
  visibility?: RoomVisibility; passwordRequired?: boolean;
  category?: string | null; notice?: string | null; allowGuests?: boolean;
};
export type RoomPage = { content: StudyRoom[]; totalElements: number; totalPages: number; number: number; first: boolean; last: boolean };
type PageResponse = PaginatedResponse<StudyRoom>;

export function normalizePage(response: PageResponse): RoomPage {
  const page = readPageMetadata(
    response,
    "스터디룸 페이지 응답을 확인할 수 없습니다."
  );

  return {
    ...page,
    first: page.number === 0,
    last: page.number + 1 >= page.totalPages,
  };
}
export type RoomInput = { name: string; description: string; capacity?: number; category?: string | null; notice?: string | null; allowGuests?: boolean };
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
    const { name, description, capacity, visibility, password, category, notice, allowGuests } = input;
    return apiFetch<StudyRoom>("/study-rooms", { method: "POST", body: JSON.stringify({ name, description, capacity, visibility, ...(category !== undefined ? { category: category?.trim() || null } : {}), ...(notice !== undefined ? { notice: notice?.trim() || null } : {}), ...(allowGuests !== undefined ? { allowGuests } : {}), ...(visibility === "PRIVATE" ? { password } : {}) }) }, 201);
  },
  update: (id: number, input: RoomInput) => apiFetch<StudyRoom>(`/study-rooms/${id}`, { method: "PATCH", body: JSON.stringify({ name: input.name, description: input.description, ...(input.category !== undefined ? { category: input.category?.trim() || null } : {}), ...(input.notice !== undefined ? { notice: input.notice?.trim() || null } : {}), ...(input.allowGuests !== undefined ? { allowGuests: input.allowGuests } : {}) }) }),
  join: (id: number, password?: string) => apiFetch<StudyRoom>(`/study-rooms/${id}/join`, { method: "POST", ...(password !== undefined ? { body: JSON.stringify({ password }) } : {}) }, 200),
  guestJoin: (id: number, nickname: string, password?: string) => apiFetch<StudyRoom>(`/study-rooms/${id}/guest-join`, { method: "POST", body: JSON.stringify({ nickname, ...(password !== undefined ? { password } : {}) }) }, 200),
  leave: (id: number) => apiFetch<void>(`/study-rooms/${id}/members/me`, { method: "DELETE" }, 204),
  close: (id: number) => apiFetch<void>(`/study-rooms/${id}`, { method: "DELETE" }, 204),
};

