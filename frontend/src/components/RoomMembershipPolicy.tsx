import { Link } from "react-router-dom";
import type { RoomActionFeedback } from "../services/roomActions";
export function RoomActionError({ feedback }: { feedback: RoomActionFeedback | null }) {
  if (!feedback) return null;
  return <div className="alert alert-danger" role="alert"><p className="mb-0">{feedback.message}</p>{feedback.link && <Link className="btn btn-sm btn-outline-danger mt-2" to={feedback.link}>{feedback.label}</Link>}</div>;
}
export function RoomMembershipPolicy() {
  return <div className="alert alert-info small"><p className="mb-1">현재 소속할 수 있는 스터디룸은 한 개입니다. 다른 방으로 이동하려면 기존 방에서 나간 뒤 새 방에 가입하세요.</p><p className="mb-0">공부 중·일시정지 중에는 먼저 공부를 종료해야 합니다. 페이지를 닫거나 새로고침해도 방에서 탈퇴되지 않습니다.</p></div>;
}
