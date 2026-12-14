import { Link } from "react-router-dom";
import { LEGAL_INFO, paths } from "../config/navigation";

export default function TermsPage() {
  return (
    <div className="container py-5">
      <article className="card mx-auto" style={{ maxWidth: 820 }}>
        <div className="card-body p-4 p-md-5">
          <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
            <Link className="small text-body-secondary text-decoration-none" to={paths.home}>
              ← 홈으로
            </Link>
            <span className="small text-body-secondary">시행일: {LEGAL_INFO.effectiveDate}</span>
          </div>

          <h1 className="h3 fw-bold mb-2">서비스 이용약관</h1>
          <p className="small text-body-secondary mb-4">
            본 약관은 {LEGAL_INFO.serviceName}(이하 &quot;서비스&quot;, {LEGAL_INFO.domain})의 이용과 관련하여
            서비스와 이용자 간의 기본적인 권리·의무 및 책임 사항을 규정합니다.
          </p>

          <section className="mb-4">
            <h2 className="h6 fw-bold">1. 서비스 내용</h2>
            <p className="small text-body-secondary mb-0">
              서비스는 온라인 스터디룸 참여, 집중 타이머 및 공부 시간 기록, 실시간 채팅 및 응원 리액션,
              YouTube 같이보기 동기화 기능을 제공합니다.
            </p>
          </section>

          <section className="mb-4">
            <h2 className="h6 fw-bold">2. 계정 및 로그인</h2>
            <p className="small text-body-secondary mb-0">
              이용자는 Google 또는 네이버 소셜 로그인을 통해 서비스를 이용할 수 있으며, 타인의 계정을
              도용하거나 허위 정보로 서비스를 이용해서는 안 됩니다.
            </p>
          </section>

          <section className="mb-4">
            <h2 className="h6 fw-bold">3. 이용자의 의무 및 금지 행위</h2>
            <ul className="small text-body-secondary mb-0">
              <li>타인에 대한 욕설, 비방, 혐오 표현, 반복적인 도배 등 학습 분위기를 해치는 행위</li>
              <li>음란물, 불법 정보, 저작권 침해 또는 부적절한 YouTube 영상을 신청·공유하는 행위</li>
              <li>비정상적인 자동화 요청, 해킹 시도 등 서비스의 안정적인 운영을 방해하는 행위</li>
            </ul>
          </section>

          <section className="mb-4">
            <h2 className="h6 fw-bold">4. 스터디룸 운영 및 방장 권한</h2>
            <p className="small text-body-secondary mb-0">
              스터디룸 방장은 방의 공개·비공개 전환, 공지 설정, 재생목록 관리, 참여자 강퇴 및 재입장 차단(밴)
              권한을 가지며, 운영자는 약관 위반이 확인될 경우 사전 통지 없이 이용을 제한할 수 있습니다.
            </p>
          </section>

          <section className="mb-4">
            <h2 className="h6 fw-bold">5. YouTube API 서비스 이용</h2>
            <p className="small text-body-secondary mb-0">
              본 서비스의 같이보기 기능은 YouTube API 서비스를 사용합니다. 이용자는 해당 기능을 이용함으로써{" "}
              <a
                href="https://www.youtube.com/t/terms"
                target="_blank"
                rel="noopener noreferrer"
              >
                YouTube 서비스 약관
              </a>
              에 동의하게 됩니다.
            </p>
          </section>

          <section className="mb-4">
            <h2 className="h6 fw-bold">6. 서비스 변경·중단 및 면책</h2>
            <p className="small text-body-secondary mb-0">
              서비스는 운영상·기술상 필요에 따라 일부 또는 전체 기능을 변경하거나 중단할 수 있으며, 천재지변,
              외부 클라우드·API 장애 등 불가항력적 사유로 발생한 손해에 대해서는 책임을 지지 않습니다.
            </p>
          </section>

          <section className="border-top pt-3 mt-4">
            <h2 className="h6 fw-bold">7. 문의처</h2>
            <p className="small text-body-secondary mb-2">
              서비스 이용 및 약관에 관한 문의는 아래 이메일로 연락해 주세요.
            </p>
            <p className="small mb-3">
              이메일:{" "}
              <a href={`mailto:${LEGAL_INFO.supportEmail}`}>{LEGAL_INFO.supportEmail}</a>
            </p>
            <div className="d-flex gap-3 small">
              <Link to={paths.privacy}>개인정보처리방침 보기</Link>
              <Link to={paths.home}>홈으로 이동</Link>
            </div>
          </section>
        </div>
      </article>
    </div>
  );
}
