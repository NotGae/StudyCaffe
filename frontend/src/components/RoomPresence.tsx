import { useEffect, useState } from "react";
import { timedStudySeconds } from "../services/roomStudyStatus";
import type { TimedStudyStatus } from "../services/roomStudyStatus";
import { formatDuration } from "../services/studySessions";
const tickListeners = new Set<(now: number) => void>();
let tickInterval: number | undefined;
const emitTick = () => {
  if (document.visibilityState !== "visible") return;
  const current = performance.now();
  for (const listener of tickListeners) listener(current);
};
function subscribeStudyTick(listener: (now: number) => void) {
  tickListeners.add(listener);
  if (tickInterval === undefined) {
    tickInterval = window.setInterval(emitTick, 1000);
    document.addEventListener("visibilitychange", emitTick);
  }
  return () => {
    tickListeners.delete(listener);
    if (tickListeners.size === 0 && tickInterval !== undefined) {
      window.clearInterval(tickInterval);
      document.removeEventListener("visibilitychange", emitTick);
      tickInterval = undefined;
    }
  };
}
export function MemberStudyStatus({ value }: { value?: TimedStudyStatus }) {
  const [now, setNow] = useState(() => performance.now());
  const studying = value?.member.status === "STUDYING";
  useEffect(() => {
    if (!studying) return;
    return subscribeStudyTick(setNow);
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


