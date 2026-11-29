import { useCallback, useEffect, useRef, useState } from "react";
import { createStudySessionSync } from "./studySessionSync";
import { Link } from "react-router-dom";
import { ApiError } from "../../services/api";
import { computeStudyStreak, dailyGoalProgress, fetchStudyStatistics, formatStudyDuration, heatmapLevel } from "../../services/studyStatistics";
import type { StudyRange, StudySessionStatisticsResponse } from "../../services/studyStatistics";

const GOAL_STORAGE_KEY = "studycaffe:daily-goal-min";
const GOAL_PRESETS = [60, 120, 180, 240, 360];
function loadGoalMinutes(): number {
  try {
    const raw = Number(window.localStorage.getItem(GOAL_STORAGE_KEY));
    if (GOAL_PRESETS.includes(raw)) return raw;
  } catch { /* ignore */ }
  return 120;
}
function todayKstDate(): string {
  return new Intl.DateTimeFormat("en-CA", { timeZone: "Asia/Seoul" }).format(new Date());
}
const ranges: { value: StudyRange; label: string }[] = [
  { value: "today", label: "오늘" }, { value: "week", label: "이번 주" }, { value: "month", label: "이번 달" },
];
export function StudyStatistics({ revision, studying }: { revision: number; studying: boolean }) {
  const [range, setRange] = useState<StudyRange>("today");
  return <section className="mt-5" aria-labelledby="statistics-title">
    <h2 id="statistics-title" className="h4">공부 시간 통계</h2>
    <p className="small text-body-secondary">모든 스터디룸의 공부 시간을 한국 시간(Asia/Seoul) 기준으로 합산합니다.</p>
    <div className="btn-group mb-3" role="group" aria-label="통계 기간">{ranges.map(item => <button key={item.value} type="button" className={`btn ${range === item.value ? "btn-primary" : "btn-outline-primary"}`} aria-pressed={range === item.value} onClick={() => setRange(item.value)}>{item.label}</button>)}</div>
    <StatisticsResult key={range} revision={revision} range={range} studying={studying} />
    <p className="small text-body-secondary mt-3">구간 기록 기능 도입 전의 공부는 통계에 포함되지 않을 수 있습니다. 기존 완료 기록은 아래에서 확인할 수 있습니다.</p>
  </section>;
}
function StatisticsResult({ range, studying, revision }: { range: StudyRange; studying: boolean; revision: number }) {
  const [data, setData] = useState<StudySessionStatisticsResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [expired, setExpired] = useState(false);
  const [updatedAt, setUpdatedAt] = useState("");
  const request = useRef<AbortController | null>(null);
  const syncHandler = useRef<ReturnType<typeof createStudySessionSync> | null>(null);
  const previousRevision = useRef(revision);
  const refresh = useCallback(async () => {
    request.current?.abort();
    const controller = new AbortController();
    request.current = controller;
    setLoading(true); setError("");
    try {
      const result = await fetchStudyStatistics(range, controller.signal);
      if (controller.signal.aborted) return;
      setData(result); setExpired(false);
      setUpdatedAt(new Date().toLocaleTimeString("ko-KR", { timeZone: "Asia/Seoul", hour12: false }));
    } catch (err) {
      if (controller.signal.aborted) return;
      setError(err instanceof Error ? err.message : "통계를 불러오지 못했습니다.");
      if (err instanceof ApiError && err.status === 401) { setExpired(true); setData(null); }
    } finally { if (!controller.signal.aborted) setLoading(false); }
  }, [range]);
  const cancel = useCallback(() => request.current?.abort(), []);
  useEffect(() => {
    let alive = true;
    const handler = createStudySessionSync(() => document.visibilityState === "visible", refresh, () => {});
    syncHandler.current = handler;
    const sync = handler.sync;
    void Promise.resolve().then(() => { if (alive) sync(); });
    window.addEventListener("focus", sync);
    window.addEventListener("pageshow", sync);
    document.addEventListener("visibilitychange", sync);
    return () => {
      alive = false; handler.dispose(); syncHandler.current = null; cancel();
      window.removeEventListener("focus", sync); window.removeEventListener("pageshow", sync);
      document.removeEventListener("visibilitychange", sync);
    };
  }, [refresh, cancel]);
  useEffect(() => {
    if (previousRevision.current === revision) return;
    previousRevision.current = revision;
    syncHandler.current?.externalChanged();
  }, [revision]);
  useEffect(() => {
    if (!studying || expired) return;
    const interval = window.setInterval(() => {
      if (document.visibilityState === "visible") syncHandler.current?.sync();
    }, 60000);
    return () => window.clearInterval(interval);
  }, [studying, expired, refresh]);
  return <div className="card"><div className="card-body p-3 p-sm-4">
    <div className="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-3">
      <span className="small text-body-secondary">{updatedAt ? `${updatedAt} 기준 · 한국 시간` : "서버 통계 조회"}</span>
      <button className="btn btn-sm btn-outline-secondary" disabled={loading} onClick={() => syncHandler.current?.sync()}>통계 새로고침</button>
    </div>
    {loading && <p role="status">통계 불러오는 중…</p>}
    {error && <div className="alert alert-warning" role="alert">{error} {expired ? <Link to="/login?reason=session-expired">다시 로그인</Link> : <span>새로고침으로 다시 시도해 주세요.{data && " 아래는 마지막으로 조회한 값입니다."}</span>}</div>}
    {data && <StatisticsChart data={data} />}
    {studying && !expired && <p className="small text-body-secondary mt-3 mb-0">공부 중에는 이 화면이 보일 때 60초마다 갱신합니다.</p>}
  </div></div>;
}
function StatisticsChart({ data }: { data: StudySessionStatisticsResponse }) {
  const [goalMin, setGoalMin] = useState<number>(loadGoalMinutes);
  const maximum = Math.max(1, ...data.dailyStudyTimes.map(day => day.studySeconds));
  const todayStr = todayKstDate();
  const todayEntry = data.dailyStudyTimes.find(d => d.date === todayStr) ?? data.dailyStudyTimes[data.dailyStudyTimes.length - 1];
  const goal = dailyGoalProgress(todayEntry?.studySeconds ?? 0, goalMin);
  const streak = computeStudyStreak(data.dailyStudyTimes, todayStr);

  function changeGoal(minutes: number) {
    setGoalMin(minutes);
    try { window.localStorage.setItem(GOAL_STORAGE_KEY, String(minutes)); } catch { /* ignore */ }
  }

  return <>
    <p className="mb-1">{data.startDate} ~ {data.endDate}</p>
    <p className="h2 mb-3">{formatStudyDuration(data.totalStudySeconds)} <span className="small fs-6 text-body-secondary">({data.totalStudySeconds.toLocaleString("ko-KR")}초)</span></p>

    <div className="study-achievement-grid mb-4">
      <div className="study-goal-card">
        <div className="study-goal-header">
          <span>오늘의 목표 ({goalMin / 60}시간)</span>
          <div className="timer-mode-switch" role="group" aria-label="일일 공부 목표 시간">
            {GOAL_PRESETS.map(min => (
              <button key={min} type="button" aria-pressed={goalMin === min} onClick={() => changeGoal(min)}>{min / 60}h</button>
            ))}
          </div>
        </div>
        <div className="study-goal-bar" aria-hidden="true"><span style={{ width: `${goal.percent}%` }} /></div>
        <p className="study-goal-caption">
          {goal.achieved
            ? `목표 달성! (${goal.percent}%)`
            : `${goal.percent}% 달성 · 목표까지 ${formatStudyDuration(goal.remainingSeconds)} 남음`}
        </p>
      </div>
      <div className="study-streak-card">
        <div className="study-streak-value">{streak.currentStreak}일</div>
        <div className="study-streak-label">연속 공부 · 기간 내 {streak.activeDays}일 참여{streak.longestStreak > streak.currentStreak ? ` (최장 ${streak.longestStreak}일)` : ""}</div>
      </div>
    </div>

    {data.dailyStudyTimes.length >= 7 && (
      <div className="study-heatmap-box mb-4" aria-label="공부 잔디 히트맵">
        <div className="study-heatmap-header">
          <span>공부 잔디</span>
          <span className="study-heatmap-legend" aria-hidden="true">
            적음
            {[0, 1, 2, 3, 4].map(lv => <i key={lv} className={`heatmap-cell lv-${lv}`} />)}
            많음
          </span>
        </div>
        <div className="study-heatmap-grid">
          {data.dailyStudyTimes.map(day => {
            const lv = heatmapLevel(day.studySeconds, goal.goalSeconds);
            const label = `${day.date}: ${formatStudyDuration(day.studySeconds)}`;
            return <span key={day.date} className={`heatmap-cell lv-${lv}`} title={label} aria-label={label} />;
          })}
        </div>
      </div>
    )}

    {data.totalStudySeconds === 0 && <p role="status">이 기간에 집계된 공부 시간이 없습니다.</p>}
    <figure className="mb-0">
      <figcaption className="small text-body-secondary mb-3">날짜별 공부 시간 · 막대 길이는 이 기간의 최댓값에 비례합니다.</figcaption>
      <ul className="list-unstyled mb-0 statistics-days" aria-label="한국 날짜별 공부 시간">
        {data.dailyStudyTimes.map(day => <li key={day.date} className="statistics-day">
          <span className="small statistics-date">{day.date}</span>
          <span className="statistics-track" aria-hidden="true"><span className="statistics-bar" style={{ width: `${day.studySeconds / maximum * 100}%` }} /></span>
          <span className="small statistics-duration">{formatStudyDuration(day.studySeconds)} <span className="text-body-secondary">({day.studySeconds.toLocaleString("ko-KR")}초)</span></span>
        </li>)}
      </ul>
    </figure>
  </>;
}
