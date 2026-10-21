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

export async function getAuth(signal?: AbortSignal): Promise<AuthData> {
  try {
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
  const response = await fetch("/api/logout", { method: "POST", credentials: "include", redirect: "error" });
  if (response.status !== 204) throw new Error(`로그아웃에 실패했습니다 (${response.status}). 다시 시도해 주세요.`);
  const auth = await getAuth();
  if (auth.authStatus !== "anonymous") throw new Error("세션 종료를 확인하지 못했습니다. 다시 확인해 주세요.");
}
