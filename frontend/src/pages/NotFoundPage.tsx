import { Link } from "react-router-dom";
import { paths } from "../config/navigation";
export default function NotFoundPage() {
  return (
    <section className="container text-center py-5">
      <p className="text-body-secondary">404</p>
      <h1 className="h4">페이지를 찾을 수 없습니다.</h1>
      <p className="small text-body-secondary">
        주소를 확인하거나 홈으로 이동해 주세요.
      </p>
      <Link className="btn btn-sm btn-primary" to={paths.home}>
        홈으로
      </Link>
    </section>
  );
}

