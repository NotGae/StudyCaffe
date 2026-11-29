import { useEffect, useState } from "react";

interface TodoItem {
  id: string;
  text: string;
  done: boolean;
}

const MAX_ITEMS = 20;
const MAX_LENGTH = 100;

function loadTodos(storageKey: string): TodoItem[] {
  try {
    const raw = window.localStorage.getItem(storageKey);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    if (!Array.isArray(parsed)) return [];
    return parsed
      .filter((x): x is TodoItem => !!x && typeof x.id === "string" && typeof x.text === "string" && typeof x.done === "boolean")
      .slice(0, MAX_ITEMS);
  } catch {
    return [];
  }
}

export function RoomTodoPanel({ roomId }: { roomId: number }) {
  const storageKey = `studycaffe:room-todo:${roomId}`;
  const [items, setItems] = useState<TodoItem[]>(() => loadTodos(storageKey));
  const [draft, setDraft] = useState("");

  useEffect(() => {
    try { window.localStorage.setItem(storageKey, JSON.stringify(items)); } catch { /* ignore quota errors */ }
  }, [storageKey, items]);

  const completed = items.filter(i => i.done).length;

  function addItem(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const text = draft.trim();
    if (!text || items.length >= MAX_ITEMS) return;
    setItems(prev => [...prev, { id: `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`, text: text.slice(0, MAX_LENGTH), done: false }]);
    setDraft("");
  }

  return (
    <section className="room-todo-panel" aria-label="오늘의 할 일">
      <div className="room-todo-heading">
        <h2>오늘의 할 일 <span className="queue-count">({completed} / {items.length})</span></h2>
        {completed > 0 && (
          <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => setItems(prev => prev.filter(i => !i.done))}>
            완료 항목 정리
          </button>
        )}
      </div>
      <form onSubmit={addItem} className="room-todo-form">
        <label className="visually-hidden" htmlFor={`room-todo-input-${roomId}`}>할 일 입력</label>
        <input
          id={`room-todo-input-${roomId}`}
          className="form-control"
          type="text"
          maxLength={MAX_LENGTH}
          value={draft}
          onChange={e => setDraft(e.target.value)}
          placeholder={items.length >= MAX_ITEMS ? "최대 20개까지 추가할 수 있어요" : "이번 세션 목표를 적어보세요 (예: 알고리즘 2문제)"}
          disabled={items.length >= MAX_ITEMS}
        />
        <button type="submit" className="btn btn-outline-primary" disabled={!draft.trim() || items.length >= MAX_ITEMS}>추가</button>
      </form>
      {items.length === 0 ? (
        <p className="room-todo-empty">작은 목표를 적어두면 집중력이 오래 유지돼요.</p>
      ) : (
        <ul className="room-todo-list">
          {items.map(item => (
            <li key={item.id} className={item.done ? "is-done" : ""}>
              <label>
                <input
                  type="checkbox"
                  checked={item.done}
                  onChange={() => setItems(prev => prev.map(x => x.id === item.id ? { ...x, done: !x.done } : x))}
                />
                <span>{item.text}</span>
              </label>
              <button
                type="button"
                className="btn btn-sm btn-outline-secondary room-todo-remove"
                aria-label={`${item.text} 삭제`}
                onClick={() => setItems(prev => prev.filter(x => x.id !== item.id))}
              >
                ×
              </button>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
