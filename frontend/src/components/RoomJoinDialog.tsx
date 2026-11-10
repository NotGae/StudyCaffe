import { useEffect, useId, useRef, useState } from "react";
import type { FormEvent } from "react";
import type { RoomActionFeedback } from "../services/roomActions";
import { RoomActionError } from "./RoomMembershipPolicy";

export function RoomJoinDialog({ pending, feedback, onClose, onSubmit }: {
  pending: boolean; feedback: RoomActionFeedback | null; onClose: () => void; onSubmit: (password: string) => Promise<void>;
}) {
  const dialog = useRef<HTMLDialogElement>(null);
  const locked = useRef(false);
  const titleId = useId();
  const inputId = useId();
  const [password, setPassword] = useState("");
  const [visible, setVisible] = useState(false);
  const [validation, setValidation] = useState("");
  useEffect(() => {
    const trigger = document.activeElement as HTMLElement | null;
    const element = dialog.current!;
    element.showModal();
    return () => { element.close(); trigger?.focus(); };
  }, []);
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (pending || locked.current) return;
    if (!password.trim()) { setValidation("방 비밀번호를 입력해 주세요. 공백만 사용할 수 없습니다."); return; }
    locked.current = true;
    const submitted = password;
    setPassword(""); setVisible(false); setValidation("");
    try { await onSubmit(submitted); } finally { locked.current = false; }
  }
  return <dialog ref={dialog} className="confirm-dialog" aria-labelledby={titleId} aria-busy={pending} onCancel={event => { event.preventDefault(); if (!pending && !locked.current) onClose(); }}>
    <form onSubmit={event => void submit(event)}>
      <h2 id={titleId} className="h4">비공개 스터디룸 가입</h2>
      <p>방 비밀번호를 입력해 주세요. 가입한 뒤에는 재접속 시 다시 입력하지 않습니다.</p>
      <RoomActionError feedback={feedback}/>
      <fieldset disabled={pending}>
        <label className="form-label" htmlFor={inputId}>방 비밀번호</label>
        <div className="input-group"><input autoFocus id={inputId} className="form-control" type={visible ? "text" : "password"} autoComplete="off" autoCapitalize="none" spellCheck={false} value={password} aria-invalid={!!validation} aria-describedby={validation ? `${inputId}-error` : undefined} onChange={event => { setPassword(event.target.value); setValidation(""); }}/>
          <button type="button" className="btn btn-outline-secondary" aria-controls={inputId} aria-pressed={visible} onClick={() => setVisible(!visible)}>{visible ? "비밀번호 숨기기" : "비밀번호 표시"}</button></div>
        {validation && <p id={`${inputId}-error`} className="text-danger mt-2" role="alert">{validation}</p>}
        <div className="dialog-actions"><button type="button" className="btn btn-outline-secondary" onClick={onClose}>취소</button><button className="btn btn-primary" type="submit">{pending ? "가입 중…" : "가입하기"}</button></div>
      </fieldset>
    </form>
  </dialog>;
}
