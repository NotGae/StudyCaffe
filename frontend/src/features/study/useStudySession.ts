import { useCallback, useEffect, useRef, useState } from "react";
import { ApiError } from "../../services/api";
import { sessions } from "../../services/studySessions";
import type { StudySession } from "../../services/studySessions";
import { createStudySessionSync } from "./studySessionSync";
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
  const broadcastChannel = useRef<BroadcastChannel | null>(null);
  const syncHandler = useRef<
    ReturnType<typeof createStudySessionSync> | null
  >(null);
  const readFlight = useRef<Promise<void> | null>(null);
  const read = useCallback(async () => {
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
  const refresh = useCallback(() => {
    if (readFlight.current && !readController.current?.signal.aborted) return readFlight.current;
    const flight = read();
    readFlight.current = flight;
    void flight.then(() => {
      if (readFlight.current === flight) readFlight.current = null;
    });
    return flight;
  }, [read]);
  const cancelRead = useCallback(() => { ++sequence.current; readController.current?.abort(); }, []);

    useEffect(() => {
      mounted.current = true;

      const handler = createStudySessionSync(
        () => document.visibilityState === "visible" && !locked.current,
        refresh,
        () => {
          setHistoryVersion(v => v + 1);
          setStatisticsVersion(v => v + 1);
        }
      );

      syncHandler.current = handler;

      let channel: BroadcastChannel | undefined;

      try {
        channel = new BroadcastChannel("notgae-study");
        broadcastChannel.current = channel;

        channel.onmessage = event => {
          if (event.data === "changed") {
            handler.externalChanged();
          }
        };
      } catch {
        // BroadcastChannel을 지원하지 않는 환경도 허용한다.
      }

      const sync = handler.sync;
      let lastResumeAt = -Infinity;

      const resume = () => {
        if (document.visibilityState !== "visible") return;
        const now = performance.now();
        if (now - lastResumeAt < 250) return;
        lastResumeAt = now;
        if (channel) {
          sync();
        } else {
          // BroadcastChannel이 없다면 화면 복귀 시 기록도 무효화
          handler.externalChanged();
        }
      };

      void Promise.resolve().then(sync);

      window.addEventListener("focus", resume);
      window.addEventListener("pageshow", resume);
      document.addEventListener("visibilitychange", resume);
      window.addEventListener("study-session-changed", sync);

      return () => {
        mounted.current = false;

        handler.dispose();
        syncHandler.current = null;

        cancelRead();

        window.removeEventListener("focus", resume);
        window.removeEventListener("pageshow", resume);
        document.removeEventListener("visibilitychange", resume);
        window.removeEventListener("study-session-changed", sync);

        if (broadcastChannel.current === channel) {
          broadcastChannel.current = null;
        }
        channel?.close();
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
      try { broadcastChannel.current?.postMessage("changed"); } catch { /* Visibility refresh remains available. */ }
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

      // 변경 요청 중 도착한 다른 탭의 알림을 반영한다.
      syncHandler.current?.afterMutation();

      if (mounted.current) {
        setPending(false);
      }
    }
  }
  return { snapshot, loading, pending, error, notice, expired, historyVersion, statisticsVersion, refresh, mutate };
}



