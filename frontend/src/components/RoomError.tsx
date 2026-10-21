import { Link, useRevalidator, useRouteError } from "react-router-dom";
export function RoomError() {
  const error = useRouteError();
  const revalidator = useRevalidator();
  return <section className="container py-5"><h1 className="h4">스터디룸을 불러오지 못했습니다</h1><p role="alert">{error instanceof Error ? error.message : "서버 연결을 확인해 주세요."}</p><div className="d-flex gap-2"><button className="btn btn-primary" disabled={revalidator.state === "loading"} onClick={() => void revalidator.revalidate()}>다시 시도</button><Link className="btn btn-outline-secondary" to="/study-rooms">목록으로</Link></div></section>;
}

