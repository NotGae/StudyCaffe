import { useState } from "react";
import type { FormEvent } from "react";
import type { RoomInput, StudyRoom } from "../services/studyRooms";
export function RoomForm({ room, pending, onSubmit }: { room?: StudyRoom; pending: boolean; onSubmit: (input: RoomInput) => Promise<void> }) {
  const [name, setName] = useState(room?.name ?? "");
  const [description, setDescription] = useState(room?.description ?? "");
  const [capacity, setCapacity] = useState("10");
  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!pending) void onSubmit({ name: name.trim(), description, ...(!room ? { capacity: Number(capacity) } : {}) });
  }
  return <form onSubmit={submit}><fieldset disabled={pending} className="d-grid gap-3">
    <label className="form-label">방 이름<input className="form-control" required maxLength={100} value={name} onChange={e => setName(e.target.value)} /></label>
    <label className="form-label">설명<textarea className="form-control" maxLength={500} rows={4} value={description} onChange={e => setDescription(e.target.value)} /></label>
    {!room && <label className="form-label">정원 (2~50명)<input className="form-control" type="number" min={2} max={50} required value={capacity} onChange={e => setCapacity(e.target.value)} /></label>}
    <button className="btn btn-primary" disabled={!name.trim()}>{pending ? "처리 중…" : room ? "수정 저장" : "스터디룸 만들기"}</button>
  </fieldset></form>;
}
