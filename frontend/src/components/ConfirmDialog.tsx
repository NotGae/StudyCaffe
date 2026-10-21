import { useEffect, useId, useRef } from "react";
import type { ReactNode } from "react";
export function ConfirmDialog({ title, children, pending = false, confirmLabel = "확인", danger = false, onClose, onConfirm }: {
  title: string; children: ReactNode; pending?: boolean; confirmLabel?: string; danger?: boolean; onClose: () => void; onConfirm: () => void;
}) {
  const dialog = useRef<HTMLDialogElement>(null);
  const titleId = useId();
  useEffect(() => {
    const trigger = document.activeElement as HTMLElement | null;
    const element = dialog.current!; element.showModal();
    return () => { element.close(); trigger?.focus(); };
  }, []);
  return <dialog ref={dialog} className="confirm-dialog" aria-labelledby={titleId} aria-busy={pending} onCancel={e => { e.preventDefault(); if (!pending) onClose(); }}>
    <h2 id={titleId} className="h4">{title}</h2><div className="dialog-content">{children}</div>
    <div className="dialog-actions"><button autoFocus className="btn btn-outline-secondary" disabled={pending} onClick={onClose}>취소</button><button className={`btn ${danger ? "btn-danger" : "btn-primary"}`} disabled={pending} onClick={onConfirm}>{pending ? "처리 중…" : confirmLabel}</button></div>
  </dialog>;
}
