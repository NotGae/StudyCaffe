import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { ApiError } from "../../services/api";
import { sessions, formatDuration } from "../../services/studySessions";
import type { SessionPage } from "../../services/studySessions";
export function SessionHistory({ revision }: { revision: number }) {
  const [page, setPage] = useState(0);
  const [retry, setRetry] = useState(0);
  return <section className="mt-5" aria-labelledby="history-title"><div className="d-flex justify-content-between align-items-center gap-2"><h2 id="history-title" className="h4">완료한 공부 기록</h2><button className="btn btn-sm btn-outline-secondary" onClick={() => setRetry(v => v + 1)}>기록 새로고침</button></div><p className="text-body-secondary small">공부를 시작한 시각이 최근인 순서입니다.</p>
    <HistoryPage key={`${page}:${revision}:${retry}`} page={page} onPage={setPage} />
  </section>;
}
function HistoryPage({ page, onPage }: { page: number; onPage: (page: number) => void }) {
  const [data, setData] = useState<SessionPage | null>(null);
  const [error, setError] = useState("");
  const [expired, setExpired] = useState(false);
  useEffect(() => {
    const controller = new AbortController();
    void sessions.history(page, controller.signal).then(result => { if (!controller.signal.aborted) setData(result); }).catch(err => {
      if (controller.signal.aborted) return;
      setError(err instanceof Error ? err.message : "공부 기록을 불러오지 못했습니다.");
      setExpired(err instanceof ApiError && err.status === 401);
    });
    return () => controller.abort();
  }, [page]);
  if (error) return <div className="alert alert-warning" role="alert">{error} {expired && <Link to="/login?reason=session-expired">로그인</Link>}</div>;
  if (!data) return <p role="status">공부 기록 불러오는 중…</p>;
  return <>
    {data.content.length === 0 ? <p className="border rounded p-4" role="status">이 페이지에 완료한 공부 기록이 없습니다.</p> : <div className="table-responsive"><table className="table align-middle"><caption>총 {data.totalElements}개의 완료 기록 · 시간은 이 기기의 현지 시각입니다.</caption><thead><tr><th scope="col">스터디룸</th><th scope="col">과목</th><th scope="col">시작</th><th scope="col">종료</th><th scope="col">공부 시간</th></tr></thead><tbody>{data.content.map(session => <tr key={session.id}><td><Link to={`/study-rooms/${session.roomId}`}>방 #{session.roomId}</Link></td><td>{session.subject ? <span className="room-category-tag">#{session.subject}</span> : <span className="text-body-secondary">—</span>}</td><td>{new Date(session.startedAt).toLocaleString("ko-KR")}</td><td>{session.endedAt ? new Date(session.endedAt).toLocaleString("ko-KR") : "—"}</td><td>{formatDuration(session.currentStudySeconds)}</td></tr>)}</tbody></table></div>}
    <nav className="d-flex align-items-center gap-3" aria-label="공부 기록 페이지"><button className="btn btn-outline-secondary" disabled={page === 0} onClick={() => onPage(page - 1)}>이전</button><span>{page + 1} / {Math.max(1, data.totalPages)}</span><button className="btn btn-outline-secondary" disabled={page + 1 >= data.totalPages} onClick={() => onPage(page + 1)}>다음</button></nav>
  </>;
}
