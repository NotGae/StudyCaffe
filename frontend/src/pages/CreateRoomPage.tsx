import { useRef, useState } from "react";
import { Link, useNavigate, useRevalidator, useRouteLoaderData } from "react-router-dom";
import type { RootData } from "../services/myStudyRoom";
import { isGuestMember } from "../services/auth";
import { ApiError } from "../services/api";
import { rooms } from "../services/studyRooms";
import type { RoomCreateInput } from "../services/studyRooms";
import { roomActionFeedback } from "../services/roomActions";
import type { RoomActionFeedback } from "../services/roomActions";
import { RoomForm } from "../components/RoomForm";
import { RoomActionError, RoomMembershipPolicy } from "../components/RoomMembershipPolicy";
export default function CreateRoomPage() {
  const { authStatus, member, membership } = useRouteLoaderData("root") as RootData;
  const guest = isGuestMember(member);
  const navigate = useNavigate();
  const revalidator = useRevalidator();
  const locked = useRef(false);
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<RoomActionFeedback | null>(null);
  async function create(input: RoomCreateInput) {
    if (locked.current || revalidator.state === "loading" || authStatus !== "authenticated" || membership.status !== "ready" || membership.roomId !== null) return;
    locked.current = true; setPending(true); setError(null);
    try { const room = await rooms.create(input); await navigate(`/study-rooms/${room.id}`); }
    catch (err) {
      setError(roomActionFeedback(err));
      if (err instanceof ApiError && [401, 409].includes(err.status)) await revalidator.revalidate();
    } finally { locked.current = false; setPending(false); }
  }

    return (
      <section className="container py-5" style={{ maxWidth: 720 }}>
        <Link to="/study-rooms">← 목록으로</Link>

        <h1 className="h4 my-4">스터디룸 만들기</h1>

        <RoomMembershipPolicy />

        <p className="small text-body-secondary">
          이미 소속된 방이 있으면 새 방을 만들 수 없습니다.
          방을 만들면 방장으로 자동 가입됩니다.
        </p>

        <RoomActionError feedback={error} />

        {authStatus === "authenticated" ? (
          guest ? (
            <div className="alert alert-info">
              <p className="mb-2">게스트 계정은 스터디룸을 만들 수 없습니다. 게스트 종료 후 소셜 로그인으로 방을 만들어 보세요.</p>
              <Link to="/study-rooms">스터디룸 목록으로 이동</Link>
            </div>
          ) : membership.status === "unavailable" ? (
            <div className="alert alert-warning" role="alert">
              <p>
                현재 소속된 스터디룸을 확인하지 못했습니다.
                서버 연결을 확인한 뒤 다시 시도해 주세요.
              </p>

              <button
                type="button"
                className="btn btn-sm btn-outline-primary"
                disabled={revalidator.state === "loading"}
                onClick={() => void revalidator.revalidate()}
              >
                {revalidator.state === "loading"
                  ? "확인 중…"
                  : "소속 방 다시 확인"}
              </button>
            </div>
          ) : membership.status === "ready" ? (
            membership.roomId === null ? (
              <RoomForm
                pending={pending || revalidator.state === "loading"}
                onSubmit={create}
              />
            ) : (
              <div className="alert alert-info">
                <p>이미 소속된 스터디룸이 있습니다.</p>
                <Link to={`/study-rooms/${membership.roomId}`}>
                  현재 스터디룸으로 이동
                </Link>
              </div>
            )
          ) : (
            <p role="alert">
              회원 소속 상태를 확인할 수 없습니다.
              인증 상태를 다시 확인해 주세요.
            </p>
          )
        ) : (
          <p>
            {authStatus === "anonymous"
              ? <Link to="/login">로그인 후 방을 만들 수 있습니다.</Link>
              : "인증 상태를 다시 확인해 주세요."}
          </p>
        )}
      </section>
    );

}

