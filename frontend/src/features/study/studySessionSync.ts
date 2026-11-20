
export function createStudySessionSync(
  canSync: () => boolean,
  refresh: () => void,
  invalidateRecords: () => void
) {
  let pendingExternalChange = false;
  let queued = false;
  let disposed = false;

  const sync = () => {
    if (disposed || !canSync()) return;

    if (pendingExternalChange) {
      pendingExternalChange = false;
      invalidateRecords();
    }

    refresh();
  };

  const externalChanged = () => {
    if (disposed) return;

    pendingExternalChange = true;

    // 같은 이벤트 루프에서 들어온 중복 알림을 묶는다.
    if (queued) return;
    queued = true;

    queueMicrotask(() => {
      queued = false;
      if (pendingExternalChange) sync();
    });
  };

  return {
    sync,
    externalChanged,

    // 변경 요청 중 도착한 알림도 버리지 않는다.
    afterMutation() {
      if (pendingExternalChange) sync();
    },

    dispose() {
      disposed = true;
      pendingExternalChange = false;
    },
  };
}
