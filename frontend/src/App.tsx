import { useEffect } from "react";
import { Outlet, useLocation, useNavigation, useRevalidator } from "react-router-dom";
import { SiteHeader } from "./components/SiteHeader";
import { SidebarNav, MobileNav } from "./components/SidebarNav";
import "./App.css";
export default function App() {
  const { pathname } = useLocation();
  const navigation = useNavigation();
  const { revalidate } = useRevalidator();
  useEffect(() => {
    const refresh = () => { if (document.visibilityState === "visible") void revalidate(); };
    window.addEventListener("focus", refresh);
    window.addEventListener("pageshow", refresh);
    window.addEventListener("auth-expired", refresh);
    document.addEventListener("visibilitychange", refresh);
    return () => {
      window.removeEventListener("focus", refresh);
      window.removeEventListener("pageshow", refresh);
      window.removeEventListener("auth-expired", refresh);
      document.removeEventListener("visibilitychange", refresh);
    };
  }, [revalidate]);
  useEffect(() => {
    window.scrollTo({ top: 0, behavior: "instant" });
    document.title = pathname.startsWith("/login") ? "로그인 · StudyCaffe" : "StudyCaffe";
  }, [pathname]);
  return (
    <div className="app-shell">
      <a className="visually-hidden-focusable skip-link" href="#main-content">
        본문 바로가기
      </a>
      <SidebarNav /><SiteHeader />
      <main id="main-content" className="app-main">

        {navigation.state === "loading" && <div className="navigation-progress" role="status">화면을 불러오는 중…</div>}<Outlet />
      </main>
      <MobileNav /><footer className="app-footer">
        <div className="container-fluid workspace d-flex flex-wrap justify-content-between gap-2 small text-body-secondary">
          <span>StudyCaffe</span>
        </div>
      </footer>
    </div>
  );
}



