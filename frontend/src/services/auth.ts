import { apiFetch, ApiError } from "./api.ts";
import { ensureCsrf } from "./csrf.ts";

// Vite/nginx forwards these same-origin OAuth requests to the backend.
export const loginProviders = [
  {
    id: "google",
    label: "Google로 계속하기",
    icon: "G",
    url: "/oauth2/authorization/google",
  },
  {
    id: "naver",
    label: "네이버로 계속하기",
    icon: "N",
    url: "/oauth2/authorization/naver",
  },
] as const;
export type AuthStatus = "authenticated" | "anonymous" | "unavailable";
export type Member = { id: string; email: string; name: string; profileImage: string | null; provider: string };
export type AuthData = { authStatus: AuthStatus; member: Member | null };

export function isGuestMember(member: Member | null | undefined): boolean {
  return member?.provider === "GUEST";
}

export async function getAuth(signal?: AbortSignal): Promise<AuthData> {
  try {
    await ensureCsrf(signal);
    const response = await fetch("/api/me", {
      credentials: "include",
      cache: "no-store",
      signal,
    });
    if (response.status === 401) return { authStatus: "anonymous", member: null };
    if (!response.ok || response.redirected) return { authStatus: "unavailable", member: null };
    const member = await response.json();
    return typeof member?.id === "string" && member.id.length > 0
      ? { authStatus: "authenticated", member }
      : { authStatus: "unavailable", member: null };
  } catch (error) {
    if (signal?.aborted) throw error;
    return { authStatus: "unavailable", member: null };
  }
}

export async function getAuthStatus(signal?: AbortSignal): Promise<AuthStatus> {
  return (await getAuth(signal)).authStatus;
}

export async function logout(): Promise<void> {
  try {
    await apiFetch<void>("/logout", { method: "POST" }, 204);
  } catch (error) {
    if (error instanceof ApiError) throw new ApiError(error.status, error.code, `로그아웃에 실패했습니다 (${error.status}). ${error.message}`);
    throw error;
  }
  const auth = await getAuth();
  if (auth.authStatus !== "anonymous") throw new Error("세션 종료를 확인하지 못했습니다. 다시 확인해 주세요.");
}

export async function updateNickname(name: string): Promise<Member> {
  return apiFetch<Member>("/me", {
    method: "PATCH",
    body: JSON.stringify({ name }),
  });
}

export async function withdrawAccount(): Promise<void> {
  await apiFetch<void>("/me", { method: "DELETE" }, 204);
}
