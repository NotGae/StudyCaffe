import { NavLink, Link, useRouteLoaderData, useLocation } from "react-router-dom";
import type { RootData } from "../services/myStudyRoom";
const items = [{ to: "/", icon: "⌂", text: "홈" }, { to: "/study-rooms", icon: "▦", text: "스터디룸 탐색" }, { to: "/my-study", icon: "◷", text: "내 공부 기록" }];
export function SidebarNav() {
  const { membership } = useRouteLoaderData("root") as RootData;
  return <aside className="sidebar"><Link className="wordmark" to="/"><span className="brand-mark">S</span> StudyCaffe<span className="brand-caption">study café</span></Link>
    <p className="nav-caption">MY SPACE</p><nav aria-label="주 내비게이션">{items.map(item => <NavLink key={item.to} to={item.to} end={item.to === "/"}><span aria-hidden="true">{item.icon}</span>{item.text}</NavLink>)}</nav>
    {membership.status === "ready" && membership.roomId && <Link className="sidebar-room" to={`/study-rooms/${membership.roomId}`}><span className="eyebrow">참여 중인 공간</span><strong>내 스터디룸 #{membership.roomId}</strong><span>다시 입장하기 ↗</span></Link>}
    <div className="sidebar-foot"><span className="quiet-dot" />작은 집중이 모이는 곳.<p>오늘도 나의 속도로.</p></div>
  </aside>;
}
export function MobileNav() {
  const { pathname } = useLocation();
  if (/^\/study-rooms\/\d+$/.test(pathname)) return null;
  return <nav className="mobile-nav" aria-label="모바일 주 메뉴">{items.map(item => <NavLink key={item.to} end={item.to === "/"} to={item.to}><span aria-hidden="true">{item.icon}</span>{item.text}</NavLink>)}</nav>;
}
