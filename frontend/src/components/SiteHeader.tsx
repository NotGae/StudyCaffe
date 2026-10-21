import { Link, useLocation, useRouteLoaderData } from "react-router-dom";
import type { AuthData } from "../services/auth";
import { ThemeToggle } from "../features/theme/ThemeToggle";
import { AuthControls } from "./AuthControls";
export function SiteHeader() {
  const { member } = useRouteLoaderData("root") as AuthData;
  const { pathname } = useLocation();
  const label = pathname === "/" ? "오늘의 공간" : pathname.startsWith("/study-rooms") ? "스터디룸" : pathname === "/login" ? "로그인" : "나의 공부";
  return <header className="topbar"><Link className="mobile-brand" to="/">StudyCaffe</Link><span className="breadcrumb-label">나의 속도로, 차분하게 <span>/ {label}</span></span><div className="topbar-actions"><ThemeToggle />{member && <span className="profile-label"><span className="avatar">{(member.name || "나").slice(0, 1)}</span><span>{member.name || "회원"}</span></span>}<AuthControls /></div></header>;
}
