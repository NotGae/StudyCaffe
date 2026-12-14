import { useState } from "react";
import { Link, useRouteLoaderData, useSearchParams, useRevalidator } from "react-router-dom";
import { paths } from "../config/navigation";
import { loginProviders } from "../services/auth";
import type { AuthStatus } from "../services/auth";
export default function LoginPage() {
  const [pending, setPending] = useState<string | null>(null);
  const [params] = useSearchParams();
  const { authStatus } = useRouteLoaderData("root") as { authStatus: AuthStatus };
  const revalidator = useRevalidator();
  return (
    <div className="container py-5">
      <section className="card login-card mx-auto">
        <div className="card-body p-4">
          <Link
            className="small text-body-secondary text-decoration-none"
            to={paths.home}
          >
            ← 홈으로
          </Link>
          <div className="mt-4 mb-4">
            <span className="brand-mark mb-3" aria-hidden="true">
              n
            </span>
            <h1 className="h4 fw-bold">로그인</h1>
            <p className="small text-body-secondary mb-0">
              소셜 계정으로 로그인하세요.
            </p>
          </div>
          {params.has("error") && (
            <div className="alert alert-danger small" role="alert">
              로그인을 완료하지 못했습니다. 다시 시도해 주세요.
            </div>
          )}
          {params.get("reason") === "session-expired" && (
            <div className="alert alert-info small" role="status">로그인이 필요하거나 세션이 만료되었습니다. 로그인 후 다시 이용해 주세요.</div>
          )}
          {authStatus === "unavailable" && (
            <div className="alert alert-warning small" role="alert">
              로그인 상태를 확인하지 못했습니다.
              <button
                type="button"
                className="btn btn-sm btn-outline-secondary ms-2"
                disabled={revalidator.state === "loading"}
                onClick={() => void revalidator.revalidate()}
              >
                다시 확인
              </button>
            </div>
          )}
          <div className="d-grid gap-2">
            {loginProviders.map((p) => (
              <button
                className={`btn d-flex align-items-center justify-content-between py-2 ${p.id === "naver" ? "btn-success" : "btn-outline-secondary"}`}
                key={p.id}
                disabled={pending !== null || authStatus !== "anonymous"}
                onClick={() => {
                  setPending(p.id);
                  window.location.assign(p.url);
                }}
              >
                <span className="fw-bold" aria-hidden="true">
                  {p.icon}
                </span>
                <span>{pending === p.id ? "이동 중…" : p.label}</span>
                <span aria-hidden="true">↗</span>
              </button>
            ))}
          </div>
          <p className="small text-body-secondary mt-3 mb-2" role="status">
            {pending
              ? "선택한 서비스에서 로그인을 진행해 주세요."
              : "기존 소셜 계정으로 간편하게 시작합니다."}
          </p>
          <p className="small text-body-secondary mb-0">
            로그인 시{" "}
            <Link to={paths.terms}>이용약관</Link> 및{" "}
            <Link to={paths.privacy}>개인정보처리방침</Link>에 동의하게 됩니다.
          </p>
          <div className="border-top pt-3 mt-4">
            <p className="small text-body-secondary mb-2">
              홈 화면으로 이동할 수 있어요.
            </p>
            <Link
              className="btn btn-sm btn-outline-secondary w-100"
              to={paths.home}
            >
              홈으로 이동
            </Link>
          </div>
        </div>
      </section>
    </div>
  );
}

