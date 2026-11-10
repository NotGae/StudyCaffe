import { isPrivateRoom } from "../services/studyRooms";
import type { StudyRoom } from "../services/studyRooms";

export function RoomVisibilityBadge({ room }: { room: StudyRoom }) {
  return <span className="badge text-bg-light">{isPrivateRoom(room) ? <><span aria-hidden="true">🔒 </span>비공개 · 비밀번호 보호</> : "공개"}</span>;
}
