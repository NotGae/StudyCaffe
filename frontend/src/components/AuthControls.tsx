import { useState } from "react";
import { Link, useRouteLoaderData, useRevalidator } from "react-router-dom";
import { isGuestMember, logout } from "../services/auth";
import type { AuthData } from "../services/auth";
export function AuthControls() {
  const { authStatus, member } = useRouteLoaderData("root") as AuthData;
  const guest = isGuestMember(member);
  const revalidator = useRevalidator();
  const [pending, setPending] = useState(false);
  const [error, setError] = useState("");
  async function signOut() {
    setPending(true);
    setError("");
    try {
      window.dispatchEvent(new Event("chat-disconnect"));
      await logout();
      window.location.replace("/");
    } catch (err) {
      setError(err instanceof Error ? err.message : "로그아웃 요청에 실패했습니다. 다시 시도해 주세요.");
      setPending(false);
    }
  }
  return <div className="d-flex flex-wrap align-items-center gap-2">
    {revalidator.state === "loading" ? <span role="status">인증 확인 중…</span> : authStatus === "authenticated"
      ? guest
        ? <><span className="badge text-bg-info">게스트</span><button className="btn btn-sm btn-outline-primary" disabled={pending} onClick={() => void signOut()}>{pending ? "종료 중…" : "게스트 종료"}</button></>
        : <><Link className="btn btn-sm btn-outline-secondary" to="/profile">프로필 설정</Link><button className="btn btn-sm btn-outline-primary" disabled={pending} onClick={() => void signOut()}>{pending ? "로그아웃 중…" : "로그아웃"}</button></>
      : authStatus === "anonymous" ? <Link className="btn btn-sm btn-primary" to="/login">로그인</Link>
      : <><span role="status">인증 확인 실패</span><button className="btn btn-sm btn-outline-secondary" onClick={() => void revalidator.revalidate()}>다시 확인</button></>}
    {error && <span className="text-danger small" role="alert">{error}</span>}
  </div>;
}

