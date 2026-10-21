import { ApiError } from "./api.ts";
import { getRoomPresence } from "./studyRoomPresence.ts";
import { getRoomStudyStatus } from "./roomStudyStatus.ts";
import { getRoomChatHistory } from "./studyRoomChatHistory.ts";
export type RoomCapabilities = { presence: boolean; studyStatus: boolean; history: boolean };
// A missing optional endpoint stays disabled until reload; never keep retrying 404s.
const missing = new Set<string>();
export async function detectRoomCapabilities(roomId: number, signal: AbortSignal): Promise<RoomCapabilities> {
  async function check(key: string, read: () => Promise<unknown>) {
    if (missing.has(key)) return false;
    try { await read(); return true; }
    catch (error) {
      if (signal.aborted || error instanceof ApiError && [401, 403].includes(error.status)) throw error;
      if (error instanceof ApiError && [404, 501].includes(error.status)) missing.add(key);
      return false;
    }
  }
  const [presence, studyStatus, history] = await Promise.all([
    check("presence", () => getRoomPresence(roomId, signal)),
    check("studyStatus", () => getRoomStudyStatus(roomId, signal)),
    check("history", () => getRoomChatHistory(roomId, { signal })),
  ]);
  return { presence, studyStatus, history };
}
