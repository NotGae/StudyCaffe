import { Link, useRevalidator, useRouteLoaderData } from "react-router-dom";
import type { RootData } from "../services/myStudyRoom";

export function MyStudyRoom() {
  const { membership, authStatus } = useRouteLoaderData("root") as RootData;
  const { state, revalidate } = useRevalidator();
  if (membership.status === "unauthorized") return <div className="container pt-3" role="alert">로그인이 만료되었습니다. <Link to="/login?reason=session-expired">다시 로그인</Link></div>;
  if (authStatus !== "authenticated") return null;
  return <aside className="container pt-3" aria-label="내 소속 스터디룸">
    {state === "loading" ? <p role="status">소속 방을 확인하는 중…</p> : membership.status === "ready" ?
      <div className="alert alert-info mb-0">{membership.roomId === null ? <>현재 소속된 방이 없습니다. 목록에서 가입하거나 <Link to="/study-rooms/new">방을 만들어 주세요.</Link></> : <><Link className="btn btn-primary me-3" to={`/study-rooms/${membership.roomId}`}>내 스터디룸 #{membership.roomId} 돌아가기</Link><span>다른 방에 가입하거나 새 방을 만들려면 현재 방에서 먼저 나가주세요.</span></>}</div> :
      <div className="alert alert-warning mb-0" role="alert">소속 방을 확인하지 못했습니다. <button className="btn btn-outline-secondary btn-sm" onClick={() => void revalidate()}>소속 방 다시 확인</button></div>}
  </aside>;
}
