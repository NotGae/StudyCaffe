import { Link } from "react-router-dom";
import { LEGAL_INFO, paths } from "../config/navigation";

export default function PrivacyPolicyPage() {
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

          <h1 className="h3 fw-bold mb-2">개인정보처리방침</h1>
          <p className="small text-body-secondary mb-4">
            {LEGAL_INFO.serviceName}(이하 &quot;서비스&quot;, {LEGAL_INFO.domain})는 「개인정보 보호법」 등
            관련 법령을 준수하며, 이용자의 개인정보를 안전하게 보호하기 위해 다음과 같이 개인정보처리방침을
            수립·공개합니다.
          </p>

          <section className="mb-4">
            <h2 className="h6 fw-bold">1. 수집하는 개인정보 항목</h2>
            <ul className="small text-body-secondary mb-0">
              <li>
                <strong>소셜 로그인(Google, 네이버) 제공 정보:</strong> 이름(닉네임), 이메일 주소, 프로필
                이미지 URL, 소셜 계정 식별자
              </li>
              <li>
                <strong>서비스 이용 과정에서 생성되는 정보:</strong> 스터디룸 생성·가입·소속 정보, 공부
                시간·과목 기록, 실시간 채팅 메시지, YouTube 같이보기 영상 신청 이력
              </li>
              <li>
                <strong>필수 쿠키 및 접속 기록:</strong> 로그인 세션 유지(<code>JSESSIONID</code>) 및
                보안(<code>XSRF-TOKEN</code>)을 위한 필수 쿠키, 서비스 안정성 확인을 위한 접속 로그
              </li>
            </ul>
          </section>

          <section className="mb-4">
            <h2 className="h6 fw-bold">2. 개인정보의 수집 및 이용 목적</h2>
            <ul className="small text-body-secondary mb-0">
              <li>회원 식별, 소셜 로그인 연동 및 로그인 세션 유지</li>
              <li>스터디룸 운영, 공부 시간 통계·히트맵 제공, 실시간 채팅 및 YouTube 같이보기 동기화</li>
              <li>서비스 부정 이용 방지, 강퇴·밴 등 방 접근 제어, 장애 대응 및 보안 유지</li>
            </ul>
          </section>

          <section className="mb-4">
            <h2 className="h6 fw-bold">3. 개인정보의 보유 및 이용 기간</h2>
            <p className="small text-body-secondary mb-0">
              이용자의 개인정보는 서비스 이용 기간 동안 보관되며, 이용자가 회원 탈퇴 또는 개인정보 삭제를
              요청하는 경우 관련 법령에 따라 보관이 필요한 정보를 제외하고 지체 없이 파기합니다.
            </p>
          </section>

          <section className="mb-4">
            <h2 className="h6 fw-bold">4. 개인정보 처리 위탁 및 외부 서비스(국외 이전 포함)</h2>
            <p className="small text-body-secondary mb-2">
              서비스 제공을 위해 아래와 같은 클라우드 인프라 및 외부 API를 사용합니다.
            </p>
            <ul className="small text-body-secondary mb-0">
              <li>
                <strong>Oracle Cloud Infrastructure (일본 도쿄 리전):</strong> 웹 애플리케이션 서버 호스팅 및
                운영 로그 처리
              </li>
              <li>
                <strong>Supabase (AWS 서울 리전):</strong> 회원, 스터디룸, 공부 기록, 채팅 데이터베이스 보관
              </li>
              <li>
                <strong>YouTube API 서비스:</strong> 같이보기 영상 메타데이터 확인 및 재생을 위해 YouTube
                API를 사용하며, 이와 관련해{" "}
                <a
                  href="https://policies.google.com/privacy"
                  target="_blank"
                  rel="noopener noreferrer"
                >
                  Google 개인정보처리방침
                </a>
                이 함께 적용됩니다.
              </li>
            </ul>
          </section>

          <section className="mb-4">
            <h2 className="h6 fw-bold">5. 이용자의 권리 및 행사 방법</h2>
            <p className="small text-body-secondary mb-0">
              이용자는 언제든지 본인의 개인정보 열람, 정정, 삭제 및 회원 탈퇴를 요청할 수 있습니다. 요청은
              아래 문의 이메일로 접수해 주시면 본인 확인 후 지체 없이 처리합니다.
            </p>
          </section>

          <section className="mb-4">
            <h2 className="h6 fw-bold">6. 개인정보의 안전성 확보 조치</h2>
            <p className="small text-body-secondary mb-0">
              서비스는 전 구간 HTTPS(TLS) 암호화 통신, HttpOnly·Secure 세션 쿠키, CSRF 방어, 접근 권한
              통제 등 합리적인 기술적·관리적 보호 조치를 적용하고 있습니다.
            </p>
          </section>

          <section className="border-top pt-3 mt-4">
            <h2 className="h6 fw-bold">7. 개인정보 보호 문의처</h2>
            <p className="small text-body-secondary mb-2">
              개인정보 처리와 관련한 문의, 열람·삭제·탈퇴 요청은 아래 이메일로 연락해 주세요.
            </p>
            <p className="small mb-3">
              이메일:{" "}
              <a href={`mailto:${LEGAL_INFO.supportEmail}`}>{LEGAL_INFO.supportEmail}</a>
            </p>
            <div className="d-flex gap-3 small">
              <Link to={paths.terms}>서비스 이용약관 보기</Link>
              <Link to={paths.home}>홈으로 이동</Link>
            </div>
          </section>
        </div>
      </article>
    </div>
  );
}
