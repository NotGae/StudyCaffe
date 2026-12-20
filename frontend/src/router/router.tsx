import { createBrowserRouter, redirect } from "react-router-dom";
import App from "../App";
import { loadRootData } from "../services/myStudyRoom";
import { paths } from "../config/navigation";
import { rooms } from "../services/studyRooms";
import { RoomError } from "../components/RoomError";
const publicPage = async () => ({
  Component: (await import("../pages/HomePage")).default,
});
export default createBrowserRouter([
  {
    id: "root",
    hydrateFallbackElement: <div className="container py-5" role="status">불러오는 중…</div>,
    loader: async ({ request }) => {
      const auth = await loadRootData(request.signal);
      const pathname = new URL(request.url).pathname.replace(/\/+$/, "").toLowerCase();
      if (auth.authStatus === "authenticated" && pathname === paths.login) {
        return redirect(paths.home);
      }
      return auth;
    },
    shouldRevalidate: () => true,
    element: <App />,
    children: [
      { path: "/study", loader: ({ request }) => {
        const raw = new URL(request.url).searchParams.get("roomId"); const id = Number(raw);
        return redirect(raw && Number.isSafeInteger(id) && id > 0 ? `/study-rooms/${id}` : "/my-study");
      } },
      { path: "/my-study", lazy: async () => ({ Component: (await import("../pages/StudyPage")).default }) },
      { path: "/", lazy: publicPage },
      { path: "/study-rooms", lazy: async () => ({ Component: (await import("../pages/RoomListPage")).default }), loader: ({ request }) => {
        const page = Number(new URL(request.url).searchParams.get("page") ?? 0);
        return rooms.list(Number.isSafeInteger(page) && page >= 0 ? page : 0, request.signal);
      }, errorElement: <RoomError /> },
      { path: "/study-rooms/new", lazy: async () => ({ Component: (await import("../pages/CreateRoomPage")).default }) },
      { path: "/study-rooms/:roomId", loader: ({ params, request }) => {
        if (!/^\d+$/.test(params.roomId ?? "") || !Number.isSafeInteger(Number(params.roomId)) || Number(params.roomId) <= 0) throw new Error("올바르지 않은 스터디룸 주소입니다.");
        return rooms.get(params.roomId!, request.signal);
      }, lazy: async () => ({ Component: (await import("../pages/RoomPage")).default }), errorElement: <RoomError /> },
      {
        path: "/profile",
        lazy: async () => ({
          Component: (await import("../pages/ProfilePage")).default,
        }),
      },
      {
        path: "/login",
        lazy: async () => ({
          Component: (await import("../pages/LoginPage")).default,
        }),
      },
      {
        path: "/privacy",
        lazy: async () => ({
          Component: (await import("../pages/PrivacyPolicyPage")).default,
        }),
      },
      {
        path: "/terms",
        lazy: async () => ({
          Component: (await import("../pages/TermsPage")).default,
        }),
      },
      {
        path: "*",
        lazy: async () => ({
          Component: (await import("../pages/NotFoundPage")).default,
        }),
      },
    ],
  },
]);



