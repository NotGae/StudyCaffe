export function createStudySessionSync(
  canSync: () => boolean,
  refresh: () => void | Promise<void>,
  invalidateRecords: () => void
) {
  let pendingExternalChange = false;
  let pendingRefresh = false;
  let inFlight = false;
  let queued = false;
  let disposed = false;

  const drain = () => {
    if (disposed || inFlight || !canSync() || !pendingRefresh) return;
    pendingRefresh = false;
    if (pendingExternalChange) {
      pendingExternalChange = false;
      invalidateRecords();
    }
    // Notifications arriving during this read belong to the next read.
    inFlight = true;
    const complete = () => {
      inFlight = false;
      drain();
    };
    try {
      const result = refresh();
      if (result) void result.then(complete, complete);
      else complete();
    } catch (error) {
      inFlight = false;
      throw error;
    }
  };

  const sync = () => {
    if (disposed || !canSync()) return;
    pendingRefresh = true;
    drain();
  };
  const externalChanged = () => {
    if (disposed) return;
    // Preserve changes even while hidden or a mutation holds the lock.
    pendingExternalChange = true;
    pendingRefresh = true;
    if (queued) return;
    queued = true;
    queueMicrotask(() => {
      queued = false;
      drain();
    });
  };

  return {
    sync,
    externalChanged,
    afterMutation: drain,
    dispose() {
      disposed = true;
      pendingExternalChange = false;
      pendingRefresh = false;
    },
  };
}
