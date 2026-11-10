import fs from 'node:fs';
import path from 'node:path';
import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const ts = require('../../frontend/node_modules/typescript');
const root = path.resolve(import.meta.dirname, '../..');
const out = path.join(root, 'docs/reference');
fs.mkdirSync(out, {recursive:true});
const java = JSON.parse(fs.readFileSync(path.join(import.meta.dirname, 'java-catalog.tmp.json'), 'utf8'));
const norm = p => p.replaceAll('\\','/');
const compact = s => String(s ?? '').replace(/\s+/g,' ').trim();
const code = s => '`' + compact(s).replaceAll('`','ˋ').replaceAll('|','\\|') + '`';
const link = (p,line) => `[${p}${line?':'+line:''}](../../${p}${line?'#L'+line:''})`;
const roles = {
BackendApplication:'Spring Boot 애플리케이션 시작점. 컴포넌트 스캔과 자동 설정을 시작한다.',
JpaAuditingConfig:'JPA Auditing을 활성화해 BaseTimeEntity의 생성·수정 시각을 관리한다.',
PlaylistSchedulingConfig:'@EnableScheduling으로 재생목록 스케줄링 인프라를 활성화한다. 개별 종료 스케줄러 실행 여부는 별도 프로퍼티로 제어한다.',
RedisConfig:'RedisCacheManager를 생성한다. 기본 TTL 10분, studyRoomDetail TTL 5분, null 캐시 금지, DTO JSON 직렬화와 트랜잭션 인식 캐시를 설정한다.',
RoomPasswordConfig:'BCrypt 비용 12의 PasswordEncoder를 제공해 비공개 방 비밀번호를 해시한다.',
SecurityConfig:'OAuth2 로그인, 세션 인증, 공개 GET/보호 API 구분, 401 응답, 로그아웃을 설정한다. 현재 CSRF는 비활성화되어 있다.',
StudyRoomOwnerOfflineSchedulingConfig:'owner-offline.enabled=true일 때 전용 2스레드 스케줄러를 생성한다. 취소 작업 제거와 종료 정책을 설정한다.',
TimeConfig:'Clock.systemUTC() 빈을 제공한다. 서비스의 시간 계산과 고정 시각 테스트를 분리한다.',
WebSocketConfig:'/ws STOMP 진입점, /app 전송 접두사, /topic 메모리 브로커, 인바운드 권한 검사와 소켓 등록·정리를 연결한다.',
YoutubeDataApiConfig:'Google APIs RestClient(연결 3초·읽기 5초 제한)와 API 키를 받는 메타데이터 클라이언트를 등록한다.',
CustomOAuth2UserService:'OAuth 사용자 정보를 조회하고 제공자별 공통 정보로 변환한 뒤 회원 저장/갱신 및 CustomOAuth2User 생성으로 연결한다.',
CustomOAuth2User:'Spring Security OAuth2User와 프로젝트 회원 ID·권한·속성을 연결하는 인증 주체다.',
OAuth2UserInfoFactory:'registrationId에 따라 Google 또는 Naver 사용자 정보 어댑터를 선택한다.',
GoogleOAuth2UserInfo:'Google OAuth 응답에서 ID, 이메일, 이름, 프로필 이미지를 읽는다.',
NaverOAuth2UserInfo:'Naver의 response 중첩 객체에서 공통 회원 정보를 읽는다.',
OAuth2UserInfo:'OAuth 제공자별 사용자 정보를 공통 getter 계약으로 정의한다.',
OAuthMemberService:'OAuth 제공자와 providerId로 기존 회원을 찾고 신규 회원 생성 또는 정보 갱신을 조정한다.',
MemberCommandService:'미구현 명령 서비스 초안. registerMember()는 현재 return만 수행하며 실제 OAuth 회원 생성·갱신은 OAuthMemberService가 처리한다.',
MemberQueryService:'회원 조회 및 조회 실패 처리를 담당한다.',
MemberController:'인증 주체를 통해 현재 로그인 회원 정보를 반환한다.',
BaseTimeEntity:'엔티티 공통 생성·수정 시각을 선언하는 JPA 감사 기반 클래스다.',
GlobalExceptionHandler:'비즈니스 오류, 입력 검증, 상태 오류, 동시성 충돌을 HTTP 응답으로 변환한다.',
ErrorCode:'비즈니스 오류의 HTTP 상태·코드·메시지 목록이다.',
BusinessException:'ErrorCode를 전달하는 비즈니스 예외다.',
StudyRoomService:'방 조회·생성·가입·탈퇴·수정·폐쇄·공개범위·비밀번호 변경을 처리한다. 회원/방 잠금, 단일 소속, 정원, 진행 중 세션, 밴과 비밀번호를 검사하고 캐시 및 실시간 이벤트를 갱신한다.',
StudyRoomModerationService:'방장의 강퇴·밴·밴 해제와 밴 목록을 처리한다. 소속·공부 상태·자기 자신 대상 여부 등 서버 정책을 검사하고 접근 회수 이벤트를 발행한다.',
StudyRoomMemberQueryService:'방 소속과 접근 조건을 검증한 뒤 회원 프로필 목록을 응답한다.',
RoomJoinAttemptLimiter:'비공개 방 비밀번호 가입 시도의 횟수·대기 시간을 관리해 반복 입력을 제한한다.',
StudyRoomPlaylistService:'재생목록 조회, YouTube URL 추출·외부 검증, 추가 트랜잭션 위임, 삭제·순서 변경·같이보기 설정을 담당한다.',
StudyRoomPlaylistAddTxService:'사전 검사와 외부 API 이후의 최종 추가를 분리한다. 최종 추가는 방 행 잠금 안에서 자격·중복·신청 정책을 재검사하고 항목·쿨다운·변경 이벤트를 함께 기록한다.',
StudyRoomVideoRequestPolicy:'공개방 회원 3개/방 20개/30초 간격, 비공개방 회원 5개/방 30개/10초 간격을 검증한다. 영상 길이는 양수만 검사하며 최대 길이 제한은 없다.',
StudyRoomVideoRequestLimiter:'DB 대기열 개수와 마지막 성공 신청 시각을 읽어 정책을 적용한다. 성공 시각은 영상 INSERT와 같은 트랜잭션에서 upsert한다.',
YoutubeVideoIdParser:'허용된 YouTube HTTPS URL 형식과 호스트를 검사하고 11자리 영상 ID를 추출한다.',
YoutubeVideoMetadataClient:'YouTube videos.list에서 영상 존재·공개/일부공개·외부 재생·라이브 여부와 양수 재생시간을 검증하고 제목·채널명·길이를 반환한다.',
ValidatedYoutubeVideo:'검증된 영상 ID·제목·채널명·durationMs를 담으며 생성 시 필수 값과 양수 길이를 검사한다.',
StudyRoomPlaybackService:'수동 play/pause/resume/seek/stop을 방장 권한과 예상 revision 검사 뒤 적용한다. 자동 대기열과의 충돌을 방지하고 새 스냅샷을 발행한다.',
StudyRoomAutoPlaybackControlService:'방장 온라인 상태를 보장하는 실행 구간에서 자동재생 명령을 위임한다. skip 이력 확정 후 다음 영상 시작을 별도 트랜잭션에서 시도한다.',
StudyRoomAutoPlaybackTxService:'자동재생 시작·중지·건너뛰기·조회. 방 잠금, 방장 권한, playback revision과 autoPlaybackRevision을 검사하며 상태 변경과 이벤트를 확정한다.',
StudyRoomQueuePlaybackService:'유휴 상태의 방에서 FIFO 다음 항목을 선택하고 PLAYING 상태와 방의 재생 스냅샷을 일치시킨다.',
StudyRoomOnlineQueuePlaybackService:'방장이 온라인인 조건에서만 다음 대기열 항목을 시작하도록 registry와 queue 서비스를 연결한다.',
StudyRoomPlaylistFinishService:'현재 항목과 revision/길이 조건을 확인해 종료·건너뛰기 이력을 확정하고 활성 대기열에서 제거한다.',
StudyRoomPlaybackCompletionScanService:'재생 중인 방을 ID 커서와 배치 크기로 스캔하고 서버 재생 위치가 영상 길이에 도달한 후보를 반환한다.',
StudyRoomIdleAutoPlaybackScanService:'같이보기·자동재생이 켜지고 STOPPED이며 QUEUED 항목이 남은 방을 커서 방식으로 스캔한다.',
StudyRoomPlaybackCompletionScheduler:'완료 후보 처리 및 유휴 방 다음 항목 시작을 주기적으로 조정한다. 기능 플래그와 복구 게이트를 확인한다.',
StudyRoomOwnerOfflineTxService:'방장 오프라인 유예 만료 후 방을 잠그고 재생 위치를 보존하며 OWNER_OFFLINE 중지 상태를 반영한다.',
StudyRoomStartupRecoveryRunner:'시작 시 대상 방을 커서 배치로 순회하고 각 방 복구를 별도 트랜잭션으로 실행한다. 실패하면 기동을 실패시키고 완료 시 게이트를 개방한다.',
StudyRoomStartupRecoveryTxService:'서버 재시작 뒤 방별 재생 상태와 대기열의 일관성을 복원한다. 중복 실행 가능한 복구 단위다.',
StudyRoomRecoveryGate:'시작 복구 완료 여부를 공유해 요청과 스케줄러의 진입을 제어한다.',
StudyRoomRecoveryGateFilter:'복구가 끝나기 전 보호 대상 HTTP 요청을 거절하는 필터다.',
StudyRoom:'방의 소유자·정원·공개범위·비밀번호·같이보기·자동재생·revision과 재생 상태를 관리하는 도메인 엔티티다.',
StudyRoomPlayback:'재생 상태, 영상, 기준 위치, anchorAt, revision을 관리하고 서버 시각에 따른 현재 위치를 계산하는 값 객체다.',
StudyRoomPlaylistItem:'활성 대기열 항목. 영상 메타데이터·신청자·정렬 순서·QUEUED/PLAYING 및 상태 전환을 관리한다.',
StudyRoomPlaylistHistory:'완료·건너뛰기·취소 항목을 활성 대기열과 분리해 최종 상태와 원본 정보를 보관한다.',
StudyRoomBan:'방별 입장 금지 회원 관계를 저장한다.',
StudyRoomMember:'회원과 스터디룸의 소속 관계 및 가입 시각을 저장한다.',
StudySessionService:'회원별 공부 시작·일시정지·재개·종료와 현재/완료 기록을 처리한다. 종료 구간을 segment로 저장하고 공부 상태 변경 이벤트를 발행한다.',
StudySessionStatisticsService:'KST 오늘·월요일 시작 주간·월간 날짜별 합계를 구한다. 저장된 segment와 현재 STUDYING 구간을 합쳐 빈 날짜를 0으로 채운다.',
StudySession:'STUDYING/PAUSED/COMPLETED 전환, 누적 공부시간, 재개·종료 시각과 버전을 관리한다.',
StudySessionSegment:'실제로 공부한 연속 구간의 시작·끝 시각을 저장해 날짜 경계에 걸친 통계를 계산할 수 있게 한다.',
StudyRoomChatService:'방 권한과 채팅 내용 검증 뒤 메시지를 저장하고 커밋 이후 전달할 이벤트를 발행한다.',
StudyRoomChatQueryService:'가입·활성 상태를 검사하고 메시지 ID 커서로 채팅 이력을 조회한다.',
StudyRoomChatMessage:'방·발신자·내용·생성 시각을 영속화하는 채팅 엔티티다.',
StudyRoomPresenceRegistry:'STOMP 세션·구독과 방별 온라인 회원을 메모리에서 관리한다. 중복 연결과 마지막 연결 해제를 구분한다.',
StudyRoomOwnerConnectionRegistry:'회원의 활성 STOMP 연결과 온라인 실행 구간을 동기화한다. 방장 연결 상태 판단의 기준이다.',
StudyRoomOwnerOfflineGraceCoordinator:'방장 마지막 연결 해제 후 유예 작업을 예약하고 복귀 시 취소한다. 유예 만료 처리 실패 시 재시도한다.',
WebSocketSessionRegistry:'실제 WebSocketSession을 등록·해제하고 접근 회수 대상 연결을 닫을 수 있게 관리한다.',
StompInboundGuard:'CONNECT/SUBSCRIBE/SEND 등 STOMP 인바운드 메시지에서 인증·방 접근·목적지 허용 여부를 검증한다.',
StudyRoomAuthorizationService:'실시간 방 접근에 필요한 활성 방·가입·회원 식별 검증을 제공한다.',
RoomStudyStatusQueryService:'소속 회원의 공부 상태와 서버 시각을 조회해 방 전체 스냅샷을 만든다.',
StudyRoomAccessRevokedListener:'탈퇴·강퇴·밴·폐쇄 이후 접근 회수 이벤트를 받아 관련 구독/소켓을 정리한다.',
StudyRoomOwnerStompConnectionListener:'STOMP 연결·해제 이벤트를 방장 온라인 registry와 연결한다.',
Post:'게시글 엔티티 초안. 현재 이 패키지에는 게시글 Controller/Service가 없다.',
Comment:'댓글 엔티티 초안. 현재 댓글 Controller/Service/Repository는 없다.',
api:'공통 /api fetch, 세션 쿠키, JSON 파싱 및 ApiError 변환.',
auth:'Google/Naver 로그인 진입점과 현재 회원 조회·로그아웃. anonymous와 서버 접근 실패를 구분한다.',
myStudyRoom:'현재 회원 소속 방 조회와 루트 loader의 인증·소속 상태 결합.',
studyRooms:'스터디룸 REST 요청, 페이지 응답 정규화, 공개범위·비밀번호 입력 정책.',
studySessions:'공부 세션 REST API와 단조 시계 기반 표시 시간, 시간 문자열 형식화.',
studyStatistics:'오늘/주/월 통계 API 조회와 공부시간 표시.',
studyRoomChat:'STOMP 연결과 구독 수명주기, 채팅 정규화·중복 제거, 각 방 실시간 상태 컨트롤러 연결.',
studyRoomChatHistory:'커서 이력 조회와 실시간 메시지 병합. 이전 연결의 늦은 응답을 무시한다.',
studyRoomPresence:'접속자 스냅샷 검증, 버전별 재조회, 연결 종료 시 요청 정리.',
roomStudyStatus:'서버 공부 상태 스냅샷/이벤트 검증과 클라이언트 단조 시계의 경과 시간 표시.',
roomParticipants:'회원 프로필 로스터와 온라인 ID 결합. 알 수 없는 회원은 제한된 재조회로 동기화한다.',
roomActions:'가입·탈퇴·폐쇄·설정 오류를 UI 안내로 변환하고 탈퇴 전 공부 상태를 확인한다.',
roomKick:'강퇴 권한 UI, 강퇴 요청 및 실제 소속 상실 확인. 네트워크 실패만으로 강퇴를 단정하지 않는다.',
roomBans:'밴 등록·해제·조회, 응답 검증, 최신 요청 우선 목록 상태 관리.',
roomCapabilities:'선택적 접속자/공부상태/채팅이력 API 가용성을 조회하고 없는 기능의 반복 재시도를 막는다.',
roomPlaylist:'재생목록 API·YouTube URL 검증·응답 검증·오류 안내와 연결별 갱신 컨트롤러.',
roomPlayback:'수동 재생 명령과 revision 전송, 스냅샷 검증, 조회 시계와 연결별 갱신.',
roomAutoPlayback:'자동재생 명령·두 revision 검사에 필요한 상태 관리. 이벤트 수신은 서버 재조회를 유발한다.',
roomAutoPlaybackControls:'방장/연결/스냅샷 일치 여부로 시작·중지·건너뛰기·수동 재생 UI 허용 여부를 계산한다.',
roomPlaylistQueuePolicy:'현재 재생 항목을 삭제·이동하지 못하도록 UI를 제한하고 스냅샷 불일치 때 대기열 조작을 잠근다.',
playbackClock:'요청 왕복 시간의 제한된 편도 보정과 performance.now() 기반 목표 재생 위치 계산.',
youtubePlayer:'YouTube IFrame API 로드, 서버 스냅샷 기반 cue/play/pause/seek 보정과 플레이어 오류 표시. 로컬 이벤트가 서버 다음 영상 명령을 만들지 않는다.',
chatBubbles:'실시간 수신 채팅에만 4초 말풍선을 생성하고 메시지 ID 중복과 보관량을 제한한다.',
useStudySession:'React에서 공부 세션 복원·명령 실행·타이머 표시·오류·갱신 수명주기를 관리한다.',
RoomPage:'방 상세 화면에서 소속/권한, 타이머, 참여자, 채팅, 재생목록, 방장 설정을 결합한다.',
RoomChat:'STOMP 연결과 재접속·채팅 이력·참여자/공부/재생 상태를 화면과 연결한다.',
RoomPlaylist:'영상 신청, 순서 이동, 삭제 확인과 현재 FIFO 상태 안내 UI.',
RoomPlayback:'방장 재생 제어와 revision 일치 검사, YouTubeWatchPlayer 연결.',
ParticipantGrid:'온라인 회원 프로필·공부시간·말풍선을 참여자 카드로 표시한다.',
YouTubeWatchPlayer:'IFrame 인스턴스 생성·해제, 서버 시계 전달, 준비/종료/오류/음량 UI.',
physics:'종이 너비·높이를 mm로 변환하고 각 x/y 접기마다 두께와 곡률 비용을 적용한다. 더 접을 수 없는 길이면 거절한다.',
};
const packageRoles = {
'auth':'OAuth 인증 주체와 제공자별 사용자 정보 변환', 'config':'Spring 빈·인증·캐시·시간·스케줄링 설정',
'global':'공통 감사 엔티티와 HTTP 예외 변환', 'member':'OAuth 회원 영속화 및 현재 회원 API',
'studyroom':'스터디룸·소속·권한·비밀번호·YouTube 대기열·재생·복구', 'studysession':'공부 세션 상태 전환·구간 저장·KST 통계',
'realtime':'STOMP 인증·채팅·접속자·공부 상태·커밋 후 변경 알림', 'post':'게시글 엔티티와 Repository 초안', 'comment':'댓글 엔티티 초안'};
function role(p) {
 const name = path.basename(p).replace(/\.(java|tsx?|mts|mjs|js)$/,'');
 if(roles[name]) return roles[name];
 if(p.includes('/components/ui/')) return `${name} UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.`;
 if(name.endsWith('Repository')) return 'Spring Data Repository. 파생 쿼리·명시적 JPQL/SQL·잠금 조건으로 영속 데이터에 접근한다. 개별 메소드의 @Query/@Lock과 반환 계약은 아래에 기록했다.';
 if(p.includes('/dto/') || name.endsWith('Response') || name.endsWith('Request')) return '요청·응답 데이터 계약. 필드 및 검증 어노테이션과 변환 메소드를 아래에 기록했다.';
 if(name.endsWith('Controller')) return 'HTTP 또는 STOMP 진입점. 경로/입력/인증 주체를 받아 서비스에 위임하고 응답을 반환한다. 매핑과 호출 대상은 아래 메소드 참조.';
 if(name.endsWith('EventListener') || name.endsWith('Listener')) return '이벤트 수신 후 관련 registry·서비스 또는 STOMP 전송을 호출한다. 실행 시점 어노테이션과 호출 대상은 아래 참조.';
 if(name.endsWith('Event')) return '상태 변경 사실을 전달하는 이벤트 데이터. 발행 서비스와 수신 리스너를 분리한다.';
 if(p.includes('/domain/') && /(Status|State|Role|Reason|Visibility|Provider)$/.test(name)) return '도메인에서 허용하는 상태/종류를 enum으로 정의한다. 상수 목록은 아래 필드 참조.';
 if(p.includes('/domain/')) return '영속 도메인/값 객체. 저장 필드, 제약 및 상태 전환 메소드가 아래에 정리되어 있다.';
 if(p.includes('/pages/')) return `${name} 라우트 화면. loader 데이터·로컬 상태·공통 컴포넌트로 화면을 구성한다.`;
 if(p.includes('/components/')) return `${name} React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다.`;
 if(p.includes('/features/theme/')) return '테마 상태와 컨텍스트를 제공하고 사용자가 선택한 표시 모드를 UI에 반영한다.';
 if(p.endsWith('/app/api/records/route.ts')) return '종이접기 랭킹 API. GET은 접기 횟수 내림차순·생성 시각 오름차순 상위 100개를 반환한다. POST는 Zod 입력 검증과 서버 simulate 재계산 후 UUID 중복 삽입을 무시하며 기록을 저장한다.';
 if(p.endsWith('/app/page.tsx')) return '종이접기 시뮬레이터 화면. 크기·두께·접기 방향 입력, 시뮬레이션 결과와 랭킹 조회/저장을 결합한다.';
 if(p.includes('/scripts/')) return '개발·검증·설치 실행 보조 스크립트. 함수별 호출과 조건을 아래에 기록했다.';
 if(p.includes('/build/')) return 'Sites 실행을 위한 빌드/Worker/로컬 커넥터 지원 소스. 생성 산출물이 아닌 유지 대상 소스다.';
 if(p.includes('/lib/connector')) return 'Sites 커넥터 호출 계약·요청 컨텍스트·오류·로컬 미리보기 연결을 제공하는 기반 모듈.';
 if(p.endsWith('chatgpt-auth.ts')) return 'Sites 서버 요청의 인증 헤더를 읽고 로그인/로그아웃 경로 및 인증 필요 페이지 처리를 제공한다.';
 return '아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.';
}
function details(m) {
 const bits=[];
 if(m.calls.length) bits.push('호출 대상: '+m.calls.map(code).join(', '));
 if(m.branches.length) bits.push('분기 조건: '+m.branches.map(code).join('; '));
 if(m.writes.length) bits.push('값 변경: '+m.writes.map(code).join('; '));
 if(m.errors.length) bits.push('예외: '+m.errors.map(code).join('; '));
 if(m.returns.length) bits.push('반환: '+m.returns.map(code).join('; '));
 return bits.join('<br>') || '직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다.';
}
const generatedNotice='기준: 2026-11-09 현재 로컬 소스(미커밋 변경 포함). 메소드/함수는 Java Compiler Tree API와 TypeScript AST로 추출했다. **호출 대상 목록은 정적 구문 트리 탐색 결과이며 실제 실행 순서가 아니다.** 조건·예외·반환을 함께 읽는다. Java 상속 메소드와 Lombok/record 자동 생성 메소드는 직접 선언 목록에 중복 나열하지 않는다. Java record 구성요소와 Lombok 어노테이션은 타입/필드 목록에서 확인한다. TypeScript 익명 콜백은 위치로 식별한다. 긴 표현식은 일부 축약하며 링크의 원문이 최종 기준이다.\n';
const groups = new Map();
for(const f of java) {
 const test=f.path.includes('/test/'); const section=test?'backend-tests': 'backend-'+(f.package.split('.')[3]||'entry');
 if(!groups.has(section))groups.set(section,[]);groups.get(section).push(f);
}
let javaMethods=0;
for(const [group, files] of groups) {
 let md=`# ${group} 파일·메소드 참조\n\n[문서 안내](../README.md) · [전체 파일 목록](files.md)\n\n${generatedNotice}\n`;
 let previous='';
 for(const f of files) {
  if(previous!==f.package){md+=`\n## 패키지 ${f.package}\n\n${packageRoles[f.package.split('.')[3]]||'애플리케이션 시작 및 검증'}${group==='backend-tests'?' — 테스트·fixture·보조 메소드':''}.\n`;previous=f.package;}
  md+=`\n### ${path.basename(f.path)}\n\n소스: ${link(f.path)}\n\n${group==='backend-tests'?'테스트 대상: '+path.basename(f.path).replace(/Test\.java$/,'')+'. 아래 테스트 메소드 이름과 검증 호출은 기대 동작/거절 조건을 나타낸다.':role(f.path)}\n\n`;
  if(f.types.length)md+='타입: '+f.types.map(code).join(' / ')+'\n\n';
  if(f.fields.length)md+='<details><summary>필드·record 구성요소·enum 상수</summary>\n\n'+f.fields.map(x=>'- '+code(x)).join('\n')+'\n\n</details>\n\n';
  if(!f.methods.length)md+='직접 선언된 메소드 없음. 데이터/상태 선언 또는 어노테이션 기반 설정이다.\n';
  else {
   md+='| 선언 / 위치 | 처리·조건·반환 |\n| --- | --- |\n';
   for(const m of f.methods){javaMethods++;md+=`| ${code(m.signature)}<br>${link(f.path,m.line)} | ${details(m)} |\n`;}
  }
 }
 fs.writeFileSync(path.join(out,group+'.md'),md);
}
const opaqueNames = new Set(['.git','node_modules','.pnpm-store','.gradle','.next','.npm-cache','.sites-runtime','.wrangler','.vinext']);
const files=[]; const opaque=[];
function walk(dir) {
 for(const e of fs.readdirSync(path.join(root,dir),{withFileTypes:true})) {
  const p=norm(path.join(dir,e.name));
  if(e.isSymbolicLink()){opaque.push({path:p,reason:'심볼릭 링크: 외부 경로 추적 제외'});continue;}
  if(e.isDirectory()){
   if(opaqueNames.has(e.name)||p==='backend/build'||p==='frontend/dist'||p==='paper-fold/dist'){opaque.push({path:p,reason:e.name==='.git'?'Git 내부 이력/객체':'의존성·캐시·생성 산출물'});continue;}
   if(p==='docs/reference')continue;
   walk(p);
  } else if(!p.endsWith('.tmp.json'))files.push(p);
 }
}
walk(''); files.sort();
function tsCatalog(p) {
 const src=fs.readFileSync(path.join(root,p),'utf8');
 const sf=ts.createSourceFile(p,src,ts.ScriptTarget.Latest,true,p.endsWith('tsx')?ts.ScriptKind.TSX:p.endsWith('json')?ts.ScriptKind.JSON:ts.ScriptKind.TS);
 const functions=[],types=[],exports=[],tests=[];
 const text=n=>compact(n?.getText(sf));
 const short=n=>{const s=typeof n==='string'?compact(n):text(n);return s.length>360?s.slice(0,357)+'…':s;};
 function visit(n) {
  if(ts.isTypeAliasDeclaration(n)||ts.isInterfaceDeclaration(n)||ts.isEnumDeclaration(n))types.push(short(n));
  if(ts.isExportDeclaration(n))exports.push(text(n));
  if(ts.isCallExpression(n)&&/^(test|it|describe)(\.|$)/.test(text(n.expression))&&n.arguments[0]&&ts.isStringLiteralLike(n.arguments[0])) tests.push(n.arguments[0].text);
  if(ts.isFunctionLike(n)&&n.body){
   const lc=sf.getLineAndCharacterOfPosition(n.getStart(sf));
   let name=n.name?text(n.name):'';
   if(!name && (ts.isVariableDeclaration(n.parent)||ts.isPropertyAssignment(n.parent)))name=text(n.parent.name);
   if(!name)name=`callback@${lc.line+1}:${lc.character+1}`;
   const m={name,line:lc.line+1,signature:short(src.slice(n.getStart(sf),n.body.getStart(sf))),calls:[],branches:[],writes:[],returns:[],errors:[]};
   function scan(x) {
    if(x!==n.body&&ts.isFunctionLike(x))return;
    if(ts.isCallExpression(x))m.calls.push(short(x.expression));
    if(ts.isIfStatement(x))m.branches.push(short(x.expression));
    if(ts.isConditionalExpression(x))m.branches.push(short(x.condition));
    if(ts.isBinaryExpression(x)&&x.operatorToken.kind>=ts.SyntaxKind.FirstAssignment&&x.operatorToken.kind<=ts.SyntaxKind.LastAssignment)m.writes.push(short(x));
    if(ts.isThrowStatement(x))m.errors.push(short(x.expression));
    if(ts.isReturnStatement(x)&&x.expression){let r=text(x.expression);m.returns.push(/^(\(?\s*<)/.test(r)?'JSX 화면/컴포넌트':short(r));}
    ts.forEachChild(x,scan);
   }
   scan(n.body);
   if(!ts.isBlock(n.body))m.returns.push(short(n.body));
   for(const k of ['calls','branches','writes','returns','errors'])m[k]=[...new Set(m[k])];
   functions.push(m);
  }
  ts.forEachChild(n,visit);
 }
 visit(sf); return {path:p,functions,types,exports,tests,diagnostics:sf.parseDiagnostics.length};
}
const sourceFiles=files.filter(p=>/\.(tsx?|mts|mjs|js)$/.test(p)&&!p.startsWith('exports/')&&!p.startsWith('scripts/readme/'));
const catalogs=sourceFiles.map(tsCatalog);
let tsFunctions=0;
for(const scope of ['frontend','paper-fold']) {
 let md=`# ${scope} 파일·함수 참조\n\n[문서 안내](../README.md) · [전체 파일 목록](files.md)\n\n${generatedNotice}\n`;
 let previous='';
 for(const f of catalogs.filter(x=>x.path.startsWith(scope+'/'))){
  const dir=path.posix.dirname(f.path);if(previous!==dir){md+=`\n## ${dir}\n`;previous=dir;}
  md+=`\n### ${path.basename(f.path)}\n\n소스: ${link(f.path)}\n\n${role(f.path)}\n\n`;
  if(f.types.length)md+='<details><summary>타입·인터페이스·enum</summary>\n\n'+f.types.map(x=>'- '+code(x)).join('\n')+'\n\n</details>\n\n';
  if(f.exports.length)md+='재노출: '+f.exports.map(code).join(' / ')+'\n\n';
  if(f.tests.length)md+='테스트 시나리오:\n\n'+f.tests.map(x=>'- '+x).join('\n')+'\n\n';
  if(f.functions.length){md+='| 함수 / 위치 | 처리·조건·반환 |\n| --- | --- |\n';for(const m of f.functions){tsFunctions++;md+=`| **${m.name}** ${code(m.signature)}<br>${link(f.path,m.line)} | ${details(m)} |\n`;}}
  else md+='직접 실행 함수 없음. 선언·상수·스타일/구성값 또는 타입 계약 모듈이다.\n';
 }
 fs.writeFileSync(path.join(out,scope+'.md'),md);
}
function fileRole(p) {
 if(p.startsWith('exports/'))return '과거 전달본·백업·검증 아카이브. 현재 실행 소스와 별도로 보존.';
 if(/(^|\/)\.env(\.|$)/.test(p))return p.endsWith('.example')?'환경변수 예시. 실제 키/비밀번호를 넣지 않는 설정 템플릿.':'로컬 환경변수·인증정보 파일. 존재만 기록하며 내용은 문서화하지 않음.';
 if(p.endsWith('.java')&&!p.startsWith('scripts/'))return p.includes('/test/')?'백엔드 테스트. backend-tests 참조.':role(p);
 if(/\.(tsx?|mts|mjs|js)$/.test(p))return role(p);
 if(p.endsWith('.sql'))return 'DB 스키마/데이터 마이그레이션. CONFIGURATION 문서의 순서별 설명 참조.';
 if(/(config|\.xml$|\.iml$|\.yml$|\.gradle$|Dockerfile|nginx|\.properties$|\.npmrc$|\.gitignore$|\.dockerignore$|\.gitattributes$|package.*\.json$)/i.test(p))return '실행·빌드·개발도구 설정. CONFIGURATION 문서 및 원본 참조.';
 if(/\.css$/.test(p))return '화면 스타일/테마/레이아웃 규칙. 실행 메소드 없음.';
 if(/\.(png|jpg|svg|ico|webp)$/.test(p))return '정적 이미지·아이콘 또는 QA 화면 캡처. 실행 메소드 없음.';
 if(/\.(md|txt|log)$/.test(p))return '설명·인수인계·검증 기록. 과거 결과는 현재 실행 결과와 구별.';
 if(/\.(zip|gz|jar)$/.test(p))return '배포/도구 바이너리 아카이브. 내부 생성 파일은 소스 메소드 분석 대상에서 제외.';
 if(/\.(ps1|sh|bat)$/.test(p)||/gradlew$/.test(p))return '실행·검증·설치 래퍼 스크립트. 호출 명령과 설정은 CONFIGURATION 참조.';
 if(p.endsWith('.json'))return '데이터·스키마 스냅샷·도구 메타데이터. 실제 런타임 API와 다를 수 있음.';
 return '보조 파일. 원본 링크로 확인 가능하며 실행 메소드 없음 또는 별도 도구 입력.';
}
let inventory='# 전체 파일·디렉터리 목록\n\n[문서 안내](../README.md)\n\n현재 작업 폴더에서 Git ignore 여부와 관계없이 조사했다. 직접 관리하는 파일은 경로별로 나열했다. 의존성·Git 내부·캐시·컴파일 산출물은 아래 디렉터리 단위로 기록하며 그 내부의 복제 코드/바이너리를 앱 메소드 목록에 합산하지 않는다. `paper-fold/build`는 빌드 지원 **소스**이므로 포함한다. `exports`는 현재 앱 소스가 아닌 아카이브로 경로를 모두 기록한다. `.env`와 로컬 도구 상태의 비밀값은 복제하지 않는다. 이 문서 생성으로 만들어진 docs/reference 파일은 문서 안내에서 열거한다.\n\n';
let previous='';for(const p of files){const dir=path.posix.dirname(p);if(previous!==dir){inventory+=`\n## ${dir}\n\n| 파일 | 역할 |\n| --- | --- |\n`;previous=dir;}inventory+=`| ${link(p)} | ${fileRole(p)} |\n`;}
inventory+='\n## 디렉터리 단위 기록\n\n| 경로 | 분류 |\n| --- | --- |\n'+opaque.map(x=>`| ${code(x.path+'/')} | ${x.reason} |`).join('\n')+'\n';
fs.writeFileSync(path.join(out,'files.md'),inventory);
const manifest={date:'2026-11-09',javaFiles:java.length,javaMethods,typescriptJavascriptFiles:catalogs.length,typescriptJavascriptFunctions:tsFunctions,listedFiles:files.length,opaqueDirectories:opaque,parseDiagnostics:catalogs.filter(x=>x.diagnostics).map(x=>({path:x.path,count:x.diagnostics})),files:files,referenceFiles:fs.readdirSync(out).filter(x=>x.endsWith('.md'))};
fs.writeFileSync(path.join(out,'coverage.json'),JSON.stringify(manifest,null,2)+'\n');
console.log(JSON.stringify({...manifest,files:undefined,opaqueDirectories:undefined,referenceFiles:undefined},null,2));
