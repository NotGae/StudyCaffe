import { getAuth } from "./auth.ts";
import type { AuthData } from "./auth.ts";
import { ApiError } from "./api.ts";

export type MyStudyRoomResponse = { roomId: number | null };
export type Membership =
  | { status: "ready"; roomId: number | null }
  | { status: "unavailable" | "unauthorized" | "unchecked" };
export type RootData = AuthData & { membership: Membership };

export async function fetchMyStudyRoom(signal?: AbortSignal): Promise<MyStudyRoomResponse> {
  // The root loader handles 401 itself, avoiding an auth-expired revalidation loop.
  const response = await fetch("/api/study-rooms/members/me", {
    method: "GET", credentials: "include", cache: "no-store", redirect: "error", signal,
  });
  if (response.status === 401) throw new ApiError(401, "AUTH_REQUIRED", "다시 로그인해 주세요.");
  if (response.status !== 200 || response.redirected) throw new Error("소속 방을 확인하지 못했습니다.");
  const data = await response.json();
  if (data && (data.roomId === null || (Number.isSafeInteger(data.roomId) && data.roomId > 0))) {
    return { roomId: data.roomId };
  }
  throw new Error("소속 방 응답 형식이 올바르지 않습니다.");
}

export async function loadRootData(signal?: AbortSignal): Promise<RootData> {
  const auth = await getAuth(signal);
  if (auth.authStatus !== "authenticated") return { ...auth, membership: { status: "unchecked" } };
  try {
    const { roomId } = await fetchMyStudyRoom(signal);
    return { ...auth, membership: { status: "ready", roomId } };
  } catch (error) {
    if (signal?.aborted) throw error;
    if (error instanceof ApiError && error.status === 401) {
      return { authStatus: "anonymous", member: null, membership: { status: "unauthorized" } };
    }
    return { ...auth, membership: { status: "unavailable" } };
  }
}
