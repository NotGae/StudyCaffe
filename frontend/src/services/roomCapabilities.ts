
import { ApiError } from "./api.ts";
import { getRoomPresence } from "./studyRoomPresence.ts";
import { getRoomStudyStatus } from "./roomStudyStatus.ts";
import { getRoomChatHistory } from "./studyRoomChatHistory.ts";

export type RoomCapabilities = {
  presence: boolean;
  studyStatus: boolean;
  history: boolean;
};

// 확인된 미지원 엔드포인트만 캐시한다.
// 500과 네트워크 장애는 캐시하지 않는다.
// 방별 판정만 재사용하고, 오래 열린 탭의 캐시 증가를 제한한다.
const missing = new Set<string>();
const maxMissingEntries = 150;

export async function detectRoomCapabilities(
  roomId: number,
  signal: AbortSignal
): Promise<RoomCapabilities> {
  signal.throwIfAborted();

  async function check(
    key: string,
    read: () => Promise<unknown>
  ): Promise<boolean> {
    const cacheKey = `${roomId}:${key}`;
    if (missing.has(cacheKey)) return false;

    try {
      await read();
      return true;
    } catch (error) {
      if (signal.aborted) throw error;

      if (error instanceof ApiError) {
        // 인증·권한 문제는 기능 미지원이 아니다.
        if ([401, 403].includes(error.status)) {
          throw error;
        }

        // 기존 미지원 정책은 유지한다.
        if ([404, 501].includes(error.status)) {
          missing.add(cacheKey);
          if (missing.size > maxMissingEntries) {
            const oldest = missing.values().next().value;
            if (oldest !== undefined) missing.delete(oldest);
          }
          return false;
        }
      }

      // 500·503·네트워크 오류는 재시도가 가능해야 한다.
      throw error;
    }
  }

  const [presence, studyStatus, history] = await Promise.all([
    check("presence", () => getRoomPresence(roomId, signal)),
    check("studyStatus", () => getRoomStudyStatus(roomId, signal)),
    check("history", () => getRoomChatHistory(roomId, { signal })),
  ]);

  return { presence, studyStatus, history };
}
