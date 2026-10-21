import { Link, useRouteLoaderData } from "react-router-dom";
import type { AuthData } from "../services/auth";
import { useStudySession } from "../features/study/useStudySession";
import { StudyStatistics } from "../features/study/StudyStatistics";
import { SessionHistory } from "../features/study/SessionHistory";
export default function StudyPage() {
  const { authStatus, member } = useRouteLoaderData("root") as AuthData;
  return <section className="page-container"><p className="eyebrow">MY STUDY JOURNAL</p><h1>쌓여가는 나의 집중</h1><p className="text-body-secondary">작은 시간들이 모여, 나만의 기록이 됩니다.</p>
    {authStatus === "authenticated" && member ? <StudyRecords key={member.id}/> : authStatus === "anonymous" ? <div className="empty-state"><h2>나의 기록을 만나보세요</h2><p>로그인하면 공부 통계와 완료 기록을 볼 수 있어요.</p><Link className="btn btn-primary" to="/login">로그인하기</Link></div> : <p role="alert">인증 상태를 확인하지 못했습니다. 상단에서 다시 확인해 주세요.</p>}
  </section>;
}
function StudyRecords() {
  const state = useStudySession(); const session = state.snapshot?.session;
  return <>{state.error && <p className="alert alert-warning" role="alert">{state.error}<button className="btn btn-sm btn-outline-secondary ms-2" onClick={() => void state.refresh()}>다시 확인</button></p>}
    {session && session.status !== "COMPLETED" && <div className="membership-note"><span>{session.status === "STUDYING" ? "지금 공부 중이에요." : "잠시 쉬고 있어요."}</span><Link to={`/study-rooms/${session.roomId}`}>스터디룸으로 돌아가기 →</Link></div>}
    {!state.expired && <><StudyStatistics revision={state.statisticsVersion} studying={session?.status === "STUDYING"}/><SessionHistory revision={state.historyVersion}/></>}
  </>;
}
