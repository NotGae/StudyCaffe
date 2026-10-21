import { useCallback, useEffect, useRef, useState } from "react";
import { ApiError } from "../../services/api";
import { sessions } from "../../services/studySessions";
import type { StudySession } from "../../services/studySessions";
export function useStudySession() {
  const [snapshot, setSnapshot] = useState<{ session: StudySession; receivedAt: number } | null>(null);
  const [loading, setLoading] = useState(true);
  const [pending, setPending] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [expired, setExpired] = useState(false);
  const [historyVersion, setHistoryVersion] = useState(0);
  const [statisticsVersion, setStatisticsVersion] = useState(0);
  const sequence = useRef(0);
  const locked = useRef(false);
  const mounted = useRef(false);
  const readController = useRef<AbortController | null>(null);
  const refresh = useCallback(async () => {
    const version = ++sequence.current;
    readController.current?.abort();
    const controller = new AbortController();
    readController.current = controller;
    setLoading(true); setError("");
    try {
      const session = await sessions.active(controller.signal);
      if (!mounted.current || version !== sequence.current) return;
      setSnapshot(session ? { session, receivedAt: performance.now() } : null);
      setExpired(false);
    } catch (err) {
      if (!mounted.current || version !== sequence.current || controller.signal.aborted) return;
      setError(err instanceof Error ? err.message : "공부 상태를 확인하지 못했습니다.");
      if (err instanceof ApiError && err.status === 401) { setExpired(true); setSnapshot(null); }
    } finally { if (mounted.current && version === sequence.current) setLoading(false); }
  }, []);
  const cancelRead = useCallback(() => { ++sequence.current; readController.current?.abort(); }, []);
  useEffect(() => {
    mounted.current = true;
    const sync = () => { if (!locked.current && document.visibilityState === "visible") void refresh(); };
    void Promise.resolve().then(() => { if (mounted.current) sync(); });
    window.addEventListener("focus", sync);
    window.addEventListener("pageshow", sync);
    document.addEventListener("visibilitychange", sync);
    window.addEventListener("study-session-changed", sync);
    let channel: BroadcastChannel | undefined;
    try { channel = new BroadcastChannel("notgae-study"); channel.onmessage = sync; } catch { /* Optional cross-tab enhancement. */ }
    return () => {
      mounted.current = false; cancelRead();
      window.removeEventListener("focus", sync); window.removeEventListener("pageshow", sync);
      document.removeEventListener("visibilitychange", sync);
      window.removeEventListener("study-session-changed", sync); channel?.close();
    };
  }, [refresh, cancelRead]);
  async function mutate(action: () => Promise<StudySession>) {
    if (locked.current || loading || error || expired) return false;
    locked.current = true; ++sequence.current; readController.current?.abort();
    setPending(true); setNotice(""); setError("");
    try {
      const session = await action();
      if (!mounted.current) return false;
      setSnapshot({ session, receivedAt: performance.now() });
      setStatisticsVersion(v => v + 1);
      if (session.status === "COMPLETED") { setHistoryVersion(v => v + 1); setNotice("공부를 종료하고 기록을 저장했습니다."); }
      window.dispatchEvent(new Event("study-session-changed"));
      try { const channel = new BroadcastChannel("notgae-study"); channel.postMessage("changed"); channel.close(); } catch { /* Visibility refresh remains available. */ }
      return true;
    } catch (err) {
      if (!mounted.current) return false;
      const message = err instanceof Error ? err.message : "요청 결과를 확인하지 못했습니다.";
      if (err instanceof ApiError && err.status === 401) { setExpired(true); setSnapshot(null); setError(message); }
      else {
        // Timeouts can follow a committed mutation: read the server, never replay it.
        await refresh();
        if (mounted.current) setNotice(`${message} 최신 공부 상태를 다시 조회했습니다. 상태 확인에 실패했다면 다시 확인해 주세요.`);
      }
    } finally {
      locked.current = false;
      if (mounted.current) setPending(false);
    }
  }
  return { snapshot, loading, pending, error, notice, expired, historyVersion, statisticsVersion, refresh, mutate };
}



