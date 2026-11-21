import { apiFetch, ApiError } from "./api.ts";
import { validateChatMessage } from "./studyRoomChat.ts";
import type { ChatMessage } from "./studyRoomChat.ts";

export type StudyRoomChatMessage = ChatMessage;
export interface StudyRoomChatHistoryResponse {
  messages: StudyRoomChatMessage[];
  nextCursor: number | null;
  hasNext: boolean;
}
export async function getRoomChatHistory(roomId: number, opts: { size?: number; cursor?: number; signal?: AbortSignal } = {}): Promise<StudyRoomChatHistoryResponse> {
  const size = opts.size ?? 30;
  if (!Number.isSafeInteger(roomId) || roomId <= 0 || !Number.isInteger(size) || size < 1 || size > 50 ||
    (opts.cursor !== undefined && (!Number.isSafeInteger(opts.cursor) || opts.cursor <= 0))) throw new Error("채팅 기록 조회 범위를 확인해 주세요.");
  const params = new URLSearchParams({ size: String(size) });
  if (opts.cursor !== undefined) params.set("cursor", String(opts.cursor));
  const result = await apiFetch<StudyRoomChatHistoryResponse>(`/study-rooms/${roomId}/chat-messages?${params}`, { signal: opts.signal });
  if (!result || !Array.isArray(result.messages) || typeof result.hasNext !== "boolean" ||
    (result.hasNext ? !Number.isSafeInteger(result.nextCursor) || result.nextCursor! <= 0 : result.nextCursor !== null)) throw new Error("채팅 기록 응답을 확인하지 못했습니다.");
  const messages = result.messages.map(message => validateChatMessage(message, roomId));
  if (messages.some(m => opts.cursor !== undefined && m.id >= opts.cursor) ||
    (result.hasNext && (!messages.length || result.nextCursor !== Math.min(...messages.map(m => m.id)))) ) throw new Error("채팅 기록 커서를 확인하지 못했습니다.");
  return { ...result, messages };
}

export function mergeChatMessages(current: ChatMessage[], incoming: ChatMessage[]) {
  return [...new Map([...current, ...incoming].map(m => [m.id, m])).values()].sort((a, b) => a.id - b.id);
}

function upsertChatMessage(
  messages: ChatMessage[],
  message: ChatMessage
): ChatMessage[] {
  let left = 0;
  let right = messages.length;

  while (left < right) {
    const mid = Math.floor((left + right) / 2);

    if (messages[mid].id < message.id) {
      left = mid + 1;
    } else {
      right = mid;
    }
  }

  if (left < messages.length &&
      messages[left].id === message.id &&
      messages[left] === message) {
    return messages;
  }

  const updated = messages.slice();

  if (left < updated.length &&
      updated[left].id === message.id) {
    updated[left] = message;
  } else {
    updated.splice(left, 0, message);
  }

  return updated;
}

export type HistoryState = { messages: ChatMessage[]; loading: boolean; initialized: boolean; hasNext: boolean; error: string };

// One instance per connection: late REST responses and socket events cannot cross rooms.
export function createChatHistory(
  roomId: number,
  changed: (state: HistoryState, older: boolean) => void,
  denied: () => void,
  fetchHistory = getRoomChatHistory,
  initialMessages: ChatMessage[] = []
) {
  let state: HistoryState = {
    messages: initialMessages,
    loading: false,
    initialized: false,
    hasNext: false,
    error: ""
  };
  let cursor: number | undefined;
  let buffered: ChatMessage[] = [];
  let stopped = false;
  const abort = new AbortController();
  const emit = (older = false) => changed({ ...state }, older);
  return {

    receive(message: ChatMessage) {
      if (stopped || message.roomId !== roomId) return;

      if (!state.initialized) {
        buffered = upsertChatMessage(buffered, message);

        if (state.error) {
          state = {
            ...state,
            messages: upsertChatMessage(
              state.messages,
              message
            )
          };
          emit();
        }

        return;
      }

      const messages = upsertChatMessage(
        state.messages,
        message
      );

      if (messages === state.messages) return;

      state = { ...state, messages };
      emit();
    },

    async load() {
      if (stopped || state.loading || (state.initialized && !state.hasNext)) return;
      const older = state.initialized;
      state = { ...state, loading: true, error: "" }; emit();
      try {
        const page = await fetchHistory(roomId, { cursor, signal: abort.signal });
        if (stopped) return;
        state = { messages: mergeChatMessages(
                    state.messages,
                    [...page.messages, ...buffered]
                  ), loading: false,
          initialized: true, hasNext: page.hasNext, error: "" };
        buffered = []; cursor = page.nextCursor ?? undefined; emit(older);
      } catch (error) {
        if (stopped) return;
        const forbidden = error instanceof ApiError && [401, 403].includes(error.status);
        state = { ...state, loading: false, error: forbidden ? "로그인과 현재 활성 방 소속을 확인해 주세요." :
          error instanceof ApiError && error.status === 404 ? "채팅 기록 API를 사용할 수 없습니다. 서버 배포 상태를 확인한 뒤 다시 시도해 주세요." : "이전 메시지를 불러오지 못했습니다. 다시 시도해 주세요." };
        if (forbidden) { state.messages = []; buffered = []; stopped = true; abort.abort(); }
        else state.messages = mergeChatMessages(state.messages, buffered);
        emit();
        if (forbidden) denied();
      }
    },
    dispose() { stopped = true; buffered = []; abort.abort(); },
  };
}

