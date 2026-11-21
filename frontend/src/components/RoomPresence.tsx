import { useEffect, useState } from "react";
import { timedStudySeconds } from "../services/roomStudyStatus";
import type { TimedStudyStatus } from "../services/roomStudyStatus";
import { formatDuration } from "../services/studySessions";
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


