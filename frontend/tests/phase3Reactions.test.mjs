import assert from "node:assert/strict";
import test from "node:test";
import { parseReaction, REACTION_EMOJIS } from "../src/services/studyRoomChat.ts";
import { ROOM_CATEGORIES } from "../src/services/studyRooms.ts";
import { SESSION_SUBJECTS } from "../src/services/studySessions.ts";

test("parseReaction accepts valid silent cheer frames for the active room", () => {
  for (const emoji of REACTION_EMOJIS) {
    const body = JSON.stringify({ roomId: 5, senderId: "u1", targetMemberId: "u2", emoji });
    assert.deepEqual(parseReaction(body, 5), { roomId: 5, senderId: "u1", targetMemberId: "u2", emoji });
  }
});

test("parseReaction rejects mismatched roomId, disallowed emoji, or malformed JSON", () => {
  assert.equal(parseReaction(JSON.stringify({ roomId: 6, senderId: "u1", targetMemberId: "u2", emoji: "☕" }), 5), null);
  assert.equal(parseReaction(JSON.stringify({ roomId: 5, senderId: "u1", targetMemberId: "u2", emoji: "🎉" }), 5), null);
  assert.equal(parseReaction("not-json", 5), null);
});

test("Phase 3 presets expose expected room categories and session subjects", () => {
  assert.ok(ROOM_CATEGORIES.includes("개발"));
  assert.ok(SESSION_SUBJECTS.includes("코딩"));
});
