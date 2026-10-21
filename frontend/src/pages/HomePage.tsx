import { Link, useRouteLoaderData } from "react-router-dom";
import type { RootData } from "../services/myStudyRoom";
import { useStudySession } from "../features/study/useStudySession";
export default function HomePage() {
  const { authStatus, member, membership } = useRouteLoaderData("root") as RootData;
  const roomId = membership.status === "ready" ? membership.roomId : null;
  return <section className="page-container home-page"><div className="home-hero"><div className="hero-copy"><p className="eyebrow">A LITTLE SPACE TO FOCUS</p><h1>{member ? <>{member.name || "회원"}님,<br/>오늘도 나의 속도로.</> : <>집중하기 좋은 공간,<br/>함께 만드는 공부 습관.</>}</h1><p>스터디룸에 모여 공부 시간을 기록하고<br className="desktop-only"/> 조용히 서로의 집중을 응원해요.</p><div className="d-flex flex-wrap gap-2"><Link className="btn btn-primary" to={roomId ? `/study-rooms/${roomId}` : "/study-rooms"}>{roomId ? "내 방으로 돌아가기" : "스터디룸 둘러보기"} →</Link>{authStatus === "anonymous" && <Link className="btn btn-outline-primary" to="/login">로그인하고 시작하기</Link>}</div><span className="hero-note">잠깐의 몰입도, 충분히 의미 있으니까.</span></div><div className="hero-illustration" aria-hidden="true"><div className="cafe-window"><i/><i/></div><div className="cafe-plant">✦</div><div className="cafe-desk"><div className="open-book"/><div className="coffee"/><div className="table-lamp"/></div><div className="cafe-chair"/><div className="illustration-caption">YOUR QUIET CORNER</div></div></div>
    <div className="section-heading"><div><p className="eyebrow">MAKE ROOM FOR YOU</p><h2>오늘의 집중을 시작해 볼까요?</h2></div><Link to="/study-rooms">모든 스터디룸 보기 ↗</Link></div>
    <div className="home-cards"><article className="card feature-card"><span className="feature-icon">▦</span><h3>나의 스터디룸</h3><p>{roomId ? `스터디룸 #${roomId}에서 이어서 집중해요.` : membership.status === "unavailable" ? "소속 정보를 확인하지 못했어요." : "지금 나에게 맞는 공간을 찾아보세요."}</p><Link to={roomId ? `/study-rooms/${roomId}` : "/study-rooms"}>{roomId ? "다시 입장하기" : "공간 둘러보기"} →</Link></article>
      {authStatus === "authenticated" ? <ActiveStudyCard key={member?.id}/> : <article className="card feature-card"><span className="feature-icon">◷</span><h3>집중 타이머</h3><p>공부한 시간은 서버에 기록되어, 다시 돌아와도 이어갈 수 있어요.</p><Link to="/login">로그인하고 시작하기 →</Link></article>}
      <article className="card feature-card"><span className="feature-icon">◌</span><h3>함께하는 집중</h3><p>같은 방에서 조용히 공부하고, 필요할 때 채팅으로 이야기를 나눠요.</p><Link to="/my-study">내 공부 기록 보기 →</Link></article></div>
    {authStatus === "unavailable" && <p className="alert alert-warning" role="alert">로그인 상태를 확인하지 못했습니다. 상단의 다시 확인을 이용해 주세요.</p>}
    <div className="quiet-banner"><span>✧</span><p>빠르게보다 꾸준하게.<br/><strong>오늘의 작은 집중을 응원해요.</strong></p><span>StudyCaffe study café</span></div>
  </section>;
}
function ActiveStudyCard() {
  const state = useStudySession(); const session = state.snapshot?.session;
  return <article className="card feature-card"><span className="feature-icon">◷</span><h3>현재 공부 상태</h3>{state.loading ? <p role="status">공부 상태를 확인하고 있어요…</p> : state.error ? <><p role="alert">{state.error}</p><button className="btn btn-outline-secondary" onClick={() => void state.refresh()}>다시 확인</button></> : session && session.status !== "COMPLETED" ? <><p>{session.status === "STUDYING" ? "지금 공부 중이에요." : "잠시 쉬고 있어요."} 스터디룸 #{session.roomId}</p><Link to={`/study-rooms/${session.roomId}`}>집중 이어가기 →</Link></> : <><p>진행 중인 공부가 없어요. 새로운 집중을 시작해 볼까요?</p><Link to="/study-rooms">스터디룸 선택하기 →</Link></>}</article>;
}
