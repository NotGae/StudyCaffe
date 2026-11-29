import { useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { useStudySession } from "./useStudySession";
import { sessions, SESSION_SUBJECTS, studySeconds, timerClock } from "../../services/studySessions";
import type { StudySession } from "../../services/studySessions";
import { ConfirmDialog } from "../../components/ConfirmDialog";
import { POMODORO_PRESETS, playFocusChime, pomodoroProgress } from "./pomodoro";
import type { PomodoroMode } from "./pomodoro";

const MODE_STORAGE_KEY = "studycaffe:pomodoro-mode";
function loadPomodoroMode(): PomodoroMode {
  try {
    const saved = window.localStorage.getItem(MODE_STORAGE_KEY);
    if (saved === "25-5" || saved === "50-10" || saved === "free") return saved;
  } catch { /* ignore */ }
  return "free";
}

export function FocusTimerPanel({ roomId }: { roomId: number }) {
  const state = useStudySession();
  const [confirm, setConfirm] = useState(false);
  const [mode, setMode] = useState<PomodoroMode>(loadPomodoroMode);
  const [subject, setSubject] = useState("");
  const session = state.snapshot?.session;
  const active = session && session.status !== "COMPLETED";
  const otherRoom = active && session.roomId !== roomId;
  const disabled = state.loading || state.pending || !!state.error || state.expired;

  function changeMode(next: PomodoroMode) {
    setMode(next);
    try { window.localStorage.setItem(MODE_STORAGE_KEY, next); } catch { /* ignore */ }
  }

  return <section className="focus-timer" aria-label="내 집중 타이머">
    <div className="timer-topline">
      <span>MY FOCUS · 내 집중 시간</span>
      <div className="timer-topline-actions">
        <div className="timer-mode-switch" role="group" aria-label="타이머 리듬 선택">
          {(["free", "25-5", "50-10"] as PomodoroMode[]).map(m => (
            <button key={m} type="button" aria-pressed={mode === m} onClick={() => changeMode(m)}>{POMODORO_PRESETS[m].label}</button>
          ))}
        </div>
        <button className="btn btn-sm btn-outline-secondary" disabled={state.loading || state.pending} onClick={() => void state.refresh()}>상태 확인</button>
      </div>
    </div>
    {state.error && <p role="alert" className="alert alert-danger mt-3">{state.error}</p>}
    {state.loading && <p role="status" className="small mt-2">서버에서 공부 상태를 확인하고 있어요…</p>}
    {otherRoom ? <p className="alert alert-warning mt-3">다른 방에서 진행 중인 공부가 있습니다. <Link to={`/study-rooms/${session.roomId}`}>해당 방으로 이동</Link></p> : <>
      {active && state.snapshot ? <TimerDisplay key={`${session.id}:${state.snapshot.receivedAt}`} session={session} receivedAt={state.snapshot.receivedAt} mode={mode}/> : <div className="timer-digits" aria-label={state.loading ? "시간 확인 중" : "시작 전"}>{state.loading ? "--:--:--" : "00:00:00"}</div>}
      {active && session.subject && <p className="timer-subject-badge">#{session.subject}</p>}
      <p className="timer-state">{state.expired ? "다시 로그인해 주세요" : state.error ? "상태 확인 필요" : state.loading ? "동기화 중" : active ? session.status === "STUDYING" ? "집중 중 · 지금 이 순간에 집중해요" : "휴식 중 · 잠시 쉬어가도 괜찮아요" : "준비되었다면, 오늘의 집중을 시작해요"}</p>
      {!active && !state.expired && <div className="timer-subject-picker" role="group" aria-label="공부 과목 태그 선택">
        <div className="timer-subject-chips">
          {SESSION_SUBJECTS.map(tag => <button key={tag} type="button" className="room-category-chip" aria-pressed={subject === tag} onClick={() => setSubject(prev => prev === tag ? "" : tag)}>#{tag}</button>)}
        </div>
        <input className="form-control form-control-sm timer-subject-input" maxLength={40} placeholder="직접 입력 (선택, 예: 스프링 시큐리티)" aria-label="공부 과목 직접 입력" value={subject} onChange={e => setSubject(e.target.value)} disabled={disabled} />
      </div>}
      <div className="timer-controls">{state.expired ? <Link className="btn btn-primary" to="/login?reason=session-expired">다시 로그인</Link> : active ? <>
        <button className="btn btn-primary" disabled={disabled} onClick={() => void state.mutate(() => session.status === "STUDYING" ? sessions.pause(session.id) : sessions.resume(session.id))}>{state.pending ? "처리 중…" : session.status === "STUDYING" ? "Ⅱ 일시정지" : "▷ 공부 재개"}</button>
        <button className="btn btn-outline-secondary" disabled={disabled} onClick={() => setConfirm(true)}>공부 종료</button>
      </> : <button className="btn btn-primary" disabled={disabled} onClick={() => void state.mutate(() => sessions.start(roomId, subject))}>{state.pending ? "시작하는 중…" : "▷ 공부 시작"}</button>}</div>
    </>}
    {state.notice && <p role="status" className="small mt-3">{state.notice}</p>}
    <p className="timer-note">이 화면을 나가도 공부 기록은 계속됩니다.</p>
    {confirm && active && <ConfirmDialog title="오늘의 집중을 마칠까요?" confirmLabel="기록하고 종료" pending={state.pending} onClose={() => setConfirm(false)} onConfirm={() => void state.mutate(() => sessions.finish(session.id)).then(success => { if (success) setConfirm(false); })}>
      <p>지금까지 공부한 시간을 기록하고 종료합니다.</p>{state.notice && <p role="alert">{state.notice}</p>}{state.error && <p role="alert">{state.error}</p>}
    </ConfirmDialog>}
  </section>;
}
function TimerDisplay({ session, receivedAt, mode }: { session: StudySession; receivedAt: number; mode: PomodoroMode }) {
  const [seconds, setSeconds] = useState(session.currentStudySeconds);
  const lastPhase = useRef<"focus" | "break" | null>(null);
  useEffect(() => {
    if (session.status !== "STUDYING") return;
    const update = () => { if (document.visibilityState === "visible") setSeconds(studySeconds(session, receivedAt, performance.now())); };
    const interval = window.setInterval(update, 1000);
    document.addEventListener("visibilitychange", update);
    return () => { clearInterval(interval); document.removeEventListener("visibilitychange", update); };
  }, [session, receivedAt]);

  const pomo = pomodoroProgress(seconds, mode);
  useEffect(() => {
    if (session.status !== "STUDYING") { document.title = "StudyCaffe"; return; }
    document.title = pomo
      ? `${timerClock(pomo.remainingSec)} (${pomo.phase === "focus" ? "집중" : "휴식"}) · StudyCaffe`
      : `${timerClock(seconds)} · StudyCaffe`;
    return () => { document.title = "StudyCaffe"; };
  }, [session.status, seconds, pomo]);

  useEffect(() => {
    if (!pomo || session.status !== "STUDYING") { lastPhase.current = null; return; }
    if (lastPhase.current === "focus" && pomo.phase === "break") playFocusChime();
    lastPhase.current = pomo.phase;
  }, [pomo, session.status]);

  return <>
    <div className="timer-digits" role="timer" aria-label="현재 세션 공부 시간" aria-live="off">{timerClock(seconds)}</div>
    {pomo && (
      <p className="timer-pomodoro-pill" role="status">
        {pomo.phase === "focus"
          ? `집중 리듬 · 다음 휴식까지 ${timerClock(pomo.remainingSec)}`
          : `휴식 타임 · ${pomo.completedSets}세트 완료 (남은 휴식 ${timerClock(pomo.remainingSec)})`}
      </p>
    )}
  </>;
}

