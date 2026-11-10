import type { ChatMessage } from "./studyRoomChat.ts";
export type ChatBubble = { messageId: number; content: string; expiresAt: number };
export const BUBBLE_DURATION = 4000;
export const BUBBLE_SEEN_LIMIT = 500;
// Called only by the room's STOMP receive callback, never by history or publish.
export function createChatBubbles(roomId: number, changed: (bubbles: Map<string, ChatBubble>) => void,
  seen = new Set<number>(), now = () => performance.now()) {
  let bubbles = new Map<string, ChatBubble>();
  let timer: ReturnType<typeof setTimeout> | undefined;
  let stopped = false;
  function schedule() {
    clearTimeout(timer);
    if (!bubbles.size || stopped) return;
    const next = Math.min(...[...bubbles.values()].map(b => b.expiresAt));
    timer = setTimeout(() => {
      if (stopped) return;
      bubbles = new Map([...bubbles].filter(([, bubble]) => bubble.expiresAt > now()));
      changed(new Map(bubbles)); schedule();
    }, Math.max(0, next - now()));
  }
  return {
    receive(message: ChatMessage) {
      if (stopped || message.roomId !== roomId || !Number.isSafeInteger(message.id) || message.id <= 0 ||
        typeof message.senderId !== "string" || !message.senderId.trim() || typeof message.content !== "string" || seen.has(message.id)) return;
      seen.add(message.id);
      while (seen.size > BUBBLE_SEEN_LIMIT) seen.delete(seen.values().next().value!);
      bubbles.delete(message.senderId);
      bubbles.set(message.senderId, { messageId: message.id, content: message.content, expiresAt: now() + BUBBLE_DURATION });
      while (bubbles.size > 50) bubbles.delete(bubbles.keys().next().value!);
      changed(new Map(bubbles)); schedule();
    },
    clear() { clearTimeout(timer); bubbles.clear(); changed(new Map()); },
    dispose() { stopped = true; clearTimeout(timer); bubbles.clear(); changed(new Map()); },
  };
}
