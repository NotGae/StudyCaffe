import { csrfToken, ensureCsrf } from "./csrf.ts";

export class ApiError extends Error {
  status: number;
  code: string;
  constructor(status: number, code: string, message: string) {
    super(message);
    this.status = status;
    this.code = code;
  }
}
export async function apiFetch<T>(path: string, init: RequestInit = {}, expectedStatus?: number): Promise<T> {
  const headers = new Headers(init.headers);
  headers.set("Accept", "application/json");
  if (init.body) headers.set("Content-Type", "application/json");
  if (["POST", "PUT", "PATCH", "DELETE"].includes((init.method ?? "GET").toUpperCase())) {
    await ensureCsrf(init.signal);
    init.signal?.throwIfAborted();
    headers.set("X-XSRF-TOKEN", csrfToken());
  }
  const response = await fetch(`/api${path}`, { ...init, headers, credentials: "include", cache: "no-store", redirect: "error" });
  if (!response.ok) {
    let problem: { title?: string; detail?: string } = {};

    if (response.headers.get("content-type")?.includes("json")) {
      try {
        const body: unknown = await response.json();

        if (body !== null && typeof body === "object" && !Array.isArray(body)) {
          const fields = body as Record<string, unknown>;

          problem = {
            title: typeof fields.title === "string"
              ? fields.title
              : undefined,
            detail: typeof fields.detail === "string"
              ? fields.detail
              : undefined,
          };
        }
      } catch {
        // 잘못된 오류 본문이어도 실제 HTTP 상태는 유지한다.
      }
    }

    if (response.status === 401 && typeof window !== "undefined") window.dispatchEvent(new Event("auth-expired"));
    const messages: Record<number, string> = { 400: "입력값을 확인해 주세요.", 401: "로그인이 필요하거나 세션이 만료되었습니다.", 403: "이 작업을 수행할 권한이 없습니다.", 404: "요청한 정보를 찾을 수 없습니다.", 409: "현재 상태에서는 이 작업을 수행할 수 없습니다." };
    const csrfFailure = response.status === 403 && problem.title === "CSRF_INVALID";
    throw new ApiError(response.status, problem.title ?? "", csrfFailure
      ? "보안 토큰이 만료되었거나 올바르지 않습니다. 새로고침 후 다시 시도해 주세요."
      : problem.detail ?? messages[response.status] ?? `요청 실패 (${response.status})`);
  }
  if (expectedStatus !== undefined && response.status !== expectedStatus) throw new Error(`서버 처리 결과를 확인하지 못했습니다 (${response.status}). 상태를 다시 확인해 주세요.`);
  if (response.status === 204) return undefined as T;
  if (!response.headers.get("content-type")?.includes("json")) throw new Error("서버 응답 형식을 확인할 수 없습니다.");
  return response.json();
}


