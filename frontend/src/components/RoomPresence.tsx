import type { PresenceState } from "../services/studyRoomPresence";
import { useEffect, useState } from "react";
import { timedStudySeconds } from "../services/roomStudyStatus";
import type { RoomStudyStatusState, TimedStudyStatus } from "../services/roomStudyStatus";
import { formatDuration } from "../services/studySessions";

export function RoomPresence({ state, studyStatus, connected, memberId, refresh }: {
  state: PresenceState; studyStatus: RoomStudyStatusState; connected: boolean; memberId: string; refresh: () => void;
}) {
  return <section className="border-bottom pb-3 mb-3" aria-label="스터디룸 온라인 회원">
    <div className="d-flex justify-content-between align-items-center gap-2">
      <h2 className="h5 mb-0">온라인 회원</h2>
      <button type="button" className="btn btn-sm btn-outline-secondary" disabled={!connected || state.loading || studyStatus.loading} onClick={refresh}>상태 새로고침</button>
    </div>
    <p className="small text-body-secondary mt-2 mb-2">방 화면에 연결된 회원입니다. 가입 인원이나 공부 중인 인원과는 다르며, 여러 탭을 열어도 한 명으로 표시됩니다.</p>
    <div role="status" aria-live="polite">
      {!connected ? <span className="text-body-secondary">연결 후 온라인 상태를 확인할 수 있습니다.</span> : <>
        {state.loading && <span className="small">온라인 상태 확인 중… </span>}
        {state.snapshot && <strong>{state.error ? "마지막 확인 온라인" : "온라인"} {state.snapshot.onlineCount}명</strong>}
        {!state.loading && !state.snapshot && !state.error && <span>온라인 상태를 기다리고 있습니다.</span>}
      </>}
    </div>
    {connected && state.error && <p role="alert" className="small text-danger mt-2 mb-0">{state.error}</p>}
    {connected && studyStatus.loading && <p role="status" className="small mt-2 mb-0">공부 상태 확인 중…</p>}
    {connected && studyStatus.error && <p role="alert" className="small text-danger mt-2 mb-0">{studyStatus.error}{studyStatus.initialized && " 마지막으로 확인한 상태를 표시합니다."}</p>}
    {connected && state.snapshot && (state.snapshot.onlineCount === 0 ? <p className="small mt-2 mb-0">현재 확인된 온라인 회원이 없습니다.</p> :
      <ul className="list-unstyled mb-0 mt-2" aria-label="온라인 회원 목록">
        {state.snapshot.onlineMemberIds.map(id => <li key={id} className="small mb-1" style={{ overflowWrap: "anywhere" }}>
          <span className="text-success" aria-hidden="true">● </span>{id === memberId ? "나" : "회원"} <span className="text-body-secondary">{id}</span>
          <MemberStudyStatus value={studyStatus.members.get(id)} />
        </li>)}
      </ul>)}
    <p className="small text-body-secondary mt-2 mb-0">공부 시간은 서버 상태를 기준으로 표시합니다. 방 화면을 나가도 공부 세션은 종료되지 않습니다.</p>
  </section>;
}

export function MemberStudyStatus({ value }: { value?: TimedStudyStatus }) {
  const [now, setNow] = useState(() => performance.now());
  const studying = value?.member.status === "STUDYING";
  useEffect(() => {
    if (!studying) return;
    const update = () => setNow(performance.now());
    const interval = window.setInterval(update, 1000);
    document.addEventListener("visibilitychange", update);
    return () => { window.clearInterval(interval); document.removeEventListener("visibilitychange", update); };
  }, [studying]);
  if (!value) return <div className="text-body-secondary ms-3">공부 상태 미확인 · 상태 새로고침으로 확인해 주세요.</div>;
  const status = value.member.status;
  return <div className="member-study-status d-flex flex-wrap align-items-center gap-2 ms-3 mt-1">
    <span className={`badge ${status === "STUDYING" ? "text-bg-primary" : status === "PAUSED" ? "text-bg-warning" : "text-bg-secondary"}`}>
      {{ STUDYING: "공부 중", PAUSED: "일시정지", IDLE: "대기" }[status]}
    </span>
    {status !== "IDLE" && <span role="timer" aria-label="회원 공부 시간" style={{ fontVariantNumeric: "tabular-nums" }}>{formatDuration(timedStudySeconds(value, now))}</span>}
  </div>;
}


