let bootstrap: Promise<void> | undefined;

function readCookie(): string | undefined {
  if (typeof document === "undefined") return undefined;
  const value = document.cookie.split(";").map(part => part.trim()).find(part => part.startsWith("XSRF-TOKEN="))?.slice(11);
  if (!value) return undefined;
  try { return decodeURIComponent(value) || undefined; } catch { return undefined; }
}

export function csrfToken(): string {
  const token = readCookie();
  if (!token) throw new Error("보안 토큰을 확인하지 못했습니다. 새로고침 후 다시 시도해 주세요.");
  return token;
}

// A cancelled caller stops waiting, but cannot cancel another caller's bootstrap.
function waitForBootstrap(pending: Promise<void>, signal?: AbortSignal | null): Promise<void> {
  if (!signal) return pending;
  signal.throwIfAborted();
  return new Promise((resolve, reject) => {
    const abort = () => { cleanup(); reject(signal.reason); };
    const cleanup = () => signal.removeEventListener("abort", abort);
    signal.addEventListener("abort", abort, { once: true });
    pending.then(() => { cleanup(); resolve(); }, error => { cleanup(); reject(error); });
  });
}

export async function ensureCsrf(signal?: AbortSignal | null): Promise<void> {
  signal?.throwIfAborted();
  if (readCookie()) return;
  if (!bootstrap) {
    bootstrap = (async () => {
      const response = await fetch("/api/csrf", {
        method: "GET", mode: "same-origin", credentials: "include", cache: "no-store", redirect: "error",
      });
      if (response.status !== 204 || response.redirected) throw new Error("보안 토큰 초기화에 실패했습니다. 다시 시도해 주세요.");
      csrfToken();
    })().finally(() => { bootstrap = undefined; });
  }
  await waitForBootstrap(bootstrap, signal);
  signal?.throwIfAborted();
  // Cookie deletion/rotation during the shared request must not reuse an old value.
  csrfToken();
}
