import { RoomVisibilityBadge } from "../components/RoomVisibilityBadge";
import { requiresRoomPassword, isRoomAvailable, ROOM_CATEGORIES } from "../services/studyRooms";
import { isGuestMember } from "../services/auth";
import { useState } from "react";
import { Link, useLoaderData, useSearchParams, useRouteLoaderData } from "react-router-dom";
import type { RoomPage } from "../services/studyRooms";
import type { RootData } from "../services/myStudyRoom";
export default function RoomListPage() {
  const page = useLoaderData() as RoomPage;
  const { membership, authStatus, member } = useRouteLoaderData("root") as RootData;
  const guest = isGuestMember(member);
  const [params, setParams] = useSearchParams();
  const [filter, setFilter] = useState("all");
  const [category, setCategory] = useState("all");
  const [query, setQuery] = useState("");
  const myRoom = membership.status === "ready" ? membership.roomId : null;
  const visible = page.content.filter(r =>
    r.status === "ACTIVE" &&
    r.name.toLocaleLowerCase().includes(query.toLocaleLowerCase()) &&
    (filter === "available" ? isRoomAvailable(r) : filter === "mine" ? r.id === myRoom : true) &&
    (category === "all" ? true : r.category === category)
  );
  return <section className="page-container"><div className="page-heading"><div><p className="eyebrow">FIND YOUR FOCUS</p><h1>나에게 맞는 스터디룸 찾기</h1><p className="text-body-secondary">함께 머물고, 각자의 목표에 집중해요.</p></div>{!guest && <Link className="btn btn-primary" to={authStatus === "anonymous" ? "/login" : "/study-rooms/new"}>＋ 새 스터디룸</Link>}</div>
    {params.get("roomExit") === "success" && <p className="alert alert-success" role="status">탈퇴가 완료되었습니다. 공부 기록은 유지됩니다.</p>}
    {params.get("roomExit") === "revoked" && <p className="alert alert-info" role="status">이 방의 소속이 해제되어 방 화면을 나왔습니다. 차단된 경우 이 방에 재가입할 수 없습니다.</p>}
    {myRoom && <div className="membership-note">현재 스터디룸 #{myRoom}에 참여하고 있어요. <Link to={`/study-rooms/${myRoom}`}>내 방으로 돌아가기 →</Link></div>}
    <div className="room-filters"><label className="search-field"><span>방 이름 검색</span><input className="form-control" type="search" placeholder="어떤 공간을 찾고 있나요?" value={query} onChange={e => setQuery(e.target.value)} /></label><div className="segmented" aria-label="현재 페이지 필터">{[{ id: "all", label: "모두" }, { id: "available", label: "참여 가능" }, { id: "mine", label: "내가 참여 중" }].map(f => <button key={f.id} aria-pressed={filter === f.id} onClick={() => setFilter(f.id)}>{f.label}</button>)}</div></div>
    <div className="room-category-filters" role="group" aria-label="카테고리 필터">
      <button type="button" className="room-category-chip" aria-pressed={category === "all"} onClick={() => setCategory("all")}>전체 주제</button>
      {ROOM_CATEGORIES.map(c => <button key={c} type="button" className="room-category-chip" aria-pressed={category === c} onClick={() => setCategory(c)}>#{c}</button>)}
    </div>
    <p className="small text-body-secondary">검색과 필터는 현재 불러온 페이지에만 적용됩니다. · 전체 {page.totalElements}개</p>
    {visible.length === 0 ? <div className="empty-state"><span className="empty-symbol">▦</span><h2>조건에 맞는 스터디룸이 없어요</h2><p>검색 조건을 바꾸거나 새로운 공간을 만들어 보세요.</p><Link className="btn btn-outline-primary" to="/study-rooms/new">스터디룸 만들기</Link></div> : <div className="room-grid">{visible.map(room => <article className="room-card" key={room.id}>
      <div className="room-card-body"><div className="room-card-meta"><span>{room.id === myRoom ? "나의 스터디룸" : "스터디룸"}</span><span>{room.memberCount >= room.capacity ? "정원 마감" : requiresRoomPassword(room) ? "비밀번호로 참여" : "참여 가능"}</span></div><div className="d-flex flex-wrap gap-1 align-items-center"><RoomVisibilityBadge room={room}/>{room.allowGuests && <span className="badge text-bg-info">게스트 허용</span>}{room.category && <span className="room-category-tag">#{room.category}</span>}</div><h2><Link to={`/study-rooms/${room.id}`}>{room.name}</Link></h2><p className="room-description">{room.description || "함께 조용히 집중하는 공간입니다."}</p><div className="capacity-track" aria-hidden="true"><span style={{ width: `${Math.min(100, room.memberCount / room.capacity * 100)}%` }}/></div><div className="room-card-bottom"><span>가입 {room.memberCount}<span className="text-body-secondary"> / {room.capacity}명</span></span><Link to={`/study-rooms/${room.id}`}>{room.id === myRoom ? "입장하기" : "방 살펴보기"} ↗</Link></div></div>
    </article>)}</div>}
    <nav className="pagination-bar" aria-label="스터디룸 페이지"><button className="btn btn-outline-secondary" disabled={page.first} onClick={() => setParams({ page: String(page.number - 1) })}>이전</button><span>{page.number + 1} / {Math.max(1, page.totalPages)}</span><button className="btn btn-outline-secondary" disabled={page.last} onClick={() => setParams({ page: String(page.number + 1) })}>다음</button></nav>
  </section>;
}
