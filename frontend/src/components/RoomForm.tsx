import { useState } from "react";
import type { FormEvent } from "react";
import { privateRoomPasswordError, ROOM_CATEGORIES } from "../services/studyRooms";
import type { RoomCreateInput, RoomVisibility, StudyRoom } from "../services/studyRooms";
export function RoomForm({ room, pending, onSubmit }: { room?: StudyRoom; pending: boolean; onSubmit: (input: RoomCreateInput) => Promise<void> }) {
  const [name, setName] = useState(room?.name ?? "");
  const [description, setDescription] = useState(room?.description ?? "");
  const [category, setCategory] = useState(room?.category ?? "");
  const [notice, setNotice] = useState(room?.notice ?? "");
  const [allowGuests, setAllowGuests] = useState(room?.allowGuests ?? false);
  const [capacity, setCapacity] = useState("10");
  const [visibility, setVisibility] = useState<RoomVisibility>("PUBLIC");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [passwordError, setPasswordError] = useState<string | null>(null);
  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (pending) return;
    const error = !room && visibility === "PRIVATE" ? privateRoomPasswordError(password) : null;
    setPasswordError(error);
    if (error) return;
    void onSubmit({
      name: name.trim(),
      description,
      category: category.trim() || null,
      notice: notice.trim() || null,
      allowGuests,
      ...(!room ? { capacity: Number(capacity), visibility, ...(visibility === "PRIVATE" ? { password } : {}) } : {}),
    });
  }
  return <form onSubmit={submit}><fieldset disabled={pending} className="d-grid gap-3">
    <label className="form-label">방 이름<input className="form-control" required maxLength={100} value={name} onChange={e => setName(e.target.value)} /></label>
    <label className="form-label">카테고리 (선택)<select className="form-select" value={category} onChange={e => setCategory(e.target.value)}>
      <option value="">선택 안 함</option>
      {ROOM_CATEGORIES.map(c => <option key={c} value={c}>{c}</option>)}
    </select></label>
    <label className="form-label">고정 공지 (1줄, 선택)<input className="form-control" maxLength={200} placeholder="예: 50분 집중 / 10분 휴식, 잡담은 쉬는 시간에!" value={notice} onChange={e => setNotice(e.target.value)} /></label>
    <label className="form-label">설명<textarea className="form-control" maxLength={500} rows={4} value={description} onChange={e => setDescription(e.target.value)} /></label>
    <div className="form-check">
      <input id="room-allow-guests" className="form-check-input" type="checkbox" checked={allowGuests} onChange={e => setAllowGuests(e.target.checked)} />
      <label className="form-check-label" htmlFor="room-allow-guests">게스트 입장 허용</label>
      <div className="form-text">비로그인 사용자도 닉네임을 입력해 채팅과 유튜브 같이 보기에 참여할 수 있습니다. (공부 타이머 제외)</div>
    </div>
    {!room && <label className="form-label">정원 (2~50명)<input className="form-control" type="number" min={2} max={50} required value={capacity} onChange={e => setCapacity(e.target.value)} /></label>}
    {!room && <>
      <label className="form-label">공개 설정<select className="form-select" value={visibility} onChange={e => { setVisibility(e.target.value as RoomVisibility); setPassword(""); setShowPassword(false); setPasswordError(null); }}>
        <option value="PUBLIC">공개</option><option value="PRIVATE">비공개 · 비밀번호 보호</option>
      </select></label>
      {visibility === "PRIVATE" && <>
        <p className="alert alert-info mb-0">비공개방도 목록에 표시됩니다. 다른 회원은 비밀번호를 입력해 가입하며, 이미 가입한 회원은 재접속할 때 다시 입력하지 않습니다.</p>
        <div><label className="form-label" htmlFor="room-password">방 비밀번호</label><div className="input-group">
          <input id="room-password" className={`form-control${passwordError ? " is-invalid" : ""}`} type={showPassword ? "text" : "password"} autoComplete="new-password" spellCheck={false} autoCapitalize="none" value={password} aria-invalid={!!passwordError} aria-describedby={`room-password-help${passwordError ? " room-password-error" : ""}`} onChange={e => { setPassword(e.target.value); setPasswordError(null); }} />
          <button type="button" className="btn btn-outline-secondary" aria-controls="room-password" aria-pressed={showPassword} onClick={() => setShowPassword(!showPassword)}>{showPassword ? "비밀번호 숨기기" : "비밀번호 표시"}</button>
        </div><p id="room-password-help" className="form-text">최소 8자, UTF-8 기준 최대 72바이트입니다. 한글·이모지는 여러 바이트를 사용하며, 앞뒤 공백도 비밀번호에 포함됩니다.</p>
        {passwordError && <p id="room-password-error" className="text-danger" role="alert">{passwordError}</p>}</div>
      </>}
    </>}
    <button className="btn btn-primary" disabled={!name.trim()}>{pending ? "처리 중…" : room ? "수정 저장" : "스터디룸 만들기"}</button>
  </fieldset></form>;
}
