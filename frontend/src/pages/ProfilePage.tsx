import { useState } from "react";
import type { FormEvent } from "react";
import { Link, useRevalidator, useRouteLoaderData } from "react-router-dom";
import { ConfirmDialog } from "../components/ConfirmDialog";
import { updateNickname, withdrawAccount } from "../services/auth";
import type { AuthData } from "../services/auth";

const MAX_NICKNAME_LENGTH = 30;

function providerLabel(provider: string): string {
  if (provider === "google") return "Google";
  if (provider === "naver") return "네이버";
  return provider;
}

function safeImageUrl(url: string | null): string | null {
  if (!url) return null;
  return /^https?:\/\//i.test(url) ? url : null;
}

export default function ProfilePage() {
  const { authStatus, member } = useRouteLoaderData("root") as AuthData;
  const revalidator = useRevalidator();

  const [draftNickname, setDraftNickname] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const [saveMessage, setSaveMessage] = useState("");
  const [saveError, setSaveError] = useState("");

  const [confirmOpen, setConfirmOpen] = useState(false);
  const [withdrawing, setWithdrawing] = useState(false);
  const [withdrawError, setWithdrawError] = useState("");

  const nickname = draftNickname ?? member?.name ?? "";

  async function handleNicknameSubmit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (!member || saving) return;

    const trimmed = nickname.trim();
    if (!trimmed) {
      setSaveError("닉네임을 입력해 주세요.");
      setSaveMessage("");
      return;
    }
    if (trimmed.length > MAX_NICKNAME_LENGTH) {
      setSaveError(`닉네임은 최대 ${MAX_NICKNAME_LENGTH}자까지 입력할 수 있습니다.`);
      setSaveMessage("");
      return;
    }

    setSaving(true);
    setSaveError("");
    setSaveMessage("");
    try {
      await updateNickname(trimmed);
      setDraftNickname(null);
      await revalidator.revalidate();
      setSaveMessage("닉네임이 변경되었습니다.");
    } catch (err) {
      setSaveError(err instanceof Error ? err.message : "닉네임 변경에 실패했습니다.");
    } finally {
      setSaving(false);
    }
  }

  async function handleWithdraw() {
    if (withdrawing) return;
    setWithdrawing(true);
    setWithdrawError("");
    try {
      window.dispatchEvent(new Event("chat-disconnect"));
      await withdrawAccount();
      window.location.replace("/");
    } catch (err) {
      setConfirmOpen(false);
      setWithdrawing(false);
      setWithdrawError(err instanceof Error ? err.message : "회원탈퇴 처리에 실패했습니다.");
    }
  }

  if (authStatus !== "authenticated" || !member) {
    return (
      <section className="container py-5" style={{ maxWidth: 640 }}>
        <h1 className="h4 mb-3">프로필 설정</h1>
        {authStatus === "anonymous" ? (
          <p>
            <Link to="/login">로그인 후 프로필을 설정할 수 있습니다.</Link>
          </p>
        ) : (
          <div className="alert alert-warning" role="alert">
            <p className="mb-2">인증 상태를 확인하지 못했습니다. 잠시 후 다시 시도해 주세요.</p>
            <button
              type="button"
              className="btn btn-sm btn-outline-primary"
              disabled={revalidator.state === "loading"}
              onClick={() => void revalidator.revalidate()}
            >
              {revalidator.state === "loading" ? "확인 중…" : "다시 확인"}
            </button>
          </div>
        )}
      </section>
    );
  }

  const avatar = safeImageUrl(member.profileImage);
  const trimmed = nickname.trim();
  const unchanged = trimmed === member.name;

  return (
    <section className="container py-5" style={{ maxWidth: 640 }}>
      <h1 className="h4 mb-4">프로필 설정</h1>

      <div className="card mb-4">
        <div className="card-body d-flex align-items-center gap-3">
          {avatar ? (
            <img
              src={avatar}
              alt={`${member.name} 프로필 사진`}
              width={56}
              height={56}
              className="rounded-circle object-fit-cover flex-shrink-0"
              referrerPolicy="no-referrer"
            />
          ) : (
            <div
              className="rounded-circle bg-secondary-subtle text-secondary-emphasis d-flex align-items-center justify-content-center fw-semibold flex-shrink-0"
              style={{ width: 56, height: 56 }}
              aria-hidden="true"
            >
              {member.name.slice(0, 1)}
            </div>
          )}
          <div className="min-w-0">
            <div className="fw-semibold text-truncate">{member.name}</div>
            <div className="small text-body-secondary text-truncate">{member.email}</div>
            <span className="badge text-bg-light border mt-1">{providerLabel(member.provider)} 연동</span>
          </div>
        </div>
      </div>

      <div className="card mb-4">
        <div className="card-body">
          <h2 className="h6 mb-3">닉네임 변경</h2>
          <form onSubmit={e => void handleNicknameSubmit(e)}>
            <div className="mb-3">
              <label htmlFor="profile-nickname" className="form-label small">
                닉네임 (최대 {MAX_NICKNAME_LENGTH}자)
              </label>
              <input
                id="profile-nickname"
                type="text"
                className="form-control"
                value={nickname}
                maxLength={MAX_NICKNAME_LENGTH}
                disabled={saving}
                onChange={e => {
                  setDraftNickname(e.target.value);
                  setSaveMessage("");
                  setSaveError("");
                }}
              />
              <div className="form-text">
                직접 변경한 닉네임은 이후 소셜 재로그인 시에도 유지됩니다.
              </div>
            </div>
            {saveError && (
              <p className="text-danger small mb-2" role="alert">
                {saveError}
              </p>
            )}
            {saveMessage && (
              <p className="text-success small mb-2" role="status">
                {saveMessage}
              </p>
            )}
            <button
              type="submit"
              className="btn btn-primary btn-sm"
              disabled={saving || !trimmed || unchanged}
            >
              {saving ? "저장 중…" : "닉네임 저장"}
            </button>
          </form>
        </div>
      </div>

      <div className="card border-danger-subtle">
        <div className="card-body">
          <h2 className="h6 text-danger mb-2">회원탈퇴</h2>
          <p className="small text-body-secondary mb-3">
            탈퇴 시 진행 중인 공부는 자동 종료되고, 참여 중인 스터디룸에서 자동 탈퇴(혼자 있는 방장 방은 자동 폐쇄)됩니다.
            다른 참여자가 남아 있는 스터디룸의 방장이라면 먼저 방을 정리한 뒤 탈퇴할 수 있습니다.
            계정 정보는 익명화되어 복구할 수 없습니다.
          </p>
          {withdrawError && (
            <p className="text-danger small mb-3" role="alert">
              {withdrawError}
            </p>
          )}
          <button
            type="button"
            className="btn btn-outline-danger btn-sm"
            disabled={withdrawing}
            onClick={() => {
              setWithdrawError("");
              setConfirmOpen(true);
            }}
          >
            회원탈퇴
          </button>
        </div>
      </div>

      {confirmOpen && (
        <ConfirmDialog
          title="정말 탈퇴하시겠습니까?"
          confirmLabel="회원탈퇴"
          danger
          pending={withdrawing}
          onClose={() => setConfirmOpen(false)}
          onConfirm={() => void handleWithdraw()}
        >
          <p className="mb-0">
            탈퇴하면 계정 정보가 즉시 익명화되고 로그아웃되며, 되돌릴 수 없습니다.
          </p>
        </ConfirmDialog>
      )}
    </section>
  );
}
