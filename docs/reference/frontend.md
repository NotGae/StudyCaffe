# frontend 파일·함수 참조

[문서 안내](../README.md) · [전체 파일 목록](files.md)

기준: 2026-11-09 현재 로컬 소스(미커밋 변경 포함). 메소드/함수는 Java Compiler Tree API와 TypeScript AST로 추출했다. **호출 대상 목록은 정적 구문 트리 탐색 결과이며 실제 실행 순서가 아니다.** 조건·예외·반환을 함께 읽는다. Java 상속 메소드와 Lombok/record 자동 생성 메소드는 직접 선언 목록에 중복 나열하지 않는다. Java record 구성요소와 Lombok 어노테이션은 타입/필드 목록에서 확인한다. TypeScript 익명 콜백은 위치로 식별한다. 긴 표현식은 일부 축약하며 링크의 원문이 최종 기준이다.


## frontend

### eslint.config.js

소스: [frontend/eslint.config.js](../../frontend/eslint.config.js)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

직접 실행 함수 없음. 선언·상수·스타일/구성값 또는 타입 계약 모듈이다.

## frontend/src

### App.tsx

소스: [frontend/src/App.tsx](../../frontend/src/App.tsx)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **App** `export default function App()`<br>[frontend/src/App.tsx:6](../../frontend/src/App.tsx#L6) | 호출 대상: `useLocation`, `useNavigation`, `useRevalidator`, `useEffect`<br>반환: `JSX 화면/컴포넌트` |
| **callback@10:13** `() =>`<br>[frontend/src/App.tsx:10](../../frontend/src/App.tsx#L10) | 호출 대상: `window.addEventListener`, `document.addEventListener`<br>반환: `() => { window.removeEventListener("focus", refresh); window.removeEventListener("pageshow", refresh); window.removeEventListener("auth-expired", refresh); document.removeEventListener("visibilitychange", refresh); }` |
| **refresh** `() =>`<br>[frontend/src/App.tsx:11](../../frontend/src/App.tsx#L11) | 호출 대상: `revalidate`<br>분기 조건: `document.visibilityState === "visible"` |
| **callback@16:12** `() =>`<br>[frontend/src/App.tsx:16](../../frontend/src/App.tsx#L16) | 호출 대상: `window.removeEventListener`, `document.removeEventListener` |
| **callback@23:13** `() =>`<br>[frontend/src/App.tsx:23](../../frontend/src/App.tsx#L23) | 호출 대상: `window.scrollTo`, `pathname.startsWith`<br>분기 조건: `pathname.startsWith("/login")`<br>값 변경: `document.title = pathname.startsWith("/login") ? "로그인 · StudyCaffe" : "StudyCaffe"` |

## frontend/src/components

### AuthControls.tsx

소스: [frontend/src/components/AuthControls.tsx](../../frontend/src/components/AuthControls.tsx)

AuthControls React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **AuthControls** `export function AuthControls()`<br>[frontend/src/components/AuthControls.tsx:5](../../frontend/src/components/AuthControls.tsx#L5) | 호출 대상: `useRouteLoaderData`, `useRevalidator`, `useState`<br>분기 조건: `revalidator.state === "loading"`; `authStatus === "authenticated"`; `pending`; `authStatus === "anonymous"`<br>반환: `JSX 화면/컴포넌트` |
| **signOut** `async function signOut()`<br>[frontend/src/components/AuthControls.tsx:10](../../frontend/src/components/AuthControls.tsx#L10) | 호출 대상: `setPending`, `setError`, `window.dispatchEvent`, `logout`, `window.location.replace`<br>분기 조건: `err instanceof Error` |
| **callback@24:88** `() =>`<br>[frontend/src/components/AuthControls.tsx:24](../../frontend/src/components/AuthControls.tsx#L24) | 호출 대상: `signOut`<br>반환: `void signOut()` |
| **callback@26:108** `() =>`<br>[frontend/src/components/AuthControls.tsx:26](../../frontend/src/components/AuthControls.tsx#L26) | 호출 대상: `revalidator.revalidate`<br>반환: `void revalidator.revalidate()` |

### ConfirmDialog.tsx

소스: [frontend/src/components/ConfirmDialog.tsx](../../frontend/src/components/ConfirmDialog.tsx)

ConfirmDialog React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **ConfirmDialog** `export function ConfirmDialog({ title, children, pending = false, confirmLabel = "확인", danger = false, onClose, onConfirm }: { title: string; children: ReactNode; pending?: boolean; confirmLabel?: string; danger?: boolean; onClose: () => void; onConfirm: () => void; })`<br>[frontend/src/components/ConfirmDialog.tsx:3](../../frontend/src/components/ConfirmDialog.tsx#L3) | 호출 대상: `useRef`, `useId`, `useEffect`<br>분기 조건: `danger`; `pending`<br>반환: `JSX 화면/컴포넌트` |
| **callback@8:13** `() =>`<br>[frontend/src/components/ConfirmDialog.tsx:8](../../frontend/src/components/ConfirmDialog.tsx#L8) | 호출 대상: `element.showModal`<br>반환: `() => { element.close(); trigger?.focus(); }` |
| **callback@11:12** `() =>`<br>[frontend/src/components/ConfirmDialog.tsx:11](../../frontend/src/components/ConfirmDialog.tsx#L11) | 호출 대상: `element.close`, `trigger?.focus` |
| **callback@13:114** `e =>`<br>[frontend/src/components/ConfirmDialog.tsx:13](../../frontend/src/components/ConfirmDialog.tsx#L13) | 호출 대상: `e.preventDefault`, `onClose`<br>분기 조건: `!pending` |

### LoginButton.tsx

소스: [frontend/src/components/LoginButton.tsx](../../frontend/src/components/LoginButton.tsx)

LoginButton React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **LoginButton** `export function LoginButton({ children = "로그인", className = "", }: { children?: ReactNode; className?: string; })`<br>[frontend/src/components/LoginButton.tsx:5](../../frontend/src/components/LoginButton.tsx#L5) | 호출 대상: `useRouteLoaderData`<br>분기 조건: `authStatus !== "anonymous"`<br>반환: `null`; `JSX 화면/컴포넌트` |

### MyStudyRoom.tsx

소스: [frontend/src/components/MyStudyRoom.tsx](../../frontend/src/components/MyStudyRoom.tsx)

MyStudyRoom React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **MyStudyRoom** `export function MyStudyRoom()`<br>[frontend/src/components/MyStudyRoom.tsx:4](../../frontend/src/components/MyStudyRoom.tsx#L4) | 호출 대상: `useRouteLoaderData`, `useRevalidator`<br>분기 조건: `membership.status === "unauthorized"`; `authStatus !== "authenticated"`; `state === "loading"`; `membership.status === "ready"`; `membership.roomId === null`<br>반환: `JSX 화면/컴포넌트`; `null` |
| **callback@12:142** `() =>`<br>[frontend/src/components/MyStudyRoom.tsx:12](../../frontend/src/components/MyStudyRoom.tsx#L12) | 호출 대상: `revalidate`<br>반환: `void revalidate()` |

### ParticipantGrid.tsx

소스: [frontend/src/components/ParticipantGrid.tsx](../../frontend/src/components/ParticipantGrid.tsx)

온라인 회원 프로필·공부시간·말풍선을 참여자 카드로 표시한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **ProfileAvatar** `function ProfileAvatar({ profile }: { profile?: MemberProfile })`<br>[frontend/src/components/ParticipantGrid.tsx:12](../../frontend/src/components/ParticipantGrid.tsx#L12) | 호출 대상: `useState`, `/^https?:\/\//i.test`, `Array.from`, `profile.name.trim`<br>분기 조건: `safeImage`; `profile`<br>반환: `JSX 화면/컴포넌트` |
| **callback@17:82** `() =>`<br>[frontend/src/components/ParticipantGrid.tsx:17](../../frontend/src/components/ParticipantGrid.tsx#L17) | 호출 대상: `setFailedImage`<br>반환: `setFailedImage(url)` |
| **ParticipantGrid** `export function ParticipantGrid({ roomId, ownerId, myId, presence, studyStatus, roster, bubbles, connected, enabled, refresh }: { roomId: number; ownerId: string; myId: string; presence: PresenceState; studyStatus: RoomStudyStatusState; roster: RosterState; bubbles: Map<string, ChatBubble>; connected: boolean; enabled: boolean; refresh: () => void; })`<br>[frontend/src/components/ParticipantGrid.tsx:20](../../frontend/src/components/ParticipantGrid.tsx#L20) | 호출 대상: `useState`, `onlineParticipants`, `(ids ?? []).filter`, `[presence.error, studyStatus.error, roster.error].filter(Boolean).map`, `[presence.error, studyStatus.error, roster.error].filter`, `participants.map`<br>분기 조건: `connected`; `!enabled`; `!connected \|\| !ids`; `presence.error`; `!ids`; `!participants.length`<br>반환: `JSX 화면/컴포넌트` |
| **callback@28:62** `id =>`<br>[frontend/src/components/ParticipantGrid.tsx:28](../../frontend/src/components/ParticipantGrid.tsx#L28) | 호출 대상: `roster.members.has`<br>반환: `!roster.initialized \|\| roster.members.has(id)` |
| **callback@32:137** `() =>`<br>[frontend/src/components/ParticipantGrid.tsx:32](../../frontend/src/components/ParticipantGrid.tsx#L32) | 호출 대상: `setKickTarget`<br>반환: `setKickTarget(null)` |
| **callback@32:174** `() =>`<br>[frontend/src/components/ParticipantGrid.tsx:32](../../frontend/src/components/ParticipantGrid.tsx#L32) | 호출 대상: `setKickMessage`, `refresh`<br>분기 조건: `moderationAction === "ban"` |
| **callback@34:76** `(error, index) =>`<br>[frontend/src/components/ParticipantGrid.tsx:34](../../frontend/src/components/ParticipantGrid.tsx#L34) | 반환: `<p key={index} role="alert" className="small text-danger">{error}</p>` |
| **callback@37:96** `person =>`<br>[frontend/src/components/ParticipantGrid.tsx:37](../../frontend/src/components/ParticipantGrid.tsx#L37) | 호출 대상: `bubbles.get`, `studyStatus.members.get`, `canKickMember`<br>분기 조건: `person.isMe`; `presence.error`<br>반환: `JSX 화면/컴포넌트` |
| **callback@46:279** `event =>`<br>[frontend/src/components/ParticipantGrid.tsx:46](../../frontend/src/components/ParticipantGrid.tsx#L46) | 호출 대상: `event.currentTarget.closest("details")?.removeAttribute`, `event.currentTarget.closest`, `setKickMessage`, `setModerationAction`, `setKickTarget` |
| **callback@46:550** `event =>`<br>[frontend/src/components/ParticipantGrid.tsx:46](../../frontend/src/components/ParticipantGrid.tsx#L46) | 호출 대상: `event.currentTarget.closest("details")?.removeAttribute`, `event.currentTarget.closest`, `setKickMessage`, `setModerationAction`, `setKickTarget` |

### RoomAccessSettings.tsx

소스: [frontend/src/components/RoomAccessSettings.tsx](../../frontend/src/components/RoomAccessSettings.tsx)

RoomAccessSettings React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다.

<details><summary>타입·인터페이스·enum</summary>

- `type Setting = "PUBLIC" \| "PRIVATE" \| "password";`

</details>

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **RoomAccessSettings** `export function RoomAccessSettings({ room, pending, onPending, onChanged }: { room: StudyRoom; pending: boolean; onPending: (pending: boolean) => void; onChanged: (room: StudyRoom \| undefined, message: string) => Promise<void>; })`<br>[frontend/src/components/RoomAccessSettings.tsx:10](../../frontend/src/components/RoomAccessSettings.tsx#L10) | 호출 대상: `useState`<br>분기 조건: `room.visibility`; `room.visibility === "PRIVATE"`<br>반환: `JSX 화면/컴포넌트` |
| **callback@19:95** `() =>`<br>[frontend/src/components/RoomAccessSettings.tsx:19](../../frontend/src/components/RoomAccessSettings.tsx#L19) | 호출 대상: `setSetting`<br>분기 조건: `room.visibility === "PRIVATE"`<br>반환: `setSetting(room.visibility === "PRIVATE" ? "PUBLIC" : "PRIVATE")` |
| **callback@20:129** `() =>`<br>[frontend/src/components/RoomAccessSettings.tsx:20](../../frontend/src/components/RoomAccessSettings.tsx#L20) | 호출 대상: `setSetting`<br>반환: `setSetting("password")` |
| **callback@22:124** `() =>`<br>[frontend/src/components/RoomAccessSettings.tsx:22](../../frontend/src/components/RoomAccessSettings.tsx#L22) | 호출 대상: `setSetting`<br>반환: `setSetting(null)` |
| **AccessDialog** `function AccessDialog({ setting, room, pending, onPending, onClose, onChanged }: { setting: Setting; room: StudyRoom; pending: boolean; onPending: (pending: boolean) => void; onClose: () => void; onChanged: (room: StudyRoom \| undefined, message: string) => Promise<void>; })`<br>[frontend/src/components/RoomAccessSettings.tsx:26](../../frontend/src/components/RoomAccessSettings.tsx#L26) | 호출 대상: `useId`, `useRef`, `useState`<br>분기 조건: `setting === "password"`; `setting === "PRIVATE"`; `setting === "PUBLIC"`; `validation`<br>반환: `JSX 화면/컴포넌트` |
| **submit** `async function submit()`<br>[frontend/src/components/RoomAccessSettings.tsx:36](../../frontend/src/components/RoomAccessSettings.tsx#L36) | 호출 대상: `setFeedback`, `privateRoomPasswordError`, `setValidation`, `onPending`, `setPassword`, `rooms.changePassword`, `rooms.changeVisibility`, `onChanged`, `onClose`, `roomSettingsFeedback`<br>분기 조건: `pending \|\| locked.current`; `(setting === "password" && room.visibility !== "PRIVATE") \|\| setting === room.visibility`; `needsPassword`; `invalid`; `setting === "password"`; `setting === "PUBLIC"`<br>값 변경: `locked.current = true`; `locked.current = false` |
| **callback@55:176** `() =>`<br>[frontend/src/components/RoomAccessSettings.tsx:55](../../frontend/src/components/RoomAccessSettings.tsx#L55) | 호출 대상: `onClose`<br>분기 조건: `!locked.current` |
| **callback@55:230** `() =>`<br>[frontend/src/components/RoomAccessSettings.tsx:55](../../frontend/src/components/RoomAccessSettings.tsx#L55) | 호출 대상: `submit`<br>반환: `void submit()` |
| **callback@59:39** `event =>`<br>[frontend/src/components/RoomAccessSettings.tsx:59](../../frontend/src/components/RoomAccessSettings.tsx#L59) | 호출 대상: `event.preventDefault`, `submit` |
| **callback@61:279** `event =>`<br>[frontend/src/components/RoomAccessSettings.tsx:61](../../frontend/src/components/RoomAccessSettings.tsx#L61) | 호출 대상: `setPassword`, `setValidation` |

### RoomBanSettings.tsx

소스: [frontend/src/components/RoomBanSettings.tsx](../../frontend/src/components/RoomBanSettings.tsx)

RoomBanSettings React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **RoomBanSettings** `export function RoomBanSettings({ roomId, ownerId, memberId }: { roomId: number; ownerId: string; memberId: string })`<br>[frontend/src/components/RoomBanSettings.tsx:8](../../frontend/src/components/RoomBanSettings.tsx#L8) | 분기 조건: `ownerId !== memberId`<br>반환: `null`; `JSX 화면/컴포넌트` |
| **BanSettings** `function BanSettings({ roomId }: { roomId: number })`<br>[frontend/src/components/RoomBanSettings.tsx:12](../../frontend/src/components/RoomBanSettings.tsx#L12) | 호출 대상: `useState`, `useRef`, `useEffect`, `state.members.map`<br>분기 조건: `state.loading`; `!state.error && !state.members.length`<br>반환: `JSX 화면/컴포넌트` |
| **callback@20:13** `() =>`<br>[frontend/src/components/RoomBanSettings.tsx:20](../../frontend/src/components/RoomBanSettings.tsx#L20) | 호출 대상: `createRoomBanList`, `list.refresh`, `window.addEventListener`<br>값 변경: `controller.current = list`<br>반환: `() => { controller.current = null; list.dispose(); window.removeEventListener("room-ban-changed", refresh); }` |
| **refresh** `(event: Event) =>`<br>[frontend/src/components/RoomBanSettings.tsx:23](../../frontend/src/components/RoomBanSettings.tsx#L23) | 호출 대상: `list.refresh`<br>분기 조건: `(event as CustomEvent<number>).detail === roomId` |
| **callback@25:12** `() =>`<br>[frontend/src/components/RoomBanSettings.tsx:25](../../frontend/src/components/RoomBanSettings.tsx#L25) | 호출 대상: `list.dispose`, `window.removeEventListener`<br>값 변경: `controller.current = null` |
| **submit** `async function submit()`<br>[frontend/src/components/RoomBanSettings.tsx:27](../../frontend/src/components/RoomBanSettings.tsx#L27) | 호출 대상: `setPending`, `setFeedback`, `setMessage`, `unbanRoomMember`, `setTarget`, `current?.refresh`, `banFeedback`<br>분기 조건: `!target \|\| locked.current`; `controller.current !== current`; `controller.current === current`<br>값 변경: `locked.current = true`; `locked.current = false` |
| **callback@40:222** `() =>`<br>[frontend/src/components/RoomBanSettings.tsx:40](../../frontend/src/components/RoomBanSettings.tsx#L40) | 호출 대상: `controller.current?.refresh`<br>반환: `void controller.current?.refresh()` |
| **callback@43:172** `member =>`<br>[frontend/src/components/RoomBanSettings.tsx:43](../../frontend/src/components/RoomBanSettings.tsx#L43) | 호출 대상: `new Date(member.bannedAt).toLocaleString`<br>반환: `<li key={member.memberId} className="d-flex flex-wrap justify-content-between align-items-center gap-2 py-2 border-bottom"><div className="text-break"><strong>{member.name}</strong><br/><time className="small text-body-secondary" dateTime={member.bannedAt}>{new Date(member.bannedAt).toLocaleString("ko-KR", { timeZone: "Asia/Seoul" })} KST</time></div><but…` |
| **callback@43:630** `() =>`<br>[frontend/src/components/RoomBanSettings.tsx:43](../../frontend/src/components/RoomBanSettings.tsx#L43) | 호출 대상: `setTarget`, `setFeedback` |
| **callback@44:98** `() =>`<br>[frontend/src/components/RoomBanSettings.tsx:44](../../frontend/src/components/RoomBanSettings.tsx#L44) | 호출 대상: `setTarget`<br>반환: `setTarget(null)` |
| **callback@44:132** `() =>`<br>[frontend/src/components/RoomBanSettings.tsx:44](../../frontend/src/components/RoomBanSettings.tsx#L44) | 호출 대상: `submit`<br>반환: `void submit()` |

### RoomChat.tsx

소스: [frontend/src/components/RoomChat.tsx](../../frontend/src/components/RoomChat.tsx)

STOMP 연결과 재접속·채팅 이력·참여자/공부/재생 상태를 화면과 연결한다.

<details><summary>타입·인터페이스·enum</summary>

- `type Props = { roomId: number; memberId: string; ownerId: string; timer: ReactNode };`

</details>

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **RoomChat** `export function RoomChat(props: Props)`<br>[frontend/src/components/RoomChat.tsx:24](../../frontend/src/components/RoomChat.tsx#L24) | 반환: `JSX 화면/컴포넌트` |
| **RoomChatSession** `function RoomChatSession({ roomId, memberId, ownerId, timer }: Props)`<br>[frontend/src/components/RoomChat.tsx:25](../../frontend/src/components/RoomChat.tsx#L25) | 호출 대상: `useRevalidator`, `useNavigate`, `useState`, `useRef`, `useEffect`, `useLayoutEffect`, `chatContent`, `messages.map`<br>분기 조건: `showChat`; `unread`; `!showChat`; `history.error`; `history.loading`; `status === "connected"`; `sending`<br>값 변경: `valid = true`<br>반환: `JSX 화면/컴포넌트` |
| **callback@39:67** `() =>`<br>[frontend/src/components/RoomChat.tsx:39](../../frontend/src/components/RoomChat.tsx#L39) | 반환: `new Map()` |
| **callback@58:13** `() =>`<br>[frontend/src/components/RoomChat.tsx:58](../../frontend/src/components/RoomChat.tsx#L58) | 호출 대상: `detectRoomCapabilities(roomId, abort.signal).then(result => { if (!abort.signal.aborted) { setCapabilities(result); setCapError(""); } }).catch`, `detectRoomCapabilities(roomId, abort.signal).then`, `detectRoomCapabilities`<br>반환: `() => abort.abort()` |
| **callback@60:60** `result =>`<br>[frontend/src/components/RoomChat.tsx:60](../../frontend/src/components/RoomChat.tsx#L60) | 호출 대상: `setCapabilities`, `setCapError`<br>분기 조건: `!abort.signal.aborted` |
| **callback@62:14** `error =>`<br>[frontend/src/components/RoomChat.tsx:62](../../frontend/src/components/RoomChat.tsx#L62) | 호출 대상: `setCapError`, `revalidate`<br>분기 조건: `!abort.signal.aborted`; `error instanceof Error` |
| **callback@63:12** `() =>`<br>[frontend/src/components/RoomChat.tsx:63](../../frontend/src/components/RoomChat.tsx#L63) | 호출 대상: `abort.abort`<br>반환: `abort.abort()` |
| **callback@65:13** `() =>`<br>[frontend/src/components/RoomChat.tsx:65](../../frontend/src/components/RoomChat.tsx#L65) | 호출 대상: `createChatHistory`, `createChatBubbles`, `createRoomRoster`, `createChat`, `window.addEventListener`, `document.addEventListener`<br>분기 조건: `!capabilities`; `capabilities.history`; `capabilities.presence`; `capabilities.studyStatus`<br>값 변경: `historyConnection.current = records`; `rosterConnection.current = profiles`; `connection.current = chat`<br>반환: `() => { active = false; membershipCheck.abort(); liveBubbles.dispose(); profiles.dispose(); rosterConnection.current = null; clearTimeout(retry); clearTimeout(echoTimeout.current); records.dispose(); historyConnection.current = null; anchor.current = null; window.removeEventListener("chat-disconnect", disconnect); window.removeEventListener("auth-expired"…` |
| **handleStatus** `function handleStatus(next: ChatStatus, reason?: string, retryable = false)`<br>[frontend/src/components/RoomChat.tsx:71](../../frontend/src/components/RoomChat.tsx#L71) | 호출 대상: `setStatus`, `setNotice`, `setAutoPlayback`, `emptyAutoPlayback`, `profiles.start`, `records.load`, `window.dispatchEvent`, `liveBubbles.clear`, `profiles.dispose`, `clearTimeout`, `setSending`, `checkRoomMembership(roomId, membershipCheck.signal).then(joined => { if (!active \|\| membershipCheck.signal.aborted) return; if (!joined) { records.dispose(); void navigate("/study-rooms?roomExit=revoked", { replace: true }); return; } void revalidate(); setNotice(reason ?? "연결이 끊겼습니다."); if (retryable && reconnectCount.current < 3) { const delay = 2000 * …`, `checkRoomMembership(roomId, membershipCheck.signal).then`, `checkRoomMembership`<br>분기 조건: `!active`; `next !== "connected"`; `next === "connected"`; `next === "error" \|\| next === "disconnected"`; `checkingMembership`<br>값 변경: `awaitingEcho.current = null`; `checkingMembership = true` |
| **callback@86:71** `joined =>`<br>[frontend/src/components/RoomChat.tsx:86](../../frontend/src/components/RoomChat.tsx#L86) | 호출 대상: `records.dispose`, `navigate`, `revalidate`, `setNotice`, `setTimeout`<br>분기 조건: `!active \|\| membershipCheck.signal.aborted`; `!joined`; `retryable && reconnectCount.current < 3`<br>값 변경: `retry = setTimeout(() => { if (active) setAttempt(n => n + 1); }, delay)` |
| **callback@98:32** `() =>`<br>[frontend/src/components/RoomChat.tsx:98](../../frontend/src/components/RoomChat.tsx#L98) | 호출 대상: `setAttempt`<br>분기 조건: `active` |
| **callback@98:63** `n =>`<br>[frontend/src/components/RoomChat.tsx:98](../../frontend/src/components/RoomChat.tsx#L98) | 반환: `n + 1` |
| **callback@100:18** `error =>`<br>[frontend/src/components/RoomChat.tsx:100](../../frontend/src/components/RoomChat.tsx#L100) | 호출 대상: `records.dispose`, `setDraft`, `setHistory`, `setNotice`, `revalidate`<br>분기 조건: `!active \|\| membershipCheck.signal.aborted`; `error instanceof ApiError && error.status === 401` |
| **callback@112:47** `(next, older) =>`<br>[frontend/src/components/RoomChat.tsx:112](../../frontend/src/components/RoomChat.tsx#L112) | 호출 대상: `[...container.querySelectorAll<HTMLElement>("[data-message-id]")].find`, `container.querySelectorAll`, `visible.getBoundingClientRect`, `seen.current.add`, `seen.current.delete`, `seen.current.values().next`, `seen.current.values`, `setHistory`<br>분기 조건: `!active`; `older && list.current`; `visible`<br>값 변경: `anchor.current = { id: visible.dataset.messageId!, top: visible.getBoundingClientRect().top }` |
| **callback@116:96** `el =>`<br>[frontend/src/components/RoomChat.tsx:116](../../frontend/src/components/RoomChat.tsx#L116) | 호출 대상: `el.getBoundingClientRect`, `container.getBoundingClientRect`<br>반환: `el.getBoundingClientRect().bottom > container.getBoundingClientRect().top` |
| **callback@121:18** `current =>`<br>[frontend/src/components/RoomChat.tsx:121](../../frontend/src/components/RoomChat.tsx#L121) | 호출 대상: `mergeChatMessages`<br>반환: `({ ...next, messages: mergeChatMessages(current.messages, next.messages) })` |
| **callback@122:8** `() =>`<br>[frontend/src/components/RoomChat.tsx:122](../../frontend/src/components/RoomChat.tsx#L122) | 호출 대상: `chat.disconnect`, `handleStatus` |
| **callback@125:43** `async () =>`<br>[frontend/src/components/RoomChat.tsx:125](../../frontend/src/components/RoomChat.tsx#L125) | 반환: `({ messages: [], hasNext: false, nextCursor: null })` |
| **callback@127:51** `next =>`<br>[frontend/src/components/RoomChat.tsx:127](../../frontend/src/components/RoomChat.tsx#L127) | 호출 대상: `setBubbles`<br>분기 조건: `active` |
| **callback@128:47** `next =>`<br>[frontend/src/components/RoomChat.tsx:128](../../frontend/src/components/RoomChat.tsx#L128) | 호출 대상: `setRoster`<br>분기 조건: `active` |
| **callback@128:89** `() =>`<br>[frontend/src/components/RoomChat.tsx:128](../../frontend/src/components/RoomChat.tsx#L128) | 호출 대상: `chat.disconnect`, `handleStatus` |
| **playback** `next =>`<br>[frontend/src/components/RoomChat.tsx:134](../../frontend/src/components/RoomChat.tsx#L134) | 호출 대상: `setPlayback`<br>분기 조건: `active` |
| **autoPlayback** `next =>`<br>[frontend/src/components/RoomChat.tsx:135](../../frontend/src/components/RoomChat.tsx#L135) | 호출 대상: `setAutoPlayback`<br>분기 조건: `active` |
| **playlist** `next =>`<br>[frontend/src/components/RoomChat.tsx:136](../../frontend/src/components/RoomChat.tsx#L136) | 호출 대상: `setPlaylist`<br>분기 조건: `active` |
| **refreshRoster** `() =>`<br>[frontend/src/components/RoomChat.tsx:137](../../frontend/src/components/RoomChat.tsx#L137) | 호출 대상: `profiles.refresh`<br>분기 조건: `active` |
| **message** `message =>`<br>[frontend/src/components/RoomChat.tsx:138](../../frontend/src/components/RoomChat.tsx#L138) | 호출 대상: `liveBubbles.receive`, `seen.current.has`, `setUnread`, `clearTimeout`, `setSending`, `setNotice`, `records.receive`<br>분기 조건: `!active`; `!seen.current.has(message.id) && !follow.current`; `message.senderId === memberId && message.content === awaitingEcho.current`<br>값 변경: `awaitingEcho.current = null` |
| **callback@141:73** `n =>`<br>[frontend/src/components/RoomChat.tsx:141](../../frontend/src/components/RoomChat.tsx#L141) | 반환: `n + 1` |
| **callback@147:41** `next =>`<br>[frontend/src/components/RoomChat.tsx:147](../../frontend/src/components/RoomChat.tsx#L147) | 호출 대상: `setPresence`, `profiles.online`<br>분기 조건: `active` |
| **callback@148:47** `next =>`<br>[frontend/src/components/RoomChat.tsx:148](../../frontend/src/components/RoomChat.tsx#L148) | 호출 대상: `setStudyStatus`<br>분기 조건: `active` |
| **disconnect** `(event?: Event) =>`<br>[frontend/src/components/RoomChat.tsx:152](../../frontend/src/components/RoomChat.tsx#L152) | 호출 대상: `membershipCheck.abort`, `liveBubbles.clear`, `profiles.dispose`, `clearTimeout`, `records.dispose`, `chat.disconnect`, `setSending`, `setHistory`, `setDraft`, `setAutoPlayback`, `emptyAutoPlayback`, `setStatus`, `setNotice`<br>분기 조건: `event?.type === "auth-expired"`<br>값 변경: `awaitingEcho.current = null` |
| **sync** `() =>`<br>[frontend/src/components/RoomChat.tsx:160](../../frontend/src/components/RoomChat.tsx#L160) | 호출 대상: `chat.refreshPresence`, `chat.refreshStudyStatus`, `profiles.refresh`<br>분기 조건: `document.visibilityState === "visible"` |
| **restore** `() =>`<br>[frontend/src/components/RoomChat.tsx:161](../../frontend/src/components/RoomChat.tsx#L161) | 호출 대상: `liveBubbles.clear`, `sync`, `chat.refreshPlaylist`, `chat.refreshPlayback`, `chat.refreshAutoPlayback`<br>분기 조건: `document.visibilityState === "visible"` |
| **callback@163:12** `() =>`<br>[frontend/src/components/RoomChat.tsx:163](../../frontend/src/components/RoomChat.tsx#L163) | 호출 대상: `membershipCheck.abort`, `liveBubbles.dispose`, `profiles.dispose`, `clearTimeout`, `records.dispose`, `window.removeEventListener`, `document.removeEventListener`, `chat.disconnect`<br>값 변경: `active = false`; `rosterConnection.current = null`; `historyConnection.current = null`; `anchor.current = null`; `connection.current = null` |
| **callback@172:19** `() =>`<br>[frontend/src/components/RoomChat.tsx:172](../../frontend/src/components/RoomChat.tsx#L172) | 호출 대상: `list.current.querySelector`, `el.getBoundingClientRect`<br>분기 조건: `anchor.current && list.current`; `el`; `follow.current && list.current`<br>값 변경: `list.current.scrollTop += el.getBoundingClientRect().top - anchor.current.top`; `anchor.current = null`; `list.current.scrollTop = list.current.scrollHeight` |
| **send** `function send(event: React.FormEvent<HTMLFormElement>)`<br>[frontend/src/components/RoomChat.tsx:180](../../frontend/src/components/RoomChat.tsx#L180) | 호출 대상: `event.preventDefault`, `chatContent`, `setSending`, `connection.current.send`, `setDraft`, `setNotice`, `setTimeout`<br>분기 조건: `awaitingEcho.current \|\| status !== "connected"`; `!connection.current`; `error instanceof Error`<br>값 변경: `awaitingEcho.current = content`; `echoTimeout.current = setTimeout(() => { awaitingEcho.current = null; setSending(false); setNotice("수신을 확인하지 못했습니다. 메시지 목록을 확인해 주세요. 자동 재전송하지 않습니다."); }, 8000)`; `awaitingEcho.current = null`<br>예외: `new Error("채팅 연결을 확인해 주세요.")` |
| **callback@186:40** `() =>`<br>[frontend/src/components/RoomChat.tsx:186](../../frontend/src/components/RoomChat.tsx#L186) | 호출 대상: `setSending`, `setNotice`<br>값 변경: `awaitingEcho.current = null` |
| **callback@189:318** `() =>`<br>[frontend/src/components/RoomChat.tsx:189](../../frontend/src/components/RoomChat.tsx#L189) | 호출 대상: `setShowChat`<br>값 변경: `follow.current = false` |
| **callback@189:338** `v =>`<br>[frontend/src/components/RoomChat.tsx:189](../../frontend/src/components/RoomChat.tsx#L189) | 반환: `!v` |
| **callback@191:233** `() =>`<br>[frontend/src/components/RoomChat.tsx:191](../../frontend/src/components/RoomChat.tsx#L191) | 호출 대상: `connection.current?.refreshPresence`, `connection.current?.refreshStudyStatus`, `rosterConnection.current?.refresh` |
| **callback@193:220** `snapshot =>`<br>[frontend/src/components/RoomChat.tsx:193](../../frontend/src/components/RoomChat.tsx#L193) | 호출 대상: `connection.current?.applyPlayback`<br>반환: `connection.current?.applyPlayback(snapshot)` |
| **callback@193:291** `action =>`<br>[frontend/src/components/RoomChat.tsx:193](../../frontend/src/components/RoomChat.tsx#L193) | 호출 대상: `connection.current?.changeAutoPlayback`, `Promise.reject`<br>반환: `connection.current?.changeAutoPlayback(action) ?? Promise.reject(new Error("자동재생 서버 연결을 확인해 주세요."))` |
| **callback@193:411** `() =>`<br>[frontend/src/components/RoomChat.tsx:193](../../frontend/src/components/RoomChat.tsx#L193) | 호출 대상: `connection.current?.refreshPlayback`, `connection.current?.refreshPlaylist`, `connection.current?.refreshAutoPlayback` |
| **callback@194:218** `action =>`<br>[frontend/src/components/RoomChat.tsx:194](../../frontend/src/components/RoomChat.tsx#L194) | 호출 대상: `connection.current?.changeAutoPlayback`, `Promise.reject`<br>반환: `connection.current?.changeAutoPlayback(action) ?? Promise.reject(new Error("자동재생 서버 연결을 확인해 주세요."))` |
| **callback@194:338** `() =>`<br>[frontend/src/components/RoomChat.tsx:194](../../frontend/src/components/RoomChat.tsx#L194) | 호출 대상: `connection.current?.refreshPlaylist`, `connection.current?.refreshPlayback`, `connection.current?.refreshAutoPlayback` |
| **callback@197:138** `() =>`<br>[frontend/src/components/RoomChat.tsx:197](../../frontend/src/components/RoomChat.tsx#L197) | 호출 대상: `setCapAttempt`<br>반환: `setCapAttempt(n => n + 1)` |
| **callback@197:158** `n =>`<br>[frontend/src/components/RoomChat.tsx:197](../../frontend/src/components/RoomChat.tsx#L197) | 반환: `n + 1` |
| **callback@200:179** `() =>`<br>[frontend/src/components/RoomChat.tsx:200](../../frontend/src/components/RoomChat.tsx#L200) | 호출 대상: `historyConnection.current?.load`<br>반환: `void historyConnection.current?.load()` |
| **callback@201:171** `() =>`<br>[frontend/src/components/RoomChat.tsx:201](../../frontend/src/components/RoomChat.tsx#L201) | 호출 대상: `setUnread`, `historyConnection.current?.load`<br>분기 조건: `el`; `follow.current`; `el.scrollTop < 48 && capabilities?.history && history.initialized && !history.error && status === "connected"`<br>값 변경: `follow.current = el.scrollHeight - el.scrollTop - el.clientHeight < 48` |
| **callback@206:23** `message =>`<br>[frontend/src/components/RoomChat.tsx:206](../../frontend/src/components/RoomChat.tsx#L206) | 호출 대상: `chatTime`<br>분기 조건: `message.senderId === memberId`<br>반환: `<article key={message.id} data-message-id={message.id} className={ˋchat-message ${message.senderId === memberId ? "mine" : ""}ˋ}><div className="chat-message-meta"><strong>{message.senderName}{message.senderId === memberId && " (나)"}</strong><time dateTime={message.createdAt}>{chatTime(message.createdAt)}</time></div><p>{message.content}</p></article>` |
| **callback@208:92** `() =>`<br>[frontend/src/components/RoomChat.tsx:208](../../frontend/src/components/RoomChat.tsx#L208) | 호출 대상: `setUnread`<br>분기 조건: `list.current`<br>값 변경: `follow.current = true`; `list.current.scrollTop = list.current.scrollHeight` |
| **callback@210:119** `() =>`<br>[frontend/src/components/RoomChat.tsx:210](../../frontend/src/components/RoomChat.tsx#L210) | 호출 대상: `setSending`, `setStatus`, `setNotice`, `setAttempt`<br>값 변경: `reconnectCount.current = 0`; `awaitingEcho.current = null` |
| **callback@210:254** `n =>`<br>[frontend/src/components/RoomChat.tsx:210](../../frontend/src/components/RoomChat.tsx#L210) | 반환: `n + 1` |
| **callback@211:301** `e =>`<br>[frontend/src/components/RoomChat.tsx:211](../../frontend/src/components/RoomChat.tsx#L211) | 호출 대상: `setDraft`<br>반환: `setDraft(e.target.value)` |
| **callback@211:343** `e =>`<br>[frontend/src/components/RoomChat.tsx:211](../../frontend/src/components/RoomChat.tsx#L211) | 호출 대상: `e.preventDefault`, `e.currentTarget.form?.requestSubmit`<br>분기 조건: `e.key === "Enter" && !e.shiftKey && !e.nativeEvent.isComposing && e.keyCode !== 229`; `valid && !sending` |

### RoomError.tsx

소스: [frontend/src/components/RoomError.tsx](../../frontend/src/components/RoomError.tsx)

RoomError React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **RoomError** `export function RoomError()`<br>[frontend/src/components/RoomError.tsx:2](../../frontend/src/components/RoomError.tsx#L2) | 호출 대상: `useRouteError`, `useRevalidator`<br>분기 조건: `error instanceof Error`<br>반환: `JSX 화면/컴포넌트` |
| **callback@5:284** `() =>`<br>[frontend/src/components/RoomError.tsx:5](../../frontend/src/components/RoomError.tsx#L5) | 호출 대상: `revalidator.revalidate`<br>반환: `void revalidator.revalidate()` |

### RoomForm.tsx

소스: [frontend/src/components/RoomForm.tsx](../../frontend/src/components/RoomForm.tsx)

RoomForm React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **RoomForm** `export function RoomForm({ room, pending, onSubmit }: { room?: StudyRoom; pending: boolean; onSubmit: (input: RoomCreateInput) => Promise<void> })`<br>[frontend/src/components/RoomForm.tsx:5](../../frontend/src/components/RoomForm.tsx#L5) | 호출 대상: `useState`, `name.trim`<br>분기 조건: `passwordError`; `showPassword`; `pending`; `room`<br>반환: `JSX 화면/컴포넌트` |
| **submit** `function submit(event: FormEvent<HTMLFormElement>)`<br>[frontend/src/components/RoomForm.tsx:13](../../frontend/src/components/RoomForm.tsx#L13) | 호출 대상: `event.preventDefault`, `privateRoomPasswordError`, `setPasswordError`, `onSubmit`, `name.trim`, `Number`<br>분기 조건: `pending`; `!room && visibility === "PRIVATE"`; `error`; `!room`; `visibility === "PRIVATE"` |
| **callback@22:119** `e =>`<br>[frontend/src/components/RoomForm.tsx:22](../../frontend/src/components/RoomForm.tsx#L22) | 호출 대상: `setName`<br>반환: `setName(e.target.value)` |
| **callback@23:127** `e =>`<br>[frontend/src/components/RoomForm.tsx:23](../../frontend/src/components/RoomForm.tsx#L23) | 호출 대상: `setDescription`<br>반환: `setDescription(e.target.value)` |
| **callback@24:154** `e =>`<br>[frontend/src/components/RoomForm.tsx:24](../../frontend/src/components/RoomForm.tsx#L24) | 호출 대상: `setCapacity`<br>반환: `setCapacity(e.target.value)` |
| **callback@26:103** `e =>`<br>[frontend/src/components/RoomForm.tsx:26](../../frontend/src/components/RoomForm.tsx#L26) | 호출 대상: `setVisibility`, `setPassword`, `setShowPassword`, `setPasswordError` |
| **callback@32:356** `e =>`<br>[frontend/src/components/RoomForm.tsx:32](../../frontend/src/components/RoomForm.tsx#L32) | 호출 대상: `setPassword`, `setPasswordError` |
| **callback@33:138** `() =>`<br>[frontend/src/components/RoomForm.tsx:33](../../frontend/src/components/RoomForm.tsx#L33) | 호출 대상: `setShowPassword`<br>반환: `setShowPassword(!showPassword)` |

### RoomJoinDialog.tsx

소스: [frontend/src/components/RoomJoinDialog.tsx](../../frontend/src/components/RoomJoinDialog.tsx)

RoomJoinDialog React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **RoomJoinDialog** `export function RoomJoinDialog({ pending, feedback, onClose, onSubmit }: { pending: boolean; feedback: RoomActionFeedback \| null; onClose: () => void; onSubmit: (password: string) => Promise<void>; })`<br>[frontend/src/components/RoomJoinDialog.tsx:6](../../frontend/src/components/RoomJoinDialog.tsx#L6) | 호출 대상: `useRef`, `useId`, `useState`, `useEffect`<br>분기 조건: `visible`; `validation`; `pending`<br>반환: `JSX 화면/컴포넌트` |
| **callback@16:13** `() =>`<br>[frontend/src/components/RoomJoinDialog.tsx:16](../../frontend/src/components/RoomJoinDialog.tsx#L16) | 호출 대상: `element.showModal`<br>반환: `() => { element.close(); trigger?.focus(); }` |
| **callback@20:12** `() =>`<br>[frontend/src/components/RoomJoinDialog.tsx:20](../../frontend/src/components/RoomJoinDialog.tsx#L20) | 호출 대상: `element.close`, `trigger?.focus` |
| **submit** `async function submit(event: FormEvent<HTMLFormElement>)`<br>[frontend/src/components/RoomJoinDialog.tsx:22](../../frontend/src/components/RoomJoinDialog.tsx#L22) | 호출 대상: `event.preventDefault`, `password.trim`, `setValidation`, `setPassword`, `setVisible`, `onSubmit`<br>분기 조건: `pending \|\| locked.current`; `!password.trim()`<br>값 변경: `locked.current = true`; `locked.current = false` |
| **callback@31:114** `event =>`<br>[frontend/src/components/RoomJoinDialog.tsx:31](../../frontend/src/components/RoomJoinDialog.tsx#L31) | 호출 대상: `event.preventDefault`, `onClose`<br>분기 조건: `!pending && !locked.current` |
| **callback@32:21** `event =>`<br>[frontend/src/components/RoomJoinDialog.tsx:32](../../frontend/src/components/RoomJoinDialog.tsx#L32) | 호출 대상: `submit`<br>반환: `void submit(event)` |
| **callback@38:308** `event =>`<br>[frontend/src/components/RoomJoinDialog.tsx:38](../../frontend/src/components/RoomJoinDialog.tsx#L38) | 호출 대상: `setPassword`, `setValidation` |
| **callback@39:127** `() =>`<br>[frontend/src/components/RoomJoinDialog.tsx:39](../../frontend/src/components/RoomJoinDialog.tsx#L39) | 호출 대상: `setVisible`<br>반환: `setVisible(!visible)` |

### RoomKickDialog.tsx

소스: [frontend/src/components/RoomKickDialog.tsx](../../frontend/src/components/RoomKickDialog.tsx)

RoomKickDialog React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **RoomKickDialog** `export function RoomKickDialog({ roomId, myId, ownerId, target, onClose, onKicked, action = "kick" }: { action?: "kick" \| "ban"; roomId: number; myId: string; ownerId: string; target: MemberProfile; onClose: () => void; onKicked: () => void; })`<br>[frontend/src/components/RoomKickDialog.tsx:10](../../frontend/src/components/RoomKickDialog.tsx#L10) | 호출 대상: `useRef`, `useState`, `useRevalidator`<br>분기 조건: `action === "ban"`<br>반환: `JSX 화면/컴포넌트` |
| **submit** `async function submit()`<br>[frontend/src/components/RoomKickDialog.tsx:17](../../frontend/src/components/RoomKickDialog.tsx#L17) | 호출 대상: `canKickMember`, `setPending`, `setError`, `banRoomMember`, `kickStudyRoomMember`, `banFeedback`, `kickFeedback`, `window.dispatchEvent`, `onKicked`, `onClose`, `revalidate`<br>분기 조건: `locked.current \|\| !canKickMember(myId, ownerId, target.memberId)`; `action === "ban"`<br>값 변경: `locked.current = true`; `locked.current = false` |
| **callback@25:176** `() =>`<br>[frontend/src/components/RoomKickDialog.tsx:25](../../frontend/src/components/RoomKickDialog.tsx#L25) | 호출 대상: `submit`<br>반환: `void submit()` |

### RoomMembershipPolicy.tsx

소스: [frontend/src/components/RoomMembershipPolicy.tsx](../../frontend/src/components/RoomMembershipPolicy.tsx)

RoomMembershipPolicy React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **RoomActionError** `export function RoomActionError({ feedback }: { feedback: RoomActionFeedback \| null })`<br>[frontend/src/components/RoomMembershipPolicy.tsx:3](../../frontend/src/components/RoomMembershipPolicy.tsx#L3) | 분기 조건: `!feedback`<br>반환: `null`; `JSX 화면/컴포넌트` |
| **RoomMembershipPolicy** `export function RoomMembershipPolicy()`<br>[frontend/src/components/RoomMembershipPolicy.tsx:7](../../frontend/src/components/RoomMembershipPolicy.tsx#L7) | 반환: `JSX 화면/컴포넌트` |

### RoomPlayback.tsx

소스: [frontend/src/components/RoomPlayback.tsx](../../frontend/src/components/RoomPlayback.tsx)

방장 재생 제어와 revision 일치 검사, YouTubeWatchPlayer 연결.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **RoomPlayback** `export function RoomPlayback({ roomId, memberId, ownerId, state, playlist, autoPlayback, connected, apply, refresh, onAutoAction }: { roomId: number; memberId: string; ownerId: string; state: PlaybackState; playlist: PlaylistState; autoPlayback: AutoPlaybackState; connected: boolean; apply: (snapshot: PlaybackSnapshot) => void; refresh: () => void; onAuto…`<br>[frontend/src/components/RoomPlayback.tsx:10](../../frontend/src/components/RoomPlayback.tsx#L10) | 호출 대상: `useState`, `useRef`, `useEffect`, `manualPlaybackAllowed`, `autoPlaybackControls`, `[autoPlayback.error, state.error, error].filter(Boolean).map`, `[autoPlayback.error, state.error, error].filter`, `playbackPositionText`, `new Date(snapshot.serverTime).toLocaleString`<br>분기 조건: `!connected`; `refreshing \|\| !currentAuto \|\| !snapshot`; `!enabled`; `waiting`; `connected && !refreshing && currentAuto`; `currentAuto.stopReason === "OWNER_OFFLINE"`; `currentAuto.stopReason === "MANUAL"`; `connected && enabled`; `currentAuto.autoPlaybackEnabled`; `controls.reason`; `pausedManaged`<br>반환: `JSX 화면/컴포넌트` |
| **callback@31:13** `() =>`<br>[frontend/src/components/RoomPlayback.tsx:31](../../frontend/src/components/RoomPlayback.tsx#L31) | 값 변경: `lifetime.current = abort`<br>반환: `() => { abort.abort(); lifetime.current = null; }` |
| **callback@34:12** `() =>`<br>[frontend/src/components/RoomPlayback.tsx:34](../../frontend/src/components/RoomPlayback.tsx#L34) | 호출 대상: `abort.abort`<br>값 변경: `lifetime.current = null` |
| **submit** `async function submit(action: "pause" \| "resume" \| "seek" \| "stop")`<br>[frontend/src/components/RoomPlayback.tsx:58](../../frontend/src/components/RoomPlayback.tsx#L58) | 호출 대상: `playbackPositionInput`, `setError`, `setPending`, `setNotice`, `changePlayback`, `apply`, `playbackFeedback`, `refresh`<br>분기 조건: `!owner \|\| !enabled \|\| busy \|\| !snapshot \|\| locked.current \|\| !lifetime.current`; `action === "seek"`; `abort.signal.aborted`; `!abort.signal.aborted`<br>값 변경: `command = { action, positionMs: playbackPositionInput(position) }`; `command = { action }`; `locked.current = true`; `locked.current = false` |
| **submitAuto** `async function submitAuto(action: AutoPlaybackAction)`<br>[frontend/src/components/RoomPlayback.tsx:79](../../frontend/src/components/RoomPlayback.tsx#L79) | 호출 대상: `setPending`, `setAutoError`, `setAutoNotice`, `onAutoAction`, `autoPlaybackFeedback`, `refresh`<br>분기 조건: `!controls[action] \|\| locked.current \|\| !lifetime.current`; `abort.signal.aborted`; `!abort.signal.aborted`<br>값 변경: `locked.current = true`; `locked.current = false` |
| **callback@124:67** `(message, index) =>`<br>[frontend/src/components/RoomPlayback.tsx:124](../../frontend/src/components/RoomPlayback.tsx#L124) | 반환: `<p key={index} role="alert" className="small text-danger">{message}</p>` |
| **callback@130:164** `() =>`<br>[frontend/src/components/RoomPlayback.tsx:130](../../frontend/src/components/RoomPlayback.tsx#L130) | 호출 대상: `submitAuto`<br>반환: `void submitAuto("start")` |
| **callback@131:180** `() =>`<br>[frontend/src/components/RoomPlayback.tsx:131](../../frontend/src/components/RoomPlayback.tsx#L131) | 호출 대상: `submitAuto`<br>반환: `void submitAuto("stop")` |
| **callback@132:144** `() =>`<br>[frontend/src/components/RoomPlayback.tsx:132](../../frontend/src/components/RoomPlayback.tsx#L132) | 호출 대상: `submitAuto`<br>반환: `void submitAuto("skip")` |
| **callback@153:141** `e =>`<br>[frontend/src/components/RoomPlayback.tsx:153](../../frontend/src/components/RoomPlayback.tsx#L153) | 호출 대상: `setPosition`<br>반환: `setPosition(e.target.value)` |
| **callback@155:158** `() =>`<br>[frontend/src/components/RoomPlayback.tsx:155](../../frontend/src/components/RoomPlayback.tsx#L155) | 호출 대상: `submit`<br>반환: `void submit("pause")` |
| **callback@155:309** `() =>`<br>[frontend/src/components/RoomPlayback.tsx:155](../../frontend/src/components/RoomPlayback.tsx#L155) | 호출 대상: `submit`<br>반환: `void submit("resume")` |
| **callback@155:472** `() =>`<br>[frontend/src/components/RoomPlayback.tsx:155](../../frontend/src/components/RoomPlayback.tsx#L155) | 호출 대상: `submit`<br>반환: `void submit("seek")` |
| **callback@155:633** `() =>`<br>[frontend/src/components/RoomPlayback.tsx:155](../../frontend/src/components/RoomPlayback.tsx#L155) | 호출 대상: `submit`<br>반환: `void submit("stop")` |

### RoomPlaylist.tsx

소스: [frontend/src/components/RoomPlaylist.tsx](../../frontend/src/components/RoomPlaylist.tsx)

영상 신청, 순서 이동, 삭제 확인과 현재 FIFO 상태 안내 UI.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Thumbnail** `function Thumbnail({ videoId }: { videoId: string })`<br>[frontend/src/components/RoomPlaylist.tsx:17](../../frontend/src/components/RoomPlaylist.tsx#L17) | 호출 대상: `useState`<br>분기 조건: `failed`<br>반환: `JSX 화면/컴포넌트` |
| **callback@23:47** `() =>`<br>[frontend/src/components/RoomPlaylist.tsx:23](../../frontend/src/components/RoomPlaylist.tsx#L23) | 호출 대상: `setFailed`<br>반환: `setFailed(true)` |
| **RoomPlaylist** `export function RoomPlaylist({ roomId, memberId, ownerId, state, autoPlayback, playback, connected, refresh, onAutoAction }: { roomId: number; memberId: string; ownerId: string; state: PlaylistState; autoPlayback: AutoPlaybackState; playback: PlaybackState; connected: boolean; refresh: () => void; onAutoAction: (action: AutoPlaybackAction) => Promise<Auto…`<br>[frontend/src/components/RoomPlaylist.tsx:27](../../frontend/src/components/RoomPlaylist.tsx#L27) | 호출 대상: `useState`, `useRef`, `useEffect`, `playlistQueuePolicy`, `autoPlaybackControls`, `url.trim`, `snapshot?.items.map`<br>분기 조건: `!connected`; `state.loading \|\| autoPlayback.loading \|\| playback.loading \|\| !autoPlayback.snapshot`; `snapshot?.watchEnabled === false`; `autoPlayback.snapshot.stopReason === "OWNER_OFFLINE"`; `autoPlayback.snapshot.status === "PAUSED"`; `autoPlayback.snapshot.status === "PLAYING"`; `autoPlayback.snapshot.autoPlaybackEnabled`; `snapshot?.watchEnabled`; `snapshot && snapshot.items.length > 4`<br>반환: `JSX 화면/컴포넌트` |
| **callback@45:13** `() =>`<br>[frontend/src/components/RoomPlaylist.tsx:45](../../frontend/src/components/RoomPlaylist.tsx#L45) | 값 변경: `lifetime.current = abort`<br>반환: `() => { abort.abort(); lifetime.current = null; }` |
| **callback@48:12** `() =>`<br>[frontend/src/components/RoomPlaylist.tsx:48](../../frontend/src/components/RoomPlaylist.tsx#L48) | 호출 대상: `abort.abort`<br>값 변경: `lifetime.current = null` |
| **mutate** `async function mutate(action: "add" \| "delete" \| "order" \| "settings", request: (signal: AbortSignal) => Promise<unknown>, success: string)`<br>[frontend/src/components/RoomPlaylist.tsx:62](../../frontend/src/components/RoomPlaylist.tsx#L62) | 호출 대상: `setPending`, `setError`, `setNotice`, `request`, `setUrl`, `setTarget`, `playlistFeedback`, `refresh`<br>분기 조건: `locked.current \|\| busy \|\| !lifetime.current`; `abort.signal.aborted`; `action === "add"`; `!abort.signal.aborted`<br>값 변경: `locked.current = true`; `locked.current = false` |
| **add** `function add(event: React.FormEvent<HTMLFormElement>)`<br>[frontend/src/components/RoomPlaylist.tsx:84](../../frontend/src/components/RoomPlaylist.tsx#L84) | 호출 대상: `event.preventDefault`, `youtubeUrl`, `setError`, `mutate`<br>분기 조건: `busy \|\| !snapshot?.watchEnabled` |
| **callback@88:24** `signal =>`<br>[frontend/src/components/RoomPlaylist.tsx:88](../../frontend/src/components/RoomPlaylist.tsx#L88) | 호출 대상: `addPlaylistVideo`<br>반환: `addPlaylistVideo(roomId, url, signal)` |
| **move** `function move(index: number, step: -1 \| 1)`<br>[frontend/src/components/RoomPlaylist.tsx:91](../../frontend/src/components/RoomPlaylist.tsx#L91) | 호출 대상: `reorderedPlaylistIds`, `mutate`<br>분기 조건: `!owner \|\| managedBusy \|\| !snapshot`; `!ids` |
| **callback@95:26** `signal =>`<br>[frontend/src/components/RoomPlaylist.tsx:95](../../frontend/src/components/RoomPlaylist.tsx#L95) | 호출 대상: `reorderPlaylist`<br>반환: `reorderPlaylist(roomId, ids, signal)` |
| **skipCurrent** `async function skipCurrent(itemId: number)`<br>[frontend/src/components/RoomPlaylist.tsx:98](../../frontend/src/components/RoomPlaylist.tsx#L98) | 호출 대상: `setPending`, `setError`, `setNotice`, `onAutoAction`, `autoPlaybackFeedback`, `refresh`<br>분기 조건: `!owner \|\| !policy.canManageItems \|\| !autoControls.skip \|\| policy.currentItemId !== itemId \|\| locked.current \|\| !lifetime.current`; `!abort.signal.aborted`<br>값 변경: `locked.current = true`; `locked.current = false` |
| **callback@142:18** `() =>`<br>[frontend/src/components/RoomPlaylist.tsx:142](../../frontend/src/components/RoomPlaylist.tsx#L142) | 호출 대상: `mutate`<br>반환: `void mutate("settings", signal => setWatchEnabled(roomId, !snapshot!.watchEnabled, signal), "같이보기 설정을 변경했습니다.")` |
| **callback@142:48** `signal =>`<br>[frontend/src/components/RoomPlaylist.tsx:142](../../frontend/src/components/RoomPlaylist.tsx#L142) | 호출 대상: `setWatchEnabled`<br>반환: `setWatchEnabled(roomId, !snapshot!.watchEnabled, signal)` |
| **callback@155:33** `e =>`<br>[frontend/src/components/RoomPlaylist.tsx:155](../../frontend/src/components/RoomPlaylist.tsx#L155) | 호출 대상: `setUrl`<br>반환: `setUrl(e.target.value)` |
| **callback@167:28** `(item, index) =>`<br>[frontend/src/components/RoomPlaylist.tsx:167](../../frontend/src/components/RoomPlaylist.tsx#L167) | 호출 대상: `canDeletePlaylistItem`, `reorderedPlaylistIds`<br>분기 조건: `current`; `!connected \|\| !policy.canManageItems`; `autoPlayback.snapshot?.status === "PAUSED"`; `owner`<br>반환: `JSX 화면/컴포넌트` |
| **callback@188:26** `() =>`<br>[frontend/src/components/RoomPlaylist.tsx:188](../../frontend/src/components/RoomPlaylist.tsx#L188) | 호출 대상: `move`<br>반환: `move(index, -1)` |
| **callback@191:26** `() =>`<br>[frontend/src/components/RoomPlaylist.tsx:191](../../frontend/src/components/RoomPlaylist.tsx#L191) | 호출 대상: `move`<br>반환: `move(index, 1)` |
| **callback@196:26** `() =>`<br>[frontend/src/components/RoomPlaylist.tsx:196](../../frontend/src/components/RoomPlaylist.tsx#L196) | 호출 대상: `skipCurrent`<br>반환: `void skipCurrent(item.id)` |
| **callback@199:47** `() =>`<br>[frontend/src/components/RoomPlaylist.tsx:199](../../frontend/src/components/RoomPlaylist.tsx#L199) | 호출 대상: `setError`, `setTarget` |
| **callback@212:16** `() =>`<br>[frontend/src/components/RoomPlaylist.tsx:212](../../frontend/src/components/RoomPlaylist.tsx#L212) | 호출 대상: `setTarget`, `setError` |
| **callback@213:18** `() =>`<br>[frontend/src/components/RoomPlaylist.tsx:213](../../frontend/src/components/RoomPlaylist.tsx#L213) | 호출 대상: `snapshot?.items.find`, `canRemoveQueuedItem`, `mutate`, `setTarget`, `setError`, `refresh`<br>분기 조건: `latest && canRemoveQueuedItem(memberId, ownerId, latest, policy) && !busy` |
| **callback@214:45** `item =>`<br>[frontend/src/components/RoomPlaylist.tsx:214](../../frontend/src/components/RoomPlaylist.tsx#L214) | 반환: `item.id === target.id` |
| **callback@216:33** `signal =>`<br>[frontend/src/components/RoomPlaylist.tsx:216](../../frontend/src/components/RoomPlaylist.tsx#L216) | 호출 대상: `deletePlaylistVideo`<br>반환: `deletePlaylistVideo(roomId, target.id, signal)` |

### RoomPresence.tsx

소스: [frontend/src/components/RoomPresence.tsx](../../frontend/src/components/RoomPresence.tsx)

RoomPresence React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **RoomPresence** `export function RoomPresence({ state, studyStatus, connected, memberId, refresh }: { state: PresenceState; studyStatus: RoomStudyStatusState; connected: boolean; memberId: string; refresh: () => void; })`<br>[frontend/src/components/RoomPresence.tsx:7](../../frontend/src/components/RoomPresence.tsx#L7) | 호출 대상: `state.snapshot.onlineMemberIds.map`<br>분기 조건: `!connected`; `state.error`; `state.snapshot.onlineCount === 0`<br>반환: `JSX 화면/컴포넌트` |
| **callback@28:45** `id =>`<br>[frontend/src/components/RoomPresence.tsx:28](../../frontend/src/components/RoomPresence.tsx#L28) | 호출 대상: `studyStatus.members.get`<br>분기 조건: `id === memberId`<br>반환: `<li key={id} className="small mb-1" style={{ overflowWrap: "anywhere" }}> <span className="text-success" aria-hidden="true">● </span>{id === memberId ? "나" : "회원"} <span className="text-body-secondary">{id}</span> <MemberStudyStatus value={studyStatus.members.get(id)} /> </li>` |
| **MemberStudyStatus** `export function MemberStudyStatus({ value }: { value?: TimedStudyStatus })`<br>[frontend/src/components/RoomPresence.tsx:37](../../frontend/src/components/RoomPresence.tsx#L37) | 호출 대상: `useState`, `useEffect`, `formatDuration`, `timedStudySeconds`<br>분기 조건: `!value`; `status === "STUDYING"`; `status === "PAUSED"`<br>반환: `JSX 화면/컴포넌트` |
| **callback@38:34** `() =>`<br>[frontend/src/components/RoomPresence.tsx:38](../../frontend/src/components/RoomPresence.tsx#L38) | 호출 대상: `performance.now`<br>반환: `performance.now()` |
| **callback@40:13** `() =>`<br>[frontend/src/components/RoomPresence.tsx:40](../../frontend/src/components/RoomPresence.tsx#L40) | 호출 대상: `window.setInterval`, `document.addEventListener`<br>분기 조건: `!studying`<br>반환: `() => { window.clearInterval(interval); document.removeEventListener("visibilitychange", update); }` |
| **update** `() =>`<br>[frontend/src/components/RoomPresence.tsx:42](../../frontend/src/components/RoomPresence.tsx#L42) | 호출 대상: `setNow`, `performance.now`<br>반환: `setNow(performance.now())` |
| **callback@45:12** `() =>`<br>[frontend/src/components/RoomPresence.tsx:45](../../frontend/src/components/RoomPresence.tsx#L45) | 호출 대상: `window.clearInterval`, `document.removeEventListener` |

### RoomVisibilityBadge.tsx

소스: [frontend/src/components/RoomVisibilityBadge.tsx](../../frontend/src/components/RoomVisibilityBadge.tsx)

RoomVisibilityBadge React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **RoomVisibilityBadge** `export function RoomVisibilityBadge({ room }: { room: StudyRoom })`<br>[frontend/src/components/RoomVisibilityBadge.tsx:4](../../frontend/src/components/RoomVisibilityBadge.tsx#L4) | 호출 대상: `isPrivateRoom`<br>분기 조건: `isPrivateRoom(room)`<br>반환: `JSX 화면/컴포넌트` |

### SidebarNav.tsx

소스: [frontend/src/components/SidebarNav.tsx](../../frontend/src/components/SidebarNav.tsx)

SidebarNav React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **SidebarNav** `export function SidebarNav()`<br>[frontend/src/components/SidebarNav.tsx:4](../../frontend/src/components/SidebarNav.tsx#L4) | 호출 대상: `useRouteLoaderData`, `items.map`<br>반환: `JSX 화면/컴포넌트` |
| **callback@7:81** `item =>`<br>[frontend/src/components/SidebarNav.tsx:7](../../frontend/src/components/SidebarNav.tsx#L7) | 반환: `<NavLink key={item.to} to={item.to} end={item.to === "/"}><span aria-hidden="true">{item.icon}</span>{item.text}</NavLink>` |
| **MobileNav** `export function MobileNav()`<br>[frontend/src/components/SidebarNav.tsx:12](../../frontend/src/components/SidebarNav.tsx#L12) | 호출 대상: `useLocation`, `/^\/study-rooms\/\d+$/.test`, `items.map`<br>분기 조건: `/^\/study-rooms\/\d+$/.test(pathname)`<br>반환: `null`; `JSX 화면/컴포넌트` |
| **callback@15:71** `item =>`<br>[frontend/src/components/SidebarNav.tsx:15](../../frontend/src/components/SidebarNav.tsx#L15) | 반환: `<NavLink key={item.to} end={item.to === "/"} to={item.to}><span aria-hidden="true">{item.icon}</span>{item.text}</NavLink>` |

### SiteHeader.tsx

소스: [frontend/src/components/SiteHeader.tsx](../../frontend/src/components/SiteHeader.tsx)

SiteHeader React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **SiteHeader** `export function SiteHeader()`<br>[frontend/src/components/SiteHeader.tsx:5](../../frontend/src/components/SiteHeader.tsx#L5) | 호출 대상: `useRouteLoaderData`, `useLocation`, `pathname.startsWith`, `(member.name \|\| "나").slice`<br>분기 조건: `pathname === "/"`; `pathname.startsWith("/study-rooms")`; `pathname === "/login"`<br>반환: `JSX 화면/컴포넌트` |

### YouTubeWatchPlayer.tsx

소스: [frontend/src/components/YouTubeWatchPlayer.tsx](../../frontend/src/components/YouTubeWatchPlayer.tsx)

IFrame 인스턴스 생성·해제, 서버 시계 전달, 준비/종료/오류/음량 UI.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **YouTubeWatchPlayer** `export function YouTubeWatchPlayer({ clock }: { clock: PlaybackClock \| null })`<br>[frontend/src/components/YouTubeWatchPlayer.tsx:7](../../frontend/src/components/YouTubeWatchPlayer.tsx#L7) | 호출 대상: `useRef`, `useState`, `useEffect`<br>분기 조건: `muted`<br>반환: `JSX 화면/컴포넌트` |
| **callback@17:13** `() =>`<br>[frontend/src/components/YouTubeWatchPlayer.tsx:17](../../frontend/src/components/YouTubeWatchPlayer.tsx#L17) | 호출 대상: `sync.current?.setClock`<br>값 변경: `latest.current = clock` |
| **callback@18:13** `() =>`<br>[frontend/src/components/YouTubeWatchPlayer.tsx:18](../../frontend/src/components/YouTubeWatchPlayer.tsx#L18) | 호출 대상: `createYouTubeSync`, `adapter.setClock`, `document.createElement`, `container.appendChild`, `loadYouTubeAPI().then(api => { if (disposed) return; readyTimeout = setTimeout(() => { if (!disposed) setLoaderError("YouTube 플레이어 응답이 없습니다. 네트워크나 사이트 보안 설정을 확인해 주세요."); }, 20000); player = new api.Player(mount, { width: "100%", height: "100%", playerVars: { playsinline: 1, origin: window.location.origin, controls: 0, disablekb: 1, fs: 0 }, events: { onRe…`, `loadYouTubeAPI().then`, `loadYouTubeAPI`, `window.setInterval`, `document.addEventListener`<br>분기 조건: `!container`<br>값 변경: `sync.current = adapter`<br>반환: `() => { disposed = true; clearTimeout(readyTimeout); window.clearInterval(interval); document.removeEventListener("visibilitychange", restore); adapter.dispose(); if (sync.current === adapter) sync.current = null; player?.destroy(); container.replaceChildren(); }` |
| **callback@29:32** `api =>`<br>[frontend/src/components/YouTubeWatchPlayer.tsx:29](../../frontend/src/components/YouTubeWatchPlayer.tsx#L29) | 호출 대상: `setTimeout`<br>분기 조건: `disposed`<br>값 변경: `readyTimeout = setTimeout(() => { if (!disposed) setLoaderError("YouTube 플레이어 응답이 없습니다. 네트워크나 사이트 보안 설정을 확인해 주세요."); }, 20000)`; `player = new api.Player(mount, { width: "100%", height: "100%", playerVars: { playsinline: 1, origin: window.location.origin, controls: 0, disablekb: 1, fs: 0 }, events: { onReady: event => { if (disposed) return; clearTimeout(readyTimeout); setLoaderError(""); // Mute before the first load to improve autoplay compatibility. event.target.setVolume(audio.c…` |
| **callback@31:33** `() =>`<br>[frontend/src/components/YouTubeWatchPlayer.tsx:31](../../frontend/src/components/YouTubeWatchPlayer.tsx#L31) | 호출 대상: `setLoaderError`<br>분기 조건: `!disposed` |
| **onReady** `event =>`<br>[frontend/src/components/YouTubeWatchPlayer.tsx:36](../../frontend/src/components/YouTubeWatchPlayer.tsx#L36) | 호출 대상: `clearTimeout`, `setLoaderError`, `event.target.setVolume`, `event.target.mute`, `event.target.unMute`, `adapter.ready`<br>분기 조건: `disposed`; `audio.current.muted` |
| **onStateChange** `event =>`<br>[frontend/src/components/YouTubeWatchPlayer.tsx:44](../../frontend/src/components/YouTubeWatchPlayer.tsx#L44) | 호출 대상: `adapter.onStateChange`<br>분기 조건: `!disposed` |
| **onError** `event =>`<br>[frontend/src/components/YouTubeWatchPlayer.tsx:45](../../frontend/src/components/YouTubeWatchPlayer.tsx#L45) | 호출 대상: `adapter.onError`<br>분기 조건: `!disposed` |
| **onAutoplayBlocked** `() =>`<br>[frontend/src/components/YouTubeWatchPlayer.tsx:46](../../frontend/src/components/YouTubeWatchPlayer.tsx#L46) | 호출 대상: `adapter.onBlocked`<br>분기 조건: `!disposed` |
| **callback@49:14** `error =>`<br>[frontend/src/components/YouTubeWatchPlayer.tsx:49](../../frontend/src/components/YouTubeWatchPlayer.tsx#L49) | 호출 대상: `setLoaderError`<br>분기 조건: `!disposed`; `error instanceof Error` |
| **callback@50:41** `() =>`<br>[frontend/src/components/YouTubeWatchPlayer.tsx:50](../../frontend/src/components/YouTubeWatchPlayer.tsx#L50) | 호출 대상: `adapter.tick`<br>분기 조건: `!document.hidden` |
| **restore** `() =>`<br>[frontend/src/components/YouTubeWatchPlayer.tsx:51](../../frontend/src/components/YouTubeWatchPlayer.tsx#L51) | 호출 대상: `adapter.tick`<br>분기 조건: `!document.hidden` |
| **callback@53:12** `() =>`<br>[frontend/src/components/YouTubeWatchPlayer.tsx:53](../../frontend/src/components/YouTubeWatchPlayer.tsx#L53) | 호출 대상: `clearTimeout`, `window.clearInterval`, `document.removeEventListener`, `adapter.dispose`, `player?.destroy`, `container.replaceChildren`<br>분기 조건: `sync.current === adapter`<br>값 변경: `disposed = true`; `sync.current = null` |
| **retry** `function retry()`<br>[frontend/src/components/YouTubeWatchPlayer.tsx:60](../../frontend/src/components/YouTubeWatchPlayer.tsx#L60) | 호출 대상: `setLoaderError`, `setFeedback`, `setAttempt` |
| **callback@60:125** `value =>`<br>[frontend/src/components/YouTubeWatchPlayer.tsx:60](../../frontend/src/components/YouTubeWatchPlayer.tsx#L60) | 반환: `value + 1` |
| **callback@70:186** `() =>`<br>[frontend/src/components/YouTubeWatchPlayer.tsx:70](../../frontend/src/components/YouTubeWatchPlayer.tsx#L70) | 호출 대상: `sync.current?.startLocally`<br>반환: `sync.current?.startLocally()` |
| **callback@71:131** `() =>`<br>[frontend/src/components/YouTubeWatchPlayer.tsx:71](../../frontend/src/components/YouTubeWatchPlayer.tsx#L71) | 호출 대상: `setMuted`, `sync.current?.volume`<br>값 변경: `audio.current = { volume, muted: next }` |
| **callback@74:112** `event =>`<br>[frontend/src/components/YouTubeWatchPlayer.tsx:74](../../frontend/src/components/YouTubeWatchPlayer.tsx#L74) | 호출 대상: `Number`, `setVolume`, `sync.current?.volume`<br>값 변경: `audio.current = { volume: next, muted }` |

## frontend/src/config

### navigation.ts

소스: [frontend/src/config/navigation.ts](../../frontend/src/config/navigation.ts)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

직접 실행 함수 없음. 선언·상수·스타일/구성값 또는 타입 계약 모듈이다.

## frontend/src/features/study

### FocusTimerPanel.tsx

소스: [frontend/src/features/study/FocusTimerPanel.tsx](../../frontend/src/features/study/FocusTimerPanel.tsx)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **FocusTimerPanel** `export function FocusTimerPanel({ roomId }: { roomId: number })`<br>[frontend/src/features/study/FocusTimerPanel.tsx:7](../../frontend/src/features/study/FocusTimerPanel.tsx#L7) | 호출 대상: `useStudySession`, `useState`<br>분기 조건: `otherRoom`; `active && state.snapshot`; `state.loading`; `state.expired`; `state.error`; `active`; `session.status === "STUDYING"`; `state.pending`<br>반환: `JSX 화면/컴포넌트` |
| **callback@15:171** `() =>`<br>[frontend/src/features/study/FocusTimerPanel.tsx:15](../../frontend/src/features/study/FocusTimerPanel.tsx#L15) | 호출 대상: `state.refresh`<br>반환: `void state.refresh()` |
| **callback@22:74** `() =>`<br>[frontend/src/features/study/FocusTimerPanel.tsx:22](../../frontend/src/features/study/FocusTimerPanel.tsx#L22) | 호출 대상: `state.mutate`<br>반환: `void state.mutate(() => session.status === "STUDYING" ? sessions.pause(session.id) : sessions.resume(session.id))` |
| **callback@22:98** `() =>`<br>[frontend/src/features/study/FocusTimerPanel.tsx:22](../../frontend/src/features/study/FocusTimerPanel.tsx#L22) | 호출 대상: `sessions.pause`, `sessions.resume`<br>분기 조건: `session.status === "STUDYING"`<br>반환: `session.status === "STUDYING" ? sessions.pause(session.id) : sessions.resume(session.id)` |
| **callback@23:84** `() =>`<br>[frontend/src/features/study/FocusTimerPanel.tsx:23](../../frontend/src/features/study/FocusTimerPanel.tsx#L23) | 호출 대상: `setConfirm`<br>반환: `setConfirm(true)` |
| **callback@24:78** `() =>`<br>[frontend/src/features/study/FocusTimerPanel.tsx:24](../../frontend/src/features/study/FocusTimerPanel.tsx#L24) | 호출 대상: `state.mutate`<br>반환: `void state.mutate(() => sessions.start(roomId))` |
| **callback@24:102** `() =>`<br>[frontend/src/features/study/FocusTimerPanel.tsx:24](../../frontend/src/features/study/FocusTimerPanel.tsx#L24) | 호출 대상: `sessions.start`<br>반환: `sessions.start(roomId)` |
| **callback@28:120** `() =>`<br>[frontend/src/features/study/FocusTimerPanel.tsx:28](../../frontend/src/features/study/FocusTimerPanel.tsx#L28) | 호출 대상: `setConfirm`<br>반환: `setConfirm(false)` |
| **callback@28:156** `() =>`<br>[frontend/src/features/study/FocusTimerPanel.tsx:28](../../frontend/src/features/study/FocusTimerPanel.tsx#L28) | 호출 대상: `state.mutate(() => sessions.finish(session.id)).then`, `state.mutate`<br>반환: `void state.mutate(() => sessions.finish(session.id)).then(success => { if (success) setConfirm(false); })` |
| **callback@28:180** `() =>`<br>[frontend/src/features/study/FocusTimerPanel.tsx:28](../../frontend/src/features/study/FocusTimerPanel.tsx#L28) | 호출 대상: `sessions.finish`<br>반환: `sessions.finish(session.id)` |
| **callback@28:220** `success =>`<br>[frontend/src/features/study/FocusTimerPanel.tsx:28](../../frontend/src/features/study/FocusTimerPanel.tsx#L28) | 호출 대상: `setConfirm`<br>분기 조건: `success` |
| **TimerDisplay** `function TimerDisplay({ session, receivedAt }: { session: StudySession; receivedAt: number })`<br>[frontend/src/features/study/FocusTimerPanel.tsx:33](../../frontend/src/features/study/FocusTimerPanel.tsx#L33) | 호출 대상: `useState`, `useEffect`, `timerClock`<br>반환: `JSX 화면/컴포넌트` |
| **callback@35:13** `() =>`<br>[frontend/src/features/study/FocusTimerPanel.tsx:35](../../frontend/src/features/study/FocusTimerPanel.tsx#L35) | 호출 대상: `window.setInterval`, `document.addEventListener`<br>분기 조건: `session.status !== "STUDYING"`<br>반환: `() => { clearInterval(interval); document.removeEventListener("visibilitychange", update); }` |
| **update** `() =>`<br>[frontend/src/features/study/FocusTimerPanel.tsx:37](../../frontend/src/features/study/FocusTimerPanel.tsx#L37) | 호출 대상: `setSeconds`, `studySeconds`, `performance.now`<br>분기 조건: `document.visibilityState === "visible"` |
| **callback@40:12** `() =>`<br>[frontend/src/features/study/FocusTimerPanel.tsx:40](../../frontend/src/features/study/FocusTimerPanel.tsx#L40) | 호출 대상: `clearInterval`, `document.removeEventListener` |

### SessionHistory.tsx

소스: [frontend/src/features/study/SessionHistory.tsx](../../frontend/src/features/study/SessionHistory.tsx)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **SessionHistory** `export function SessionHistory({ revision }: { revision: number })`<br>[frontend/src/features/study/SessionHistory.tsx:6](../../frontend/src/features/study/SessionHistory.tsx#L6) | 호출 대상: `useState`<br>반환: `JSX 화면/컴포넌트` |
| **callback@9:255** `() =>`<br>[frontend/src/features/study/SessionHistory.tsx:9](../../frontend/src/features/study/SessionHistory.tsx#L9) | 호출 대상: `setRetry`<br>반환: `setRetry(v => v + 1)` |
| **callback@9:270** `v =>`<br>[frontend/src/features/study/SessionHistory.tsx:9](../../frontend/src/features/study/SessionHistory.tsx#L9) | 반환: `v + 1` |
| **HistoryPage** `function HistoryPage({ page, onPage }: { page: number; onPage: (page: number) => void })`<br>[frontend/src/features/study/SessionHistory.tsx:13](../../frontend/src/features/study/SessionHistory.tsx#L13) | 호출 대상: `useState`, `useEffect`, `data.content.map`, `Math.max`<br>분기 조건: `error`; `!data`; `data.content.length === 0`<br>반환: `JSX 화면/컴포넌트` |
| **callback@17:13** `() =>`<br>[frontend/src/features/study/SessionHistory.tsx:17](../../frontend/src/features/study/SessionHistory.tsx#L17) | 호출 대상: `sessions.history(page, controller.signal).then(result => { if (!controller.signal.aborted) setData(result); }).catch`, `sessions.history(page, controller.signal).then`, `sessions.history`<br>반환: `() => controller.abort()` |
| **callback@19:57** `result =>`<br>[frontend/src/features/study/SessionHistory.tsx:19](../../frontend/src/features/study/SessionHistory.tsx#L19) | 호출 대상: `setData`<br>분기 조건: `!controller.signal.aborted` |
| **callback@19:127** `err =>`<br>[frontend/src/features/study/SessionHistory.tsx:19](../../frontend/src/features/study/SessionHistory.tsx#L19) | 호출 대상: `setError`, `setExpired`<br>분기 조건: `controller.signal.aborted`; `err instanceof Error` |
| **callback@24:12** `() =>`<br>[frontend/src/features/study/SessionHistory.tsx:24](../../frontend/src/features/study/SessionHistory.tsx#L24) | 호출 대상: `controller.abort`<br>반환: `controller.abort()` |
| **callback@29:401** `session =>`<br>[frontend/src/features/study/SessionHistory.tsx:29](../../frontend/src/features/study/SessionHistory.tsx#L29) | 호출 대상: `new Date(session.startedAt).toLocaleString`, `new Date(session.endedAt).toLocaleString`, `formatDuration`<br>분기 조건: `session.endedAt`<br>반환: `<tr key={session.id}><td><Link to={ˋ/study-rooms/${session.roomId}ˋ}>방 #{session.roomId}</Link></td><td>{new Date(session.startedAt).toLocaleString("ko-KR")}</td><td>{session.endedAt ? new Date(session.endedAt).toLocaleString("ko-KR") : "—"}</td><td>{formatDuration(session.currentStudySeconds)}</td></tr>` |
| **callback@30:154** `() =>`<br>[frontend/src/features/study/SessionHistory.tsx:30](../../frontend/src/features/study/SessionHistory.tsx#L30) | 호출 대상: `onPage`<br>반환: `onPage(page - 1)` |
| **callback@30:339** `() =>`<br>[frontend/src/features/study/SessionHistory.tsx:30](../../frontend/src/features/study/SessionHistory.tsx#L30) | 호출 대상: `onPage`<br>반환: `onPage(page + 1)` |

### StudyStatistics.tsx

소스: [frontend/src/features/study/StudyStatistics.tsx](../../frontend/src/features/study/StudyStatistics.tsx)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **StudyStatistics** `export function StudyStatistics({ revision, studying }: { revision: number; studying: boolean })`<br>[frontend/src/features/study/StudyStatistics.tsx:9](../../frontend/src/features/study/StudyStatistics.tsx#L9) | 호출 대상: `useState`, `ranges.map`<br>반환: `JSX 화면/컴포넌트` |
| **callback@14:81** `item =>`<br>[frontend/src/features/study/StudyStatistics.tsx:14](../../frontend/src/features/study/StudyStatistics.tsx#L14) | 분기 조건: `range === item.value`<br>반환: `<button key={item.value} type="button" className={ˋbtn ${range === item.value ? "btn-primary" : "btn-outline-primary"}ˋ} aria-pressed={range === item.value} onClick={() => setRange(item.value)}>{item.label}</button>` |
| **callback@14:255** `() =>`<br>[frontend/src/features/study/StudyStatistics.tsx:14](../../frontend/src/features/study/StudyStatistics.tsx#L14) | 호출 대상: `setRange`<br>반환: `setRange(item.value)` |
| **StatisticsResult** `function StatisticsResult({ range, studying }: { range: StudyRange; studying: boolean })`<br>[frontend/src/features/study/StudyStatistics.tsx:19](../../frontend/src/features/study/StudyStatistics.tsx#L19) | 호출 대상: `useState`, `useRef`, `useCallback`, `useEffect`<br>분기 조건: `updatedAt`; `expired`<br>반환: `JSX 화면/컴포넌트` |
| **callback@26:31** `async () =>`<br>[frontend/src/features/study/StudyStatistics.tsx:26](../../frontend/src/features/study/StudyStatistics.tsx#L26) | 호출 대상: `request.current?.abort`, `setLoading`, `setError`, `fetchStudyStatistics`, `setData`, `setExpired`, `setUpdatedAt`, `new Date().toLocaleTimeString`<br>분기 조건: `controller.signal.aborted`; `err instanceof Error`; `err instanceof ApiError && err.status === 401`; `!controller.signal.aborted`<br>값 변경: `request.current = controller` |
| **callback@42:30** `() =>`<br>[frontend/src/features/study/StudyStatistics.tsx:42](../../frontend/src/features/study/StudyStatistics.tsx#L42) | 호출 대상: `request.current?.abort`<br>반환: `request.current?.abort()` |
| **callback@43:13** `() =>`<br>[frontend/src/features/study/StudyStatistics.tsx:43](../../frontend/src/features/study/StudyStatistics.tsx#L43) | 호출 대상: `Promise.resolve().then`, `Promise.resolve`, `window.addEventListener`, `document.addEventListener`<br>반환: `() => { alive = false; cancel(); window.removeEventListener("focus", sync); window.removeEventListener("pageshow", sync); document.removeEventListener("visibilitychange", sync); }` |
| **sync** `() =>`<br>[frontend/src/features/study/StudyStatistics.tsx:45](../../frontend/src/features/study/StudyStatistics.tsx#L45) | 호출 대상: `refresh`<br>분기 조건: `document.visibilityState === "visible"` |
| **callback@46:33** `() =>`<br>[frontend/src/features/study/StudyStatistics.tsx:46](../../frontend/src/features/study/StudyStatistics.tsx#L46) | 호출 대상: `refresh`<br>분기 조건: `alive` |
| **callback@50:12** `() =>`<br>[frontend/src/features/study/StudyStatistics.tsx:50](../../frontend/src/features/study/StudyStatistics.tsx#L50) | 호출 대상: `cancel`, `window.removeEventListener`, `document.removeEventListener`<br>값 변경: `alive = false` |
| **callback@56:13** `() =>`<br>[frontend/src/features/study/StudyStatistics.tsx:56](../../frontend/src/features/study/StudyStatistics.tsx#L56) | 호출 대상: `window.setInterval`<br>분기 조건: `!studying \|\| expired`<br>반환: `() => window.clearInterval(interval)` |
| **callback@58:41** `() =>`<br>[frontend/src/features/study/StudyStatistics.tsx:58](../../frontend/src/features/study/StudyStatistics.tsx#L58) | 호출 대상: `refresh`<br>분기 조건: `document.visibilityState === "visible"` |
| **callback@61:12** `() =>`<br>[frontend/src/features/study/StudyStatistics.tsx:61](../../frontend/src/features/study/StudyStatistics.tsx#L61) | 호출 대상: `window.clearInterval`<br>반환: `window.clearInterval(interval)` |
| **callback@66:88** `() =>`<br>[frontend/src/features/study/StudyStatistics.tsx:66](../../frontend/src/features/study/StudyStatistics.tsx#L66) | 호출 대상: `refresh`<br>반환: `void refresh()` |
| **StatisticsChart** `function StatisticsChart({ data }: { data: StudySessionStatisticsResponse })`<br>[frontend/src/features/study/StudyStatistics.tsx:74](../../frontend/src/features/study/StudyStatistics.tsx#L74) | 호출 대상: `Math.max`, `data.dailyStudyTimes.map`, `formatStudyDuration`, `data.totalStudySeconds.toLocaleString`<br>반환: `JSX 화면/컴포넌트` |
| **callback@75:59** `day =>`<br>[frontend/src/features/study/StudyStatistics.tsx:75](../../frontend/src/features/study/StudyStatistics.tsx#L75) | 반환: `day.studySeconds` |
| **callback@83:35** `day =>`<br>[frontend/src/features/study/StudyStatistics.tsx:83](../../frontend/src/features/study/StudyStatistics.tsx#L83) | 호출 대상: `formatStudyDuration`, `day.studySeconds.toLocaleString`<br>반환: `<li key={day.date} className="statistics-day"> <span className="small statistics-date">{day.date}</span> <span className="statistics-track" aria-hidden="true"><span className="statistics-bar" style={{ width: ˋ${day.studySeconds / maximum * 100}%ˋ }} /></span> <span className="small statistics-duration">{formatStudyDuration(day.studySeconds)} <span classNa…` |

### useStudySession.ts

소스: [frontend/src/features/study/useStudySession.ts](../../frontend/src/features/study/useStudySession.ts)

React에서 공부 세션 복원·명령 실행·타이머 표시·오류·갱신 수명주기를 관리한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **useStudySession** `export function useStudySession()`<br>[frontend/src/features/study/useStudySession.ts:5](../../frontend/src/features/study/useStudySession.ts#L5) | 호출 대상: `useState`, `useRef`, `useCallback`, `useEffect`<br>반환: `{ snapshot, loading, pending, error, notice, expired, historyVersion, statisticsVersion, refresh, mutate }` |
| **callback@18:31** `async () =>`<br>[frontend/src/features/study/useStudySession.ts:18](../../frontend/src/features/study/useStudySession.ts#L18) | 호출 대상: `readController.current?.abort`, `setLoading`, `setError`, `sessions.active`, `setSnapshot`, `performance.now`, `setExpired`<br>분기 조건: `!mounted.current \|\| version !== sequence.current`; `session`; `!mounted.current \|\| version !== sequence.current \|\| controller.signal.aborted`; `err instanceof Error`; `err instanceof ApiError && err.status === 401`; `mounted.current && version === sequence.current`<br>값 변경: `readController.current = controller` |
| **callback@35:34** `() =>`<br>[frontend/src/features/study/useStudySession.ts:35](../../frontend/src/features/study/useStudySession.ts#L35) | 호출 대상: `readController.current?.abort` |
| **callback@36:13** `() =>`<br>[frontend/src/features/study/useStudySession.ts:36](../../frontend/src/features/study/useStudySession.ts#L36) | 호출 대상: `Promise.resolve().then`, `Promise.resolve`, `window.addEventListener`, `document.addEventListener`<br>값 변경: `mounted.current = true`; `channel = new BroadcastChannel("notgae-study")`; `channel.onmessage = sync`<br>반환: `() => { mounted.current = false; cancelRead(); window.removeEventListener("focus", sync); window.removeEventListener("pageshow", sync); document.removeEventListener("visibilitychange", sync); window.removeEventListener("study-session-changed", sync); channel?.close(); }` |
| **sync** `() =>`<br>[frontend/src/features/study/useStudySession.ts:38](../../frontend/src/features/study/useStudySession.ts#L38) | 호출 대상: `refresh`<br>분기 조건: `!locked.current && document.visibilityState === "visible"` |
| **callback@39:33** `() =>`<br>[frontend/src/features/study/useStudySession.ts:39](../../frontend/src/features/study/useStudySession.ts#L39) | 호출 대상: `sync`<br>분기 조건: `mounted.current` |
| **callback@46:12** `() =>`<br>[frontend/src/features/study/useStudySession.ts:46](../../frontend/src/features/study/useStudySession.ts#L46) | 호출 대상: `cancelRead`, `window.removeEventListener`, `document.removeEventListener`, `channel?.close`<br>값 변경: `mounted.current = false` |
| **mutate** `async function mutate(action: () => Promise<StudySession>)`<br>[frontend/src/features/study/useStudySession.ts:53](../../frontend/src/features/study/useStudySession.ts#L53) | 호출 대상: `readController.current?.abort`, `setPending`, `setNotice`, `setError`, `action`, `setSnapshot`, `performance.now`, `setStatisticsVersion`, `setHistoryVersion`, `window.dispatchEvent`, `channel.postMessage`, `channel.close`, `setExpired`, `refresh`<br>분기 조건: `locked.current \|\| loading \|\| error \|\| expired`; `!mounted.current`; `session.status === "COMPLETED"`; `err instanceof Error`; `err instanceof ApiError && err.status === 401`; `mounted.current`<br>값 변경: `locked.current = true`; `locked.current = false`<br>반환: `false`; `true` |
| **callback@61:28** `v =>`<br>[frontend/src/features/study/useStudySession.ts:61](../../frontend/src/features/study/useStudySession.ts#L61) | 반환: `v + 1` |
| **callback@62:63** `v =>`<br>[frontend/src/features/study/useStudySession.ts:62](../../frontend/src/features/study/useStudySession.ts#L62) | 반환: `v + 1` |

## frontend/src/features/theme

### ThemeProvider.tsx

소스: [frontend/src/features/theme/ThemeProvider.tsx](../../frontend/src/features/theme/ThemeProvider.tsx)

테마 상태와 컨텍스트를 제공하고 사용자가 선택한 표시 모드를 UI에 반영한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **ThemeProvider** `export function ThemeProvider({ children }: { children: ReactNode })`<br>[frontend/src/features/theme/ThemeProvider.tsx:3](../../frontend/src/features/theme/ThemeProvider.tsx#L3) | 호출 대상: `useState`, `useLayoutEffect`<br>반환: `JSX 화면/컴포넌트` |
| **callback@5:19** `() =>`<br>[frontend/src/features/theme/ThemeProvider.tsx:5](../../frontend/src/features/theme/ThemeProvider.tsx#L5) | 호출 대상: `localStorage.setItem`<br>값 변경: `document.documentElement.dataset.bsTheme = theme`; `document.documentElement.style.colorScheme = theme` |
| **toggleTheme** `() =>`<br>[frontend/src/features/theme/ThemeProvider.tsx:18](../../frontend/src/features/theme/ThemeProvider.tsx#L18) | 호출 대상: `setTheme`<br>반환: `setTheme((t) => (t === "light" ? "dark" : "light"))` |
| **callback@18:37** `(t) =>`<br>[frontend/src/features/theme/ThemeProvider.tsx:18](../../frontend/src/features/theme/ThemeProvider.tsx#L18) | 분기 조건: `t === "light"`<br>반환: `(t === "light" ? "dark" : "light")` |

### ThemeToggle.tsx

소스: [frontend/src/features/theme/ThemeToggle.tsx](../../frontend/src/features/theme/ThemeToggle.tsx)

테마 상태와 컨텍스트를 제공하고 사용자가 선택한 표시 모드를 UI에 반영한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **ThemeToggle** `export function ThemeToggle()`<br>[frontend/src/features/theme/ThemeToggle.tsx:2](../../frontend/src/features/theme/ThemeToggle.tsx#L2) | 호출 대상: `useTheme`<br>분기 조건: `theme === "light"`<br>반환: `JSX 화면/컴포넌트` |

### context.ts

소스: [frontend/src/features/theme/context.ts](../../frontend/src/features/theme/context.ts)

테마 상태와 컨텍스트를 제공하고 사용자가 선택한 표시 모드를 UI에 반영한다.

<details><summary>타입·인터페이스·enum</summary>

- `export type Theme = "light" \| "dark";`

</details>

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **useTheme** `export function useTheme()`<br>[frontend/src/features/theme/context.ts:7](../../frontend/src/features/theme/context.ts#L7) | 호출 대상: `useContext`<br>분기 조건: `!value`<br>예외: `new Error("ThemeProvider is required")`<br>반환: `value` |
| **readTheme** `export function readTheme(): Theme`<br>[frontend/src/features/theme/context.ts:12](../../frontend/src/features/theme/context.ts#L12) | 호출 대상: `localStorage.getItem`, `window.matchMedia`<br>분기 조건: `saved === "light" \|\| saved === "dark"`; `window.matchMedia("(prefers-color-scheme: dark)").matches`<br>반환: `saved`; `window.matchMedia("(prefers-color-scheme: dark)").matches ? "dark" : "light"` |

## frontend/src

### main.tsx

소스: [frontend/src/main.tsx](../../frontend/src/main.tsx)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

직접 실행 함수 없음. 선언·상수·스타일/구성값 또는 타입 계약 모듈이다.

## frontend/src/pages

### CreateRoomPage.tsx

소스: [frontend/src/pages/CreateRoomPage.tsx](../../frontend/src/pages/CreateRoomPage.tsx)

CreateRoomPage 라우트 화면. loader 데이터·로컬 상태·공통 컴포넌트로 화면을 구성한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **CreateRoomPage** `export default function CreateRoomPage()`<br>[frontend/src/pages/CreateRoomPage.tsx:11](../../frontend/src/pages/CreateRoomPage.tsx#L11) | 호출 대상: `useRouteLoaderData`, `useNavigate`, `useRevalidator`, `useRef`, `useState`<br>분기 조건: `authStatus === "authenticated"`; `authStatus === "anonymous"`<br>반환: `JSX 화면/컴포넌트` |
| **create** `async function create(input: RoomCreateInput)`<br>[frontend/src/pages/CreateRoomPage.tsx:18](../../frontend/src/pages/CreateRoomPage.tsx#L18) | 호출 대상: `setPending`, `setError`, `rooms.create`, `navigate`, `roomActionFeedback`, `[401, 409].includes`, `revalidator.revalidate`<br>분기 조건: `locked.current \|\| revalidator.state === "loading" \|\| authStatus !== "authenticated" \|\| membership.status !== "ready" \|\| membership.roomId !== null`; `err instanceof ApiError && [401, 409].includes(err.status)`<br>값 변경: `locked.current = true`; `locked.current = false` |

### HomePage.tsx

소스: [frontend/src/pages/HomePage.tsx](../../frontend/src/pages/HomePage.tsx)

HomePage 라우트 화면. loader 데이터·로컬 상태·공통 컴포넌트로 화면을 구성한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **HomePage** `export default function HomePage()`<br>[frontend/src/pages/HomePage.tsx:4](../../frontend/src/pages/HomePage.tsx#L4) | 호출 대상: `useRouteLoaderData`<br>분기 조건: `membership.status === "ready"`; `member`; `roomId`; `membership.status === "unavailable"`; `authStatus === "authenticated"`<br>반환: `JSX 화면/컴포넌트` |
| **ActiveStudyCard** `function ActiveStudyCard()`<br>[frontend/src/pages/HomePage.tsx:16](../../frontend/src/pages/HomePage.tsx#L16) | 호출 대상: `useStudySession`<br>분기 조건: `state.loading`; `state.error`; `session && session.status !== "COMPLETED"`; `session.status === "STUDYING"`<br>반환: `JSX 화면/컴포넌트` |
| **callback@18:266** `() =>`<br>[frontend/src/pages/HomePage.tsx:18](../../frontend/src/pages/HomePage.tsx#L18) | 호출 대상: `state.refresh`<br>반환: `void state.refresh()` |

### LoginPage.tsx

소스: [frontend/src/pages/LoginPage.tsx](../../frontend/src/pages/LoginPage.tsx)

LoginPage 라우트 화면. loader 데이터·로컬 상태·공통 컴포넌트로 화면을 구성한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **LoginPage** `export default function LoginPage()`<br>[frontend/src/pages/LoginPage.tsx:6](../../frontend/src/pages/LoginPage.tsx#L6) | 호출 대상: `useState`, `useSearchParams`, `useRouteLoaderData`, `useRevalidator`, `params.has`, `params.get`, `loginProviders.map`<br>분기 조건: `pending`<br>반환: `JSX 화면/컴포넌트` |
| **callback@45:26** `() =>`<br>[frontend/src/pages/LoginPage.tsx:45](../../frontend/src/pages/LoginPage.tsx#L45) | 호출 대상: `revalidator.revalidate`<br>반환: `void revalidator.revalidate()` |
| **callback@52:33** `(p) =>`<br>[frontend/src/pages/LoginPage.tsx:52](../../frontend/src/pages/LoginPage.tsx#L52) | 분기 조건: `p.id === "naver"`; `pending === p.id`<br>반환: `( <button className={ˋbtn d-flex align-items-center justify-content-between py-2 ${p.id === "naver" ? "btn-success" : "btn-outline-secondary"}ˋ} key={p.id} disabled={pending !== null \|\| authStatus !== "anonymous"} onClick={() => { setPending(p.id); window.location.assign(p.url); }} > <span className="fw-bold" aria-hidden="true"> {p.icon} </span> <span>{pe…` |
| **callback@57:26** `() =>`<br>[frontend/src/pages/LoginPage.tsx:57](../../frontend/src/pages/LoginPage.tsx#L57) | 호출 대상: `setPending`, `window.location.assign` |

### NotFoundPage.tsx

소스: [frontend/src/pages/NotFoundPage.tsx](../../frontend/src/pages/NotFoundPage.tsx)

NotFoundPage 라우트 화면. loader 데이터·로컬 상태·공통 컴포넌트로 화면을 구성한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **NotFoundPage** `export default function NotFoundPage()`<br>[frontend/src/pages/NotFoundPage.tsx:3](../../frontend/src/pages/NotFoundPage.tsx#L3) | 반환: `JSX 화면/컴포넌트` |

### RoomListPage.tsx

소스: [frontend/src/pages/RoomListPage.tsx](../../frontend/src/pages/RoomListPage.tsx)

RoomListPage 라우트 화면. loader 데이터·로컬 상태·공통 컴포넌트로 화면을 구성한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **RoomListPage** `export default function RoomListPage()`<br>[frontend/src/pages/RoomListPage.tsx:7](../../frontend/src/pages/RoomListPage.tsx#L7) | 호출 대상: `useLoaderData`, `useRouteLoaderData`, `useSearchParams`, `useState`, `page.content.filter`, `params.get`, `[{ id: "all", label: "모두" }, { id: "available", label: "참여 가능" }, { id: "mine", label: "내가 참여 중" }].map`, `visible.map`, `Math.max`<br>분기 조건: `membership.status === "ready"`; `authStatus === "anonymous"`; `visible.length === 0`<br>반환: `JSX 화면/컴포넌트` |
| **callback@14:39** `r =>`<br>[frontend/src/pages/RoomListPage.tsx:14](../../frontend/src/pages/RoomListPage.tsx#L14) | 호출 대상: `r.name.toLocaleLowerCase().includes`, `r.name.toLocaleLowerCase`, `query.toLocaleLowerCase`, `isRoomAvailable`<br>분기 조건: `filter === "available"`; `filter === "mine"`<br>반환: `r.status === "ACTIVE" && r.name.toLocaleLowerCase().includes(query.toLocaleLowerCase()) && (filter === "available" ? isRoomAvailable(r) : filter === "mine" ? r.id === myRoom : true)` |
| **callback@19:186** `e =>`<br>[frontend/src/pages/RoomListPage.tsx:19](../../frontend/src/pages/RoomListPage.tsx#L19) | 호출 대상: `setQuery`<br>반환: `setQuery(e.target.value)` |
| **callback@19:382** `f =>`<br>[frontend/src/pages/RoomListPage.tsx:19](../../frontend/src/pages/RoomListPage.tsx#L19) | 반환: `<button key={f.id} aria-pressed={filter === f.id} onClick={() => setFilter(f.id)}>{f.label}</button>` |
| **callback@19:446** `() =>`<br>[frontend/src/pages/RoomListPage.tsx:19](../../frontend/src/pages/RoomListPage.tsx#L19) | 호출 대상: `setFilter`<br>반환: `setFilter(f.id)` |
| **callback@21:285** `(room, index) =>`<br>[frontend/src/pages/RoomListPage.tsx:21](../../frontend/src/pages/RoomListPage.tsx#L21) | 호출 대상: `requiresRoomPassword`, `Math.min`<br>분기 조건: `room.id === myRoom`; `room.memberCount >= room.capacity`; `requiresRoomPassword(room)`<br>반환: `<article className="room-card" key={room.id}> <div className={ˋroom-card-art art-${index % 3}ˋ} aria-hidden="true"><span className="desk-book"/><span className="desk-cup"/><span className="desk-lamp"/><span className="desk-line"/></div> <div className="room-card-body"><div className="room-card-meta"><span>{room.id === myRoom ? "나의 스터디룸" : "스터디룸"}</span><s…` |
| **callback@25:136** `() =>`<br>[frontend/src/pages/RoomListPage.tsx:25](../../frontend/src/pages/RoomListPage.tsx#L25) | 호출 대상: `setParams`, `String`<br>반환: `setParams({ page: String(page.number - 1) })` |
| **callback@25:338** `() =>`<br>[frontend/src/pages/RoomListPage.tsx:25](../../frontend/src/pages/RoomListPage.tsx#L25) | 호출 대상: `setParams`, `String`<br>반환: `setParams({ page: String(page.number + 1) })` |

### RoomPage.tsx

소스: [frontend/src/pages/RoomPage.tsx](../../frontend/src/pages/RoomPage.tsx)

방 상세 화면에서 소속/권한, 타이머, 참여자, 채팅, 재생목록, 방장 설정을 결합한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **RoomPage** `export default function RoomPage()`<br>[frontend/src/pages/RoomPage.tsx:18](../../frontend/src/pages/RoomPage.tsx#L18) | 호출 대상: `useLoaderData`, `useRouteLoaderData`<br>반환: `JSX 화면/컴포넌트` |
| **RoomDetail** `function RoomDetail({ room: loadedRoom, root }: { room: StudyRoom; root: RootData })`<br>[frontend/src/pages/RoomPage.tsx:23](../../frontend/src/pages/RoomPage.tsx#L23) | 호출 대상: `useState`, `useNavigate`, `useRevalidator`, `useRef`<br>분기 조건: `updatedRoom?.source === loadedRoom`; `room.status === "ACTIVE"`; `owner`; `editing`; `room.status === "CLOSED"`; `authStatus === "authenticated" && joined && member`; `authStatus === "anonymous"`; `authStatus === "unavailable" \|\| membership.status !== "ready"`; `canJoin`; `pending`; `room.memberCount >= room.capacity`; `exitAction === "close"`<br>반환: `JSX 화면/컴포넌트` |
| **mutate** `async function mutate(action: () => Promise<unknown>, success: string, exited = false, joinAttempt = false)`<br>[frontend/src/pages/RoomPage.tsx:40](../../frontend/src/pages/RoomPage.tsx#L40) | 호출 대상: `setPending`, `setError`, `setMessage`, `action`, `setEditing`, `setExitAction`, `setJoining`, `window.dispatchEvent`, `navigate`, `revalidator.revalidate`, `roomJoinFeedback`, `requiresRoomPassword`, `roomActionFeedback`, `[401, 403, 409].includes`<br>분기 조건: `locked.current \|\| busy \|\| authStatus !== "authenticated" \|\| membership.status !== "ready"`; `exited`; `joinAttempt`; `err instanceof ApiError && [401, 403, 409].includes(err.status)`<br>값 변경: `locked.current = true`; `locked.current = false` |
| **join** `async function join(password?: string)`<br>[frontend/src/pages/RoomPage.tsx:52](../../frontend/src/pages/RoomPage.tsx#L52) | 호출 대상: `mutate`<br>분기 조건: `!canJoin \|\| room.status !== "ACTIVE" \|\| room.memberCount >= room.capacity` |
| **callback@54:18** `() =>`<br>[frontend/src/pages/RoomPage.tsx:54](../../frontend/src/pages/RoomPage.tsx#L54) | 호출 대상: `rooms.join`, `requiresRoomPassword`<br>분기 조건: `requiresRoomPassword(room)`<br>반환: `rooms.join(room.id, requiresRoomPassword(room) ? password : undefined)` |
| **callback@58:217** `() =>`<br>[frontend/src/pages/RoomPage.tsx:58](../../frontend/src/pages/RoomPage.tsx#L58) | 호출 대상: `setEditing`<br>반환: `setEditing(!editing)` |
| **callback@58:381** `() =>`<br>[frontend/src/pages/RoomPage.tsx:58](../../frontend/src/pages/RoomPage.tsx#L58) | 호출 대상: `setError`, `setExitAction` |
| **callback@58:529** `() =>`<br>[frontend/src/pages/RoomPage.tsx:58](../../frontend/src/pages/RoomPage.tsx#L58) | 호출 대상: `setError`, `setExitAction` |
| **callback@62:205** `input =>`<br>[frontend/src/pages/RoomPage.tsx:62](../../frontend/src/pages/RoomPage.tsx#L62) | 호출 대상: `mutate`<br>반환: `mutate(() => rooms.update(room.id, input), "방 정보를 수정했습니다.")` |
| **callback@62:221** `() =>`<br>[frontend/src/pages/RoomPage.tsx:62](../../frontend/src/pages/RoomPage.tsx#L62) | 호출 대상: `rooms.update`<br>반환: `rooms.update(room.id, input)` |
| **callback@63:88** `async (updated, success) =>`<br>[frontend/src/pages/RoomPage.tsx:63](../../frontend/src/pages/RoomPage.tsx#L63) | 호출 대상: `setUpdatedRoom`, `setError`, `setMessage`, `revalidator.revalidate`<br>분기 조건: `updated` |
| **callback@71:283** `() =>`<br>[frontend/src/pages/RoomPage.tsx:71](../../frontend/src/pages/RoomPage.tsx#L71) | 호출 대상: `revalidator.revalidate`<br>반환: `void revalidator.revalidate()` |
| **callback@71:468** `() =>`<br>[frontend/src/pages/RoomPage.tsx:71](../../frontend/src/pages/RoomPage.tsx#L71) | 호출 대상: `requiresRoomPassword`, `setError`, `setJoining`, `join`<br>분기 조건: `requiresRoomPassword(room)` |
| **callback@73:81** `() =>`<br>[frontend/src/pages/RoomPage.tsx:73](../../frontend/src/pages/RoomPage.tsx#L73) | 호출 대상: `setJoining`, `setError` |
| **callback@74:186** `() =>`<br>[frontend/src/pages/RoomPage.tsx:74](../../frontend/src/pages/RoomPage.tsx#L74) | 호출 대상: `setExitAction`<br>반환: `setExitAction(null)` |
| **callback@74:224** `() =>`<br>[frontend/src/pages/RoomPage.tsx:74](../../frontend/src/pages/RoomPage.tsx#L74) | 호출 대상: `mutate`<br>반환: `void mutate(() => exitStudyRoom(room.id, exitAction), "", true)` |
| **callback@74:242** `() =>`<br>[frontend/src/pages/RoomPage.tsx:74](../../frontend/src/pages/RoomPage.tsx#L74) | 호출 대상: `exitStudyRoom`<br>반환: `exitStudyRoom(room.id, exitAction)` |

### StudyPage.tsx

소스: [frontend/src/pages/StudyPage.tsx](../../frontend/src/pages/StudyPage.tsx)

StudyPage 라우트 화면. loader 데이터·로컬 상태·공통 컴포넌트로 화면을 구성한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **StudyPage** `export default function StudyPage()`<br>[frontend/src/pages/StudyPage.tsx:6](../../frontend/src/pages/StudyPage.tsx#L6) | 호출 대상: `useRouteLoaderData`<br>분기 조건: `authStatus === "authenticated" && member`; `authStatus === "anonymous"`<br>반환: `JSX 화면/컴포넌트` |
| **StudyRecords** `function StudyRecords()`<br>[frontend/src/pages/StudyPage.tsx:12](../../frontend/src/pages/StudyPage.tsx#L12) | 호출 대상: `useStudySession`<br>분기 조건: `session.status === "STUDYING"`<br>반환: `JSX 화면/컴포넌트` |
| **callback@14:156** `() =>`<br>[frontend/src/pages/StudyPage.tsx:14](../../frontend/src/pages/StudyPage.tsx#L14) | 호출 대상: `state.refresh`<br>반환: `void state.refresh()` |

## frontend/src/router

### router.tsx

소스: [frontend/src/router/router.tsx](../../frontend/src/router/router.tsx)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **publicPage** `async () =>`<br>[frontend/src/router/router.tsx:7](../../frontend/src/router/router.tsx#L7) | 호출 대상: `import`<br>반환: `({ Component: (await import("../pages/HomePage")).default, })` |
| **loader** `async ({ request }) =>`<br>[frontend/src/router/router.tsx:14](../../frontend/src/router/router.tsx#L14) | 호출 대상: `loadRootData`, `new URL(request.url).pathname.replace(/\/+$/, "").toLowerCase`, `new URL(request.url).pathname.replace`, `redirect`<br>분기 조건: `auth.authStatus === "authenticated" && pathname === paths.login`<br>반환: `redirect(paths.home)`; `auth` |
| **shouldRevalidate** `() =>`<br>[frontend/src/router/router.tsx:22](../../frontend/src/router/router.tsx#L22) | 반환: `true` |
| **loader** `({ request }) =>`<br>[frontend/src/router/router.tsx:25](../../frontend/src/router/router.tsx#L25) | 호출 대상: `new URL(request.url).searchParams.get`, `Number`, `redirect`, `Number.isSafeInteger`<br>분기 조건: `raw && Number.isSafeInteger(id) && id > 0`<br>반환: `redirect(raw && Number.isSafeInteger(id) && id > 0 ? ˋ/study-rooms/${id}ˋ : "/my-study")` |
| **lazy** `async () =>`<br>[frontend/src/router/router.tsx:29](../../frontend/src/router/router.tsx#L29) | 호출 대상: `import`<br>반환: `({ Component: (await import("../pages/StudyPage")).default })` |
| **lazy** `async () =>`<br>[frontend/src/router/router.tsx:31](../../frontend/src/router/router.tsx#L31) | 호출 대상: `import`<br>반환: `({ Component: (await import("../pages/RoomListPage")).default })` |
| **loader** `({ request }) =>`<br>[frontend/src/router/router.tsx:31](../../frontend/src/router/router.tsx#L31) | 호출 대상: `Number`, `new URL(request.url).searchParams.get`, `rooms.list`, `Number.isSafeInteger`<br>분기 조건: `Number.isSafeInteger(page) && page >= 0`<br>반환: `rooms.list(Number.isSafeInteger(page) && page >= 0 ? page : 0, request.signal)` |
| **lazy** `async () =>`<br>[frontend/src/router/router.tsx:35](../../frontend/src/router/router.tsx#L35) | 호출 대상: `import`<br>반환: `({ Component: (await import("../pages/CreateRoomPage")).default })` |
| **loader** `({ params, request }) =>`<br>[frontend/src/router/router.tsx:36](../../frontend/src/router/router.tsx#L36) | 호출 대상: `/^\d+$/.test`, `Number.isSafeInteger`, `Number`, `rooms.get`<br>분기 조건: `!/^\d+$/.test(params.roomId ?? "") \|\| !Number.isSafeInteger(Number(params.roomId)) \|\| Number(params.roomId) <= 0`<br>예외: `new Error("올바르지 않은 스터디룸 주소입니다.")`<br>반환: `rooms.get(params.roomId!, request.signal)` |
| **lazy** `async () =>`<br>[frontend/src/router/router.tsx:39](../../frontend/src/router/router.tsx#L39) | 호출 대상: `import`<br>반환: `({ Component: (await import("../pages/RoomPage")).default })` |
| **lazy** `async () =>`<br>[frontend/src/router/router.tsx:42](../../frontend/src/router/router.tsx#L42) | 호출 대상: `import`<br>반환: `({ Component: (await import("../pages/LoginPage")).default, })` |
| **lazy** `async () =>`<br>[frontend/src/router/router.tsx:48](../../frontend/src/router/router.tsx#L48) | 호출 대상: `import`<br>반환: `({ Component: (await import("../pages/NotFoundPage")).default, })` |

## frontend/src/services

### api.ts

소스: [frontend/src/services/api.ts](../../frontend/src/services/api.ts)

공통 /api fetch, 세션 쿠키, JSON 파싱 및 ApiError 변환.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **callback@4:3** `constructor(status: number, code: string, message: string)`<br>[frontend/src/services/api.ts:4](../../frontend/src/services/api.ts#L4) | 호출 대상: `super`<br>값 변경: `this.status = status`; `this.code = code` |
| **apiFetch** `export async function apiFetch<T>(path: string, init: RequestInit = {}, expectedStatus?: number): Promise<T>`<br>[frontend/src/services/api.ts:10](../../frontend/src/services/api.ts#L10) | 호출 대상: `headers.set`, `fetch`, `response.headers.get("content-type")?.includes`, `response.headers.get`, `response.json`, `window.dispatchEvent`<br>분기 조건: `init.body`; `!response.ok`; `response.headers.get("content-type")?.includes("json")`; `response.status === 401 && typeof window !== "undefined"`; `expectedStatus !== undefined && response.status !== expectedStatus`; `response.status === 204`; `!response.headers.get("content-type")?.includes("json")`<br>값 변경: `problem = await response.json()`<br>예외: `new ApiError(response.status, problem.title ?? "", problem.detail ?? messages[response.status] ?? ˋ요청 실패 (${response.status})ˋ)`; `new Error(ˋ서버 처리 결과를 확인하지 못했습니다 (${response.status}). 상태를 다시 확인해 주세요.ˋ)`; `new Error("서버 응답 형식을 확인할 수 없습니다.")`<br>반환: `undefined as T`; `response.json()` |

### auth.ts

소스: [frontend/src/services/auth.ts](../../frontend/src/services/auth.ts)

Google/Naver 로그인 진입점과 현재 회원 조회·로그아웃. anonymous와 서버 접근 실패를 구분한다.

<details><summary>타입·인터페이스·enum</summary>

- `export type AuthStatus = "authenticated" \| "anonymous" \| "unavailable";`
- `export type Member = { id: string; email: string; name: string; profileImage: string \| null; provider: string };`
- `export type AuthData = { authStatus: AuthStatus; member: Member \| null };`

</details>

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **getAuth** `export async function getAuth(signal?: AbortSignal): Promise<AuthData>`<br>[frontend/src/services/auth.ts:20](../../frontend/src/services/auth.ts#L20) | 호출 대상: `fetch`, `response.json`<br>분기 조건: `response.status === 401`; `!response.ok \|\| response.redirected`; `typeof member?.id === "string" && member.id.length > 0`; `signal?.aborted`<br>예외: `error`<br>반환: `{ authStatus: "anonymous", member: null }`; `{ authStatus: "unavailable", member: null }`; `typeof member?.id === "string" && member.id.length > 0 ? { authStatus: "authenticated", member } : { authStatus: "unavailable", member: null }` |
| **getAuthStatus** `export async function getAuthStatus(signal?: AbortSignal): Promise<AuthStatus>`<br>[frontend/src/services/auth.ts:39](../../frontend/src/services/auth.ts#L39) | 호출 대상: `getAuth`<br>반환: `(await getAuth(signal)).authStatus` |
| **logout** `export async function logout(): Promise<void>`<br>[frontend/src/services/auth.ts:43](../../frontend/src/services/auth.ts#L43) | 호출 대상: `fetch`, `getAuth`<br>분기 조건: `response.status !== 204`; `auth.authStatus !== "anonymous"`<br>예외: `new Error(ˋ로그아웃에 실패했습니다 (${response.status}). 다시 시도해 주세요.ˋ)`; `new Error("세션 종료를 확인하지 못했습니다. 다시 확인해 주세요.")` |

### chatBubbles.ts

소스: [frontend/src/services/chatBubbles.ts](../../frontend/src/services/chatBubbles.ts)

실시간 수신 채팅에만 4초 말풍선을 생성하고 메시지 ID 중복과 보관량을 제한한다.

<details><summary>타입·인터페이스·enum</summary>

- `export type ChatBubble = { messageId: number; content: string; expiresAt: number };`

</details>

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **createChatBubbles** `export function createChatBubbles(roomId: number, changed: (bubbles: Map<string, ChatBubble>) => void, seen = new Set<number>(), now = () => performance.now())`<br>[frontend/src/services/chatBubbles.ts:6](../../frontend/src/services/chatBubbles.ts#L6) | 반환: `{ receive(message: ChatMessage) { if (stopped \|\| message.roomId !== roomId \|\| !Number.isSafeInteger(message.id) \|\| message.id <= 0 \|\| typeof message.senderId !== "string" \|\| !message.senderId.trim() \|\| typeof message.content !== "string" \|\| seen.has(message.id)) return; seen.add(message.id); while (seen.size > BUBBLE_SEEN_LIMIT) seen.delete(seen.values().…` |
| **callback@7:35** `() =>`<br>[frontend/src/services/chatBubbles.ts:7](../../frontend/src/services/chatBubbles.ts#L7) | 호출 대상: `performance.now`<br>반환: `performance.now()` |
| **schedule** `function schedule()`<br>[frontend/src/services/chatBubbles.ts:11](../../frontend/src/services/chatBubbles.ts#L11) | 호출 대상: `clearTimeout`, `Math.min`, `[...bubbles.values()].map`, `bubbles.values`, `setTimeout`, `Math.max`, `now`<br>분기 조건: `!bubbles.size \|\| stopped`<br>값 변경: `timer = setTimeout(() => { if (stopped) return; bubbles = new Map([...bubbles].filter(([, bubble]) => bubble.expiresAt > now())); changed(new Map(bubbles)); schedule(); }, Math.max(0, next - now()))` |
| **callback@14:56** `b =>`<br>[frontend/src/services/chatBubbles.ts:14](../../frontend/src/services/chatBubbles.ts#L14) | 반환: `b.expiresAt` |
| **callback@15:24** `() =>`<br>[frontend/src/services/chatBubbles.ts:15](../../frontend/src/services/chatBubbles.ts#L15) | 호출 대상: `[...bubbles].filter`, `changed`, `schedule`<br>분기 조건: `stopped`<br>값 변경: `bubbles = new Map([...bubbles].filter(([, bubble]) => bubble.expiresAt > now()))` |
| **callback@17:45** `([, bubble]) =>`<br>[frontend/src/services/chatBubbles.ts:17](../../frontend/src/services/chatBubbles.ts#L17) | 호출 대상: `now`<br>반환: `bubble.expiresAt > now()` |
| **receive** `receive(message: ChatMessage)`<br>[frontend/src/services/chatBubbles.ts:22](../../frontend/src/services/chatBubbles.ts#L22) | 호출 대상: `Number.isSafeInteger`, `message.senderId.trim`, `seen.has`, `seen.add`, `seen.delete`, `seen.values().next`, `seen.values`, `bubbles.delete`, `bubbles.set`, `now`, `bubbles.keys().next`, `bubbles.keys`, `changed`, `schedule`<br>분기 조건: `stopped \|\| message.roomId !== roomId \|\| !Number.isSafeInteger(message.id) \|\| message.id <= 0 \|\| typeof message.senderId !== "string" \|\| !message.senderId.trim() \|\| typeof message.content !== "string" \|\| seen.has(message.id)` |
| **clear** `clear()`<br>[frontend/src/services/chatBubbles.ts:32](../../frontend/src/services/chatBubbles.ts#L32) | 호출 대상: `clearTimeout`, `bubbles.clear`, `changed` |
| **dispose** `dispose()`<br>[frontend/src/services/chatBubbles.ts:33](../../frontend/src/services/chatBubbles.ts#L33) | 호출 대상: `clearTimeout`, `bubbles.clear`, `changed`<br>값 변경: `stopped = true` |

### myStudyRoom.ts

소스: [frontend/src/services/myStudyRoom.ts](../../frontend/src/services/myStudyRoom.ts)

현재 회원 소속 방 조회와 루트 loader의 인증·소속 상태 결합.

<details><summary>타입·인터페이스·enum</summary>

- `export type MyStudyRoomResponse = { roomId: number \| null };`
- `export type Membership = \| { status: "ready"; roomId: number \| null } \| { status: "unavailable" \| "unauthorized" \| "unchecked" };`
- `export type RootData = AuthData & { membership: Membership };`

</details>

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **fetchMyStudyRoom** `export async function fetchMyStudyRoom(signal?: AbortSignal): Promise<MyStudyRoomResponse>`<br>[frontend/src/services/myStudyRoom.ts:11](../../frontend/src/services/myStudyRoom.ts#L11) | 호출 대상: `fetch`, `response.json`, `Number.isSafeInteger`<br>분기 조건: `response.status === 401`; `response.status !== 200 \|\| response.redirected`; `data && (data.roomId === null \|\| (Number.isSafeInteger(data.roomId) && data.roomId > 0))`<br>예외: `new ApiError(401, "AUTH_REQUIRED", "다시 로그인해 주세요.")`; `new Error("소속 방을 확인하지 못했습니다.")`; `new Error("소속 방 응답 형식이 올바르지 않습니다.")`<br>반환: `{ roomId: data.roomId }` |
| **loadRootData** `export async function loadRootData(signal?: AbortSignal): Promise<RootData>`<br>[frontend/src/services/myStudyRoom.ts:25](../../frontend/src/services/myStudyRoom.ts#L25) | 호출 대상: `getAuth`, `fetchMyStudyRoom`<br>분기 조건: `auth.authStatus !== "authenticated"`; `signal?.aborted`; `error instanceof ApiError && error.status === 401`<br>예외: `error`<br>반환: `{ ...auth, membership: { status: "unchecked" } }`; `{ ...auth, membership: { status: "ready", roomId } }`; `{ authStatus: "anonymous", member: null, membership: { status: "unauthorized" } }`; `{ ...auth, membership: { status: "unavailable" } }` |

### playbackClock.ts

소스: [frontend/src/services/playbackClock.ts](../../frontend/src/services/playbackClock.ts)

요청 왕복 시간의 제한된 편도 보정과 performance.now() 기반 목표 재생 위치 계산.

<details><summary>타입·인터페이스·enum</summary>

- `export type PlaybackClock = { snapshot: PlaybackSnapshot; receivedMonoMs: number; estimatedOneWayMs: number; generation: number };`

</details>

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **beginPlaybackRequest** `() =>`<br>[frontend/src/services/playbackClock.ts:6](../../frontend/src/services/playbackClock.ts#L6) | 호출 대상: `performance.now`<br>반환: `({ start: performance.now(), generation: ++generation })` |
| **makePlaybackClock** `export function makePlaybackClock(snapshot: PlaybackSnapshot, start: number, received: number, generation = 0): PlaybackClock`<br>[frontend/src/services/playbackClock.ts:7](../../frontend/src/services/playbackClock.ts#L7) | 호출 대상: `Math.min`, `Math.max`<br>반환: `{ snapshot, receivedMonoMs: received, estimatedOneWayMs: Math.min(Math.max(0, received - start) / 2, 750), generation }` |
| **recordPlaybackResponse** `export function recordPlaybackResponse(snapshot: PlaybackSnapshot, request: ReturnType<typeof beginPlaybackRequest>)`<br>[frontend/src/services/playbackClock.ts:10](../../frontend/src/services/playbackClock.ts#L10) | 호출 대상: `timings.set`, `makePlaybackClock`, `performance.now`<br>반환: `snapshot` |
| **clockForSnapshot** `export function clockForSnapshot(value: object, snapshot: PlaybackSnapshot): PlaybackClock`<br>[frontend/src/services/playbackClock.ts:14](../../frontend/src/services/playbackClock.ts#L14) | 호출 대상: `timings.get`, `makePlaybackClock`, `performance.now`<br>분기 조건: `timing`<br>반환: `timing ? { ...timing, snapshot } : makePlaybackClock(snapshot, performance.now(), performance.now())` |
| **targetPositionMs** `export function targetPositionMs(clock: PlaybackClock, nowMonoMs: number)`<br>[frontend/src/services/playbackClock.ts:18](../../frontend/src/services/playbackClock.ts#L18) | 호출 대상: `Math.max`<br>분기 조건: `s.status === "STOPPED"`; `s.status === "PAUSED"`<br>반환: `0`; `Math.max(0, s.currentPositionMs)`; `Math.max(0, s.currentPositionMs + clock.estimatedOneWayMs + Math.max(0, nowMonoMs - clock.receivedMonoMs))` |

### roomActions.ts

소스: [frontend/src/services/roomActions.ts](../../frontend/src/services/roomActions.ts)

가입·탈퇴·폐쇄·설정 오류를 UI 안내로 변환하고 탈퇴 전 공부 상태를 확인한다.

<details><summary>타입·인터페이스·enum</summary>

- `export type RoomActionFeedback = { message: string; link?: string; label?: string };`

</details>

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **roomSettingsFeedback** `export function roomSettingsFeedback(error: unknown, roomId: number): RoomActionFeedback`<br>[frontend/src/services/roomActions.ts:5](../../frontend/src/services/roomActions.ts#L5) | 호출 대상: `roomActionFeedback`<br>분기 조건: `error instanceof ApiError`; `error.code === "ROOM_NOT_ACTIVE"`; `error.status === 400`; `error.status === 403`; `error.status === 404`; `error.status >= 500`; `error instanceof TypeError`<br>반환: `roomActionFeedback(error, roomId)`; `{ message: "설정을 변경할 수 없습니다. 비밀번호 형식과 현재 공개 범위를 확인한 뒤 다시 시도해 주세요." }`; `{ message: "방장만 공개 범위와 비밀번호를 변경할 수 있습니다." }`; `{ message: "방 또는 설정 기능을 찾을 수 없습니다. 최신 방 정보를 다시 확인해 주세요." }`; `{ message: "서비스에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요." }` |
| **roomJoinFeedback** `export function roomJoinFeedback(error: unknown, privateAttempt: boolean, roomId: number): RoomActionFeedback`<br>[frontend/src/services/roomActions.ts:16](../../frontend/src/services/roomActions.ts#L16) | 호출 대상: `error.code.startsWith`, `roomActionFeedback`<br>분기 조건: `error instanceof ApiError && error.status === 429`; `(error instanceof ApiError && error.status >= 500 && error.status < 600) \|\| error instanceof TypeError`; `error instanceof ApiError && error.status === 403 && error.message === "이 스터디룸에 입장할 수 없습니다."`; `privateAttempt && error instanceof ApiError && error.status === 403 && !error.code.startsWith("ROOM_")`<br>반환: `{ message: "너무 많은 가입 시도입니다. 잠시 후 다시 시도해주세요." }`; `{ message: "서비스에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요." }`; `{ message: "이 스터디룸에 입장할 수 없습니다." }`; `{ message: "비밀번호를 확인해 주세요. 비밀번호가 맞아도 가입되지 않으면 방 접근 권한을 확인해 주세요." }`; `roomActionFeedback(error, roomId)` |
| **roomActionFeedback** `export function roomActionFeedback(error: unknown, roomId?: number): RoomActionFeedback`<br>[frontend/src/services/roomActions.ts:32](../../frontend/src/services/roomActions.ts#L32) | 분기 조건: `error instanceof ApiError`; `error.status === 401`; `roomId`; `error instanceof Error`<br>반환: `{ message: "로그인이 필요하거나 세션이 만료되었습니다.", link: "/login?reason=session-expired", label: "다시 로그인" }`; `{ message: "이미 다른 스터디룸에 소속되어 있습니다. 먼저 기존 방에서 나가주세요. 방장은 방 폐쇄로 소속을 해제해야 합니다.", link: "/", label: "소속 방 및 목록 확인" }`; `{ message: "이미 입장한 스터디룸입니다.", link: roomId ? ˋ/study-rooms/${roomId}ˋ : "/study-rooms", label: roomId ? "이 방에서 공부하기" : "방 목록으로" }`; `{ message: "진행 중인 공부를 종료한 뒤 나갈 수 있습니다. 일시정지도 활성 공부 상태입니다. 확인창을 닫고 방 안의 타이머에서 공부를 종료해 주세요." }`; `{ message: "방장은 탈퇴 대신 방을 폐쇄해야 합니다. 다른 회원이 모두 나가고 공부를 종료한 뒤 방 관리에서 폐쇄해 주세요." }`; `{ message: "다른 회원이 모두 나간 후 방을 폐쇄할 수 있습니다." }`; `{ message: "방 정원이 가득 찼습니다. 최신 방 목록에서 다른 방을 확인해 주세요.", link: "/study-rooms", label: "방 목록 새로 조회" }`; `{ message: "이 방에 가입되어 있지 않습니다. 최신 소속 방을 확인해 주세요.", link: "/study-rooms", label: "방 목록으로" }`; `{ message: "폐쇄된 스터디룸입니다. 방 목록에서 운영 중인 방을 선택해 주세요.", link: "/study-rooms", label: "방 목록으로" }`; `{ message: "방장만 방을 수정하거나 폐쇄할 수 있습니다." }`; `{ message: error instanceof Error ? error.message : "요청에 실패했습니다. 상태를 확인한 뒤 다시 시도해 주세요." }` |
| **exitStudyRoom** `export async function exitStudyRoom(roomId: number, action: "leave" \| "close"): Promise<void>`<br>[frontend/src/services/roomActions.ts:51](../../frontend/src/services/roomActions.ts#L51) | 호출 대상: `sessions.active`, `rooms.close`, `rooms.leave`<br>분기 조건: `active && (active.status === "STUDYING" \|\| active.status === "PAUSED")`; `action === "close"`<br>예외: `new ApiError(409, "ACTIVE_SESSION_EXISTS", "진행 중인 공부를 종료한 뒤 나갈 수 있습니다.")` |

### roomAutoPlayback.ts

소스: [frontend/src/services/roomAutoPlayback.ts](../../frontend/src/services/roomAutoPlayback.ts)

자동재생 명령·두 revision 검사에 필요한 상태 관리. 이벤트 수신은 서버 재조회를 유발한다.

<details><summary>타입·인터페이스·enum</summary>

- `export type AutoPlaybackStopReason = "NONE" \| "MANUAL" \| "OWNER_OFFLINE";`
- `export type AutoPlaybackAction = "start" \| "stop" \| "skip";`
- `export type AutoPlaybackSnapshot = { roomId: number; autoPlaybackEnabled: boolean; stopReason: AutoPlaybackStopReason; status: PlaybackStatus; playbackItemId: number \| null; videoId: string \| null; currentPositionMs: number; revision: number; autoPlaybackRevision: number; serverTime: string; };`
- `export type AutoPlaybackState = { snapshot: AutoPlaybackSnapshot \| null; loading: boolean; pendingCommand: boolean; error: string; commandError: string; };`

</details>

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **emptyAutoPlayback** `(): AutoPlaybackState =>`<br>[frontend/src/services/roomAutoPlayback.ts:25](../../frontend/src/services/roomAutoPlayback.ts#L25) | 반환: `({ snapshot: null, loading: false, pendingCommand: false, error: "", commandError: "", })` |
| **nonnegative** `(v: unknown): v is number =>`<br>[frontend/src/services/roomAutoPlayback.ts:28](../../frontend/src/services/roomAutoPlayback.ts#L28) | 호출 대상: `Number.isSafeInteger`<br>반환: `Number.isSafeInteger(v) && (v as number) >= 0` |
| **positive** `(v: unknown): v is number =>`<br>[frontend/src/services/roomAutoPlayback.ts:29](../../frontend/src/services/roomAutoPlayback.ts#L29) | 호출 대상: `Number.isSafeInteger`<br>반환: `Number.isSafeInteger(v) && (v as number) > 0` |
| **instant** `(v: unknown): v is string =>`<br>[frontend/src/services/roomAutoPlayback.ts:30](../../frontend/src/services/roomAutoPlayback.ts#L30) | 호출 대상: `/^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2}):(\d{2})(?:\.\d+)?(?:Z\|([+-])(\d{2}):(\d{2}))$/.exec`, `Number.isFinite`, `Date.parse`, `Number`, `new Date(Date.UTC(y, m, 0)).getUTCDate`, `Date.UTC`<br>분기 조건: `typeof v !== "string"`; `!match \|\| !Number.isFinite(Date.parse(v))`<br>반환: `false`; `m >= 1 && m <= 12 && d >= 1 && d <= new Date(Date.UTC(y, m, 0)).getUTCDate() && Number(hour) < 24 && Number(minute) < 60 && Number(second) < 60 && (offsetHours === undefined \|\| (Number(offsetHours) <= 23 && Number(offsetMinutes) < 60))` |
| **youtubeId** `(v: unknown): v is string =>`<br>[frontend/src/services/roomAutoPlayback.ts:40](../../frontend/src/services/roomAutoPlayback.ts#L40) | 호출 대상: `/^[A-Za-z0-9_-]{11}$/.test`<br>반환: `typeof v === "string" && /^[A-Za-z0-9_-]{11}$/.test(v)` |
| **invalid** `function invalid(): never`<br>[frontend/src/services/roomAutoPlayback.ts:41](../../frontend/src/services/roomAutoPlayback.ts#L41) | 예외: `new Error("자동재생 상태 응답을 확인하지 못했습니다.")` |
| **parseAutoPlayback** `export function parseAutoPlayback(value: unknown, roomId: number): AutoPlaybackSnapshot`<br>[frontend/src/services/roomAutoPlayback.ts:43](../../frontend/src/services/roomAutoPlayback.ts#L43) | 호출 대상: `positive`, `invalid`, `["NONE", "MANUAL", "OWNER_OFFLINE"].includes`, `["STOPPED", "PLAYING", "PAUSED"].includes`, `nonnegative`, `instant`, `youtubeId`<br>분기 조건: `!positive(roomId) \|\| !value \|\| typeof value !== "object"`; `v.roomId !== roomId \|\| typeof v.autoPlaybackEnabled !== "boolean" \|\| !["NONE", "MANUAL", "OWNER_OFFLINE"].includes(v.stopReason as string) \|\| !["STOPPED", "PLAYING", "PAUSED"].includes(v.status as string) \|\| !nonnegative(v.currentPositionMs) \|\| !nonnegative(v.revision) \|\| !nonnegative(v.autoPlaybackRevision) \|\| !instant(v.serverTime) \|\| (v.playbackItemId …`; `v.status === "STOPPED" && (v.videoId !== null \|\| v.playbackItemId !== null \|\| v.currentPositionMs !== 0)`; `v.status !== "STOPPED" && v.videoId === null`; `v.playbackItemId !== null && v.videoId === null`<br>반환: `invalid()`; `{ roomId, autoPlaybackEnabled: v.autoPlaybackEnabled as boolean, stopReason: v.stopReason as AutoPlaybackStopReason, status: v.status as PlaybackStatus, playbackItemId: v.playbackItemId as number \| null, videoId: v.videoId as string \| null, currentPositionMs: v.currentPositionMs as number, revision: v.revision as number, autoPlaybackRevision: v.autoPlayba…` |
| **root** `function root(roomId: number)`<br>[frontend/src/services/roomAutoPlayback.ts:68](../../frontend/src/services/roomAutoPlayback.ts#L68) | 호출 대상: `positive`<br>분기 조건: `!positive(roomId)`<br>예외: `new Error("스터디룸을 확인해 주세요.")`<br>반환: `ˋ/study-rooms/${roomId}/auto-playbackˋ` |
| **getAutoPlayback** `export async function getAutoPlayback(roomId: number, signal?: AbortSignal)`<br>[frontend/src/services/roomAutoPlayback.ts:72](../../frontend/src/services/roomAutoPlayback.ts#L72) | 호출 대상: `parseAutoPlayback`, `apiFetch`, `root`<br>반환: `parseAutoPlayback(await apiFetch<unknown>(root(roomId), { signal }, 200), roomId)` |
| **changeAutoPlayback** `export async function changeAutoPlayback(roomId: number, action: AutoPlaybackAction, revision: number, autoPlaybackRevision: number, signal?: AbortSignal)`<br>[frontend/src/services/roomAutoPlayback.ts:75](../../frontend/src/services/roomAutoPlayback.ts#L75) | 호출 대상: `["start", "stop", "skip"].includes`, `nonnegative`, `parseAutoPlayback`, `apiFetch`, `root`, `String`<br>분기 조건: `!["start", "stop", "skip"].includes(action)`; `!nonnegative(revision) \|\| !nonnegative(autoPlaybackRevision)`<br>예외: `new Error("자동재생 명령을 확인해 주세요.")`; `new Error("최신 자동재생 상태를 확인한 뒤 다시 시도해 주세요.")`<br>반환: `parseAutoPlayback(await apiFetch<unknown>(ˋ${root(roomId)}/${action}ˋ, { method: "POST", headers: { "X-Playback-Revision": String(revision), "X-Auto-Playback-Revision": String(autoPlaybackRevision), }, signal, }, 200), roomId)` |
| **autoPlaybackFeedback** `export function autoPlaybackFeedback(error: unknown)`<br>[frontend/src/services/roomAutoPlayback.ts:88](../../frontend/src/services/roomAutoPlayback.ts#L88) | 분기 조건: `error instanceof ApiError`; `error.status === 401`; `error.status === 403`; `error.status === 404`; `error.status === 409`; `error.status === 400 \|\| error.status === 422`; `error.status === 429`<br>반환: `"로그인이 만료되었습니다. 다시 로그인해 주세요."`; `"방장 온라인 상태, 방 소속 및 권한을 확인해 주세요."`; `"스터디룸 또는 영상을 찾지 못했습니다. 최신 상태를 조회해 주세요."`; `"재생 상태나 revision이 변경되었습니다. 최신 상태를 확인하고 다시 시도해 주세요."`; `"요청 정보를 확인해 주세요."`; `"요청이 너무 많습니다. 잠시 후 다시 시도해 주세요."`; `"자동재생 상태를 확인하지 못했습니다. 다시 조작하기 전에 새로고침해 주세요."` |
| **createRoomAutoPlayback** `export function createRoomAutoPlayback(roomId: number, changed: (state: AutoPlaybackState) => void, denied: () => void, fetchSnapshot = getAutoPlayback, sendCommand = changeAutoPlayback)`<br>[frontend/src/services/roomAutoPlayback.ts:101](../../frontend/src/services/roomAutoPlayback.ts#L101) | 호출 대상: `emptyAutoPlayback`<br>반환: `{ start() { if (!started && !stopped) { started = true; void refresh(); } }, refresh, apply, execute, receive(body: string) { if (stopped) return; try { const event = JSON.parse(body); if (event && event.roomId === roomId && event.type === "AUTO_PLAYBACK_SETTINGS_CHANGED") void refresh(); } catch { /* Malformed notifications must not close the shared STOM…` |
| **emit** `() =>`<br>[frontend/src/services/roomAutoPlayback.ts:107](../../frontend/src/services/roomAutoPlayback.ts#L107) | 호출 대상: `changed`<br>반환: `changed({ ...state })` |
| **apply** `function apply(value: unknown)`<br>[frontend/src/services/roomAutoPlayback.ts:108](../../frontend/src/services/roomAutoPlayback.ts#L108) | 호출 대상: `parseAutoPlayback`, `Date.parse`, `emit`<br>분기 조건: `stopped`; `prev && (next.revision < prev.revision \|\| next.autoPlaybackRevision < prev.autoPlaybackRevision \|\| (next.revision === prev.revision && next.autoPlaybackRevision === prev.autoPlaybackRevision && Date.parse(next.serverTime) < Date.parse(prev.serverTime)))`<br>값 변경: `state = { ...state, snapshot: next, error: "" }` |
| **refresh** `async function refresh()`<br>[frontend/src/services/roomAutoPlayback.ts:119](../../frontend/src/services/roomAutoPlayback.ts#L119) | 호출 대상: `emit`, `fetchSnapshot`, `apply`, `[401, 403].includes`, `autoPlaybackFeedback`, `abort.abort`, `denied`, `refresh`<br>분기 조건: `stopped \|\| !started`; `state.loading`; `stopped`; `forbidden`; `pendingRefresh && !stopped`<br>값 변경: `pendingRefresh = true`; `state = { ...state, loading: true }`; `state = { ...state, loading: false }`; `state = { ...state, snapshot: forbidden ? null : state.snapshot, loading: false, error: autoPlaybackFeedback(error) }`; `stopped = true`; `pendingRefresh = false` |
| **execute** `async function execute(action: AutoPlaybackAction)`<br>[frontend/src/services/roomAutoPlayback.ts:137](../../frontend/src/services/roomAutoPlayback.ts#L137) | 호출 대상: `emit`, `sendCommand`, `apply`, `autoPlaybackFeedback`, `refresh`<br>분기 조건: `stopped \|\| !started \|\| state.pendingCommand \|\| state.loading \|\| !state.snapshot \|\| state.error`; `!stopped`; `error instanceof ApiError && error.status === 409`<br>값 변경: `state = { ...state, pendingCommand: true, commandError: "" }`; `state = { ...state, commandError: autoPlaybackFeedback(error) }`; `state = { ...state, pendingCommand: false }`<br>예외: `new Error("최신 자동재생 상태를 확인한 뒤 다시 시도해 주세요.")`; `error`<br>반환: `value` |
| **start** `start()`<br>[frontend/src/services/roomAutoPlayback.ts:159](../../frontend/src/services/roomAutoPlayback.ts#L159) | 호출 대상: `refresh`<br>분기 조건: `!started && !stopped`<br>값 변경: `started = true` |
| **receive** `receive(body: string)`<br>[frontend/src/services/roomAutoPlayback.ts:161](../../frontend/src/services/roomAutoPlayback.ts#L161) | 호출 대상: `JSON.parse`, `refresh`<br>분기 조건: `stopped`; `event && event.roomId === roomId && event.type === "AUTO_PLAYBACK_SETTINGS_CHANGED"` |
| **dispose** `dispose()`<br>[frontend/src/services/roomAutoPlayback.ts:168](../../frontend/src/services/roomAutoPlayback.ts#L168) | 호출 대상: `abort.abort`, `emptyAutoPlayback`, `emit`<br>값 변경: `stopped = true`; `pendingRefresh = false`; `state = emptyAutoPlayback()` |

### roomAutoPlaybackControls.ts

소스: [frontend/src/services/roomAutoPlaybackControls.ts](../../frontend/src/services/roomAutoPlaybackControls.ts)

방장/연결/스냅샷 일치 여부로 시작·중지·건너뛰기·수동 재생 UI 허용 여부를 계산한다.

<details><summary>타입·인터페이스·enum</summary>

- `export type AutoPlaybackControlsInput = { owner: boolean; connected: boolean; watchEnabled: boolean; busy: boolean; snapshot: AutoPlaybackSnapshot \| null; /** A newer /playback snapshot means the /auto-playback revision may be stale. */ latestPlaybackRevision: number \| null; };`
- `export type AutoPlaybackControls = { start: boolean; stop: boolean; skip: boolean; reason: string; };`

</details>

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **manualPlaybackAllowed** `export function manualPlaybackAllowed(snapshot: AutoPlaybackSnapshot \| null, latestPlaybackRevision: number \| null): boolean`<br>[frontend/src/services/roomAutoPlaybackControls.ts:26](../../frontend/src/services/roomAutoPlaybackControls.ts#L26) | 반환: `!!snapshot && latestPlaybackRevision === snapshot.revision && !snapshot.autoPlaybackEnabled && snapshot.playbackItemId === null && snapshot.status !== "STOPPED"` |
| **autoPlaybackControls** `export function autoPlaybackControls(input: AutoPlaybackControlsInput): AutoPlaybackControls`<br>[frontend/src/services/roomAutoPlaybackControls.ts:32](../../frontend/src/services/roomAutoPlaybackControls.ts#L32) | 호출 대상: `disabled`<br>분기 조건: `!input.owner`; `!input.connected`; `!input.snapshot \|\| input.busy`; `!input.watchEnabled`; `input.latestPlaybackRevision !== null && input.latestPlaybackRevision > snapshot.revision`; `manualActive`<br>반환: `disabled("자동재생 제어는 방장만 할 수 있습니다.")`; `disabled("서버 연결 후 방장이 자동재생을 제어할 수 있습니다.")`; `disabled("최신 자동재생 상태를 확인한 뒤 조작할 수 있습니다.")`; `disabled("같이보기를 켜면 자동재생을 시작할 수 있습니다.")`; `disabled("재생 상태가 갱신되었습니다. 자동재생 상태를 새로고침해 주세요.")`; `{ start, stop, skip, reason: manualActive ? "현재 수동 재생 영상이 있어 자동 대기열을 시작할 수 없습니다." : "", }` |
| **disabled** `(reason: string): AutoPlaybackControls =>`<br>[frontend/src/services/roomAutoPlaybackControls.ts:33](../../frontend/src/services/roomAutoPlaybackControls.ts#L33) | 반환: `({ start: false, stop: false, skip: false, reason })` |

### roomBans.ts

소스: [frontend/src/services/roomBans.ts](../../frontend/src/services/roomBans.ts)

밴 등록·해제·조회, 응답 검증, 최신 요청 우선 목록 상태 관리.

<details><summary>타입·인터페이스·enum</summary>

- `export type BannedMember = { memberId: string; name: string; bannedAt: string };`
- `export type RoomBanList = { roomId: number; members: BannedMember[] };`
- `export type BanListState = { members: BannedMember[]; loading: boolean; error: string };`

</details>

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **parseRoomBans** `export function parseRoomBans(value: unknown, roomId: number): RoomBanList`<br>[frontend/src/services/roomBans.ts:5](../../frontend/src/services/roomBans.ts#L5) | 호출 대상: `invalid`, `Array.isArray`, `data.members.map`, `members.map`<br>분기 조건: `!value \|\| typeof value !== "object"`; `data.roomId !== roomId \|\| !Array.isArray(data.members)`; `new Set(members.map(m => m.memberId)).size !== members.length`<br>반환: `invalid()`; `{ roomId, members }` |
| **invalid** `(): never =>`<br>[frontend/src/services/roomBans.ts:6](../../frontend/src/services/roomBans.ts#L6) | 예외: `new Error("차단 회원 목록 응답을 확인하지 못했습니다.")` |
| **callback@10:36** `m =>`<br>[frontend/src/services/roomBans.ts:10](../../frontend/src/services/roomBans.ts#L10) | 호출 대상: `m.memberId.trim`, `m.name.trim`, `Number.isFinite`, `Date.parse`, `invalid`<br>분기 조건: `!m \|\| typeof m.memberId !== "string" \|\| !m.memberId.trim() \|\| typeof m.name !== "string" \|\| !m.name.trim() \|\| typeof m.bannedAt !== "string" \|\| !Number.isFinite(Date.parse(m.bannedAt))`<br>반환: `invalid()`; `{ memberId: m.memberId, name: m.name, bannedAt: m.bannedAt }` |
| **callback@14:27** `m =>`<br>[frontend/src/services/roomBans.ts:14](../../frontend/src/services/roomBans.ts#L14) | 반환: `m.memberId` |
| **banRoomMember** `(roomId: number, memberId: string) =>`<br>[frontend/src/services/roomBans.ts:17](../../frontend/src/services/roomBans.ts#L17) | 호출 대상: `apiFetch`, `encodeURIComponent`<br>반환: `apiFetch<void>(ˋ/study-rooms/${roomId}/bans/${encodeURIComponent(memberId)}ˋ, { method: "POST" }, 204)` |
| **unbanRoomMember** `(roomId: number, memberId: string) =>`<br>[frontend/src/services/roomBans.ts:18](../../frontend/src/services/roomBans.ts#L18) | 호출 대상: `apiFetch`, `encodeURIComponent`<br>반환: `apiFetch<void>(ˋ/study-rooms/${roomId}/bans/${encodeURIComponent(memberId)}ˋ, { method: "DELETE" }, 204)` |
| **fetchRoomBans** `export async function fetchRoomBans(roomId: number, signal?: AbortSignal)`<br>[frontend/src/services/roomBans.ts:19](../../frontend/src/services/roomBans.ts#L19) | 호출 대상: `parseRoomBans`, `apiFetch`<br>반환: `parseRoomBans(await apiFetch<unknown>(ˋ/study-rooms/${roomId}/bansˋ, { signal }, 200), roomId)` |
| **banFeedback** `export function banFeedback(error: unknown, roomId: number, action: "ban" \| "unban" \| "list")`<br>[frontend/src/services/roomBans.ts:22](../../frontend/src/services/roomBans.ts#L22) | 호출 대상: `roomActionFeedback`<br>분기 조건: `error instanceof ApiError`; `error.status === 401 \|\| error.code === "ROOM_NOT_ACTIVE"`; `error.code === "ROOM_OWNER_ONLY" \|\| error.status === 403`; `error.status === 400`; `error.status === 409 && action === "ban"`; `error.status === 404`; `action === "unban"`<br>반환: `roomActionFeedback(error, roomId)`; `{ message: "방장만 차단 회원을 관리할 수 있습니다." }`; `{ message: "차단할 수 없는 대상입니다. 본인과 방장은 차단할 수 없습니다." }`; `{ message: "이미 차단되었거나 상태가 변경된 회원입니다. 차단 회원 목록을 새로 확인해 주세요." }`; `{ message: action === "unban" ? "차단 기록 또는 대상을 찾을 수 없습니다. 목록을 새로 확인해 주세요." : "방 또는 차단 기능을 찾을 수 없습니다." }` |
| **createRoomBanList** `export function createRoomBanList(roomId: number, changed: (state: BanListState) => void, fetchList = fetchRoomBans)`<br>[frontend/src/services/roomBans.ts:34](../../frontend/src/services/roomBans.ts#L34) | 반환: `{ async refresh() { if (stopped) return; const current = ++version; abort?.abort(); abort = new AbortController(); changed({ members: [], loading: true, error: "" }); try { const result = await fetchList(roomId, abort.signal); if (!stopped && current === version) changed({ members: result.members, loading: false, error: "" }); } catch (error) { if (!stopp…` |
| **refresh** `async refresh()`<br>[frontend/src/services/roomBans.ts:38](../../frontend/src/services/roomBans.ts#L38) | 호출 대상: `abort?.abort`, `changed`, `fetchList`, `banFeedback`<br>분기 조건: `stopped`; `!stopped && current === version`<br>값 변경: `abort = new AbortController()` |
| **dispose** `dispose()`<br>[frontend/src/services/roomBans.ts:50](../../frontend/src/services/roomBans.ts#L50) | 호출 대상: `abort?.abort`<br>값 변경: `stopped = true` |

### roomCapabilities.ts

소스: [frontend/src/services/roomCapabilities.ts](../../frontend/src/services/roomCapabilities.ts)

선택적 접속자/공부상태/채팅이력 API 가용성을 조회하고 없는 기능의 반복 재시도를 막는다.

<details><summary>타입·인터페이스·enum</summary>

- `export type RoomCapabilities = { presence: boolean; studyStatus: boolean; history: boolean };`

</details>

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **detectRoomCapabilities** `export async function detectRoomCapabilities(roomId: number, signal: AbortSignal): Promise<RoomCapabilities>`<br>[frontend/src/services/roomCapabilities.ts:8](../../frontend/src/services/roomCapabilities.ts#L8) | 호출 대상: `Promise.all`, `check`<br>반환: `{ presence, studyStatus, history }` |
| **check** `async function check(key: string, read: () => Promise<unknown>)`<br>[frontend/src/services/roomCapabilities.ts:9](../../frontend/src/services/roomCapabilities.ts#L9) | 호출 대상: `missing.has`, `read`, `[401, 403].includes`, `[404, 501].includes`, `missing.add`<br>분기 조건: `missing.has(key)`; `signal.aborted \|\| error instanceof ApiError && [401, 403].includes(error.status)`; `error instanceof ApiError && [404, 501].includes(error.status)`<br>예외: `error`<br>반환: `false`; `true` |
| **callback@19:23** `() =>`<br>[frontend/src/services/roomCapabilities.ts:19](../../frontend/src/services/roomCapabilities.ts#L19) | 호출 대상: `getRoomPresence`<br>반환: `getRoomPresence(roomId, signal)` |
| **callback@20:26** `() =>`<br>[frontend/src/services/roomCapabilities.ts:20](../../frontend/src/services/roomCapabilities.ts#L20) | 호출 대상: `getRoomStudyStatus`<br>반환: `getRoomStudyStatus(roomId, signal)` |
| **callback@21:22** `() =>`<br>[frontend/src/services/roomCapabilities.ts:21](../../frontend/src/services/roomCapabilities.ts#L21) | 호출 대상: `getRoomChatHistory`<br>반환: `getRoomChatHistory(roomId, { signal })` |

### roomKick.ts

소스: [frontend/src/services/roomKick.ts](../../frontend/src/services/roomKick.ts)

강퇴 권한 UI, 강퇴 요청 및 실제 소속 상실 확인. 네트워크 실패만으로 강퇴를 단정하지 않는다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **canKickMember** `export function canKickMember(myId: string, ownerId: string, targetId: string)`<br>[frontend/src/services/roomKick.ts:5](../../frontend/src/services/roomKick.ts#L5) | 반환: `myId === ownerId && targetId !== myId && targetId !== ownerId` |
| **kickStudyRoomMember** `export async function kickStudyRoomMember(roomId: number, targetMemberId: string): Promise<void>`<br>[frontend/src/services/roomKick.ts:8](../../frontend/src/services/roomKick.ts#L8) | 호출 대상: `apiFetch`, `encodeURIComponent` |
| **kickFeedback** `export function kickFeedback(error: unknown, roomId: number)`<br>[frontend/src/services/roomKick.ts:11](../../frontend/src/services/roomKick.ts#L11) | 호출 대상: `[404, 501].includes`, `roomActionFeedback`<br>분기 조건: `error instanceof ApiError`; `error.code === "ROOM_OWNER_ONLY"`; `error.code === "ROOM_NOT_JOINED"`; `error.status === 400`; `[404, 501].includes(error.status)`<br>반환: `{ message: "방장만 참여자를 강퇴할 수 있습니다." }`; `{ message: "이미 이 방을 나간 참여자입니다. 참여자 목록을 새로 확인해 주세요." }`; `{ message: "강퇴할 수 없는 대상입니다. 본인과 방장은 강퇴할 수 없습니다." }`; `{ message: "방 또는 강퇴 기능을 찾을 수 없습니다. 최신 상태를 확인해 주세요." }`; `roomActionFeedback(error, roomId)` |
| **checkRoomMembership** `export async function checkRoomMembership(roomId: number, signal?: AbortSignal)`<br>[frontend/src/services/roomKick.ts:21](../../frontend/src/services/roomKick.ts#L21) | 호출 대상: `fetchMyStudyRoom`<br>반환: `membership.roomId === roomId` |

### roomParticipants.ts

소스: [frontend/src/services/roomParticipants.ts](../../frontend/src/services/roomParticipants.ts)

회원 프로필 로스터와 온라인 ID 결합. 알 수 없는 회원은 제한된 재조회로 동기화한다.

<details><summary>타입·인터페이스·enum</summary>

- `export type MemberProfile = { memberId: string; name: string; profileImage: string \| null };`
- `export type MemberRoster = { roomId: number; members: MemberProfile[] };`
- `export type RosterState = { members: Map<string, MemberProfile>; initialized: boolean; loading: boolean; error: string };`

</details>

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **emptyRoster** `(): RosterState =>`<br>[frontend/src/services/roomParticipants.ts:5](../../frontend/src/services/roomParticipants.ts#L5) | 반환: `({ members: new Map(), initialized: false, loading: false, error: "" })` |
| **parseRoster** `export function parseRoster(value: unknown, roomId: number): MemberRoster`<br>[frontend/src/services/roomParticipants.ts:6](../../frontend/src/services/roomParticipants.ts#L6) | 호출 대상: `invalid`, `Array.isArray`, `data.members.map`, `members.map`<br>분기 조건: `!value \|\| typeof value !== "object"`; `data.roomId !== roomId \|\| !Array.isArray(data.members) \|\| data.members.length > 50`; `new Set(members.map(m => m.memberId)).size !== members.length`<br>반환: `invalid()`; `{ roomId, members }` |
| **invalid** `() =>`<br>[frontend/src/services/roomParticipants.ts:7](../../frontend/src/services/roomParticipants.ts#L7) | 예외: `new Error("참여자 정보 응답을 확인하지 못했습니다.")` |
| **callback@11:36** `member =>`<br>[frontend/src/services/roomParticipants.ts:11](../../frontend/src/services/roomParticipants.ts#L11) | 호출 대상: `member.memberId.trim`, `member.name.trim`, `invalid`<br>분기 조건: `!member \|\| typeof member.memberId !== "string" \|\| !member.memberId.trim() \|\| typeof member.name !== "string" \|\| !member.name.trim() \|\| (member.profileImage !== null && typeof member.profileImage !== "string")`<br>반환: `invalid()`; `{ memberId: member.memberId, name: member.name, profileImage: member.profileImage }` |
| **callback@16:27** `m =>`<br>[frontend/src/services/roomParticipants.ts:16](../../frontend/src/services/roomParticipants.ts#L16) | 반환: `m.memberId` |
| **getRoomMembers** `export async function getRoomMembers(roomId: number, signal?: AbortSignal)`<br>[frontend/src/services/roomParticipants.ts:19](../../frontend/src/services/roomParticipants.ts#L19) | 호출 대상: `Number.isSafeInteger`, `parseRoster`, `apiFetch`<br>분기 조건: `!Number.isSafeInteger(roomId) \|\| roomId <= 0`<br>예외: `new Error("스터디룸을 확인해 주세요.")`<br>반환: `parseRoster(await apiFetch<unknown>(ˋ/study-rooms/${roomId}/membersˋ, { signal }, 200), roomId)` |
| **onlineParticipants** `export function onlineParticipants(ids: string[], roster: Map<string, MemberProfile>, myId: string, ownerId: string)`<br>[frontend/src/services/roomParticipants.ts:23](../../frontend/src/services/roomParticipants.ts#L23) | 호출 대상: `[...new Set(ids)].map(memberId => ({ memberId, profile: roster.get(memberId), isMe: memberId === myId, isOwner: memberId === ownerId })) .sort`, `[...new Set(ids)].map`<br>반환: `[...new Set(ids)].map(memberId => ({ memberId, profile: roster.get(memberId), isMe: memberId === myId, isOwner: memberId === ownerId })) .sort((a, b) => Number(b.isMe) - Number(a.isMe) \|\| Number(b.isOwner) - Number(a.isOwner) \|\| (a.profile?.name ?? "").localeCompare(b.profile?.name ?? "", "ko") \|\| a.memberId.localeCompare(b.memberId))` |
| **callback@24:32** `memberId =>`<br>[frontend/src/services/roomParticipants.ts:24](../../frontend/src/services/roomParticipants.ts#L24) | 호출 대상: `roster.get`<br>반환: `({ memberId, profile: roster.get(memberId), isMe: memberId === myId, isOwner: memberId === ownerId })` |
| **callback@25:11** `(a, b) =>`<br>[frontend/src/services/roomParticipants.ts:25](../../frontend/src/services/roomParticipants.ts#L25) | 호출 대상: `Number`, `(a.profile?.name ?? "").localeCompare`, `a.memberId.localeCompare`<br>반환: `Number(b.isMe) - Number(a.isMe) \|\| Number(b.isOwner) - Number(a.isOwner) \|\| (a.profile?.name ?? "").localeCompare(b.profile?.name ?? "", "ko") \|\| a.memberId.localeCompare(b.memberId)` |
| **createRoomRoster** `export function createRoomRoster(roomId: number, changed: (state: RosterState) => void, denied: () => void, fetchRoster = getRoomMembers)`<br>[frontend/src/services/roomParticipants.ts:29](../../frontend/src/services/roomParticipants.ts#L29) | 호출 대상: `emptyRoster`<br>반환: `{ start() { if (!started && !stopped) { started = true; void refresh(); } }, online(ids: string[]) { onlineIds = ids; ensure(); }, refresh, dispose() { stopped = true; clearTimeout(resync); abort.abort(); checked.clear(); onlineIds = []; state = emptyRoster(); emit(); }, }` |
| **emit** `() =>`<br>[frontend/src/services/roomParticipants.ts:37](../../frontend/src/services/roomParticipants.ts#L37) | 호출 대상: `changed`<br>반환: `changed({ ...state })` |
| **ensure** `function ensure()`<br>[frontend/src/services/roomParticipants.ts:38](../../frontend/src/services/roomParticipants.ts#L38) | 호출 대상: `onlineIds.filter`, `setTimeout`<br>분기 조건: `!started \|\| stopped \|\| unavailable \|\| state.loading \|\| state.error`; `unknown.length && resync === undefined`<br>값 변경: `resync = setTimeout(() => { resync = undefined; const missing = onlineIds.filter(id => !state.members.has(id) && !checked.has(id)); if (!missing.length \|\| stopped \|\| unavailable) return; missing.forEach(id => checked.add(id)); void refresh(); }, 150)` |
| **callback@40:38** `id =>`<br>[frontend/src/services/roomParticipants.ts:40](../../frontend/src/services/roomParticipants.ts#L40) | 호출 대상: `state.members.has`, `checked.has`<br>반환: `!state.members.has(id) && !checked.has(id)` |
| **callback@42:27** `() =>`<br>[frontend/src/services/roomParticipants.ts:42](../../frontend/src/services/roomParticipants.ts#L42) | 호출 대상: `onlineIds.filter`, `missing.forEach`, `refresh`<br>분기 조건: `!missing.length \|\| stopped \|\| unavailable`<br>값 변경: `resync = undefined` |
| **callback@44:42** `id =>`<br>[frontend/src/services/roomParticipants.ts:44](../../frontend/src/services/roomParticipants.ts#L44) | 호출 대상: `state.members.has`, `checked.has`<br>반환: `!state.members.has(id) && !checked.has(id)` |
| **callback@46:25** `id =>`<br>[frontend/src/services/roomParticipants.ts:46](../../frontend/src/services/roomParticipants.ts#L46) | 호출 대상: `checked.add`<br>반환: `checked.add(id)` |
| **refresh** `async function refresh()`<br>[frontend/src/services/roomParticipants.ts:50](../../frontend/src/services/roomParticipants.ts#L50) | 호출 대상: `clearTimeout`, `emit`, `parseRoster`, `fetchRoster`, `data.members.map`, `ensure`, `[401, 403].includes`, `["ROOM_NOT_JOINED", "ROOM_NOT_ACTIVE"].includes`, `[404, 501].includes`, `abort.abort`, `denied`, `refresh`<br>분기 조건: `!started \|\| stopped \|\| unavailable`; `state.loading`; `stopped`; `forbidden`; `unavailable`; `refreshQueued && !stopped`<br>값 변경: `refreshQueued = true`; `resync = undefined`; `state = { ...state, loading: true, error: "" }`; `state = { members: new Map(data.members.map(m => [m.memberId, m])), initialized: true, loading: false, error: "" }`; `unavailable = error instanceof ApiError && [404, 501].includes(error.status)`; `state = { ...state, loading: false, error: forbidden ? "로그인과 활성 방 소속을 확인해 주세요." : unavailable ? "참여자 정보 기능이 아직 준비되지 않았습니다. 정보를 확인할 수 있는 회원만 이름을 표시합니다." : "참여자 정보를 불러오지 못했습니다. 상태 새로고침으로 다시 확인해 주세요." }`; `state.members = new Map()`; `stopped = true`; `refreshQueued = false` |
| **callback@58:51** `m =>`<br>[frontend/src/services/roomParticipants.ts:58](../../frontend/src/services/roomParticipants.ts#L58) | 반환: `[m.memberId, m]` |
| **start** `start()`<br>[frontend/src/services/roomParticipants.ts:71](../../frontend/src/services/roomParticipants.ts#L71) | 호출 대상: `refresh`<br>분기 조건: `!started && !stopped`<br>값 변경: `started = true` |
| **online** `online(ids: string[])`<br>[frontend/src/services/roomParticipants.ts:72](../../frontend/src/services/roomParticipants.ts#L72) | 호출 대상: `ensure`<br>값 변경: `onlineIds = ids` |
| **dispose** `dispose()`<br>[frontend/src/services/roomParticipants.ts:74](../../frontend/src/services/roomParticipants.ts#L74) | 호출 대상: `clearTimeout`, `abort.abort`, `checked.clear`, `emptyRoster`, `emit`<br>값 변경: `stopped = true`; `onlineIds = []`; `state = emptyRoster()` |

### roomPlayback.ts

소스: [frontend/src/services/roomPlayback.ts](../../frontend/src/services/roomPlayback.ts)

수동 재생 명령과 revision 전송, 스냅샷 검증, 조회 시계와 연결별 갱신.

<details><summary>타입·인터페이스·enum</summary>

- `export type PlaybackStatus = "STOPPED" \| "PLAYING" \| "PAUSED";`
- `export type PlaybackSnapshot = { roomId: number; status: PlaybackStatus; videoId: string \| null; basePositionMs: number; anchorAt: string \| null; currentPositionMs: number; revision: number; serverTime: string };`
- `export type PlaybackState = { snapshot: PlaybackSnapshot \| null; clock: PlaybackClock \| null; loading: boolean; error: string };`
- `export type PlaybackCommand = { action: "play"; itemId: number; positionMs: number } \| { action: "seek"; positionMs: number } \| { action: "pause" \| "resume" \| "stop" };`

</details>

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **emptyPlayback** `(): PlaybackState =>`<br>[frontend/src/services/roomPlayback.ts:8](../../frontend/src/services/roomPlayback.ts#L8) | 반환: `({ snapshot: null, clock: null, loading: false, error: "" })` |
| **nonnegative** `(v: number) =>`<br>[frontend/src/services/roomPlayback.ts:9](../../frontend/src/services/roomPlayback.ts#L9) | 호출 대상: `Number.isSafeInteger`<br>반환: `Number.isSafeInteger(v) && v >= 0` |
| **date** `(v: unknown): v is string =>`<br>[frontend/src/services/roomPlayback.ts:10](../../frontend/src/services/roomPlayback.ts#L10) | 호출 대상: `Number.isFinite`, `Date.parse`<br>반환: `typeof v === "string" && Number.isFinite(Date.parse(v))` |
| **parsePlayback** `export function parsePlayback(value: unknown, roomId: number): PlaybackSnapshot`<br>[frontend/src/services/roomPlayback.ts:11](../../frontend/src/services/roomPlayback.ts#L11) | 호출 대상: `invalid`, `nonnegative`, `date`, `/^[A-Za-z0-9_-]{11}$/.test`<br>분기 조건: `!value \|\| typeof value !== "object"`; `s.roomId !== roomId \|\| !nonnegative(s.revision) \|\| !nonnegative(s.basePositionMs) \|\| !nonnegative(s.currentPositionMs) \|\| !date(s.serverTime)`; `s.status === "STOPPED"`; `s.videoId !== null \|\| s.anchorAt !== null \|\| s.basePositionMs !== 0 \|\| s.currentPositionMs !== 0`; `s.status === "PLAYING" \|\| s.status === "PAUSED"`; `typeof s.videoId !== "string" \|\| !/^[A-Za-z0-9_-]{11}$/.test(s.videoId)`; `s.status === "PLAYING" ? !date(s.anchorAt) : s.anchorAt !== null \|\| s.currentPositionMs !== s.basePositionMs`; `s.status === "PLAYING"`<br>반환: `invalid()`; `{ roomId, status: s.status, videoId: s.videoId, basePositionMs: s.basePositionMs, anchorAt: s.anchorAt, currentPositionMs: s.currentPositionMs, revision: s.revision, serverTime: s.serverTime }` |
| **invalid** `(): never =>`<br>[frontend/src/services/roomPlayback.ts:12](../../frontend/src/services/roomPlayback.ts#L12) | 예외: `new Error("재생 상태 응답을 확인하지 못했습니다.")` |
| **root** `function root(roomId: number)`<br>[frontend/src/services/roomPlayback.ts:24](../../frontend/src/services/roomPlayback.ts#L24) | 호출 대상: `Number.isSafeInteger`<br>분기 조건: `!Number.isSafeInteger(roomId) \|\| roomId <= 0`<br>예외: `new Error("스터디룸을 확인해 주세요.")`<br>반환: `ˋ/study-rooms/${roomId}/playbackˋ` |
| **getPlayback** `export async function getPlayback(roomId: number, signal?: AbortSignal)`<br>[frontend/src/services/roomPlayback.ts:28](../../frontend/src/services/roomPlayback.ts#L28) | 호출 대상: `beginPlaybackRequest`, `recordPlaybackResponse`, `parsePlayback`, `apiFetch`, `root`<br>반환: `recordPlaybackResponse(parsePlayback(await apiFetch<unknown>(root(roomId), { signal }, 200), roomId), request)` |
| **changePlayback** `export async function changePlayback(roomId: number, command: PlaybackCommand, revision: number, signal?: AbortSignal)`<br>[frontend/src/services/roomPlayback.ts:32](../../frontend/src/services/roomPlayback.ts#L32) | 호출 대상: `nonnegative`, `Number.isSafeInteger`, `JSON.stringify`, `["pause", "resume", "stop"].includes`, `beginPlaybackRequest`, `recordPlaybackResponse`, `parsePlayback`, `apiFetch`, `root`, `String`<br>분기 조건: `!nonnegative(revision)`; `command.action === "play" \|\| command.action === "seek"`; `!nonnegative(command.positionMs)`; `command.action === "play"`; `!Number.isSafeInteger(command.itemId) \|\| command.itemId <= 0`; `!["pause", "resume", "stop"].includes(command.action)`<br>값 변경: `body = JSON.stringify({ itemId: command.itemId, positionMs: command.positionMs })`; `body = JSON.stringify({ positionMs: command.positionMs })`<br>예외: `new Error("최신 재생 상태를 확인한 뒤 다시 조작해 주세요.")`; `new Error("위치는 0 이상의 안전한 정수여야 합니다.")`; `new Error("재생목록 항목을 선택해 주세요.")`; `new Error("재생 명령을 확인해 주세요.")`<br>반환: `recordPlaybackResponse(parsePlayback(await apiFetch<unknown>(ˋ${root(roomId)}/${command.action}ˋ, { method: "POST", headers: { "X-Playback-Revision": String(revision) }, body, signal }, 200), roomId), request)` |
| **playbackFeedback** `export function playbackFeedback(error: unknown)`<br>[frontend/src/services/roomPlayback.ts:45](../../frontend/src/services/roomPlayback.ts#L45) | 분기 조건: `error instanceof ApiError`; `error.status === 401`; `error.status === 403`; `error.status === 400`; `error.status === 404`; `error.status === 409`<br>반환: `"로그인이 만료되었습니다. 다시 로그인해 주세요."`; `"재생 상태를 변경할 권한이 없습니다. 방장 여부, 방 소속과 같이보기 ON 여부를 확인해 주세요."`; `"영상 항목과 위치를 확인해 주세요. 위치는 0 이상이어야 합니다."`; `"방 또는 영상 항목을 찾을 수 없습니다. 최신 목록을 확인해 주세요."`; `"재생 상태가 변경되어 요청을 처리할 수 없습니다. 최신 상태를 확인하고 다시 시도해 주세요."`; `"재생 상태를 확인하지 못했습니다. 다시 조작하기 전에 상태를 새로고침해 주세요."` |
| **playbackPositionInput** `export function playbackPositionInput(seconds: string)`<br>[frontend/src/services/roomPlayback.ts:55](../../frontend/src/services/roomPlayback.ts#L55) | 호출 대상: `/^\d+(?:\.\d{1,3})?$/.test`, `Math.round`, `Number`, `nonnegative`<br>분기 조건: `!/^\d+(?:\.\d{1,3})?$/.test(seconds)`; `!nonnegative(ms)`<br>예외: `new Error("위치는 0 이상의 초 단위 숫자로 입력해 주세요 (소수점 3자리까지).")`; `new Error("입력한 위치가 너무 큽니다.")`<br>반환: `ms` |
| **playbackPositionText** `export function playbackPositionText(ms: number)`<br>[frontend/src/services/roomPlayback.ts:61](../../frontend/src/services/roomPlayback.ts#L61) | 호출 대상: `Math.floor`, `Math.floor(seconds / 3600).toString().padStart`, `Math.floor(seconds / 3600).toString`, `Math.floor(seconds / 60 % 60).toString().padStart`, `Math.floor(seconds / 60 % 60).toString`, `(seconds % 60).toString().padStart`, `(seconds % 60).toString`<br>반환: `ˋ${Math.floor(seconds / 3600).toString().padStart(2, "0")}:${Math.floor(seconds / 60 % 60).toString().padStart(2, "0")}:${(seconds % 60).toString().padStart(2, "0")}ˋ` |
| **createRoomPlayback** `export function createRoomPlayback(roomId: number, changed: (state: PlaybackState) => void, denied: () => void, fetchSnapshot = getPlayback)`<br>[frontend/src/services/roomPlayback.ts:66](../../frontend/src/services/roomPlayback.ts#L66) | 호출 대상: `emptyPlayback`<br>반환: `{ start() { if (!started && !stopped) { started = true; void refresh(); } }, refresh, apply, receive(body: string) { if (stopped) return; try { const event = JSON.parse(body); if (!event \|\| event.roomId !== roomId \|\| event.type !== "PLAYBACK_CHANGED" \|\| !nonnegative(event.revision)) return; observedRevision = Math.max(observedRevision, event.revision); if…` |
| **emit** `() =>`<br>[frontend/src/services/roomPlayback.ts:71](../../frontend/src/services/roomPlayback.ts#L71) | 호출 대상: `changed`<br>반환: `changed({ ...state })` |
| **apply** `function apply(value: unknown)`<br>[frontend/src/services/roomPlayback.ts:72](../../frontend/src/services/roomPlayback.ts#L72) | 호출 대상: `parsePlayback`, `clockForSnapshot`, `Date.parse`, `emit`<br>분기 조건: `stopped`; `previous && (next.revision < previous.revision \|\| (next.revision === previous.revision && Date.parse(next.serverTime) < Date.parse(previous.serverTime)))`; `previous && next.revision === previous.revision && next.serverTime === previous.serverTime && clock.generation < (state.clock?.generation ?? 0)`; `next.revision < observedRevision`<br>값 변경: `state = { ...state, snapshot: next, clock, error: next.revision < observedRevision ? "최신 재생 상태를 아직 확인하지 못했습니다. 상태를 새로고침해 주세요." : "" }` |
| **refresh** `async function refresh()`<br>[frontend/src/services/roomPlayback.ts:82](../../frontend/src/services/roomPlayback.ts#L82) | 호출 대상: `emit`, `fetchSnapshot`, `apply`, `[401, 403].includes`, `playbackFeedback`, `abort.abort`, `denied`, `refresh`<br>분기 조건: `stopped \|\| !started`; `state.loading`; `stopped`; `forbidden`; `pending && !stopped`<br>값 변경: `pending = true`; `state = { ...state, loading: true }`; `state = { ...state, loading: false }`; `state = { snapshot: forbidden ? null : state.snapshot, clock: forbidden ? null : state.clock, loading: false, error: playbackFeedback(error) }`; `stopped = true`; `pending = false` |
| **start** `start()`<br>[frontend/src/services/roomPlayback.ts:100](../../frontend/src/services/roomPlayback.ts#L100) | 호출 대상: `refresh`<br>분기 조건: `!started && !stopped`<br>값 변경: `started = true` |
| **receive** `receive(body: string)`<br>[frontend/src/services/roomPlayback.ts:102](../../frontend/src/services/roomPlayback.ts#L102) | 호출 대상: `JSON.parse`, `nonnegative`, `Math.max`, `refresh`<br>분기 조건: `stopped`; `!event \|\| event.roomId !== roomId \|\| event.type !== "PLAYBACK_CHANGED" \|\| !nonnegative(event.revision)`; `!state.snapshot \|\| state.error \|\| event.revision > state.snapshot.revision`<br>값 변경: `observedRevision = Math.max(observedRevision, event.revision)` |
| **dispose** `dispose()`<br>[frontend/src/services/roomPlayback.ts:111](../../frontend/src/services/roomPlayback.ts#L111) | 호출 대상: `abort.abort`, `emptyPlayback`, `emit`<br>값 변경: `stopped = true`; `pending = false`; `state = emptyPlayback()` |

### roomPlaylist.ts

소스: [frontend/src/services/roomPlaylist.ts](../../frontend/src/services/roomPlaylist.ts)

재생목록 API·YouTube URL 검증·응답 검증·오류 안내와 연결별 갱신 컨트롤러.

<details><summary>타입·인터페이스·enum</summary>

- `export type PlaylistItem = { id: number; videoId: string; sortOrder: number; addedBy: string; createdAt: string };`
- `export type PlaylistResponse = { roomId: number; watchEnabled: boolean; items: PlaylistItem[] };`
- `export type PlaylistState = { snapshot: PlaylistResponse \| null; loading: boolean; error: string };`

</details>

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **emptyPlaylist** `(): PlaylistState =>`<br>[frontend/src/services/roomPlaylist.ts:5](../../frontend/src/services/roomPlaylist.ts#L5) | 반환: `({ snapshot: null, loading: false, error: "" })` |
| **positiveId** `(id: number) =>`<br>[frontend/src/services/roomPlaylist.ts:7](../../frontend/src/services/roomPlaylist.ts#L7) | 호출 대상: `Number.isSafeInteger`<br>반환: `Number.isSafeInteger(id) && id > 0` |
| **invalid** `function invalid(): never`<br>[frontend/src/services/roomPlaylist.ts:8](../../frontend/src/services/roomPlaylist.ts#L8) | 예외: `new Error("재생목록 응답을 확인하지 못했습니다.")` |
| **parseItem** `function parseItem(value: unknown): PlaylistItem`<br>[frontend/src/services/roomPlaylist.ts:9](../../frontend/src/services/roomPlaylist.ts#L9) | 호출 대상: `invalid`, `positiveId`, `videoIdPattern.test`, `Number.isSafeInteger`, `item.addedBy.trim`, `Number.isFinite`, `Date.parse`<br>분기 조건: `!value \|\| typeof value !== "object"`; `!positiveId(item.id) \|\| typeof item.videoId !== "string" \|\| !videoIdPattern.test(item.videoId) \|\| !Number.isSafeInteger(item.sortOrder) \|\| item.sortOrder < 0 \|\| typeof item.addedBy !== "string" \|\| !item.addedBy.trim() \|\| typeof item.createdAt !== "string" \|\| !Number.isFinite(Date.parse(item.createdAt))`<br>반환: `invalid()`; `{ id: item.id, videoId: item.videoId, sortOrder: item.sortOrder, addedBy: item.addedBy, createdAt: item.createdAt }` |
| **parsePlaylist** `export function parsePlaylist(value: unknown, roomId: number): PlaylistResponse`<br>[frontend/src/services/roomPlaylist.ts:17](../../frontend/src/services/roomPlaylist.ts#L17) | 호출 대상: `invalid`, `Array.isArray`, `data.items.map(parseItem).sort`, `data.items.map`, `items.map`<br>분기 조건: `!value \|\| typeof value !== "object"`; `data.roomId !== roomId \|\| typeof data.watchEnabled !== "boolean" \|\| !Array.isArray(data.items)`; `new Set(items.map(i => i.id)).size !== items.length \|\| new Set(items.map(i => i.videoId)).size !== items.length \|\| new Set(items.map(i => i.sortOrder)).size !== items.length`<br>반환: `invalid()`; `{ roomId, watchEnabled: data.watchEnabled, items }` |
| **callback@21:48** `(a, b) =>`<br>[frontend/src/services/roomPlaylist.ts:21](../../frontend/src/services/roomPlaylist.ts#L21) | 반환: `a.sortOrder - b.sortOrder` |
| **callback@22:25** `i =>`<br>[frontend/src/services/roomPlaylist.ts:22](../../frontend/src/services/roomPlaylist.ts#L22) | 반환: `i.id` |
| **callback@22:80** `i =>`<br>[frontend/src/services/roomPlaylist.ts:22](../../frontend/src/services/roomPlaylist.ts#L22) | 반환: `i.videoId` |
| **callback@23:23** `i =>`<br>[frontend/src/services/roomPlaylist.ts:23](../../frontend/src/services/roomPlaylist.ts#L23) | 반환: `i.sortOrder` |
| **root** `(roomId: number) =>`<br>[frontend/src/services/roomPlaylist.ts:26](../../frontend/src/services/roomPlaylist.ts#L26) | 호출 대상: `positiveId`<br>분기 조건: `!positiveId(roomId)`<br>예외: `new Error("스터디룸을 확인해 주세요.")`<br>반환: `ˋ/study-rooms/${roomId}ˋ` |
| **getPlaylist** `export async function getPlaylist(roomId: number, signal?: AbortSignal)`<br>[frontend/src/services/roomPlaylist.ts:30](../../frontend/src/services/roomPlaylist.ts#L30) | 호출 대상: `parsePlaylist`, `apiFetch`, `root`<br>반환: `parsePlaylist(await apiFetch<unknown>(ˋ${root(roomId)}/playlistˋ, { signal }, 200), roomId)` |
| **youtubeUrl** `export function youtubeUrl(value: string): string`<br>[frontend/src/services/roomPlaylist.ts:34](../../frontend/src/services/roomPlaylist.ts#L34) | 호출 대상: `value.trim`, `hosts.includes`<br>분기 조건: `!text \|\| value.length > 2048`; `url.protocol !== "https:" \|\| !hosts.includes(url.hostname) \|\| url.username \|\| url.password \|\| url.port`<br>값 변경: `url = new URL(text)`<br>예외: `new Error("YouTube 영상 URL을 입력해 주세요 (최대 2048자).")`; `new Error("올바른 YouTube HTTPS URL을 입력해 주세요.")`<br>반환: `text` |
| **addPlaylistVideo** `export async function addPlaylistVideo(roomId: number, url: string, signal?: AbortSignal)`<br>[frontend/src/services/roomPlaylist.ts:45](../../frontend/src/services/roomPlaylist.ts#L45) | 호출 대상: `parseItem`, `apiFetch`, `root`, `JSON.stringify`, `youtubeUrl`<br>반환: `parseItem(await apiFetch<unknown>(ˋ${root(roomId)}/playlist/itemsˋ, { method: "POST", body: JSON.stringify({ url: youtubeUrl(url) }), signal }, 201))` |
| **deletePlaylistVideo** `export async function deletePlaylistVideo(roomId: number, itemId: number, signal?: AbortSignal)`<br>[frontend/src/services/roomPlaylist.ts:48](../../frontend/src/services/roomPlaylist.ts#L48) | 호출 대상: `positiveId`, `apiFetch`, `root`<br>분기 조건: `!positiveId(itemId)`<br>예외: `new Error("영상 항목을 확인해 주세요.")` |
| **reorderPlaylist** `export async function reorderPlaylist(roomId: number, itemIds: number[], signal?: AbortSignal)`<br>[frontend/src/services/roomPlaylist.ts:52](../../frontend/src/services/roomPlaylist.ts#L52) | 호출 대상: `itemIds.some`, `parsePlaylist`, `apiFetch`, `root`, `JSON.stringify`<br>분기 조건: `itemIds.some(id => !positiveId(id)) \|\| new Set(itemIds).size !== itemIds.length`<br>예외: `new Error("영상 순서를 다시 확인해 주세요.")`<br>반환: `parsePlaylist(await apiFetch<unknown>(ˋ${root(roomId)}/playlist/items/orderˋ, { method: "PATCH", body: JSON.stringify({ itemIds }), signal }, 200), roomId)` |
| **callback@53:20** `id =>`<br>[frontend/src/services/roomPlaylist.ts:53](../../frontend/src/services/roomPlaylist.ts#L53) | 호출 대상: `positiveId`<br>반환: `!positiveId(id)` |
| **setWatchEnabled** `export async function setWatchEnabled(roomId: number, enabled: boolean, signal?: AbortSignal)`<br>[frontend/src/services/roomPlaylist.ts:56](../../frontend/src/services/roomPlaylist.ts#L56) | 호출 대상: `apiFetch`, `root`, `JSON.stringify`, `invalid`<br>분기 조건: `!result \|\| result.roomId !== roomId \|\| typeof result.watchEnabled !== "boolean"`<br>반환: `invalid()`; `result` |
| **canDeletePlaylistItem** `(memberId: string, ownerId: string, item: PlaylistItem) =>`<br>[frontend/src/services/roomPlaylist.ts:61](../../frontend/src/services/roomPlaylist.ts#L61) | 반환: `memberId === ownerId \|\| memberId === item.addedBy` |
| **playlistFeedback** `export function playlistFeedback(error: unknown, action: "read" \| "add" \| "delete" \| "order" \| "settings")`<br>[frontend/src/services/roomPlaylist.ts:62](../../frontend/src/services/roomPlaylist.ts#L62) | 분기 조건: `error instanceof ApiError`; `error.status === 401`; `error.status === 400`; `action === "order"`; `error.status === 403`; `action === "add"`; `error.status === 404`; `error.status === 409`; `action === "delete"`; `action === "read"`<br>반환: `"로그인이 만료되었습니다. 다시 로그인해 주세요."`; `action === "order" ? "목록이 변경되었거나 순서가 올바르지 않습니다. 최신 목록을 확인하고 다시 시도해 주세요." : ˋ${error.message} 입력값과 최신 목록을 확인해 주세요.ˋ`; `ˋ${error.message} ${action === "add" ? "같이보기 ON 여부와 현재 방 소속을 확인해 주세요." : "현재 방 소속과 변경 권한을 확인해 주세요."}ˋ`; `"방이나 영상 항목을 찾을 수 없습니다. 최신 목록을 확인해 주세요."`; `"재생 중인 영상은 삭제할 수 없습니다. 방장은 건너뛰기를 사용해 주세요. 최신 목록을 확인해 주세요."`; `"현재 재생 항목의 순서는 바꿀 수 없습니다. 최신 목록을 확인해 주세요."`; `"이미 등록된 영상이거나 목록이 변경되었습니다. 최신 목록을 확인해 주세요."`; `"재생목록을 불러오지 못했습니다. 다시 조회해 주세요."`; `"처리 결과를 확인하지 못했습니다. 중복 요청 전에 목록을 새로고침해 주세요."` |
| **createRoomPlaylist** `export function createRoomPlaylist(roomId: number, changed: (state: PlaylistState) => void, denied: () => void, fetchSnapshot = getPlaylist)`<br>[frontend/src/services/roomPlaylist.ts:78](../../frontend/src/services/roomPlaylist.ts#L78) | 호출 대상: `emptyPlaylist`<br>반환: `{ start() { if (!stopped && !started) { started = true; void refresh(); } }, refresh, receive(topic: "playlist" \| "watch-settings", body: string) { if (stopped) return; try { const event = JSON.parse(body); if (!event \|\| event.roomId !== roomId) return; if ((topic === "playlist" && event.type === "PLAYLIST_CHANGED") \|\| (topic === "watch-settings" && event…` |
| **emit** `() =>`<br>[frontend/src/services/roomPlaylist.ts:82](../../frontend/src/services/roomPlaylist.ts#L82) | 호출 대상: `changed`<br>반환: `changed({ ...state })` |
| **refresh** `async function refresh()`<br>[frontend/src/services/roomPlaylist.ts:83](../../frontend/src/services/roomPlaylist.ts#L83) | 호출 대상: `emit`, `parsePlaylist`, `fetchSnapshot`, `[401, 403].includes`, `playlistFeedback`, `abort.abort`, `denied`, `refresh`<br>분기 조건: `stopped \|\| !started`; `state.loading`; `!stopped`; `stopped`; `forbidden`; `pending && !stopped`<br>값 변경: `pending = true`; `state = { ...state, loading: true, error: "" }`; `state = { snapshot, loading: false, error: "" }`; `state = { snapshot: forbidden ? null : state.snapshot, loading: false, error: playlistFeedback(error, "read") }`; `stopped = true`; `pending = false` |
| **start** `start()`<br>[frontend/src/services/roomPlaylist.ts:100](../../frontend/src/services/roomPlaylist.ts#L100) | 호출 대상: `refresh`<br>분기 조건: `!stopped && !started`<br>값 변경: `started = true` |
| **receive** `receive(topic: "playlist" \| "watch-settings", body: string)`<br>[frontend/src/services/roomPlaylist.ts:102](../../frontend/src/services/roomPlaylist.ts#L102) | 호출 대상: `JSON.parse`, `refresh`<br>분기 조건: `stopped`; `!event \|\| event.roomId !== roomId`; `(topic === "playlist" && event.type === "PLAYLIST_CHANGED") \|\| (topic === "watch-settings" && event.type === "WATCH_SETTINGS_CHANGED" && typeof event.watchEnabled === "boolean")` |
| **dispose** `dispose()`<br>[frontend/src/services/roomPlaylist.ts:111](../../frontend/src/services/roomPlaylist.ts#L111) | 호출 대상: `abort.abort`, `emptyPlaylist`, `emit`<br>값 변경: `stopped = true`; `pending = false`; `state = emptyPlaylist()` |

### roomPlaylistQueuePolicy.ts

소스: [frontend/src/services/roomPlaylistQueuePolicy.ts](../../frontend/src/services/roomPlaylistQueuePolicy.ts)

현재 재생 항목을 삭제·이동하지 못하도록 UI를 제한하고 스냅샷 불일치 때 대기열 조작을 잠근다.

<details><summary>타입·인터페이스·enum</summary>

- `export type PlaylistQueuePolicy = { currentItemId: number \| null; canManageItems: boolean; title: string; description: string; syncWarning: string; };`

</details>

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **playlistQueuePolicy** `export function playlistQueuePolicy( playlist: PlaylistResponse \| null, auto: AutoPlaybackState, playback: PlaybackState, connected: boolean, ): PlaylistQueuePolicy`<br>[frontend/src/services/roomPlaylistQueuePolicy.ts:19](../../frontend/src/services/roomPlaylistQueuePolicy.ts#L19) | 호출 대상: `playlist?.items.some`<br>분기 조건: `!connected`; `playlist?.watchEnabled === false`; `auto.snapshot`; `s.stopReason === "OWNER_OFFLINE"`; `s.status === "PAUSED" && s.playbackItemId !== null`; `s.stopReason === "MANUAL"`; `s.autoPlaybackEnabled && s.status === "PLAYING" && s.playbackItemId !== null`; `s.autoPlaybackEnabled && s.status === "STOPPED"`; `playlist?.items.length`; `s.status !== "STOPPED" && s.playbackItemId === null`; `!s.autoPlaybackEnabled`; `connected && !!playlist && !canManageItems`<br>값 변경: `title = "서버 연결 끊김"`; `description = "연결이 복구되면 대기열을 다시 조회합니다."`; `title = "같이보기 OFF"`; `description = "새 영상 신청이 중단되어 있습니다. 기존 대기열과 재생 상태는 서버에 보존됩니다."`; `title = "방장 연결 종료로 자동재생 중단"`; `description = "신청은 계속할 수 있습니다. 방장이 복귀한 뒤 직접 재시작해야 합니다."`; `title = "현재 영상 일시정지"`; `description = s.stopReason === "MANUAL" ? "방장이 중지했습니다. 재생 위치와 대기열은 보존됩니다." : "재생 위치를 보존 중입니다. 방장의 재시작을 기다립니다."`; `title = "FIFO 자동재생 중"`; `description = "등록된 순서에 따라 재생됩니다. 다음 영상으로 진행되지 않으면 최신 상태를 새로고침해 주세요."`; `title = "자동재생 ON · 대기 중"`; `description = playlist?.items.length ? "신청된 영상이 있습니다. 서버의 다음 진행 상태를 확인해 주세요." : "새 영상 신청을 기다리고 있습니다."`; `title = "기존 수동 재생 상태"`; `description = "현재 영상은 자동 대기열 항목과 연결되지 않았습니다."`; `title = "자동재생 OFF"`; `description = s.stopReason === "MANUAL" ? "방장이 자동재생을 중지했습니다. 대기열은 보존됩니다." : "영상 신청은 가능하며, 재생은 방장의 시작 명령을 기다립니다."`<br>반환: `{ currentItemId, canManageItems, title, description, syncWarning }` |
| **callback@61:75** `item =>`<br>[frontend/src/services/roomPlaylistQueuePolicy.ts:61](../../frontend/src/services/roomPlaylistQueuePolicy.ts#L61) | 반환: `item.id === currentItemId && item.videoId === a?.videoId` |
| **canRemoveQueuedItem** `export function canRemoveQueuedItem( memberId: string, ownerId: string, item: PlaylistItem, policy: PlaylistQueuePolicy, ): boolean`<br>[frontend/src/services/roomPlaylistQueuePolicy.ts:72](../../frontend/src/services/roomPlaylistQueuePolicy.ts#L72) | 호출 대상: `canDeletePlaylistItem`<br>반환: `policy.canManageItems && item.id !== policy.currentItemId && canDeletePlaylistItem(memberId, ownerId, item)` |
| **reorderedPlaylistIds** `export function reorderedPlaylistIds( items: readonly PlaylistItem[], index: number, step: -1 \| 1, currentItemId: number \| null, ): number[] \| null`<br>[frontend/src/services/roomPlaylistQueuePolicy.ts:81](../../frontend/src/services/roomPlaylistQueuePolicy.ts#L81) | 호출 대상: `Number.isSafeInteger`, `items.map`<br>분기 조건: `!Number.isSafeInteger(index) \|\| index < 0 \|\| index >= items.length \|\| (step !== -1 && step !== 1) \|\| next < 0 \|\| next >= items.length \|\| items[index]?.id === currentItemId \|\| items[next]?.id === currentItemId`<br>값 변경: `[ids[index], ids[next]] = [ids[next], ids[index]]`<br>반환: `null`; `ids` |
| **callback@89:25** `item =>`<br>[frontend/src/services/roomPlaylistQueuePolicy.ts:89](../../frontend/src/services/roomPlaylistQueuePolicy.ts#L89) | 반환: `item.id` |

### roomStudyStatus.ts

소스: [frontend/src/services/roomStudyStatus.ts](../../frontend/src/services/roomStudyStatus.ts)

서버 공부 상태 스냅샷/이벤트 검증과 클라이언트 단조 시계의 경과 시간 표시.

<details><summary>타입·인터페이스·enum</summary>

- `export type RoomStudyState = "IDLE" \| "STUDYING" \| "PAUSED";`
- `export interface RoomMemberStudyStatus { memberId: string; sessionId: number \| null; status: RoomStudyState; accumulatedSeconds: number; lastResumedAt: string \| null; }`
- `export interface RoomStudyStatusSnapshot { roomId: number; serverTime: string; members: RoomMemberStudyStatus[]; }`
- `export interface RoomStudyStatusChangedEvent { roomId: number; occurredAt: string; member: RoomMemberStudyStatus; }`
- `export type TimedStudyStatus = { member: RoomMemberStudyStatus; serverTimeMs: number; receivedAt: number };`
- `export type RoomStudyStatusState = { members: Map<string, TimedStudyStatus>; initialized: boolean; loading: boolean; error: string; };`

</details>

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **emptyRoomStudyStatus** `(): RoomStudyStatusState =>`<br>[frontend/src/services/roomStudyStatus.ts:28](../../frontend/src/services/roomStudyStatus.ts#L28) | 반환: `({ members: new Map(), initialized: false, loading: false, error: "", })` |
| **validDate** `(value: unknown): value is string =>`<br>[frontend/src/services/roomStudyStatus.ts:31](../../frontend/src/services/roomStudyStatus.ts#L31) | 호출 대상: `Number.isFinite`, `Date.parse`<br>반환: `typeof value === "string" && Number.isFinite(Date.parse(value))` |
| **invalid** `function invalid(): never`<br>[frontend/src/services/roomStudyStatus.ts:32](../../frontend/src/services/roomStudyStatus.ts#L32) | 예외: `new Error("공부 상태 응답을 확인하지 못했습니다.")` |
| **parseMember** `function parseMember(value: unknown): RoomMemberStudyStatus`<br>[frontend/src/services/roomStudyStatus.ts:33](../../frontend/src/services/roomStudyStatus.ts#L33) | 호출 대상: `invalid`, `m.memberId.trim`, `Number.isSafeInteger`, `validDate`<br>분기 조건: `!value \|\| typeof value !== "object"`; `typeof m.memberId !== "string" \|\| !m.memberId.trim() \|\| !Number.isSafeInteger(m.accumulatedSeconds) \|\| m.accumulatedSeconds < 0`; `m.status === "IDLE"`; `m.sessionId !== null \|\| m.accumulatedSeconds !== 0 \|\| m.lastResumedAt !== null`; `m.status === "STUDYING" \|\| m.status === "PAUSED"`; `!Number.isSafeInteger(m.sessionId) \|\| m.sessionId! <= 0 \|\| (m.status === "STUDYING" ? !validDate(m.lastResumedAt) : m.lastResumedAt !== null)`; `m.status === "STUDYING"`<br>반환: `invalid()`; `{ memberId: m.memberId, sessionId: m.sessionId, status: m.status, accumulatedSeconds: m.accumulatedSeconds, lastResumedAt: m.lastResumedAt }` |
| **parseStudySnapshot** `export function parseStudySnapshot(value: unknown, roomId: number): RoomStudyStatusSnapshot`<br>[frontend/src/services/roomStudyStatus.ts:47](../../frontend/src/services/roomStudyStatus.ts#L47) | 호출 대상: `invalid`, `validDate`, `Array.isArray`, `s.members.map`, `members.map`<br>분기 조건: `!value \|\| typeof value !== "object"`; `s.roomId !== roomId \|\| !validDate(s.serverTime) \|\| !Array.isArray(s.members)`; `new Set(members.map(m => m.memberId)).size !== members.length`<br>반환: `invalid()`; `{ roomId, serverTime: s.serverTime, members }` |
| **callback@52:27** `m =>`<br>[frontend/src/services/roomStudyStatus.ts:52](../../frontend/src/services/roomStudyStatus.ts#L52) | 반환: `m.memberId` |
| **parseStudyEvent** `export function parseStudyEvent(value: unknown, roomId: number): RoomStudyStatusChangedEvent`<br>[frontend/src/services/roomStudyStatus.ts:55](../../frontend/src/services/roomStudyStatus.ts#L55) | 호출 대상: `invalid`, `validDate`, `parseMember`<br>분기 조건: `!value \|\| typeof value !== "object"`; `e.roomId !== roomId \|\| !validDate(e.occurredAt)`<br>반환: `invalid()`; `{ roomId, occurredAt: e.occurredAt, member: parseMember(e.member) }` |
| **getRoomStudyStatus** `export async function getRoomStudyStatus(roomId: number, signal?: AbortSignal)`<br>[frontend/src/services/roomStudyStatus.ts:61](../../frontend/src/services/roomStudyStatus.ts#L61) | 호출 대상: `Number.isSafeInteger`, `parseStudySnapshot`, `apiFetch`<br>분기 조건: `!Number.isSafeInteger(roomId) \|\| roomId <= 0`<br>예외: `new Error("스터디룸을 확인해 주세요.")`<br>반환: `parseStudySnapshot(await apiFetch<unknown>(ˋ/study-rooms/${roomId}/study-statusˋ, { signal }), roomId)` |
| **displayedStudySeconds** `export function displayedStudySeconds(member: RoomMemberStudyStatus, nowMs = Date.now()): number`<br>[frontend/src/services/roomStudyStatus.ts:65](../../frontend/src/services/roomStudyStatus.ts#L65) | 호출 대상: `Math.max`, `Math.floor`, `Date.parse`<br>분기 조건: `member.status === "IDLE"`; `member.status === "PAUSED" \|\| !member.lastResumedAt`<br>반환: `0`; `member.accumulatedSeconds`; `member.accumulatedSeconds + Math.max(0, Math.floor((nowMs - Date.parse(member.lastResumedAt)) / 1000))` |
| **timedStudySeconds** `export function timedStudySeconds(value: TimedStudyStatus, now: number)`<br>[frontend/src/services/roomStudyStatus.ts:71](../../frontend/src/services/roomStudyStatus.ts#L71) | 호출 대상: `displayedStudySeconds`, `Math.max`<br>반환: `displayedStudySeconds(value.member, value.serverTimeMs + Math.max(0, now - value.receivedAt))` |
| **createRoomStudyStatus** `export function createRoomStudyStatus(roomId: number, changed: (state: RoomStudyStatusState) => void, denied: () => void, fetchSnapshot = getRoomStudyStatus, now = () => performance.now())`<br>[frontend/src/services/roomStudyStatus.ts:75](../../frontend/src/services/roomStudyStatus.ts#L75) | 호출 대상: `emptyRoomStudyStatus`<br>반환: `{ start() { if (!stopped && !started) { started = true; void refresh(); } }, refresh, receive(body: string) { if (stopped) return; try { const event = parseStudyEvent(JSON.parse(body), roomId); const value = { member: event.member, serverTimeMs: Date.parse(event.occurredAt), receivedAt: now() }; if (state.loading \|\| !state.initialized \|\| state.error) buff…` |
| **callback@76:65** `() =>`<br>[frontend/src/services/roomStudyStatus.ts:76](../../frontend/src/services/roomStudyStatus.ts#L76) | 호출 대상: `performance.now`<br>반환: `performance.now()` |
| **emit** `() =>`<br>[frontend/src/services/roomStudyStatus.ts:84](../../frontend/src/services/roomStudyStatus.ts#L84) | 호출 대상: `changed`<br>반환: `changed({ ...state })` |
| **refresh** `async function refresh(force = false)`<br>[frontend/src/services/roomStudyStatus.ts:85](../../frontend/src/services/roomStudyStatus.ts#L85) | 호출 대상: `emit`, `parseStudySnapshot`, `fetchSnapshot`, `now`, `Date.parse`, `snapshot.members.map`, `members.set`, `[401, 403].includes`, `buffered.clear`, `abort.abort`, `denied`, `refresh`<br>분기 조건: `stopped \|\| !started`; `state.loading`; `force`; `state.initialized`; `stopped`; `forbidden`; `error instanceof ApiError && error.status === 404`; `refreshQueued && !stopped`<br>값 변경: `refreshQueued = true`; `buffered = new Map()`; `state = { ...state, loading: true, error: "" }`; `state = { members, initialized: true, loading: false, error: "" }`; `state = { ...state, loading: false, error: forbidden ? "로그인과 현재 활성 방 소속을 확인해 주세요." : error instanceof ApiError && error.status === 404 ? "공부 상태 정보를 아직 사용할 수 없습니다. 잠시 후 다시 확인해 주세요." : "공부 상태를 불러오지 못했습니다. 다시 확인해 주세요." }`; `state.members = new Map()`; `state.initialized = false`; `stopped = true`; `refreshQueued = false` |
| **callback@96:52** `member =>`<br>[frontend/src/services/roomStudyStatus.ts:96](../../frontend/src/services/roomStudyStatus.ts#L96) | 반환: `[member.memberId, { member, serverTimeMs, receivedAt }]` |
| **start** `start()`<br>[frontend/src/services/roomStudyStatus.ts:118](../../frontend/src/services/roomStudyStatus.ts#L118) | 호출 대상: `refresh`<br>분기 조건: `!stopped && !started`<br>값 변경: `started = true` |
| **receive** `receive(body: string)`<br>[frontend/src/services/roomStudyStatus.ts:120](../../frontend/src/services/roomStudyStatus.ts#L120) | 호출 대상: `parseStudyEvent`, `JSON.parse`, `Date.parse`, `now`, `buffered.set`, `new Map(state.members).set`, `emit`<br>분기 조건: `stopped`; `state.loading \|\| !state.initialized \|\| state.error`; `state.initialized`<br>값 변경: `state = { ...state, members: new Map(state.members).set(event.member.memberId, value) }`; `state = { ...state, error: "공부 상태 이벤트를 확인하지 못했습니다. 상태를 새로고침해 주세요." }` |
| **dispose** `dispose()`<br>[frontend/src/services/roomStudyStatus.ts:131](../../frontend/src/services/roomStudyStatus.ts#L131) | 호출 대상: `abort.abort`, `buffered.clear`, `emptyRoomStudyStatus`, `emit`<br>값 변경: `stopped = true`; `state = emptyRoomStudyStatus()` |

### studyRoomChat.ts

소스: [frontend/src/services/studyRoomChat.ts](../../frontend/src/services/studyRoomChat.ts)

STOMP 연결과 구독 수명주기, 채팅 정규화·중복 제거, 각 방 실시간 상태 컨트롤러 연결.

<details><summary>타입·인터페이스·enum</summary>

- `export type ChatMessage = { id: number; roomId: number; senderId: string; senderName: string; content: string; createdAt: string };`
- `export type ChatStatus = "connecting" \| "connected" \| "disconnected" \| "error";`

</details>

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **chatUrl** `export function chatUrl(location: { protocol: string; host: string })`<br>[frontend/src/services/studyRoomChat.ts:18](../../frontend/src/services/studyRoomChat.ts#L18) | 분기 조건: `location.protocol === "https:"`<br>반환: `ˋ${location.protocol === "https:" ? "wss:" : "ws:"}//${location.host}/wsˋ` |
| **chatContent** `export function chatContent(value: string)`<br>[frontend/src/services/studyRoomChat.ts:23](../../frontend/src/services/studyRoomChat.ts#L23) | 호출 대상: `value.replace`<br>분기 조건: `!content \|\| value.length > 500`<br>예외: `new Error("채팅은 공백만 제외하고 1~500자로 입력해 주세요.")`<br>반환: `content` |
| **parseChat** `export function parseChat(body: string, roomId: number): ChatMessage`<br>[frontend/src/services/studyRoomChat.ts:29](../../frontend/src/services/studyRoomChat.ts#L29) | 호출 대상: `JSON.parse`, `Number.isSafeInteger`, `Number.isFinite`, `Date.parse`<br>분기 조건: `!m \|\| !Number.isSafeInteger(m.id) \|\| m.id <= 0 \|\| m.roomId !== roomId \|\| typeof m.senderId !== "string" \|\| typeof m.senderName !== "string" \|\| typeof m.content !== "string" \|\| typeof m.createdAt !== "string" \|\| !Number.isFinite(Date.parse(m.createdAt))`<br>예외: `new Error("채팅 응답을 확인하지 못했습니다.")`<br>반환: `m` |
| **appendChat** `export function appendChat(messages: ChatMessage[], message: ChatMessage)`<br>[frontend/src/services/studyRoomChat.ts:38](../../frontend/src/services/studyRoomChat.ts#L38) | 호출 대상: `messages.some`, `[...messages, message].sort`<br>분기 조건: `messages.some(m => m.id === message.id)`<br>반환: `messages.some(m => m.id === message.id) ? messages : [...messages, message].sort((a, b) => a.id - b.id)` |
| **callback@39:24** `m =>`<br>[frontend/src/services/studyRoomChat.ts:39](../../frontend/src/services/studyRoomChat.ts#L39) | 반환: `m.id === message.id` |
| **callback@39:91** `(a, b) =>`<br>[frontend/src/services/studyRoomChat.ts:39](../../frontend/src/services/studyRoomChat.ts#L39) | 반환: `a.id - b.id` |
| **chatTime** `(date: string) =>`<br>[frontend/src/services/studyRoomChat.ts:41](../../frontend/src/services/studyRoomChat.ts#L41) | 호출 대상: `new Intl.DateTimeFormat("ko-KR", { timeZone: "Asia/Seoul", month: "numeric", day: "numeric", hour: "2-digit", minute: "2-digit", }).format`<br>반환: `new Intl.DateTimeFormat("ko-KR", { timeZone: "Asia/Seoul", month: "numeric", day: "numeric", hour: "2-digit", minute: "2-digit", }).format(new Date(date))` |
| **createChat** `export function createChat(roomId: number, memberId: string, callbacks: { message: (message: ChatMessage) => void; presence?: (state: PresenceState) => void; studyStatus?: (state: RoomStudyStatusState) => void; refreshRoster?: () => void; playlist?: (state: PlaylistState) => void; playback?: (state: PlaybackState) => void; autoPlayback?: (state: AutoPlayb…`<br>[frontend/src/services/studyRoomChat.ts:46](../../frontend/src/services/studyRoomChat.ts#L46) | 호출 대상: `dependencies.makeClient`, `createRoomPresence`, `createRoomStudyStatus`, `createRoomPlaylist`, `createRoomPlayback`, `createRoomAutoPlayback`, `client.configure`, `chatUrl`, `closing.then`<br>분기 조건: `callbacks.presence`; `callbacks.studyStatus`; `callbacks.playlist`; `callbacks.playback`; `callbacks.autoPlayback`<br>반환: `{ send(value: string) { if (stopped \|\| !ready \|\| !client.connected) throw new Error("채팅 서버 연결 후 전송할 수 있습니다."); client.publish({ destination: ˋ/app/rooms/${roomId}/chat.sendˋ, body: JSON.stringify({ content: chatContent(value) }), headers: { "content-type": "application/json" } }); }, refreshPlayback: () => playback?.refresh(), applyPlayback: (snapshot: Pl…` |
| **makeClient** `() =>`<br>[frontend/src/services/studyRoomChat.ts:56](../../frontend/src/services/studyRoomChat.ts#L56) | 반환: `new Client()` |
| **authorize** `async (signal: AbortSignal) =>`<br>[frontend/src/services/studyRoomChat.ts:57](../../frontend/src/services/studyRoomChat.ts#L57) | 호출 대상: `loadRootData`, `rooms.get`, `String`<br>반환: `root.authStatus === "authenticated" && root.member?.id === memberId && root.membership.status === "ready" && root.membership.roomId === roomId && (await rooms.get(String(roomId), signal)).status === "ACTIVE"` |
| **callback@71:5** `() =>`<br>[frontend/src/services/studyRoomChat.ts:71](../../frontend/src/services/studyRoomChat.ts#L71) | 호출 대상: `fail`<br>반환: `fail("온라인 상태 조회 권한을 확인하지 못했습니다. 로그인과 소속 방을 확인해 주세요.")` |
| **callback@73:5** `() =>`<br>[frontend/src/services/studyRoomChat.ts:73](../../frontend/src/services/studyRoomChat.ts#L73) | 호출 대상: `fail`<br>반환: `fail("공부 상태 조회 권한을 확인하지 못했습니다. 로그인과 소속 방을 확인해 주세요.")` |
| **callback@75:5** `() =>`<br>[frontend/src/services/studyRoomChat.ts:75](../../frontend/src/services/studyRoomChat.ts#L75) | 호출 대상: `fail`<br>반환: `fail("재생목록 조회 권한을 확인하지 못했습니다.", true)` |
| **callback@77:5** `() =>`<br>[frontend/src/services/studyRoomChat.ts:77](../../frontend/src/services/studyRoomChat.ts#L77) | 호출 대상: `fail`<br>반환: `fail("재생 상태 조회 권한을 확인하지 못했습니다.", true)` |
| **callback@79:5** `() =>`<br>[frontend/src/services/studyRoomChat.ts:79](../../frontend/src/services/studyRoomChat.ts#L79) | 호출 대상: `fail`<br>반환: `fail("자동재생 상태 조회 권한을 확인하지 못했습니다.", true)` |
| **stop** `() =>`<br>[frontend/src/services/studyRoomChat.ts:80](../../frontend/src/services/studyRoomChat.ts#L80) | 호출 대상: `abort.abort`, `presence?.dispose`, `studyStatus?.dispose`, `playlist?.dispose`, `playback?.dispose`, `autoPlayback?.dispose`, `subscriptions.splice`, `subscription?.unsubscribe`, `client.deactivate({ force: true }).catch`, `client.deactivate`<br>분기 조건: `stopped`<br>값 변경: `stopped = true`; `ready = false`; `closing = client.deactivate({ force: true }).catch(() => undefined)`<br>반환: `closing` |
| **callback@87:56** `() =>`<br>[frontend/src/services/studyRoomChat.ts:87](../../frontend/src/services/studyRoomChat.ts#L87) | 반환: `undefined` |
| **fail** `(reason: string, retryable = false) =>`<br>[frontend/src/services/studyRoomChat.ts:90](../../frontend/src/services/studyRoomChat.ts#L90) | 호출 대상: `callbacks.status`, `stop`<br>분기 조건: `stopped` |
| **debug** `() =>`<br>[frontend/src/services/studyRoomChat.ts:97](../../frontend/src/services/studyRoomChat.ts#L97) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **onConnect** `() =>`<br>[frontend/src/services/studyRoomChat.ts:98](../../frontend/src/services/studyRoomChat.ts#L98) | 호출 대상: `subscriptions.push`, `client.subscribe`, `autoPlayback?.start`, `playback?.start`, `playlist?.start`, `presence?.start`, `studyStatus?.start`, `callbacks.status`<br>분기 조건: `stopped`; `callbacks.refreshRoster`; `presence`; `studyStatus`; `playlist`; `playback \|\| autoPlayback`; `autoPlayback`<br>값 변경: `ready = true` |
| **callback@100:106** `frame =>`<br>[frontend/src/services/studyRoomChat.ts:100](../../frontend/src/services/studyRoomChat.ts#L100) | 호출 대상: `JSON.parse`, `callbacks.refreshRoster`, `presence?.refresh`, `studyStatus?.refresh`<br>분기 조건: `stopped`; `!event \|\| typeof event !== "object" \|\| !("roomId" in event) \|\| event.roomId !== roomId \|\| !("type" in event) \|\| event.type !== "ROSTER_CHANGED"` |
| **callback@112:92** `frame =>`<br>[frontend/src/services/studyRoomChat.ts:112](../../frontend/src/services/studyRoomChat.ts#L112) | 호출 대상: `presence.receive`<br>반환: `presence.receive(frame.body)` |
| **callback@113:99** `frame =>`<br>[frontend/src/services/studyRoomChat.ts:113](../../frontend/src/services/studyRoomChat.ts#L113) | 호출 대상: `studyStatus.receive`<br>반환: `studyStatus.receive(frame.body)` |
| **callback@114:74** `frame =>`<br>[frontend/src/services/studyRoomChat.ts:114](../../frontend/src/services/studyRoomChat.ts#L114) | 호출 대상: `callbacks.message`, `parseChat`, `fail`<br>분기 조건: `stopped` |
| **callback@121:82** `frame =>`<br>[frontend/src/services/studyRoomChat.ts:121](../../frontend/src/services/studyRoomChat.ts#L121) | 호출 대상: `playlist.receive`, `JSON.parse`, `playback?.refresh`, `autoPlayback?.refresh`<br>분기 조건: `event?.roomId === roomId && ((topic === "playlist" && event.type === "PLAYLIST_CHANGED") \|\| (topic === "watch-settings" && event.type === "WATCH_SETTINGS_CHANGED" && typeof event.watchEnabled === "boolean"))` |
| **callback@132:108** `frame =>`<br>[frontend/src/services/studyRoomChat.ts:132](../../frontend/src/services/studyRoomChat.ts#L132) | 호출 대상: `playback?.receive`, `JSON.parse`, `Number.isSafeInteger`, `autoPlayback?.refresh`<br>분기 조건: `event?.roomId === roomId && event.type === "PLAYBACK_CHANGED" && Number.isSafeInteger(event.revision) && event.revision >= 0` |
| **callback@140:101** `frame =>`<br>[frontend/src/services/studyRoomChat.ts:140](../../frontend/src/services/studyRoomChat.ts#L140) | 호출 대상: `autoPlayback.receive`, `JSON.parse`, `playback?.refresh`, `playlist?.refresh`<br>분기 조건: `event?.roomId === roomId && event.type === "AUTO_PLAYBACK_SETTINGS_CHANGED"` |
| **onStompError** `() =>`<br>[frontend/src/services/studyRoomChat.ts:158](../../frontend/src/services/studyRoomChat.ts#L158) | 호출 대상: `fail`<br>반환: `fail("채팅 권한 또는 요청 처리 오류입니다. 로그인과 소속 방을 다시 확인해 주세요.", true)` |
| **onWebSocketError** `() =>`<br>[frontend/src/services/studyRoomChat.ts:159](../../frontend/src/services/studyRoomChat.ts#L159) | 호출 대상: `fail`<br>반환: `fail("채팅 연결에 실패했습니다. 네트워크와 로그인 상태를 확인해 주세요.", true)` |
| **onWebSocketClose** `() =>`<br>[frontend/src/services/studyRoomChat.ts:160](../../frontend/src/services/studyRoomChat.ts#L160) | 호출 대상: `callbacks.status`, `stop`<br>분기 조건: `stopped` |
| **callback@166:21** `async () =>`<br>[frontend/src/services/studyRoomChat.ts:166](../../frontend/src/services/studyRoomChat.ts#L166) | 호출 대상: `callbacks.status`, `dependencies.authorize`, `fail`, `client.activate`<br>분기 조건: `stopped`; `!await dependencies.authorize(abort.signal)`; `!stopped` |
| **send** `send(value: string)`<br>[frontend/src/services/studyRoomChat.ts:180](../../frontend/src/services/studyRoomChat.ts#L180) | 호출 대상: `client.publish`, `JSON.stringify`, `chatContent`<br>분기 조건: `stopped \|\| !ready \|\| !client.connected`<br>예외: `new Error("채팅 서버 연결 후 전송할 수 있습니다.")` |
| **refreshPlayback** `() =>`<br>[frontend/src/services/studyRoomChat.ts:184](../../frontend/src/services/studyRoomChat.ts#L184) | 호출 대상: `playback?.refresh`<br>반환: `playback?.refresh()` |
| **applyPlayback** `(snapshot: PlaybackSnapshot) =>`<br>[frontend/src/services/studyRoomChat.ts:185](../../frontend/src/services/studyRoomChat.ts#L185) | 호출 대상: `playback?.apply`<br>반환: `playback?.apply(snapshot)` |
| **refreshAutoPlayback** `() =>`<br>[frontend/src/services/studyRoomChat.ts:186](../../frontend/src/services/studyRoomChat.ts#L186) | 호출 대상: `autoPlayback?.refresh`<br>반환: `autoPlayback?.refresh()` |
| **applyAutoPlayback** `(snapshot: AutoPlaybackSnapshot) =>`<br>[frontend/src/services/studyRoomChat.ts:187](../../frontend/src/services/studyRoomChat.ts#L187) | 호출 대상: `autoPlayback?.apply`<br>반환: `autoPlayback?.apply(snapshot)` |
| **changeAutoPlayback** `(action: AutoPlaybackAction) =>`<br>[frontend/src/services/studyRoomChat.ts:188](../../frontend/src/services/studyRoomChat.ts#L188) | 호출 대상: `Promise.reject`, `autoPlayback.execute`<br>분기 조건: `stopped \|\| !ready \|\| !client.connected \|\| !autoPlayback`<br>반환: `Promise.reject(new Error("자동재생 서버 연결 후 조작할 수 있습니다."))`; `autoPlayback.execute(action)` |
| **refreshPlaylist** `() =>`<br>[frontend/src/services/studyRoomChat.ts:194](../../frontend/src/services/studyRoomChat.ts#L194) | 호출 대상: `playlist?.refresh`<br>반환: `playlist?.refresh()` |
| **refreshPresence** `() =>`<br>[frontend/src/services/studyRoomChat.ts:195](../../frontend/src/services/studyRoomChat.ts#L195) | 호출 대상: `presence?.refresh`<br>반환: `presence?.refresh()` |
| **refreshStudyStatus** `() =>`<br>[frontend/src/services/studyRoomChat.ts:196](../../frontend/src/services/studyRoomChat.ts#L196) | 호출 대상: `studyStatus?.refresh`<br>반환: `studyStatus?.refresh(true)` |

### studyRoomChatHistory.ts

소스: [frontend/src/services/studyRoomChatHistory.ts](../../frontend/src/services/studyRoomChatHistory.ts)

커서 이력 조회와 실시간 메시지 병합. 이전 연결의 늦은 응답을 무시한다.

<details><summary>타입·인터페이스·enum</summary>

- `export type StudyRoomChatMessage = ChatMessage;`
- `export interface StudyRoomChatHistoryResponse { messages: StudyRoomChatMessage[]; nextCursor: number \| null; hasNext: boolean; }`
- `export type HistoryState = { messages: ChatMessage[]; loading: boolean; initialized: boolean; hasNext: boolean; error: string };`

</details>

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **getRoomChatHistory** `export async function getRoomChatHistory(roomId: number, opts: { size?: number; cursor?: number; signal?: AbortSignal } = {}): Promise<StudyRoomChatHistoryResponse>`<br>[frontend/src/services/studyRoomChatHistory.ts:11](../../frontend/src/services/studyRoomChatHistory.ts#L11) | 호출 대상: `Number.isSafeInteger`, `Number.isInteger`, `String`, `params.set`, `apiFetch`, `Array.isArray`, `result.messages.map`, `messages.some`, `Math.min`, `messages.map`<br>분기 조건: `!Number.isSafeInteger(roomId) \|\| roomId <= 0 \|\| !Number.isInteger(size) \|\| size < 1 \|\| size > 50 \|\| (opts.cursor !== undefined && (!Number.isSafeInteger(opts.cursor) \|\| opts.cursor <= 0))`; `opts.cursor !== undefined`; `!result \|\| !Array.isArray(result.messages) \|\| typeof result.hasNext !== "boolean" \|\| (result.hasNext ? !Number.isSafeInteger(result.nextCursor) \|\| result.nextCursor! <= 0 : result.nextCursor !== null)`; `result.hasNext`; `messages.some(m => opts.cursor !== undefined && m.id >= opts.cursor) \|\| (result.hasNext && (!messages.length \|\| result.nextCursor !== Math.min(...messages.map(m => m.id))))`<br>예외: `new Error("채팅 기록 조회 범위를 확인해 주세요.")`; `new Error("채팅 기록 응답을 확인하지 못했습니다.")`; `new Error("채팅 기록 커서를 확인하지 못했습니다.")`<br>반환: `{ ...result, messages }` |
| **callback@20:40** `message =>`<br>[frontend/src/services/studyRoomChatHistory.ts:20](../../frontend/src/services/studyRoomChatHistory.ts#L20) | 호출 대상: `parseChat`, `JSON.stringify`<br>반환: `parseChat(JSON.stringify(message), roomId)` |
| **callback@21:21** `m =>`<br>[frontend/src/services/studyRoomChatHistory.ts:21](../../frontend/src/services/studyRoomChatHistory.ts#L21) | 반환: `opts.cursor !== undefined && m.id >= opts.cursor` |
| **callback@22:92** `m =>`<br>[frontend/src/services/studyRoomChatHistory.ts:22](../../frontend/src/services/studyRoomChatHistory.ts#L22) | 반환: `m.id` |
| **mergeChatMessages** `export function mergeChatMessages(current: ChatMessage[], incoming: ChatMessage[])`<br>[frontend/src/services/studyRoomChatHistory.ts:26](../../frontend/src/services/studyRoomChatHistory.ts#L26) | 호출 대상: `[...new Map([...current, ...incoming].map(m => [m.id, m])).values()].sort`, `new Map([...current, ...incoming].map(m => [m.id, m])).values`, `[...current, ...incoming].map`<br>반환: `[...new Map([...current, ...incoming].map(m => [m.id, m])).values()].sort((a, b) => a.id - b.id)` |
| **callback@27:52** `m =>`<br>[frontend/src/services/studyRoomChatHistory.ts:27](../../frontend/src/services/studyRoomChatHistory.ts#L27) | 반환: `[m.id, m]` |
| **callback@27:84** `(a, b) =>`<br>[frontend/src/services/studyRoomChatHistory.ts:27](../../frontend/src/services/studyRoomChatHistory.ts#L27) | 반환: `a.id - b.id` |
| **createChatHistory** `export function createChatHistory(roomId: number, changed: (state: HistoryState, older: boolean) => void, denied: () => void, fetchHistory = getRoomChatHistory)`<br>[frontend/src/services/studyRoomChatHistory.ts:32](../../frontend/src/services/studyRoomChatHistory.ts#L32) | 반환: `{ receive(message: ChatMessage) { if (stopped \|\| message.roomId !== roomId) return; if (!state.initialized) { buffered = mergeChatMessages(buffered, [message]); if (state.error) { state = { ...state, messages: mergeChatMessages(state.messages, [message]) }; emit(); } } else { state = { ...state, messages: mergeChatMessages(state.messages, [message]) }; em…` |
| **emit** `(older = false) =>`<br>[frontend/src/services/studyRoomChatHistory.ts:39](../../frontend/src/services/studyRoomChatHistory.ts#L39) | 호출 대상: `changed`<br>반환: `changed({ ...state }, older)` |
| **receive** `receive(message: ChatMessage)`<br>[frontend/src/services/studyRoomChatHistory.ts:41](../../frontend/src/services/studyRoomChatHistory.ts#L41) | 호출 대상: `mergeChatMessages`, `emit`<br>분기 조건: `stopped \|\| message.roomId !== roomId`; `!state.initialized`; `state.error`<br>값 변경: `buffered = mergeChatMessages(buffered, [message])`; `state = { ...state, messages: mergeChatMessages(state.messages, [message]) }` |
| **load** `async load()`<br>[frontend/src/services/studyRoomChatHistory.ts:49](../../frontend/src/services/studyRoomChatHistory.ts#L49) | 호출 대상: `emit`, `fetchHistory`, `mergeChatMessages`, `[401, 403].includes`, `abort.abort`, `denied`<br>분기 조건: `stopped \|\| state.loading \|\| (state.initialized && !state.hasNext)`; `stopped`; `forbidden`; `error instanceof ApiError && error.status === 404`<br>값 변경: `state = { ...state, loading: true, error: "" }`; `state = { messages: mergeChatMessages(mergeChatMessages(state.messages, page.messages), buffered), loading: false, initialized: true, hasNext: page.hasNext, error: "" }`; `buffered = []`; `cursor = page.nextCursor ?? undefined`; `state = { ...state, loading: false, error: forbidden ? "로그인과 현재 활성 방 소속을 확인해 주세요." : error instanceof ApiError && error.status === 404 ? "채팅 기록 API를 사용할 수 없습니다. 서버 배포 상태를 확인한 뒤 다시 시도해 주세요." : "이전 메시지를 불러오지 못했습니다. 다시 시도해 주세요." }`; `state.messages = []`; `stopped = true`; `state.messages = mergeChatMessages(state.messages, buffered)` |
| **dispose** `dispose()`<br>[frontend/src/services/studyRoomChatHistory.ts:70](../../frontend/src/services/studyRoomChatHistory.ts#L70) | 호출 대상: `abort.abort`<br>값 변경: `stopped = true`; `buffered = []` |

### studyRoomPresence.ts

소스: [frontend/src/services/studyRoomPresence.ts](../../frontend/src/services/studyRoomPresence.ts)

접속자 스냅샷 검증, 버전별 재조회, 연결 종료 시 요청 정리.

<details><summary>타입·인터페이스·enum</summary>

- `export interface StudyRoomPresence { roomId: number; version: number; onlineMemberIds: string[]; onlineCount: number; }`
- `export type PresenceState = { snapshot: StudyRoomPresence \| null; loading: boolean; error: string };`

</details>

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **parsePresence** `export function parsePresence(value: unknown, roomId: number): StudyRoomPresence`<br>[frontend/src/services/studyRoomPresence.ts:11](../../frontend/src/services/studyRoomPresence.ts#L11) | 호출 대상: `Number.isSafeInteger`, `Array.isArray`, `data.onlineMemberIds.some`<br>분기 조건: `!value \|\| typeof value !== "object"`; `data.roomId !== roomId \|\| !Number.isSafeInteger(data.version) \|\| data.version < 0 \|\| !Array.isArray(data.onlineMemberIds) \|\| data.onlineMemberIds.some(id => typeof id !== "string" \|\| !id.trim()) \|\| new Set(data.onlineMemberIds).size !== data.onlineMemberIds.length \|\| data.onlineCount !== data.onlineMemberIds.length`<br>예외: `new Error("온라인 상태 응답을 확인하지 못했습니다.")`<br>반환: `{ roomId, version: data.version, onlineMemberIds: [...data.onlineMemberIds], onlineCount: data.onlineCount }` |
| **callback@15:71** `id =>`<br>[frontend/src/services/studyRoomPresence.ts:15](../../frontend/src/services/studyRoomPresence.ts#L15) | 호출 대상: `id.trim`<br>반환: `typeof id !== "string" \|\| !id.trim()` |
| **getRoomPresence** `export async function getRoomPresence(roomId: number, signal?: AbortSignal): Promise<StudyRoomPresence>`<br>[frontend/src/services/studyRoomPresence.ts:21](../../frontend/src/services/studyRoomPresence.ts#L21) | 호출 대상: `Number.isSafeInteger`, `parsePresence`, `apiFetch`<br>분기 조건: `!Number.isSafeInteger(roomId) \|\| roomId <= 0`<br>예외: `new Error("스터디룸을 확인해 주세요.")`<br>반환: `parsePresence(await apiFetch<unknown>(ˋ/study-rooms/${roomId}/presenceˋ, { signal }), roomId)` |
| **createRoomPresence** `export function createRoomPresence(roomId: number, memberId: string, changed: (state: PresenceState) => void, denied: () => void, fetchPresence = getRoomPresence)`<br>[frontend/src/services/studyRoomPresence.ts:27](../../frontend/src/services/studyRoomPresence.ts#L27) | 반환: `{ start() { if (stopped \|\| started) return; started = true; // SUBSCRIBE registration can lag the initial GET. Retry once if our subscription is not visible. void refresh().then(() => { if (stopped) return; resync = setTimeout(() => { if (!state.snapshot?.onlineMemberIds.includes(memberId)) void refresh(); }, 1000); }); }, receive(body: string) { if (stop…` |
| **emit** `() =>`<br>[frontend/src/services/studyRoomPresence.ts:35](../../frontend/src/services/studyRoomPresence.ts#L35) | 호출 대상: `changed`<br>반환: `changed({ ...state })` |
| **apply** `function apply(next: StudyRoomPresence)`<br>[frontend/src/services/studyRoomPresence.ts:36](../../frontend/src/services/studyRoomPresence.ts#L36) | 분기 조건: `!state.snapshot \|\| next.version > state.snapshot.version`<br>값 변경: `state = { ...state, snapshot: next, error: "" }` |
| **refresh** `async function refresh()`<br>[frontend/src/services/studyRoomPresence.ts:40](../../frontend/src/services/studyRoomPresence.ts#L40) | 호출 대상: `emit`, `fetchPresence`, `apply`, `parsePresence`, `[401, 403].includes`, `clearTimeout`, `abort.abort`, `denied`, `refresh`<br>분기 조건: `stopped \|\| !started`; `state.loading`; `stopped`; `forbidden`; `error instanceof ApiError && error.status === 404`; `refreshQueued && !stopped`<br>값 변경: `refreshQueued = true`; `state = { ...state, loading: true, error: "" }`; `state = { ...state, loading: false }`; `state = { snapshot: forbidden ? null : state.snapshot, loading: false, error: forbidden ? "로그인과 현재 활성 방 소속을 확인해 주세요." : error instanceof ApiError && error.status === 404 ? "온라인 정보를 아직 사용할 수 없습니다. 잠시 후 다시 확인해 주세요." : "온라인 상태를 확인하지 못했습니다. 다시 확인해 주세요." }`; `stopped = true`; `refreshQueued = false` |
| **start** `start()`<br>[frontend/src/services/studyRoomPresence.ts:62](../../frontend/src/services/studyRoomPresence.ts#L62) | 호출 대상: `refresh().then`, `refresh`<br>분기 조건: `stopped \|\| started`<br>값 변경: `started = true` |
| **callback@66:27** `() =>`<br>[frontend/src/services/studyRoomPresence.ts:66](../../frontend/src/services/studyRoomPresence.ts#L66) | 호출 대상: `setTimeout`<br>분기 조건: `stopped`<br>값 변경: `resync = setTimeout(() => { if (!state.snapshot?.onlineMemberIds.includes(memberId)) void refresh(); }, 1000)` |
| **callback@68:29** `() =>`<br>[frontend/src/services/studyRoomPresence.ts:68](../../frontend/src/services/studyRoomPresence.ts#L68) | 호출 대상: `state.snapshot?.onlineMemberIds.includes`, `refresh`<br>분기 조건: `!state.snapshot?.onlineMemberIds.includes(memberId)` |
| **receive** `receive(body: string)`<br>[frontend/src/services/studyRoomPresence.ts:73](../../frontend/src/services/studyRoomPresence.ts#L73) | 호출 대상: `apply`, `parsePresence`, `JSON.parse`, `emit`<br>분기 조건: `stopped`<br>값 변경: `state = { ...state, error: "온라인 상태 응답을 확인하지 못했습니다. 다시 확인해 주세요." }` |
| **dispose** `dispose()`<br>[frontend/src/services/studyRoomPresence.ts:79](../../frontend/src/services/studyRoomPresence.ts#L79) | 호출 대상: `clearTimeout`, `abort.abort`, `emit`<br>분기 조건: `stopped`<br>값 변경: `stopped = true`; `state = { snapshot: null, loading: false, error: "" }` |

### studyRooms.ts

소스: [frontend/src/services/studyRooms.ts](../../frontend/src/services/studyRooms.ts)

스터디룸 REST 요청, 페이지 응답 정규화, 공개범위·비밀번호 입력 정책.

<details><summary>타입·인터페이스·enum</summary>

- `export type StudyRoom = { id: number; ownerId: string; name: string; description: string \| null; capacity: number; memberCount: number; status: "ACTIVE" \| "CLOSED"; createdAt: string; visibility?: RoomVisibility; passwordRequired?: boolean; };`
- `export type RoomPage = { content: StudyRoom[]; totalElements: number; totalPages: number; number: number; first: boolean; last: boolean };`
- `type PageMetadata = Pick<RoomPage, "totalElements" \| "totalPages" \| "number">;`
- `type PageResponse = { content: StudyRoom[]; page?: PageMetadata } & Partial<PageMetadata>;`
- `export type RoomInput = { name: string; description: string; capacity?: number };`
- `export type RoomVisibility = "PUBLIC" \| "PRIVATE";`
- `export type RoomVisibilityInput = { visibility: "PUBLIC" } \| { visibility: "PRIVATE"; password: string };`
- `export type RoomCreateInput = RoomInput & { visibility?: RoomVisibility; password?: string };`

</details>

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **normalizePage** `export function normalizePage(response: PageResponse): RoomPage`<br>[frontend/src/services/studyRooms.ts:11](../../frontend/src/services/studyRooms.ts#L11) | 호출 대상: `Array.isArray`, `Number.isInteger`<br>분기 조건: `!Array.isArray(response.content) \|\| !Number.isInteger(metadata.number) \|\| !Number.isInteger(metadata.totalPages) \|\| !Number.isInteger(metadata.totalElements)`<br>예외: `new Error("스터디룸 페이지 응답을 확인할 수 없습니다.")`<br>반환: `{ content: response.content, number, totalPages, totalElements, first: number === 0, last: number + 1 >= totalPages }` |
| **privateRoomPasswordError** `export function privateRoomPasswordError(password: string): string \| null`<br>[frontend/src/services/studyRooms.ts:21](../../frontend/src/services/studyRooms.ts#L21) | 호출 대상: `password.trim`, `Array.from`, `new TextEncoder().encode`<br>분기 조건: `!password.trim()`; `Array.from(password).length < 8`; `new TextEncoder().encode(password).length > 72`<br>반환: `"비공개방 비밀번호를 입력해 주세요. 공백만 사용할 수 없습니다."`; `"비밀번호는 최소 8자여야 합니다. (유니코드 문자 기준)"`; `"비밀번호는 UTF-8 기준 72바이트 이하여야 합니다."`; `null` |
| **isPrivateRoom** `export function isPrivateRoom(room: Pick<StudyRoom, "visibility">): boolean`<br>[frontend/src/services/studyRooms.ts:27](../../frontend/src/services/studyRooms.ts#L27) | 반환: `room.visibility === "PRIVATE"` |
| **isRoomAvailable** `export function isRoomAvailable(room: StudyRoom): boolean`<br>[frontend/src/services/studyRooms.ts:30](../../frontend/src/services/studyRooms.ts#L30) | 반환: `room.status === "ACTIVE" && room.memberCount < room.capacity` |
| **requiresRoomPassword** `export function requiresRoomPassword(room: Pick<StudyRoom, "visibility" \| "passwordRequired">): boolean`<br>[frontend/src/services/studyRooms.ts:33](../../frontend/src/services/studyRooms.ts#L33) | 호출 대상: `isPrivateRoom`<br>반환: `isPrivateRoom(room) \|\| room.passwordRequired === true` |
| **changeVisibility** `(id: number, input: RoomVisibilityInput) =>`<br>[frontend/src/services/studyRooms.ts:37](../../frontend/src/services/studyRooms.ts#L37) | 호출 대상: `apiFetch`, `JSON.stringify`<br>분기 조건: `input.visibility === "PUBLIC"`<br>반환: `apiFetch<StudyRoom>(ˋ/study-rooms/${id}/visibilityˋ, { method: "PATCH", body: JSON.stringify(input.visibility === "PUBLIC" ? { visibility: "PUBLIC" } : { visibility: "PRIVATE", password: input.password }), }, 200)` |
| **changePassword** `(id: number, newPassword: string) =>`<br>[frontend/src/services/studyRooms.ts:40](../../frontend/src/services/studyRooms.ts#L40) | 호출 대상: `apiFetch`, `JSON.stringify`<br>반환: `apiFetch<void>(ˋ/study-rooms/${id}/passwordˋ, { method: "PATCH", body: JSON.stringify({ newPassword }), }, 204)` |
| **list** `async (page: number, signal?: AbortSignal) =>`<br>[frontend/src/services/studyRooms.ts:43](../../frontend/src/services/studyRooms.ts#L43) | 호출 대상: `normalizePage`, `apiFetch`<br>반환: `normalizePage(await apiFetch<PageResponse>(ˋ/study-rooms?page=${page}&size=20ˋ, { signal }))` |
| **get** `(id: string, signal?: AbortSignal) =>`<br>[frontend/src/services/studyRooms.ts:44](../../frontend/src/services/studyRooms.ts#L44) | 호출 대상: `apiFetch`<br>반환: `apiFetch<StudyRoom>(ˋ/study-rooms/${id}ˋ, { signal })` |
| **create** `(input: RoomCreateInput) =>`<br>[frontend/src/services/studyRooms.ts:45](../../frontend/src/services/studyRooms.ts#L45) | 호출 대상: `apiFetch`, `JSON.stringify`<br>분기 조건: `visibility === "PRIVATE"`<br>반환: `apiFetch<StudyRoom>("/study-rooms", { method: "POST", body: JSON.stringify({ name, description, capacity, visibility, ...(visibility === "PRIVATE" ? { password } : {}) }) }, 201)` |
| **update** `(id: number, input: RoomInput) =>`<br>[frontend/src/services/studyRooms.ts:49](../../frontend/src/services/studyRooms.ts#L49) | 호출 대상: `apiFetch`, `JSON.stringify`<br>반환: `apiFetch<StudyRoom>(ˋ/study-rooms/${id}ˋ, { method: "PATCH", body: JSON.stringify({ name: input.name, description: input.description }) })` |
| **join** `(id: number, password?: string) =>`<br>[frontend/src/services/studyRooms.ts:50](../../frontend/src/services/studyRooms.ts#L50) | 호출 대상: `apiFetch`, `JSON.stringify`<br>분기 조건: `password !== undefined`<br>반환: `apiFetch<StudyRoom>(ˋ/study-rooms/${id}/joinˋ, { method: "POST", ...(password !== undefined ? { body: JSON.stringify({ password }) } : {}) }, 200)` |
| **leave** `(id: number) =>`<br>[frontend/src/services/studyRooms.ts:51](../../frontend/src/services/studyRooms.ts#L51) | 호출 대상: `apiFetch`<br>반환: `apiFetch<void>(ˋ/study-rooms/${id}/members/meˋ, { method: "DELETE" }, 204)` |
| **close** `(id: number) =>`<br>[frontend/src/services/studyRooms.ts:52](../../frontend/src/services/studyRooms.ts#L52) | 호출 대상: `apiFetch`<br>반환: `apiFetch<void>(ˋ/study-rooms/${id}ˋ, { method: "DELETE" }, 204)` |

### studySessions.ts

소스: [frontend/src/services/studySessions.ts](../../frontend/src/services/studySessions.ts)

공부 세션 REST API와 단조 시계 기반 표시 시간, 시간 문자열 형식화.

<details><summary>타입·인터페이스·enum</summary>

- `export type StudySession = { id: number; roomId: number; memberId: string; status: "STUDYING" \| "PAUSED" \| "COMPLETED"; startedAt: string; lastResumedAt: string \| null; endedAt: string \| null; accumulatedSeconds: number; currentStudySeconds: number; };`
- `export type SessionPage = { content: StudySession[]; number: number; totalElements: number; totalPages: number };`
- `type PageResponse = { content: StudySession[]; page?: Omit<SessionPage, "content"> } & Partial<Omit<SessionPage, "content">>;`

</details>

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **sessionPage** `export function sessionPage(response: PageResponse): SessionPage`<br>[frontend/src/services/studySessions.ts:10](../../frontend/src/services/studySessions.ts#L10) | 호출 대상: `Array.isArray`, `Number.isInteger`<br>분기 조건: `!Array.isArray(response.content) \|\| !Number.isInteger(page.number) \|\| !Number.isInteger(page.totalPages) \|\| !Number.isInteger(page.totalElements)`<br>예외: `new Error("공부 기록 응답 형식을 확인할 수 없습니다.")`<br>반환: `{ content: response.content, number: page.number!, totalPages: page.totalPages!, totalElements: page.totalElements! }` |
| **active** `async (signal?: AbortSignal): Promise<StudySession \| null> =>`<br>[frontend/src/services/studySessions.ts:16](../../frontend/src/services/studySessions.ts#L16) | 호출 대상: `apiFetch`<br>분기 조건: `error instanceof ApiError && error.status === 404 && error.code === "SESSION_NOT_FOUND"`<br>예외: `error`<br>반환: `await apiFetch<StudySession>("/study-sessions/me/active", { signal })`; `null` |
| **history** `async (page: number, signal?: AbortSignal) =>`<br>[frontend/src/services/studySessions.ts:23](../../frontend/src/services/studySessions.ts#L23) | 호출 대상: `sessionPage`, `apiFetch`<br>반환: `sessionPage(await apiFetch<PageResponse>(ˋ/study-sessions/me?page=${page}&size=20ˋ, { signal }))` |
| **start** `(roomId: number) =>`<br>[frontend/src/services/studySessions.ts:24](../../frontend/src/services/studySessions.ts#L24) | 호출 대상: `apiFetch`, `JSON.stringify`<br>반환: `apiFetch<StudySession>("/study-sessions", { method: "POST", body: JSON.stringify({ roomId }) })` |
| **pause** `(id: number) =>`<br>[frontend/src/services/studySessions.ts:25](../../frontend/src/services/studySessions.ts#L25) | 호출 대상: `apiFetch`<br>반환: `apiFetch<StudySession>(ˋ/study-sessions/${id}/pauseˋ, { method: "POST" })` |
| **resume** `(id: number) =>`<br>[frontend/src/services/studySessions.ts:26](../../frontend/src/services/studySessions.ts#L26) | 호출 대상: `apiFetch`<br>반환: `apiFetch<StudySession>(ˋ/study-sessions/${id}/resumeˋ, { method: "POST" })` |
| **finish** `(id: number) =>`<br>[frontend/src/services/studySessions.ts:27](../../frontend/src/services/studySessions.ts#L27) | 호출 대상: `apiFetch`<br>반환: `apiFetch<StudySession>(ˋ/study-sessions/${id}/finishˋ, { method: "POST" })` |
| **studySeconds** `export function studySeconds(session: StudySession, receivedAt: number, now: number): number`<br>[frontend/src/services/studySessions.ts:30](../../frontend/src/services/studySessions.ts#L30) | 호출 대상: `Math.max`, `Math.floor`<br>분기 조건: `session.status === "STUDYING"`<br>반환: `Math.max(0, Math.floor(session.currentStudySeconds + (session.status === "STUDYING" ? Math.max(0, now - receivedAt) / 1000 : 0)))` |
| **formatDuration** `export function formatDuration(seconds: number): string`<br>[frontend/src/services/studySessions.ts:33](../../frontend/src/services/studySessions.ts#L33) | 호출 대상: `Math.max`, `Math.floor`<br>반환: `ˋ${Math.floor(value / 3600)}시간 ${Math.floor(value % 3600 / 60)}분 ${value % 60}초ˋ` |
| **timerClock** `export function timerClock(seconds: number)`<br>[frontend/src/services/studySessions.ts:37](../../frontend/src/services/studySessions.ts#L37) | 호출 대상: `Math.max`, `Math.floor`, `String(Math.floor(n / 3600)).padStart`, `String`, `String(Math.floor(n % 3600 / 60)).padStart`, `String(n % 60).padStart`<br>반환: `ˋ${String(Math.floor(n / 3600)).padStart(2, "0")}:${String(Math.floor(n % 3600 / 60)).padStart(2, "0")}:${String(n % 60).padStart(2, "0")}ˋ` |

### studyStatistics.ts

소스: [frontend/src/services/studyStatistics.ts](../../frontend/src/services/studyStatistics.ts)

오늘/주/월 통계 API 조회와 공부시간 표시.

<details><summary>타입·인터페이스·enum</summary>

- `export type StudyRange = "today" \| "week" \| "month";`
- `export interface DailyStudyTimeResponse { date: string; studySeconds: number }`
- `export interface StudySessionStatisticsResponse { startDate: string; endDate: string; totalStudySeconds: number; dailyStudyTimes: DailyStudyTimeResponse[]; }`

</details>

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **fetchStudyStatistics** `export function fetchStudyStatistics(range: StudyRange, signal?: AbortSignal): Promise<StudySessionStatisticsResponse>`<br>[frontend/src/services/studyStatistics.ts:10](../../frontend/src/services/studyStatistics.ts#L10) | 호출 대상: `apiFetch`<br>반환: `apiFetch<StudySessionStatisticsResponse>(ˋ/study-sessions/statistics/${range}ˋ, { method: "GET", signal })` |
| **formatStudyDuration** `export function formatStudyDuration(seconds: number): string`<br>[frontend/src/services/studyStatistics.ts:13](../../frontend/src/services/studyStatistics.ts#L13) | 호출 대상: `Math.floor`, `Math.max`<br>분기 조건: `whole > 0 && whole < 60`; `hours > 0`<br>반환: `"1분 미만"`; `hours > 0 ? ˋ${hours}시간 ${minutes}분ˋ : ˋ${minutes}분ˋ` |

### youtubePlayer.ts

소스: [frontend/src/services/youtubePlayer.ts](../../frontend/src/services/youtubePlayer.ts)

YouTube IFrame API 로드, 서버 스냅샷 기반 cue/play/pause/seek 보정과 플레이어 오류 표시. 로컬 이벤트가 서버 다음 영상 명령을 만들지 않는다.

<details><summary>타입·인터페이스·enum</summary>

- `export interface YouTubePlayer { loadVideoById(options: { videoId: string; startSeconds: number }): void; cueVideoById(options: { videoId: string; startSeconds: number }): void; playVideo(): void; pauseVideo(): void; stopVideo(): void; seekTo(seconds: number, allowSeekAhead: boolean): void; getCurrentTime(): number; getDuration(): number; getPlayerState()…`
- `type PlayerEvent = { target: YouTubePlayer; data: number };`
- `export type YouTubeAPI = { Player: new (element: HTMLElement, options: { width: string; height: string; playerVars: Record<string, string \| number>; events: { onReady: (event: PlayerEvent) => void; onStateChange: (event: PlayerEvent) => void; onError: (event: PlayerEvent) => void; onAutoplayBlocked: () => void }; }) => YouTubePlayer };`
- `interface Window { YT?: YouTubeAPI; onYouTubeIframeAPIReady?: () => void }`
- `export type PlayerFeedback = { ready: boolean; blocked: boolean; error: string; ended: boolean };`

</details>

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **loadYouTubeAPI** `export function loadYouTubeAPI(): Promise<YouTubeAPI>`<br>[frontend/src/services/youtubePlayer.ts:19](../../frontend/src/services/youtubePlayer.ts#L19) | 호출 대상: `Promise.resolve`, `new Promise<YouTubeAPI>((resolve, reject) => { const previous = window.onYouTubeIframeAPIReady; let script = document.querySelector<HTMLScriptElement>('script[src="https://www.youtube.com/iframe_api"]'); const owned = !script; if (!script) { script = document.createElement("script"); script.src = "https://www.youtube.com/iframe_api"; script.async = true; …`<br>분기 조건: `window.YT?.Player`; `apiPromise`<br>값 변경: `apiPromise = new Promise<YouTubeAPI>((resolve, reject) => { const previous = window.onYouTubeIframeAPIReady; let script = document.querySelector<HTMLScriptElement>('script[src="https://www.youtube.com/iframe_api"]'); const owned = !script; if (!script) { script = document.createElement("script"); script.src = "https://www.youtube.com/iframe_api"; script.a…`<br>반환: `Promise.resolve(window.YT)`; `apiPromise` |
| **callback@22:40** `(resolve, reject) =>`<br>[frontend/src/services/youtubePlayer.ts:22](../../frontend/src/services/youtubePlayer.ts#L22) | 호출 대상: `document.querySelector`, `document.createElement`, `setTimeout`, `script.addEventListener`, `document.head.appendChild`<br>분기 조건: `!script`; `owned`<br>값 변경: `script = document.createElement("script")`; `script.src = "https://www.youtube.com/iframe_api"`; `script.async = true`; `window.onYouTubeIframeAPIReady = ready` |
| **cleanup** `() =>`<br>[frontend/src/services/youtubePlayer.ts:27](../../frontend/src/services/youtubePlayer.ts#L27) | 호출 대상: `clearTimeout`, `script.removeEventListener`<br>분기 조건: `window.onYouTubeIframeAPIReady === ready`<br>값 변경: `window.onYouTubeIframeAPIReady = previous` |
| **fail** `() =>`<br>[frontend/src/services/youtubePlayer.ts:31](../../frontend/src/services/youtubePlayer.ts#L31) | 호출 대상: `cleanup`, `script.remove`, `reject`<br>분기 조건: `owned` |
| **ready** `() =>`<br>[frontend/src/services/youtubePlayer.ts:32](../../frontend/src/services/youtubePlayer.ts#L32) | 호출 대상: `previous`, `cleanup`, `resolve`, `fail`<br>분기 조건: `window.YT?.Player` |
| **callback@41:12** `error =>`<br>[frontend/src/services/youtubePlayer.ts:41](../../frontend/src/services/youtubePlayer.ts#L41) | 값 변경: `apiPromise = undefined`<br>예외: `error` |
| **youtubeErrorMessage** `export function youtubeErrorMessage(code: number)`<br>[frontend/src/services/youtubePlayer.ts:45](../../frontend/src/services/youtubePlayer.ts#L45) | 분기 조건: `code === 100`; `code === 101 \|\| code === 150`; `code === 153`<br>반환: `"삭제되었거나 비공개인 영상입니다. 방장에게 다른 영상 선택을 요청해 주세요."`; `"이 영상은 외부 사이트에서 재생할 수 없습니다. 다른 영상을 선택해 주세요."`; `"YouTube에서 사이트를 확인하지 못했습니다. Referer 또는 사이트 보안 설정 확인이 필요합니다 (153)."`; `ˋYouTube 영상을 재생하지 못했습니다 (${code}). 연결 상태를 확인하거나 다른 영상을 선택해 주세요.ˋ` |
| **createYouTubeSync** `export function createYouTubeSync(feedback: (state: PlayerFeedback) => void, now = () => performance.now())`<br>[frontend/src/services/youtubePlayer.ts:53](../../frontend/src/services/youtubePlayer.ts#L53) | 반환: `{ setClock(next: PlaybackClock \| null) { if (disposed) return; if (state.ended && next?.snapshot.revision !== clock?.snapshot.revision) emit({ ended: false }); clock = next; sync(); }, ready(p: YouTubePlayer) { if (disposed) return; player = p; emit({ ready: true }); sync(); }, tick() { sync(); }, onStateChange(value: number) { if (disposed) return; if (v…` |
| **callback@53:84** `() =>`<br>[frontend/src/services/youtubePlayer.ts:53](../../frontend/src/services/youtubePlayer.ts#L53) | 호출 대상: `performance.now`<br>반환: `performance.now()` |
| **emit** `(patch: Partial<PlayerFeedback>) =>`<br>[frontend/src/services/youtubePlayer.ts:58](../../frontend/src/services/youtubePlayer.ts#L58) | 호출 대상: `feedback`<br>값 변경: `state = { ...state, ...patch }` |
| **sync** `function sync(explicit = false)`<br>[frontend/src/services/youtubePlayer.ts:59](../../frontend/src/services/youtubePlayer.ts#L59) | 호출 대상: `player.stopVideo`, `emit`, `player.getDuration`, `Math.min`, `targetPositionMs`, `now`, `Number.isFinite`, `player.loadVideoById`, `player.cueVideoById`, `player.getPlayerState`, `player.pauseVideo`, `Math.abs`, `player.getCurrentTime`, `player.seekTo`, `player.playVideo`<br>분기 조건: `disposed \|\| !player`; `!s \|\| s.status === "STOPPED" \|\| !s.videoId`; `videoId !== null`; `state.blocked \|\| state.error \|\| state.ended`; `changed`; `duration > 0 && Number.isFinite(duration)`; `s.status === "PLAYING"`; `s.status === "PAUSED"`; `state.error \|\| state.blocked`; `local === 1`; `local === -1 \|\| local === 5`; `cuePosition === null \|\| Math.abs(cuePosition - target) >= 0.5`; `local !== 2`; `local !== 3 && now() >= cooldownUntil && Math.abs(player.getCurrentTime() - target) >= 0.5`; `state.error \|\| (!explicit && (state.blocked \|\| state.ended \|\| local === 3 \|\| now() < cooldownUntil))`; `explicit \|\| Math.abs(player.getCurrentTime() - target) >= 1.5`; `explicit \|\| local !== 1`<br>값 변경: `videoId = null`; `cuePosition = null`; `videoId = s.videoId`; `cooldownUntil = now() + 2000`; `cuePosition = target` |
| **setClock** `setClock(next: PlaybackClock \| null)`<br>[frontend/src/services/youtubePlayer.ts:102](../../frontend/src/services/youtubePlayer.ts#L102) | 호출 대상: `emit`, `sync`<br>분기 조건: `disposed`; `state.ended && next?.snapshot.revision !== clock?.snapshot.revision`<br>값 변경: `clock = next` |
| **ready** `ready(p: YouTubePlayer)`<br>[frontend/src/services/youtubePlayer.ts:107](../../frontend/src/services/youtubePlayer.ts#L107) | 호출 대상: `emit`, `sync`<br>분기 조건: `disposed`<br>값 변경: `player = p` |
| **tick** `tick()`<br>[frontend/src/services/youtubePlayer.ts:108](../../frontend/src/services/youtubePlayer.ts#L108) | 호출 대상: `sync` |
| **onStateChange** `onStateChange(value: number)`<br>[frontend/src/services/youtubePlayer.ts:109](../../frontend/src/services/youtubePlayer.ts#L109) | 호출 대상: `emit`, `sync`, `player?.stopVideo`<br>분기 조건: `disposed`; `value === 0`; `value === 1`; `clock?.snapshot.status !== "PLAYING" && value === 1`; `clock?.snapshot.status === "PAUSED"` |
| **onBlocked** `onBlocked()`<br>[frontend/src/services/youtubePlayer.ts:118](../../frontend/src/services/youtubePlayer.ts#L118) | 호출 대상: `emit`<br>분기 조건: `!disposed` |
| **onError** `onError(code: number)`<br>[frontend/src/services/youtubePlayer.ts:119](../../frontend/src/services/youtubePlayer.ts#L119) | 호출 대상: `emit`, `youtubeErrorMessage`<br>분기 조건: `!disposed` |
| **startLocally** `startLocally()`<br>[frontend/src/services/youtubePlayer.ts:120](../../frontend/src/services/youtubePlayer.ts#L120) | 호출 대상: `emit`, `sync`<br>분기 조건: `disposed \|\| clock?.snapshot.status !== "PLAYING"` |
| **volume** `volume(value: number, muted: boolean)`<br>[frontend/src/services/youtubePlayer.ts:124](../../frontend/src/services/youtubePlayer.ts#L124) | 호출 대상: `player.setVolume`, `Math.min`, `Math.max`, `player.mute`, `player.unMute`<br>분기 조건: `disposed \|\| !player`; `muted` |
| **dispose** `dispose()`<br>[frontend/src/services/youtubePlayer.ts:125](../../frontend/src/services/youtubePlayer.ts#L125) | 값 변경: `disposed = true`; `clock = null`; `player = null` |

## frontend/tests

### api.test.mjs

소스: [frontend/tests/api.test.mjs](../../frontend/tests/api.test.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

테스트 시나리오:

- empty 204 and non-JSON errors are handled safely
- ProblemDetail preserves business message
- updates send only confirmed fields and cookies
- deployed nested page metadata and last page are normalized

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **callback@5:58** `async t =>`<br>[frontend/tests/api.test.mjs:5](../../frontend/tests/api.test.mjs#L5) | 호출 대상: `t.mock.method`, `assert.equal`, `rooms.leave`, `fetch.mock.mockImplementation`, `assert.rejects`, `apiFetch` |
| **callback@6:52** `async () =>`<br>[frontend/tests/api.test.mjs:6](../../frontend/tests/api.test.mjs#L6) | 반환: `new Response(null, { status: 204 })` |
| **callback@9:35** `async () =>`<br>[frontend/tests/api.test.mjs:9](../../frontend/tests/api.test.mjs#L9) | 반환: `new Response('', { status })` |
| **callback@10:52** `err =>`<br>[frontend/tests/api.test.mjs:10](../../frontend/tests/api.test.mjs#L10) | 반환: `err instanceof ApiError && err.status === status` |
| **callback@13:50** `async t =>`<br>[frontend/tests/api.test.mjs:13](../../frontend/tests/api.test.mjs#L13) | 호출 대상: `t.mock.method`, `assert.rejects`, `rooms.join` |
| **callback@14:38** `async () =>`<br>[frontend/tests/api.test.mjs:14](../../frontend/tests/api.test.mjs#L14) | 호출 대상: `Response.json`<br>반환: `Response.json({ title: 'ROOM_FULL', detail: '정원이 초과되었습니다.' }, { status: 409 })` |
| **callback@15:39** `err =>`<br>[frontend/tests/api.test.mjs:15](../../frontend/tests/api.test.mjs#L15) | 반환: `err.code === 'ROOM_FULL' && err.message === '정원이 초과되었습니다.'` |
| **callback@17:56** `async t =>`<br>[frontend/tests/api.test.mjs:17](../../frontend/tests/api.test.mjs#L17) | 호출 대상: `t.mock.method`, `rooms.update` |
| **callback@18:38** `async (url, init) =>`<br>[frontend/tests/api.test.mjs:18](../../frontend/tests/api.test.mjs#L18) | 호출 대상: `assert.equal`, `assert.deepEqual`, `JSON.parse`, `Response.json`<br>반환: `Response.json({ id: 3 })` |
| **callback@24:68** `async t =>`<br>[frontend/tests/api.test.mjs:24](../../frontend/tests/api.test.mjs#L24) | 호출 대상: `t.mock.method`, `rooms.list`, `assert.equal` |
| **callback@25:38** `async () =>`<br>[frontend/tests/api.test.mjs:25](../../frontend/tests/api.test.mjs#L25) | 호출 대상: `Response.json`<br>반환: `Response.json({ content: [], page: { number: 1, totalPages: 2, totalElements: 25, size: 20 } })` |

### auth.test.mjs

소스: [frontend/tests/auth.test.mjs](../../frontend/tests/auth.test.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

테스트 시나리오:

- UUID session sends cookies and bypasses cache
- only 401 means anonymous; malformed and server errors remain unavailable
- cancelled navigation propagates abort
- logout posts cookies, accepts empty 204, and verifies session termination
- logout rejects failure and a still-authenticated session

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **callback@5:55** `async t =>`<br>[frontend/tests/auth.test.mjs:5](../../frontend/tests/auth.test.mjs#L5) | 호출 대상: `t.mock.method`, `assert.deepEqual`, `getAuth` |
| **callback@6:38** `async (url, options) =>`<br>[frontend/tests/auth.test.mjs:6](../../frontend/tests/auth.test.mjs#L6) | 호출 대상: `assert.equal`, `Response.json`<br>반환: `Response.json(member)` |
| **callback@12:82** `async t =>`<br>[frontend/tests/auth.test.mjs:12](../../frontend/tests/auth.test.mjs#L12) | 호출 대상: `t.mock.method`, `Response.json`, `fetch.mock.mockImplementation`, `assert.equal`, `getAuthStatus` |
| **callback@15:35** `async () =>`<br>[frontend/tests/auth.test.mjs:15](../../frontend/tests/auth.test.mjs#L15) | 반환: `response` |
| **callback@17:33** `async () =>`<br>[frontend/tests/auth.test.mjs:17](../../frontend/tests/auth.test.mjs#L17) | 예외: `new TypeError('offline')` |
| **callback@20:47** `async t =>`<br>[frontend/tests/auth.test.mjs:20](../../frontend/tests/auth.test.mjs#L20) | 호출 대상: `controller.abort`, `t.mock.method`, `assert.rejects`, `getAuthStatus` |
| **callback@22:38** `async () =>`<br>[frontend/tests/auth.test.mjs:22](../../frontend/tests/auth.test.mjs#L22) | 예외: `controller.signal.reason` |
| **callback@25:83** `async t =>`<br>[frontend/tests/auth.test.mjs:25](../../frontend/tests/auth.test.mjs#L25) | 호출 대상: `t.mock.method`, `logout`, `assert.deepEqual` |
| **callback@27:38** `async (url, options) =>`<br>[frontend/tests/auth.test.mjs:27](../../frontend/tests/auth.test.mjs#L27) | 호출 대상: `calls.push`, `assert.equal`<br>분기 조건: `url === '/api/logout'`<br>반환: `new Response(null, { status: 204 })`; `new Response(null, { status: 401 })` |
| **callback@34:66** `async t =>`<br>[frontend/tests/auth.test.mjs:34](../../frontend/tests/auth.test.mjs#L34) | 호출 대상: `t.mock.method`, `assert.rejects`, `logout`, `fetch.mock.mockImplementation` |
| **callback@35:52** `async () =>`<br>[frontend/tests/auth.test.mjs:35](../../frontend/tests/auth.test.mjs#L35) | 반환: `new Response(null, { status: 403 })` |
| **callback@37:33** `async url =>`<br>[frontend/tests/auth.test.mjs:37](../../frontend/tests/auth.test.mjs#L37) | 호출 대상: `Response.json`<br>분기 조건: `url === '/api/logout'`<br>반환: `url === '/api/logout' ? new Response(null, { status: 204 }) : Response.json(member)` |

### chatNetwork.test.mjs

소스: [frontend/tests/chatNetwork.test.mjs](../../frontend/tests/chatNetwork.test.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

테스트 시나리오:

- real STOMP frames: two subscribers receive sender echo and each other; leave closes both sockets
- presence counts two tabs as one member and drops only the last subscription
- study status transitions reach both subscribers and unauthorized room subscription is rejected

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **callback@7:106** `async () =>`<br>[frontend/tests/chatNetwork.test.mjs:7](../../frontend/tests/chatNetwork.test.mjs#L7) | 호출 대상: `createServer`, `attachChatFixture`, `clients.push`, `until`, `clients.entries`, `client.publish`, `JSON.stringify`, `assert.deepEqual`, `assert.notEqual`, `assert.equal`, `fixture.disconnectUnauthorized`, `Promise.all`, `clients.map`, `fixture.close`<br>값 변경: `membership = null` |
| **callback@10:45** `() =>`<br>[frontend/tests/chatNetwork.test.mjs:10](../../frontend/tests/chatNetwork.test.mjs#L10) | 반환: `membership` |
| **callback@11:21** `resolve =>`<br>[frontend/tests/chatNetwork.test.mjs:11](../../frontend/tests/chatNetwork.test.mjs#L11) | 호출 대상: `server.listen`<br>반환: `server.listen(0, '127.0.0.1', resolve)` |
| **webSocketFactory** `() =>`<br>[frontend/tests/chatNetwork.test.mjs:16](../../frontend/tests/chatNetwork.test.mjs#L16) | 호출 대상: `server.address`<br>반환: `new WebSocket('ws://127.0.0.1:' + server.address().port + '/ws')` |
| **callback@18:25** `(resolve, reject) =>`<br>[frontend/tests/chatNetwork.test.mjs:18](../../frontend/tests/chatNetwork.test.mjs#L18) | 호출 대상: `client.activate`<br>값 변경: `client.onStompError = reject`; `client.onWebSocketError = reject`; `client.onConnect = () => { client.subscribe('/topic/rooms/1/chat', m => messages[i].push(JSON.parse(m.body))); resolve(); }` |
| **callback@21:28** `() =>`<br>[frontend/tests/chatNetwork.test.mjs:21](../../frontend/tests/chatNetwork.test.mjs#L21) | 호출 대상: `client.subscribe`, `resolve` |
| **callback@21:76** `m =>`<br>[frontend/tests/chatNetwork.test.mjs:21](../../frontend/tests/chatNetwork.test.mjs#L21) | 호출 대상: `messages[i].push`, `JSON.parse`<br>반환: `messages[i].push(JSON.parse(m.body))` |
| **until** `async condition =>`<br>[frontend/tests/chatNetwork.test.mjs:25](../../frontend/tests/chatNetwork.test.mjs#L25) | 호출 대상: `condition`, `assert.ok` |
| **callback@26:71** `resolve =>`<br>[frontend/tests/chatNetwork.test.mjs:26](../../frontend/tests/chatNetwork.test.mjs#L26) | 호출 대상: `setTimeout`<br>반환: `setTimeout(resolve, 10)` |
| **callback@29:17** `() =>`<br>[frontend/tests/chatNetwork.test.mjs:29](../../frontend/tests/chatNetwork.test.mjs#L29) | 호출 대상: `[...fixture.wss.clients].every`<br>반환: `[...fixture.wss.clients].every(s => s.subscriptions.size === 1)` |
| **callback@29:54** `s =>`<br>[frontend/tests/chatNetwork.test.mjs:29](../../frontend/tests/chatNetwork.test.mjs#L29) | 반환: `s.subscriptions.size === 1` |
| **callback@31:17** `() =>`<br>[frontend/tests/chatNetwork.test.mjs:31](../../frontend/tests/chatNetwork.test.mjs#L31) | 호출 대상: `messages.every`<br>반환: `messages.every(m => m.length === 2)` |
| **callback@31:38** `m =>`<br>[frontend/tests/chatNetwork.test.mjs:31](../../frontend/tests/chatNetwork.test.mjs#L31) | 반환: `m.length === 2` |
| **callback@36:17** `() =>`<br>[frontend/tests/chatNetwork.test.mjs:36](../../frontend/tests/chatNetwork.test.mjs#L36) | 호출 대상: `clients.every`<br>반환: `clients.every(c => !c.connected)` |
| **callback@36:37** `c =>`<br>[frontend/tests/chatNetwork.test.mjs:36](../../frontend/tests/chatNetwork.test.mjs#L36) | 반환: `!c.connected` |
| **callback@39:35** `c =>`<br>[frontend/tests/chatNetwork.test.mjs:39](../../frontend/tests/chatNetwork.test.mjs#L39) | 호출 대상: `c.deactivate`<br>반환: `c.deactivate({ force: true })` |
| **callback@41:23** `resolve =>`<br>[frontend/tests/chatNetwork.test.mjs:41](../../frontend/tests/chatNetwork.test.mjs#L41) | 호출 대상: `server.close`<br>반환: `server.close(resolve)` |
| **callback@45:85** `async () =>`<br>[frontend/tests/chatNetwork.test.mjs:45](../../frontend/tests/chatNetwork.test.mjs#L45) | 호출 대상: `createServer`, `attachChatFixture`, `clients.push`, `assert.equal`, `fixture.presence`, `subscriptions.push`, `client.subscribe`, `until`, `subscriptions[0].unsubscribe`, `subscriptions[1].unsubscribe`, `Promise.all`, `clients.map`, `fixture.close`<br>분기 조건: `i === 0` |
| **callback@48:21** `resolve =>`<br>[frontend/tests/chatNetwork.test.mjs:48](../../frontend/tests/chatNetwork.test.mjs#L48) | 호출 대상: `server.listen`<br>반환: `server.listen(0, '127.0.0.1', resolve)` |
| **until** `async condition =>`<br>[frontend/tests/chatNetwork.test.mjs:50](../../frontend/tests/chatNetwork.test.mjs#L50) | 호출 대상: `condition`, `assert.ok` |
| **callback@51:69** `resolve =>`<br>[frontend/tests/chatNetwork.test.mjs:51](../../frontend/tests/chatNetwork.test.mjs#L51) | 호출 대상: `setTimeout`<br>반환: `setTimeout(resolve, 10)` |
| **webSocketFactory** `() =>`<br>[frontend/tests/chatNetwork.test.mjs:56](../../frontend/tests/chatNetwork.test.mjs#L56) | 호출 대상: `server.address`<br>반환: `new WebSocket('ws://127.0.0.1:' + server.address().port + '/ws')` |
| **callback@58:25** `(resolve, reject) =>`<br>[frontend/tests/chatNetwork.test.mjs:58](../../frontend/tests/chatNetwork.test.mjs#L58) | 호출 대상: `client.activate`<br>값 변경: `client.onWebSocketError = reject`; `client.onConnect = () => resolve()` |
| **callback@60:28** `() =>`<br>[frontend/tests/chatNetwork.test.mjs:60](../../frontend/tests/chatNetwork.test.mjs#L60) | 호출 대상: `resolve`<br>반환: `resolve()` |
| **callback@63:70** `frame =>`<br>[frontend/tests/chatNetwork.test.mjs:63](../../frontend/tests/chatNetwork.test.mjs#L63) | 호출 대상: `received.push`, `JSON.parse`<br>반환: `received.push(JSON.parse(frame.body))` |
| **callback@64:19** `() =>`<br>[frontend/tests/chatNetwork.test.mjs:64](../../frontend/tests/chatNetwork.test.mjs#L64) | 호출 대상: `[...fixture.wss.clients].filter`<br>반환: `[...fixture.wss.clients].filter(s => s.subscriptions.size).length === i + 1` |
| **callback@64:57** `s =>`<br>[frontend/tests/chatNetwork.test.mjs:64](../../frontend/tests/chatNetwork.test.mjs#L64) | 반환: `s.subscriptions.size` |
| **callback@70:17** `() =>`<br>[frontend/tests/chatNetwork.test.mjs:70](../../frontend/tests/chatNetwork.test.mjs#L70) | 호출 대상: `[...fixture.wss.clients].filter`<br>반환: `[...fixture.wss.clients].filter(s => s.subscriptions.size).length === 1` |
| **callback@70:55** `s =>`<br>[frontend/tests/chatNetwork.test.mjs:70](../../frontend/tests/chatNetwork.test.mjs#L70) | 반환: `s.subscriptions.size` |
| **callback@72:49** `() =>`<br>[frontend/tests/chatNetwork.test.mjs:72](../../frontend/tests/chatNetwork.test.mjs#L72) | 호출 대상: `fixture.presence`<br>반환: `fixture.presence().onlineCount === 0` |
| **callback@75:35** `c =>`<br>[frontend/tests/chatNetwork.test.mjs:75](../../frontend/tests/chatNetwork.test.mjs#L75) | 호출 대상: `c.deactivate`<br>반환: `c.deactivate({ force: true })` |
| **callback@76:46** `resolve =>`<br>[frontend/tests/chatNetwork.test.mjs:76](../../frontend/tests/chatNetwork.test.mjs#L76) | 호출 대상: `server.close`<br>반환: `server.close(resolve)` |
| **callback@80:104** `async () =>`<br>[frontend/tests/chatNetwork.test.mjs:80](../../frontend/tests/chatNetwork.test.mjs#L80) | 호출 대상: `createServer`, `attachChatFixture`, `makeClient`, `clients.push`, `until`, `fixture.publishStudyStatus`, `new Date().toISOString`, `assert.deepEqual`, `received[0].map`, `assert.equal`, `fixture.presence`, `denied.activate`, `Promise.all`, `clients.map`, `fixture.close`<br>분기 조건: `status === 'IDLE'`; `status === 'STUDYING'`<br>값 변경: `denied.onStompError = () => { error = true; }`; `denied.onConnect = () => denied.subscribe('/topic/rooms/2/study-status', () => assert.fail())` |
| **callback@83:21** `resolve =>`<br>[frontend/tests/chatNetwork.test.mjs:83](../../frontend/tests/chatNetwork.test.mjs#L83) | 호출 대상: `server.listen`<br>반환: `server.listen(0, '127.0.0.1', resolve)` |
| **until** `async condition =>`<br>[frontend/tests/chatNetwork.test.mjs:85](../../frontend/tests/chatNetwork.test.mjs#L85) | 호출 대상: `condition`, `assert.ok` |
| **callback@86:69** `resolve =>`<br>[frontend/tests/chatNetwork.test.mjs:86](../../frontend/tests/chatNetwork.test.mjs#L86) | 호출 대상: `setTimeout`<br>반환: `setTimeout(resolve, 10)` |
| **makeClient** `() =>`<br>[frontend/tests/chatNetwork.test.mjs:89](../../frontend/tests/chatNetwork.test.mjs#L89) | 반환: `new Client({ webSocketFactory: () => new WebSocket('ws://127.0.0.1:' + server.address().port + '/ws'), reconnectDelay: 0, connectionTimeout: 1000 })` |
| **webSocketFactory** `() =>`<br>[frontend/tests/chatNetwork.test.mjs:89](../../frontend/tests/chatNetwork.test.mjs#L89) | 호출 대상: `server.address`<br>반환: `new WebSocket('ws://127.0.0.1:' + server.address().port + '/ws')` |
| **callback@93:25** `(resolve, reject) =>`<br>[frontend/tests/chatNetwork.test.mjs:93](../../frontend/tests/chatNetwork.test.mjs#L93) | 호출 대상: `client.activate`<br>값 변경: `client.onWebSocketError = reject`; `client.onConnect = () => { client.subscribe('/topic/rooms/1/study-status', frame => received[i].push(JSON.parse(frame.body))); resolve(); }` |
| **callback@95:28** `() =>`<br>[frontend/tests/chatNetwork.test.mjs:95](../../frontend/tests/chatNetwork.test.mjs#L95) | 호출 대상: `client.subscribe`, `resolve` |
| **callback@95:84** `frame =>`<br>[frontend/tests/chatNetwork.test.mjs:95](../../frontend/tests/chatNetwork.test.mjs#L95) | 호출 대상: `received[i].push`, `JSON.parse`<br>반환: `received[i].push(JSON.parse(frame.body))` |
| **callback@99:17** `() =>`<br>[frontend/tests/chatNetwork.test.mjs:99](../../frontend/tests/chatNetwork.test.mjs#L99) | 호출 대상: `[...fixture.wss.clients].every`<br>반환: `[...fixture.wss.clients].every(s => s.subscriptions.size === 1)` |
| **callback@99:54** `s =>`<br>[frontend/tests/chatNetwork.test.mjs:99](../../frontend/tests/chatNetwork.test.mjs#L99) | 반환: `s.subscriptions.size === 1` |
| **callback@101:17** `() =>`<br>[frontend/tests/chatNetwork.test.mjs:101](../../frontend/tests/chatNetwork.test.mjs#L101) | 호출 대상: `received.every`<br>반환: `received.every(events => events.length === 4)` |
| **callback@101:38** `events =>`<br>[frontend/tests/chatNetwork.test.mjs:101](../../frontend/tests/chatNetwork.test.mjs#L101) | 반환: `events.length === 4` |
| **callback@103:38** `e =>`<br>[frontend/tests/chatNetwork.test.mjs:103](../../frontend/tests/chatNetwork.test.mjs#L103) | 반환: `e.member.status` |
| **callback@106:27** `() =>`<br>[frontend/tests/chatNetwork.test.mjs:106](../../frontend/tests/chatNetwork.test.mjs#L106) | 값 변경: `error = true` |
| **callback@107:24** `() =>`<br>[frontend/tests/chatNetwork.test.mjs:107](../../frontend/tests/chatNetwork.test.mjs#L107) | 호출 대상: `denied.subscribe`<br>반환: `denied.subscribe('/topic/rooms/2/study-status', () => assert.fail())` |
| **callback@107:78** `() =>`<br>[frontend/tests/chatNetwork.test.mjs:107](../../frontend/tests/chatNetwork.test.mjs#L107) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@108:36** `() =>`<br>[frontend/tests/chatNetwork.test.mjs:108](../../frontend/tests/chatNetwork.test.mjs#L108) | 반환: `error` |
| **callback@110:35** `c =>`<br>[frontend/tests/chatNetwork.test.mjs:110](../../frontend/tests/chatNetwork.test.mjs#L110) | 호출 대상: `c.deactivate`<br>반환: `c.deactivate({ force: true })` |
| **callback@111:46** `resolve =>`<br>[frontend/tests/chatNetwork.test.mjs:111](../../frontend/tests/chatNetwork.test.mjs#L111) | 호출 대상: `server.close`<br>반환: `server.close(resolve)` |

### myStudyRoom.test.mjs

소스: [frontend/tests/myStudyRoom.test.mjs](../../frontend/tests/myStudyRoom.test.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

테스트 시나리오:

- membership sends only a session GET and accepts numeric ID or explicit null
- anonymous or unavailable authentication never queries membership
- expired session during membership lookup clears identity, not membership-null
- missing, malformed, and failed membership never imply no membership
- navigation reload restores server membership after create, join, leave, and close
- aborted navigation propagates cancellation

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **callback@7:85** `async t =>`<br>[frontend/tests/myStudyRoom.test.mjs:7](../../frontend/tests/myStudyRoom.test.mjs#L7) | 호출 대상: `t.mock.method`, `assert.deepEqual`, `fetchMyStudyRoom`, `mock.mock.restore` |
| **callback@9:53** `async (url, init) =>`<br>[frontend/tests/myStudyRoom.test.mjs:9](../../frontend/tests/myStudyRoom.test.mjs#L9) | 호출 대상: `assert.equal`, `Response.json`<br>반환: `Response.json({ roomId })` |
| **callback@19:74** `async t =>`<br>[frontend/tests/myStudyRoom.test.mjs:19](../../frontend/tests/myStudyRoom.test.mjs#L19) | 호출 대상: `t.mock.method`, `loadRootData`, `assert.equal`, `mock.mock.callCount`, `mock.mock.restore` |
| **callback@21:53** `async url =>`<br>[frontend/tests/myStudyRoom.test.mjs:21](../../frontend/tests/myStudyRoom.test.mjs#L21) | 호출 대상: `assert.equal`<br>반환: `new Response(null, { status })` |
| **callback@30:87** `async t =>`<br>[frontend/tests/myStudyRoom.test.mjs:30](../../frontend/tests/myStudyRoom.test.mjs#L30) | 호출 대상: `t.mock.method`, `assert.deepEqual`, `loadRootData` |
| **callback@31:38** `async url =>`<br>[frontend/tests/myStudyRoom.test.mjs:31](../../frontend/tests/myStudyRoom.test.mjs#L31) | 호출 대상: `Response.json`<br>분기 조건: `url === '/api/me'`<br>반환: `url === '/api/me' ? Response.json(member) : new Response(null, { status: 401 })` |
| **callback@34:77** `async t =>`<br>[frontend/tests/myStudyRoom.test.mjs:34](../../frontend/tests/myStudyRoom.test.mjs#L34) | 호출 대상: `Response.json`, `t.mock.method`, `loadRootData`, `assert.equal`, `mock.mock.restore` |
| **callback@36:53** `async url =>`<br>[frontend/tests/myStudyRoom.test.mjs:36](../../frontend/tests/myStudyRoom.test.mjs#L36) | 호출 대상: `Response.json`<br>분기 조건: `url === '/api/me'`<br>반환: `url === '/api/me' ? Response.json(member) : response` |
| **callback@43:91** `async t =>`<br>[frontend/tests/myStudyRoom.test.mjs:43](../../frontend/tests/myStudyRoom.test.mjs#L43) | 호출 대상: `t.mock.method`, `assert.deepEqual`, `loadRootData`, `enter`, `assert.equal`, `rooms.leave`, `rooms.create`, `rooms.close` |
| **callback@45:38** `async (url, init) =>`<br>[frontend/tests/myStudyRoom.test.mjs:45](../../frontend/tests/myStudyRoom.test.mjs#L45) | 호출 대상: `Response.json`<br>분기 조건: `url === '/api/me'`; `url === '/api/study-rooms/members/me'`; `init.method === 'DELETE'`; `url === '/api/study-rooms'`<br>값 변경: `roomId = null`; `roomId = 3`<br>반환: `Response.json(member)`; `Response.json({ roomId })`; `new Response(null, { status: 204 })`; `Response.json({ id: 3 }, { status: url === '/api/study-rooms' ? 201 : 200 })` |
| **callback@52:24** `() =>`<br>[frontend/tests/myStudyRoom.test.mjs:52](../../frontend/tests/myStudyRoom.test.mjs#L52) | 호출 대상: `rooms.create`<br>반환: `rooms.create({ name: 'test', capacity: 5 })` |
| **callback@52:75** `() =>`<br>[frontend/tests/myStudyRoom.test.mjs:52](../../frontend/tests/myStudyRoom.test.mjs#L52) | 호출 대상: `rooms.join`<br>반환: `rooms.join(3)` |
| **callback@63:52** `async t =>`<br>[frontend/tests/myStudyRoom.test.mjs:63](../../frontend/tests/myStudyRoom.test.mjs#L63) | 호출 대상: `t.mock.method`, `assert.rejects`, `loadRootData` |
| **callback@65:38** `async url =>`<br>[frontend/tests/myStudyRoom.test.mjs:65](../../frontend/tests/myStudyRoom.test.mjs#L65) | 호출 대상: `Response.json`, `controller.abort`<br>분기 조건: `url === '/api/me'`<br>예외: `new DOMException('Aborted', 'AbortError')`<br>반환: `Response.json(member)` |

### participants.test.mjs

소스: [frontend/tests/participants.test.mjs](../../frontend/tests/participants.test.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

테스트 시나리오:

- one existing STOMP client feeds history and live bubbles; REST pages and send never trigger bubbles
- roster validates room, identity and duplicate IDs; keeps only profile fields
- cards use only unique online IDs, sort me then owner then name, and never invent unknown identities
- unknown ID during initial fetch triggers one bounded resync and then resolves from roster
- roster batches a burst of unknown online IDs and cancels pending resync on disposal
- invalid room IDs never request a roster and malformed echoes never create bubbles
- missing roster never polls; forbidden access clears identities and stops; disposal ignores late responses
- bubbles expire at 4s, duplicates do not extend expiry, new messages replace only their sender
- bubbles isolate rooms, bound memory and clear on reconnect/disposal without replaying seen echoes

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **profile** `(memberId, name = memberId) =>`<br>[frontend/tests/participants.test.mjs:8](../../frontend/tests/participants.test.mjs#L8) | 반환: `({ memberId, name, profileImage: null })` |
| **roster** `members =>`<br>[frontend/tests/participants.test.mjs:9](../../frontend/tests/participants.test.mjs#L9) | 반환: `({ roomId: 3, members })` |
| **flush** `async () =>`<br>[frontend/tests/participants.test.mjs:10](../../frontend/tests/participants.test.mjs#L10) | 호출 대상: `Promise.resolve` |
| **message** `(id, senderId = 'a', content = ˋmessage ${id}ˋ) =>`<br>[frontend/tests/participants.test.mjs:11](../../frontend/tests/participants.test.mjs#L11) | 반환: `({ id, roomId: 3, senderId, senderName: 'sender', content, createdAt: '2026-10-27T00:00:00Z' })` |
| **callback@13:109** `async () =>`<br>[frontend/tests/participants.test.mjs:13](../../frontend/tests/participants.test.mjs#L13) | 호출 대상: `createChatBubbles`, `createChatHistory`, `createChat`, `flush`, `history.load`, `assert.equal`, `chat.send`, `receive`, `JSON.stringify`, `message`, `bubbleState.get`, `chat.disconnect`, `bubbles.clear`, `bubbles.dispose`, `history.dispose` |
| **callback@15:40** `state =>`<br>[frontend/tests/participants.test.mjs:15](../../frontend/tests/participants.test.mjs#L15) | 값 변경: `bubbleState = state` |
| **callback@16:40** `state =>`<br>[frontend/tests/participants.test.mjs:16](../../frontend/tests/participants.test.mjs#L16) | 값 변경: `historyState = state` |
| **callback@16:76** `() =>`<br>[frontend/tests/participants.test.mjs:16](../../frontend/tests/participants.test.mjs#L16) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@16:97** `async () =>`<br>[frontend/tests/participants.test.mjs:16](../../frontend/tests/participants.test.mjs#L16) | 호출 대상: `message`<br>분기 조건: `loads === 1`<br>반환: `loads === 1 ? { messages: [message(10)], hasNext: true, nextCursor: 10 } : { messages: [message(9)], hasNext: false, nextCursor: null }` |
| **configure** `configure(config)`<br>[frontend/tests/participants.test.mjs:22](../../frontend/tests/participants.test.mjs#L22) | 값 변경: `this.config = config` |
| **activate** `activate()`<br>[frontend/tests/participants.test.mjs:23](../../frontend/tests/participants.test.mjs#L23) | 호출 대상: `this.config.onConnect`<br>값 변경: `this.connected = true` |
| **subscribe** `subscribe(destination, callback)`<br>[frontend/tests/participants.test.mjs:24](../../frontend/tests/participants.test.mjs#L24) | 호출 대상: `assert.equal`<br>값 변경: `receive = callback`<br>반환: `{ unsubscribe() {} }` |
| **unsubscribe** `unsubscribe()`<br>[frontend/tests/participants.test.mjs:24](../../frontend/tests/participants.test.mjs#L24) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **publish** `publish()`<br>[frontend/tests/participants.test.mjs:25](../../frontend/tests/participants.test.mjs#L25) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **deactivate** `async deactivate()`<br>[frontend/tests/participants.test.mjs:26](../../frontend/tests/participants.test.mjs#L26) | 값 변경: `this.connected = false` |
| **message** `m =>`<br>[frontend/tests/participants.test.mjs:28](../../frontend/tests/participants.test.mjs#L28) | 호출 대상: `history.receive`, `bubbles.receive` |
| **status** `status()`<br>[frontend/tests/participants.test.mjs:28](../../frontend/tests/participants.test.mjs#L28) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **makeClient** `() =>`<br>[frontend/tests/participants.test.mjs:29](../../frontend/tests/participants.test.mjs#L29) | 반환: `client` |
| **authorize** `async () =>`<br>[frontend/tests/participants.test.mjs:29](../../frontend/tests/participants.test.mjs#L29) | 반환: `true` |
| **callback@45:86** `async t =>`<br>[frontend/tests/participants.test.mjs:45](../../frontend/tests/participants.test.mjs#L45) | 호출 대상: `roster`, `profile`, `assert.deepEqual`, `parseRoster`, `assert.throws`, `t.mock.method`, `getRoomMembers` |
| **callback@49:19** `() =>`<br>[frontend/tests/participants.test.mjs:49](../../frontend/tests/participants.test.mjs#L49) | 호출 대상: `parseRoster`<br>반환: `parseRoster(bad, 3)` |
| **callback@52:38** `async (url, init) =>`<br>[frontend/tests/participants.test.mjs:52](../../frontend/tests/participants.test.mjs#L52) | 호출 대상: `assert.equal`, `Response.json`<br>반환: `Response.json(value)` |
| **callback@60:109** `() =>`<br>[frontend/tests/participants.test.mjs:60](../../frontend/tests/participants.test.mjs#L60) | 호출 대상: `[profile('me', 'Z'), profile('owner', 'Y'), profile('a', '가'), profile('b', '나'), profile('offline')].map`, `profile`, `onlineParticipants`, `assert.deepEqual`, `cards.map`, `assert.equal`, `Array.from`, `all.map` |
| **callback@61:133** `m =>`<br>[frontend/tests/participants.test.mjs:61](../../frontend/tests/participants.test.mjs#L61) | 반환: `[m.memberId, m]` |
| **callback@63:30** `c =>`<br>[frontend/tests/participants.test.mjs:63](../../frontend/tests/participants.test.mjs#L63) | 반환: `c.memberId` |
| **callback@67:47** `(_, i) =>`<br>[frontend/tests/participants.test.mjs:67](../../frontend/tests/participants.test.mjs#L67) | 호출 대상: `profile`, `String`<br>반환: `profile(String(i))` |
| **callback@68:45** `m =>`<br>[frontend/tests/participants.test.mjs:68](../../frontend/tests/participants.test.mjs#L68) | 반환: `m.memberId` |
| **callback@68:79** `m =>`<br>[frontend/tests/participants.test.mjs:68](../../frontend/tests/participants.test.mjs#L68) | 반환: `[m.memberId, m]` |
| **callback@72:99** `async t =>`<br>[frontend/tests/participants.test.mjs:72](../../frontend/tests/participants.test.mjs#L72) | 호출 대상: `t.mock.timers.enable`, `createRoomRoster`, `controller.start`, `controller.online`, `assert.equal`, `resolve`, `roster`, `profile`, `flush`, `t.mock.timers.tick`, `state.members.get`, `controller.dispose` |
| **callback@75:42** `s =>`<br>[frontend/tests/participants.test.mjs:75](../../frontend/tests/participants.test.mjs#L75) | 값 변경: `state = s` |
| **callback@75:63** `() =>`<br>[frontend/tests/participants.test.mjs:75](../../frontend/tests/participants.test.mjs#L75) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@75:84** `() =>`<br>[frontend/tests/participants.test.mjs:75](../../frontend/tests/participants.test.mjs#L75) | 반환: `new Promise(r => { resolve = r; })` |
| **callback@75:120** `r =>`<br>[frontend/tests/participants.test.mjs:75](../../frontend/tests/participants.test.mjs#L75) | 값 변경: `resolve = r` |
| **callback@90:93** `async t =>`<br>[frontend/tests/participants.test.mjs:90](../../frontend/tests/participants.test.mjs#L90) | 호출 대상: `t.mock.timers.enable`, `createRoomRoster`, `controller.start`, `flush`, `controller.online`, `t.mock.timers.tick`, `assert.equal`, `controller.dispose` |
| **callback@93:42** `() =>`<br>[frontend/tests/participants.test.mjs:93](../../frontend/tests/participants.test.mjs#L93) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **callback@93:52** `() =>`<br>[frontend/tests/participants.test.mjs:93](../../frontend/tests/participants.test.mjs#L93) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@93:73** `async () =>`<br>[frontend/tests/participants.test.mjs:93](../../frontend/tests/participants.test.mjs#L93) | 호출 대상: `roster`<br>반환: `roster([])` |
| **callback@103:91** `async t =>`<br>[frontend/tests/participants.test.mjs:103](../../frontend/tests/participants.test.mjs#L103) | 호출 대상: `t.mock.method`, `assert.rejects`, `getRoomMembers`, `assert.equal`, `fetch.mock.callCount`, `createChatBubbles`, `bubbles.receive`, `message`, `bubbles.dispose` |
| **callback@104:52** `() =>`<br>[frontend/tests/participants.test.mjs:104](../../frontend/tests/participants.test.mjs#L104) | 호출 대상: `assert.fail`<br>반환: `assert.fail('must not request')` |
| **callback@108:40** `() =>`<br>[frontend/tests/participants.test.mjs:108](../../frontend/tests/participants.test.mjs#L108) | 반환: `changes++` |
| **callback@113:115** `async () =>`<br>[frontend/tests/participants.test.mjs:113](../../frontend/tests/participants.test.mjs#L113) | 호출 대상: `createRoomRoster`, `controller.start`, `flush`, `controller.online`, `controller.refresh`, `assert.equal`, `assert.ok`, `[401, 403, 409].includes`, `controller.dispose`, `resolve`, `roster`, `profile`<br>분기 조건: `[401, 403, 409].includes(status)` |
| **callback@116:44** `s =>`<br>[frontend/tests/participants.test.mjs:116](../../frontend/tests/participants.test.mjs#L116) | 값 변경: `state = s` |
| **callback@116:65** `() =>`<br>[frontend/tests/participants.test.mjs:116](../../frontend/tests/participants.test.mjs#L116) | 반환: `denied++` |
| **callback@116:81** `async () =>`<br>[frontend/tests/participants.test.mjs:116](../../frontend/tests/participants.test.mjs#L116) | 분기 조건: `status === 409`<br>예외: `new ApiError(status, status === 409 ? 'ROOM_NOT_ACTIVE' : '', 'detail')` |
| **callback@122:42** `s =>`<br>[frontend/tests/participants.test.mjs:122](../../frontend/tests/participants.test.mjs#L122) | 값 변경: `state = s` |
| **callback@122:63** `() =>`<br>[frontend/tests/participants.test.mjs:122](../../frontend/tests/participants.test.mjs#L122) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@122:84** `(_, s) =>`<br>[frontend/tests/participants.test.mjs:122](../../frontend/tests/participants.test.mjs#L122) | 값 변경: `signal = s`<br>반환: `new Promise(r => { resolve = r; })` |
| **callback@122:127** `r =>`<br>[frontend/tests/participants.test.mjs:122](../../frontend/tests/participants.test.mjs#L122) | 값 변경: `resolve = r` |
| **callback@127:103** `t =>`<br>[frontend/tests/participants.test.mjs:127](../../frontend/tests/participants.test.mjs#L127) | 호출 대상: `t.mock.timers.enable`, `createChatBubbles`, `controller.receive`, `message`, `t.mock.timers.tick`, `assert.equal`, `state.get`, `state.has`, `controller.dispose` |
| **callback@130:43** `s =>`<br>[frontend/tests/participants.test.mjs:130](../../frontend/tests/participants.test.mjs#L130) | 값 변경: `state = s` |
| **callback@141:107** `t =>`<br>[frontend/tests/participants.test.mjs:141](../../frontend/tests/participants.test.mjs#L141) | 호출 대상: `t.mock.timers.enable`, `createChatBubbles`, `controller.receive`, `message`, `assert.equal`, `String`, `controller.clear`, `controller.dispose`, `t.mock.timers.tick`, `next.receive`, `next.dispose` |
| **callback@144:43** `s =>`<br>[frontend/tests/participants.test.mjs:144](../../frontend/tests/participants.test.mjs#L144) | 값 변경: `state = s` |
| **callback@151:37** `s =>`<br>[frontend/tests/participants.test.mjs:151](../../frontend/tests/participants.test.mjs#L151) | 값 변경: `state = s` |

### room-policy-preview.mjs

소스: [frontend/tests/room-policy-preview.mjs](../../frontend/tests/room-policy-preview.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **callback@12:29** `id =>`<br>[frontend/tests/room-policy-preview.mjs:12](../../frontend/tests/room-policy-preview.mjs#L12) | 분기 조건: `id === 1`<br>반환: `({ id, ownerId: 'other-owner', name: ˋ테스트 방 ${id}ˋ, description: '회원당 한 방 정책 검증', memberCount: id === 1 ? 2 : 1, capacity: 5, status: 'ACTIVE', createdAt: '2026-10-16T01:00:00Z' })` |
| **playbackView** `() =>`<br>[frontend/tests/room-policy-preview.mjs:17](../../frontend/tests/room-policy-preview.mjs#L17) | 호출 대상: `Math.max`, `Date.now`, `Date.parse`, `new Date().toISOString`<br>분기 조건: `playback.status==='PLAYING'`<br>반환: `({...playback, currentPositionMs:playback.basePositionMs + (playback.status==='PLAYING'?Math.max(0,Date.now()-Date.parse(playback.anchorAt)):0),serverTime:new Date().toISOString()})` |
| **playbackEvent** `() =>`<br>[frontend/tests/room-policy-preview.mjs:18](../../frontend/tests/room-policy-preview.mjs#L18) | 호출 대상: `chatFixture.publishRoomEvent`<br>반환: `chatFixture.publishRoomEvent('playback',{roomId:1,type:'PLAYBACK_CHANGED',revision:playback.revision})` |
| **stopPlaybackFixture** `function stopPlaybackFixture()`<br>[frontend/tests/room-policy-preview.mjs:19](../../frontend/tests/room-policy-preview.mjs#L19) | 호출 대상: `playbackEvent`<br>분기 조건: `playback.status==='STOPPED'`<br>값 변경: `playback={...playback,status:'STOPPED',videoId:null,basePositionMs:0,anchorAt:null,revision:playback.revision+1}` |
| **studyMember** `function studyMember()`<br>[frontend/tests/room-policy-preview.mjs:28](../../frontend/tests/room-policy-preview.mjs#L28) | 분기 조건: `idle`<br>반환: `{ memberId, sessionId: idle ? null : session.id, status: idle ? 'IDLE' : session.status, accumulatedSeconds: idle ? 0 : session.accumulatedSeconds, lastResumedAt: idle ? null : session.lastResumedAt }` |
| **json** `function json(res, data, status = 200)`<br>[frontend/tests/room-policy-preview.mjs:33](../../frontend/tests/room-policy-preview.mjs#L33) | 호출 대상: `res.writeHead`, `res.end`, `JSON.stringify` |
| **callback@36:29** `async (req, res) =>`<br>[frontend/tests/room-policy-preview.mjs:36](../../frontend/tests/room-policy-preview.mjs#L36) | 호출 대상: `socket.close`, `res.writeHead`, `res.end`, `json`, `path.startsWith`, `/^\/api\/study-rooms(?:\/\d+)?$/.test`, `/\/(presence\|study-status\|chat-messages)$/.test`, `roomRows.filter`, `conflict`, `JSON.parse`, `roomRows.push`, `path.match`, `Number`, `roomRows.find`, `Object.assign`, `chatFixture.disconnectUnauthorized`, `path.split('/').pop`, `path.split`, `Array.from`, `dailyStudyTimes.at`, `dailyStudyTimes.reduce`, `new Date().toISOString`, `chatFixture.publishStudyStatus`, `studyMember`, `/^\/api\/study-sessions\/1\/(pause\|resume\|finish)$/.test`, `/^\/api\/study-rooms\/\d+\/presence$/.test`, `chatFixture.presence`, `/^\/api\/study-rooms\/\d+\/study-status$/.test`, `/^\/api\/study-rooms\/\d+\/chat-messages$/.test`, `/^\/api\/study-rooms\/1\/playback(?:\/\|$)/.test`, `playbackView`, `path.split('/').at`, `/^\d+$/.test`, `Number.isSafeInteger`, `['play','seek'].includes`, `stopPlaybackFixture`, `playlistItems.find`, `playbackEvent`, `/^\/api\/study-rooms\/1\/(playlist\|watch-settings)/.test`, `view`, `path.endsWith`, `chatFixture.publishRoomEvent`, `Array.isArray`, `body.itemIds.some`, `body.itemIds.map`, `publish`, `u.pathname.slice`, `u.searchParams.get`, `/^[A-Za-z0-9_-]{11}$/.test`, `playlistItems.some`, `playlistItems.push`, `playlistItems.filter(i=>i.id!==id).map`, `playlistItems.filter`, `resolve`, `file.startsWith`, `readFile`, `extname`<br>분기 조건: `path === "/api/logout" && req.method === "POST"`; `path === "/api/me" && !authenticated`; `path.startsWith("/api/") && path !== "/api/me" && !(req.method === "GET" && /^\/api\/study-rooms(?:\/\d+)?$/.test(path)) && !authenticated`; `process.env.PREVIEW_OPTIONAL === "off" && /\/(presence\|study-status\|chat-messages)$/.test(path)`; `path === '/api/study-rooms/members/me'`; `path === '/api/study-rooms' && req.method === 'GET'`; `path === '/api/study-rooms' && req.method === 'POST'`; `membership`; `match`; `!room`; `req.method === 'GET'`; `req.method === 'PATCH'`; `match[2] === '/join'`; `membership === id`; `req.method === 'DELETE'`; `session && session.status !== 'COMPLETED'`; `match[2] === '/members/me'`; `room.ownerId === memberId`; `membership !== id`; `room.ownerId !== memberId`; `room.memberCount > 1`; `path === '/api/me'`; `path === '/api/study-sessions/me/active'`; `path === '/api/study-sessions/me'`; `path.startsWith('/api/study-sessions/statistics/')`; `range === 'today'`; `range === 'week'`; `req.method === 'POST' && path === '/api/study-sessions'`; `req.method === 'POST' && session && /^\/api\/study-sessions\/1\/(pause\|resume\|finish)$/.test(path)`; `action === 'finish'`; `action === 'pause'`; `action === 'resume'`; `/^\/api\/study-rooms\/\d+\/presence$/.test(path)`; `Number(path.split("/")[3]) !== membership`; `/^\/api\/study-rooms\/\d+\/study-status$/.test(path)`; `/^\/api\/study-rooms\/\d+\/chat-messages$/.test(path)`; `process.env.PREVIEW_PLAYLIST && /^\/api\/study-rooms\/1\/playback(?:\/\|$)/.test(path)`; `membership!==1`; `req.method==='GET'`; `roomRows[0].ownerId!==memberId \|\| !watchEnabled`; `raw`; `typeof revision!=='string'\|\|!/^\d+$/.test(revision)\|\|!Number.isSafeInteger(Number(revision))`; `Number(revision)!==playback.revision`; `['play','seek'].includes(action)&&(!Number.isSafeInteger(body.positionMs)\|\|body.positionMs<0)`; `action==='stop'`; `action==='play'`; `!item`; `action==='pause'&&playback.status==='PLAYING'`; `action==='resume'&&playback.status==='PAUSED'`; `action==='seek'&&playback.status!=='STOPPED'`; `playback.status==='PLAYING'`; `process.env.PREVIEW_PLAYLIST && path === '/api/study-rooms/1/members'`; `process.env.PREVIEW_PLAYLIST && /^\/api\/study-rooms\/1\/(playlist\|watch-settings)/.test(path)`; `membership !== 1`; `text`; `path.endsWith('watch-settings')`; `!owner`; `!watchEnabled`; `path.endsWith('/order')`; `!Array.isArray(body.itemIds) \|\| body.itemIds.length !== playlistItems.length \|\| new Set(body.itemIds).size !== playlistItems.length \|\| body.itemIds.some(id=>!playlistItems.some(i=>i.id===id))`; `req.method === 'POST'`; `u.hostname==='youtu.be'`; `!/^[A-Za-z0-9_-]{11}$/.test(videoId ?? '')`; `playlistItems.some(i=>i.videoId===videoId)`; `!owner && item.addedBy!==memberId`; `item.videoId===playback.videoId`; `path.startsWith('/api/')`; `path.startsWith('/assets/')`; `!file.startsWith(root + sep)`; `extname(file) === '.js'`; `extname(file) === '.css'`<br>값 변경: `authenticated = false`; `body += chunk`; `membership = 3`; `membership = id`; `room.status = 'CLOSED'`; `membership = null`; `session = { id: 1, roomId: membership, memberId, status: 'STUDYING', startedAt: new Date().toISOString(), lastResumedAt: new Date().toISOString(), endedAt: null, accumulatedSeconds: 0, currentStudySeconds: 0 }`; `savedSeconds = action === 'finish' ? 360 : 120`; `session = { ...session, status: action === 'pause' ? 'PAUSED' : action === 'resume' ? 'STUDYING' : 'COMPLETED', currentStudySeconds: savedSeconds, accumulatedSeconds: savedSeconds, lastResumedAt: action === 'resume' ? new Date().toISOString() : null }`; `raw+=chunk`; `playback={...playback,status:'PLAYING',videoId:item.videoId,basePositionMs:body.positionMs,anchorAt:new Date().toISOString()}`; `playback={...playback,status:'PAUSED',basePositionMs:playbackView().currentPositionMs,anchorAt:null}`; `playback={...playback,status:'PLAYING',anchorAt:new Date().toISOString()}`; `playback={...playback,basePositionMs:body.positionMs,anchorAt:playback.status==='PLAYING'?new Date().toISOString():null}`; `text += chunk`; `watchEnabled=body.enabled`; `playlistItems=body.itemIds.map((id,sortOrder)=>({...playlistItems.find(i=>i.id===id),sortOrder}))`; `videoId=u.hostname==='youtu.be'?u.pathname.slice(1):u.searchParams.get('v')`; `playlistItems=playlistItems.filter(i=>i.id!==id).map((i,sortOrder)=>({...i,sortOrder}))`<br>반환: `res.end()`; `json(res, { detail: "Login required" }, 401)`; `json(res, { detail: "Not implemented" }, 404)`; `json(res, { roomId: membership })`; `json(res, { content: roomRows.filter(r => r.status === 'ACTIVE'), page: { number: 0, totalPages: 1, totalElements: roomRows.filter(r => r.status === 'ACTIVE').length } })`; `conflict('ROOM_ALREADY_IN_ANOTHER_ROOM')`; `json(res, room, 201)`; `json(res, { title: 'ROOM_NOT_FOUND' }, 404)`; `json(res, room)`; `conflict('ROOM_ALREADY_JOINED')`; `conflict('ACTIVE_SESSION_EXISTS')`; `conflict('ROOM_OWNER_CANNOT_LEAVE')`; `conflict('ROOM_NOT_JOINED')`; `json(res, { title: 'ROOM_OWNER_ONLY' }, 403)`; `conflict('ROOM_HAS_MEMBERS')`; `json(res, { id: memberId, name: '통계 화면 테스트' })`; `session && session.status !== 'COMPLETED' ? json(res, session) : json(res, { title: 'SESSION_NOT_FOUND' }, 404)`; `json(res, { content: [], page: { number: 0, totalPages: 0, totalElements: 0 } })`; `json(res, { startDate: dailyStudyTimes[0].date, endDate: dailyStudyTimes.at(-1).date, totalStudySeconds: dailyStudyTimes.reduce((sum, d) => sum + d.studySeconds, 0), dailyStudyTimes })`; `json(res, session, 201)`; `json(res, session)`; `json(res, { detail: "Not a member" }, 403)`; `json(res, chatFixture.presence())`; `json(res, { roomId: membership, serverTime: new Date().toISOString(), members: [studyMember(), { memberId: 'offline-member', sessionId: 99, status: 'PAUSED', accumulatedSeconds: 300, lastResumedAt: null }] })`; `json(res, { messages: [], hasNext: false, nextCursor: null })`; `json(res,{detail:'Not a member'},403)`; `json(res,playbackView())`; `json(res,{detail:'Owner and watch ON required'},403)`; `json(res,{detail:'Invalid revision'},400)`; `json(res,{detail:'Stale playback command'},409)`; `json(res,{detail:'Invalid position'},400)`; `json(res,{detail:'Missing item'},404)`; `json(res,{detail:'Invalid transition'},409)`; `json(res, { roomId: 1, members: [{ memberId, name: '테스트 회원', profileImage: null }] })`; `json(res, {detail:'Not a member'},403)`; `json(res,view())`; `json(res,{detail:'Owner only'},403)`; `json(res,{roomId:1,watchEnabled})`; `json(res,{detail:'Order conflict'},400)`; `json(res,{detail:'Watch disabled'},403)`; `json(res,{detail:'Invalid URL'},400)`; `json(res,{detail:'Duplicate video'},409)`; `json(res,item,201)`; `json(res,{detail:'Forbidden'},403)`; `json(res, { detail: 'Preview fixture does not implement this API.' }, 404)` |
| **conflict** `code =>`<br>[frontend/tests/room-policy-preview.mjs:44](../../frontend/tests/room-policy-preview.mjs#L44) | 호출 대상: `json`<br>반환: `json(res, { title: code, detail: code }, 409)` |
| **callback@45:104** `r =>`<br>[frontend/tests/room-policy-preview.mjs:45](../../frontend/tests/room-policy-preview.mjs#L45) | 반환: `r.status === 'ACTIVE'` |
| **callback@45:198** `r =>`<br>[frontend/tests/room-policy-preview.mjs:45](../../frontend/tests/room-policy-preview.mjs#L45) | 반환: `r.status === 'ACTIVE'` |
| **callback@55:61** `r =>`<br>[frontend/tests/room-policy-preview.mjs:55](../../frontend/tests/room-policy-preview.mjs#L55) | 반환: `r.id === id` |
| **callback@84:59** `(_, i) =>`<br>[frontend/tests/room-policy-preview.mjs:84](../../frontend/tests/room-policy-preview.mjs#L84) | 호출 대상: `String(day).padStart`, `String`<br>분기 조건: `day === 16`; `day === 14`<br>반환: `{ date: ˋ2026-10-${String(day).padStart(2, '0')}ˋ, studySeconds: day === 16 ? savedSeconds : day === 14 ? 3600 : 0 }` |
| **callback@88:140** `(sum, d) =>`<br>[frontend/tests/room-policy-preview.mjs:88](../../frontend/tests/room-policy-preview.mjs#L88) | 반환: `sum + d.studySeconds` |
| **callback@125:37** `i=>`<br>[frontend/tests/room-policy-preview.mjs:125](../../frontend/tests/room-policy-preview.mjs#L125) | 반환: `i.id===body.itemId` |
| **view** `() =>`<br>[frontend/tests/room-policy-preview.mjs:136](../../frontend/tests/room-policy-preview.mjs#L136) | 반환: `({roomId:1,watchEnabled,items:playlistItems})` |
| **publish** `() =>`<br>[frontend/tests/room-policy-preview.mjs:141](../../frontend/tests/room-policy-preview.mjs#L141) | 호출 대상: `chatFixture.publishRoomEvent`<br>반환: `chatFixture.publishRoomEvent('playlist',{roomId:1,type:'PLAYLIST_CHANGED'})` |
| **callback@150:164** `id=>`<br>[frontend/tests/room-policy-preview.mjs:150](../../frontend/tests/room-policy-preview.mjs#L150) | 호출 대상: `playlistItems.some`<br>반환: `!playlistItems.some(i=>i.id===id)` |
| **callback@150:188** `i=>`<br>[frontend/tests/room-policy-preview.mjs:150](../../frontend/tests/room-policy-preview.mjs#L150) | 반환: `i.id===id` |
| **callback@151:38** `(id,sortOrder)=>`<br>[frontend/tests/room-policy-preview.mjs:151](../../frontend/tests/room-policy-preview.mjs#L151) | 호출 대상: `playlistItems.find`<br>반환: `({...playlistItems.find(i=>i.id===id),sortOrder})` |
| **callback@151:78** `i=>`<br>[frontend/tests/room-policy-preview.mjs:151](../../frontend/tests/room-policy-preview.mjs#L151) | 반환: `i.id===id` |
| **callback@157:30** `i=>`<br>[frontend/tests/room-policy-preview.mjs:157](../../frontend/tests/room-policy-preview.mjs#L157) | 반환: `i.videoId===videoId` |
| **callback@161:75** `i=>`<br>[frontend/tests/room-policy-preview.mjs:161](../../frontend/tests/room-policy-preview.mjs#L161) | 반환: `i.id===id` |
| **callback@165:40** `i=>`<br>[frontend/tests/room-policy-preview.mjs:165](../../frontend/tests/room-policy-preview.mjs#L165) | 반환: `i.id!==id` |
| **callback@165:58** `(i,sortOrder)=>`<br>[frontend/tests/room-policy-preview.mjs:165](../../frontend/tests/room-policy-preview.mjs#L165) | 반환: `({...i,sortOrder})` |
| **callback@174:66** `() =>`<br>[frontend/tests/room-policy-preview.mjs:174](../../frontend/tests/room-policy-preview.mjs#L174) | 호출 대상: `console.log`<br>반환: `console.log(ˋFixture UI: http://127.0.0.1:${process.env.PREVIEW_PORT ?? 4175}/study-rooms/1ˋ)` |
| **callback@179:47** `() =>`<br>[frontend/tests/room-policy-preview.mjs:179](../../frontend/tests/room-policy-preview.mjs#L179) | 반환: `membership` |

### room-uiux-browser.mjs

소스: [frontend/tests/room-uiux-browser.mjs](../../frontend/tests/room-uiux-browser.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **serve** `async function serve(port, root)`<br>[frontend/tests/room-uiux-browser.mjs:16](../../frontend/tests/room-uiux-browser.mjs#L16) | 호출 대상: `spawn`, `resolve`, `String`, `servers.push` |
| **callback@21:21** `(resolveReady, reject) =>`<br>[frontend/tests/room-uiux-browser.mjs:21](../../frontend/tests/room-uiux-browser.mjs#L21) | 호출 대상: `setTimeout`, `child.stdout.on`, `child.on`, `child.stderr.on` |
| **callback@22:32** `() =>`<br>[frontend/tests/room-uiux-browser.mjs:22](../../frontend/tests/room-uiux-browser.mjs#L22) | 호출 대상: `reject`<br>반환: `reject(new Error('Fixture startup timeout'))` |
| **callback@23:29** `bytes =>`<br>[frontend/tests/room-uiux-browser.mjs:23](../../frontend/tests/room-uiux-browser.mjs#L23) | 호출 대상: `bytes.toString().includes`, `bytes.toString`, `clearTimeout`, `resolveReady`<br>분기 조건: `bytes.toString().includes('Fixture UI:')` |
| **callback@25:29** `bytes =>`<br>[frontend/tests/room-uiux-browser.mjs:25](../../frontend/tests/room-uiux-browser.mjs#L25) | 호출 대상: `process.stderr.write`<br>반환: `process.stderr.write(bytes)` |
| **scenario** `async function scenario(port, version, role, width, mode = 'playing', actions = false)`<br>[frontend/tests/room-uiux-browser.mjs:28](../../frontend/tests/room-uiux-browser.mjs#L28) | 호출 대상: `browser.newContext`, `context.newPage`, `page.on`, `page.addInitScript`, `page.route`, `['dQw4w9WgXcQ', 'abcdefghijk', 'aqz-KE-bpKQ'].map`, `['paused', 'off'].includes`, `['empty', 'off'].includes`, `new Date().toISOString`, `page.goto`, `page.getByText('● 연결됨', { exact: true }).waitFor`, `page.getByText`, `page.getByRole`, `queue.locator('li').first().waitFor`, `queue.locator('li').first`, `queue.locator`, `assert.equal`, `player.getByRole('group', { name: '방장 자동재생 제어' }).count`, `player.getByRole`, `queue.getByRole('button', { name: /이동/ }).count`, `queue.getByRole`, `queue.getByRole('button', { name: '삭제', exact: true }).count`, `queue.locator('li').first().getByRole('button', { name: '삭제', exact: true }).count`, `queue.locator('li').first().getByRole`, `page.getByRole('heading', { name: '현재 영상', exact: true }).waitFor`, `player.getByText(/서버 확인 시각\|등록된 영상은 서버가 FIFO/).count`, `player.getByText`, `page.locator('body').evaluate`, `page.locator`, `queue.getByRole('button', { name: '신청', exact: true }).isDisabled`, `player.getByText('방장 부재', { exact: true }).waitFor`, `player.getByText('신청 대기 중', { exact: true }).waitFor`, `player.getByRole('button', { name: '자동재생 시작', exact: true }).count`, `page.screenshot`, `resolve`, `player.screenshot`, `queue.getByRole('button', { name: 'aqz-KE-bpKQ 위로 이동', exact: true }).click`, `queue.locator('li').nth(1).getByRole('link', { name: /aqz-KE-bpKQ/ }).waitFor`, `queue.locator('li').nth(1).getByRole`, `queue.locator('li').nth`, `assert.deepEqual`, `items.map`, `player.getByRole('button', { name: '자동재생 중지', exact: true }).click`, `player.getByRole('button', { name: '이어서 재생', exact: true }).click`, `player.getByRole('button', { name: '건너뛰기', exact: true }).click`, `requests.map`, `player.getByRole('alert').filter({ hasText: /revision\|변경/ }).waitFor`, `player.getByRole('alert').filter`, `page.waitForTimeout`, `queue.getByRole('button', { name: '삭제', exact: true }).first`, `remove.click`, `page.getByRole('dialog').getByRole('button', { name: '취소', exact: true }).click`, `page.getByRole('dialog').getByRole`, `remove.evaluate`, `page.getByRole('dialog').getByRole('button', { name: '삭제', exact: true }).click`, `page.getByRole('dialog').waitFor`, `queue.getByRole('textbox', { name: 'YouTube 영상 URL' }).fill`, `queue.getByRole('button', { name: '신청', exact: true }).click`, `queue.getByRole('link', { name: /abcdefghijk/ }).waitFor`, `help.focus`, `page.keyboard.press`, `help.evaluate`, `page.getByRole('textbox', { name: '메시지', exact: true }).fill`, `page.getByRole('button', { name: '전송', exact: true }).click`, `page.getByRole('log').getByText('UI 회귀 확인', { exact: true }).waitFor`, `page.getByRole('log').getByText`, `page.getByRole('button', { name: '채팅 접기', exact: true }).click`, `page.evaluate`, `page.getByText('연결이 끊겼어요. 채팅을 열어 다시 연결해 주세요.', { exact: true }).waitFor`, `results.push`, `writeFile`, `page.locator('body').innerText`, `context.close`<br>분기 조건: `mode === 'paused'`; `['empty', 'off'].includes(mode)`; `mode === 'empty'`; `role === 'member'`; `mode === 'playing'`; `mode === 'playing' \|\| mode === 'paused'`; `version === 'after'`; `mode === 'off'`; `width === 1440`; `actions`<br>값 변경: `items = []`; `conflict = true`<br>예외: `error` |
| **callback@32:24** `error =>`<br>[frontend/tests/room-uiux-browser.mjs:32](../../frontend/tests/room-uiux-browser.mjs#L32) | 호출 대상: `errors.push`<br>반환: `errors.push(error.message)` |
| **callback@33:28** `() =>`<br>[frontend/tests/room-uiux-browser.mjs:33](../../frontend/tests/room-uiux-browser.mjs#L33) | 값 변경: `window.__qaSockets = []`; `window.WebSocket = class extends NativeSocket { constructor(...args) { super(...args); window.__qaSockets.push(this); } }`; `window.YT = { Player: class { constructor(host, options) { this.position = 0; this.state = 2; host.textContent = 'YouTube 플레이어 · UI 검증용'; host.style.cssText = 'display:grid;place-items:center;min-height:240px;height:100%;color:#d6e5dd;background:#15251f;font:14px sans-serif'; setTimeout(() => options.events.onReady({ target: this }), 0); } setVolume() {} …` |
| **callback@36:53** `constructor(...args)`<br>[frontend/tests/room-uiux-browser.mjs:36](../../frontend/tests/room-uiux-browser.mjs#L36) | 호출 대상: `super`, `window.__qaSockets.push` |
| **callback@38:7** `constructor(host, options)`<br>[frontend/tests/room-uiux-browser.mjs:38](../../frontend/tests/room-uiux-browser.mjs#L38) | 호출 대상: `setTimeout`<br>값 변경: `this.position = 0`; `this.state = 2`; `host.textContent = 'YouTube 플레이어 · UI 검증용'`; `host.style.cssText = 'display:grid;place-items:center;min-height:240px;height:100%;color:#d6e5dd;background:#15251f;font:14px sans-serif'` |
| **callback@42:20** `() =>`<br>[frontend/tests/room-uiux-browser.mjs:42](../../frontend/tests/room-uiux-browser.mjs#L42) | 호출 대상: `options.events.onReady`<br>반환: `options.events.onReady({ target: this })` |
| **setVolume** `setVolume()`<br>[frontend/tests/room-uiux-browser.mjs:44](../../frontend/tests/room-uiux-browser.mjs#L44) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **mute** `mute()`<br>[frontend/tests/room-uiux-browser.mjs:44](../../frontend/tests/room-uiux-browser.mjs#L44) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **unMute** `unMute()`<br>[frontend/tests/room-uiux-browser.mjs:44](../../frontend/tests/room-uiux-browser.mjs#L44) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **destroy** `destroy()`<br>[frontend/tests/room-uiux-browser.mjs:44](../../frontend/tests/room-uiux-browser.mjs#L44) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **loadVideoById** `loadVideoById(value)`<br>[frontend/tests/room-uiux-browser.mjs:45](../../frontend/tests/room-uiux-browser.mjs#L45) | 값 변경: `this.position = value.startSeconds`; `this.state = 1` |
| **cueVideoById** `cueVideoById(value)`<br>[frontend/tests/room-uiux-browser.mjs:46](../../frontend/tests/room-uiux-browser.mjs#L46) | 값 변경: `this.position = value.startSeconds`; `this.state = 2` |
| **playVideo** `playVideo()`<br>[frontend/tests/room-uiux-browser.mjs:47](../../frontend/tests/room-uiux-browser.mjs#L47) | 값 변경: `this.state = 1` |
| **pauseVideo** `pauseVideo()`<br>[frontend/tests/room-uiux-browser.mjs:47](../../frontend/tests/room-uiux-browser.mjs#L47) | 값 변경: `this.state = 2` |
| **stopVideo** `stopVideo()`<br>[frontend/tests/room-uiux-browser.mjs:48](../../frontend/tests/room-uiux-browser.mjs#L48) | 값 변경: `this.state = 0` |
| **seekTo** `seekTo(value)`<br>[frontend/tests/room-uiux-browser.mjs:48](../../frontend/tests/room-uiux-browser.mjs#L48) | 값 변경: `this.position = value` |
| **getCurrentTime** `getCurrentTime()`<br>[frontend/tests/room-uiux-browser.mjs:49](../../frontend/tests/room-uiux-browser.mjs#L49) | 반환: `this.position` |
| **getDuration** `getDuration()`<br>[frontend/tests/room-uiux-browser.mjs:49](../../frontend/tests/room-uiux-browser.mjs#L49) | 반환: `300` |
| **getPlayerState** `getPlayerState()`<br>[frontend/tests/room-uiux-browser.mjs:49](../../frontend/tests/room-uiux-browser.mjs#L49) | 반환: `this.state` |
| **callback@52:36** `route =>`<br>[frontend/tests/room-uiux-browser.mjs:52](../../frontend/tests/room-uiux-browser.mjs#L52) | 호출 대상: `route.abort`<br>반환: `route.abort()` |
| **callback@53:65** `(videoId, index) =>`<br>[frontend/tests/room-uiux-browser.mjs:53](../../frontend/tests/room-uiux-browser.mjs#L53) | 분기 조건: `index === 1`<br>반환: `({ id: index + 1, videoId, sortOrder: index, addedBy: index === 1 ? other : me, createdAt: '2026-11-08T00:00:00Z' })` |
| **callback@59:46** `async route =>`<br>[frontend/tests/room-uiux-browser.mjs:59](../../frontend/tests/room-uiux-browser.mjs#L59) | 호출 대상: `route.request`, `req.url`, `reply`, `path.endsWith`, `path.includes`, `req.method`, `requests.push`, `req.headers`, `assert.equal`, `String`, `path.split('/').at`, `path.split`, `items.filter`, `new Date().toISOString`, `req.postDataJSON`, `new URL(req.postDataJSON().url).searchParams.get`, `Math.max`, `items.map`, `items.push`, `Number`, `assert.notEqual`, `route.fulfill`, `assert.deepEqual`, `[...ids].sort`, `items.map(i => i.id).sort`, `ids.indexOf`, `items.findIndex`, `ids.map`, `route.continue`<br>분기 조건: `path === '/api/study-rooms/1'`; `role === 'owner'`; `path.endsWith('/members')`; `path.includes('/auto-playback')`; `req.method() === 'POST'`; `conflict`; `action === 'stop'`; `action === 'start'`; `action === 'skip'`; `path.endsWith('/playback')`; `auto.status === 'PLAYING'`; `path.endsWith('/watch-settings')`; `path.includes('/playlist')`; `req.method() === 'DELETE'`; `req.method() === 'PATCH'`<br>값 변경: `auto = { ...auto, autoPlaybackEnabled: false, status: 'PAUSED', stopReason: 'MANUAL' }`; `auto = { ...auto, autoPlaybackEnabled: true, status: 'PLAYING', stopReason: 'NONE' }`; `items = items.filter(i => i.id !== auto.playbackItemId)`; `auto = { ...auto, playbackItemId: items[0].id, videoId: items[0].videoId }`; `enabled = req.postDataJSON().enabled`; `items = items.filter(i => i.id !== id)`; `items = ids.map((id, sortOrder) => ({ ...items.find(i => i.id === id), sortOrder }))`<br>반환: `reply({ id: 1, ownerId: role === 'owner' ? me : other, name: '함께 집중하는 스터디룸', description: '오늘도 각자의 목표를 향해 함께 공부해요.', memberCount: 2, capacity: 5, status: 'ACTIVE', visibility: 'PUBLIC', createdAt: '2026-11-08T00:00:00Z' })`; `reply({ roomId: 1, members: [{ memberId: me, name: '나', profileImage: null }, { memberId: other, name: '함께 공부하는 회원', profileImage: null }] })`; `reply({ detail: 'State changed' }, 409)`; `reply({ ...auto, serverTime: new Date().toISOString() })`; `reply({ roomId: 1, status: auto.status, videoId: auto.videoId, revision: auto.revision, basePositionMs: auto.currentPositionMs, currentPositionMs: auto.currentPositionMs, anchorAt: auto.status === 'PLAYING' ? new Date().toISOString() : null, serverTime: new Date().toISOString() })`; `reply({ roomId: 1, watchEnabled: enabled })`; `reply(item, 201)`; `route.fulfill({ status: 204 })`; `reply({ roomId: 1, watchEnabled: enabled, items })`; `route.continue()` |
| **reply** `(body, status = 200) =>`<br>[frontend/tests/room-uiux-browser.mjs:61](../../frontend/tests/room-uiux-browser.mjs#L61) | 호출 대상: `route.fulfill`, `JSON.stringify`<br>반환: `route.fulfill({ status, contentType: 'application/json', body: JSON.stringify(body) })` |
| **callback@73:55** `i =>`<br>[frontend/tests/room-uiux-browser.mjs:73](../../frontend/tests/room-uiux-browser.mjs#L73) | 반환: `i.id !== auto.playbackItemId` |
| **callback@83:77** `item =>`<br>[frontend/tests/room-uiux-browser.mjs:83](../../frontend/tests/room-uiux-browser.mjs#L83) | 반환: `item.sortOrder` |
| **callback@88:30** `i =>`<br>[frontend/tests/room-uiux-browser.mjs:88](../../frontend/tests/room-uiux-browser.mjs#L88) | 반환: `i.id !== id` |
| **callback@92:53** `i =>`<br>[frontend/tests/room-uiux-browser.mjs:92](../../frontend/tests/room-uiux-browser.mjs#L92) | 반환: `i.id` |
| **callback@93:72** `i =>`<br>[frontend/tests/room-uiux-browser.mjs:93](../../frontend/tests/room-uiux-browser.mjs#L93) | 반환: `i.id === auto.playbackItemId` |
| **callback@94:25** `(id, sortOrder) =>`<br>[frontend/tests/room-uiux-browser.mjs:94](../../frontend/tests/room-uiux-browser.mjs#L94) | 호출 대상: `items.find`<br>반환: `({ ...items.find(i => i.id === id), sortOrder })` |
| **callback@94:61** `i =>`<br>[frontend/tests/room-uiux-browser.mjs:94](../../frontend/tests/room-uiux-browser.mjs#L94) | 반환: `i.id === id` |
| **callback@115:56** `el =>`<br>[frontend/tests/room-uiux-browser.mjs:115](../../frontend/tests/room-uiux-browser.mjs#L115) | 반환: `el.scrollWidth > innerWidth` |
| **callback@125:34** `item =>`<br>[frontend/tests/room-uiux-browser.mjs:125](../../frontend/tests/room-uiux-browser.mjs#L125) | 반환: `item.id` |
| **callback@129:37** `r =>`<br>[frontend/tests/room-uiux-browser.mjs:129](../../frontend/tests/room-uiux-browser.mjs#L129) | 호출 대상: `r.path.split('/').at`, `r.path.split`<br>반환: `r.path.split('/').at(-1)` |
| **callback@139:42** `el =>`<br>[frontend/tests/room-uiux-browser.mjs:139](../../frontend/tests/room-uiux-browser.mjs#L139) | 반환: `el === document.activeElement` |
| **callback@143:34** `item =>`<br>[frontend/tests/room-uiux-browser.mjs:143](../../frontend/tests/room-uiux-browser.mjs#L143) | 반환: `item.id` |
| **callback@150:40** `el =>`<br>[frontend/tests/room-uiux-browser.mjs:150](../../frontend/tests/room-uiux-browser.mjs#L150) | 반환: `el.parentElement.open` |
| **callback@155:27** `() =>`<br>[frontend/tests/room-uiux-browser.mjs:155](../../frontend/tests/room-uiux-browser.mjs#L155) | 호출 대상: `window.__qaSockets.forEach`<br>반환: `window.__qaSockets.forEach(socket => socket.close())` |
| **callback@155:60** `socket =>`<br>[frontend/tests/room-uiux-browser.mjs:155](../../frontend/tests/room-uiux-browser.mjs#L155) | 호출 대상: `socket.close`<br>반환: `socket.close()` |

### roomActions.test.mjs

소스: [frontend/tests/roomActions.test.mjs](../../frontend/tests/roomActions.test.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

테스트 시나리오:

- studying and paused sessions block exit before any DELETE
- exit waits for active lookup, requires 204, and never joins another room
- failed preflight never issues exit; failed exit is not retried
- leave and close cannot treat arbitrary 2xx as confirmed 204
- single-room conflict uses verified ProblemDetail title and never auto-moves
- each policy error provides actionable guidance without invented membership

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **callback@6:67** `async t =>`<br>[frontend/tests/roomActions.test.mjs:6](../../frontend/tests/roomActions.test.mjs#L6) | 호출 대상: `t.mock.method`, `assert.rejects`, `exitStudyRoom`, `assert.deepEqual`, `fetch.mock.restore` |
| **callback@9:54** `async url =>`<br>[frontend/tests/roomActions.test.mjs:9](../../frontend/tests/roomActions.test.mjs#L9) | 호출 대상: `calls.push`, `Response.json`<br>반환: `Response.json({ status, roomId: 1 })` |
| **callback@10:53** `err =>`<br>[frontend/tests/roomActions.test.mjs:10](../../frontend/tests/roomActions.test.mjs#L10) | 반환: `err.code === 'ACTIVE_SESSION_EXISTS'` |
| **callback@11:53** `err =>`<br>[frontend/tests/roomActions.test.mjs:11](../../frontend/tests/roomActions.test.mjs#L11) | 반환: `err.code === 'ACTIVE_SESSION_EXISTS'` |
| **callback@16:82** `async t =>`<br>[frontend/tests/roomActions.test.mjs:16](../../frontend/tests/roomActions.test.mjs#L16) | 호출 대상: `t.mock.method`, `exitStudyRoom`, `assert.deepEqual`<br>값 변경: `calls.length = 0` |
| **callback@18:38** `async (url, init) =>`<br>[frontend/tests/roomActions.test.mjs:18](../../frontend/tests/roomActions.test.mjs#L18) | 호출 대상: `calls.push`, `assert.equal`, `url.endsWith`, `Response.json`<br>분기 조건: `url.endsWith('/active')`<br>반환: `Response.json({ title: 'SESSION_NOT_FOUND' }, { status: 404 })`; `new Response(null, { status: 204 })` |
| **callback@29:72** `async t =>`<br>[frontend/tests/roomActions.test.mjs:29](../../frontend/tests/roomActions.test.mjs#L29) | 호출 대상: `t.mock.method`, `assert.rejects`, `exitStudyRoom`, `assert.equal`, `fetch.mock.mockImplementation`<br>값 변경: `calls.length = 0` |
| **callback@31:52** `async url =>`<br>[frontend/tests/roomActions.test.mjs:31](../../frontend/tests/roomActions.test.mjs#L31) | 호출 대상: `calls.push`<br>반환: `new Response(null, { status: 500 })` |
| **callback@35:33** `async url =>`<br>[frontend/tests/roomActions.test.mjs:35](../../frontend/tests/roomActions.test.mjs#L35) | 호출 대상: `calls.push`, `url.endsWith`, `Response.json`<br>분기 조건: `url.endsWith('/active')`<br>반환: `url.endsWith('/active') ? Response.json({ title: 'SESSION_NOT_FOUND' }, { status: 404 }) : Response.json({ title: 'ACTIVE_SESSION_EXISTS' }, { status: 409 })` |
| **callback@39:51** `err =>`<br>[frontend/tests/roomActions.test.mjs:39](../../frontend/tests/roomActions.test.mjs#L39) | 반환: `err.code === 'ACTIVE_SESSION_EXISTS'` |
| **callback@42:69** `async t =>`<br>[frontend/tests/roomActions.test.mjs:42](../../frontend/tests/roomActions.test.mjs#L42) | 호출 대상: `t.mock.method`, `assert.rejects`, `rooms.leave`, `rooms.close` |
| **callback@43:38** `async () =>`<br>[frontend/tests/roomActions.test.mjs:43](../../frontend/tests/roomActions.test.mjs#L43) | 호출 대상: `Response.json`<br>반환: `Response.json({})` |
| **callback@47:85** `async t =>`<br>[frontend/tests/roomActions.test.mjs:47](../../frontend/tests/roomActions.test.mjs#L47) | 호출 대상: `t.mock.method`, `assert.rejects`, `rooms.join`, `rooms.create`, `assert.equal`, `roomActionFeedback`, `assert.match` |
| **callback@49:38** `async () =>`<br>[frontend/tests/roomActions.test.mjs:49](../../frontend/tests/roomActions.test.mjs#L49) | 호출 대상: `Response.json`<br>반환: `Response.json({ title: 'ROOM_ALREADY_IN_ANOTHER_ROOM', detail: '이미 다른 스터디룸에 소속되어 있습니다.' }, { status: 409 })` |
| **callback@50:39** `err =>`<br>[frontend/tests/roomActions.test.mjs:50](../../frontend/tests/roomActions.test.mjs#L50) | 반환: `err.code === 'ROOM_ALREADY_IN_ANOTHER_ROOM'` |
| **callback@51:73** `err =>`<br>[frontend/tests/roomActions.test.mjs:51](../../frontend/tests/roomActions.test.mjs#L51) | 반환: `err.code === 'ROOM_ALREADY_IN_ANOTHER_ROOM'` |
| **callback@56:84** `() =>`<br>[frontend/tests/roomActions.test.mjs:56](../../frontend/tests/roomActions.test.mjs#L56) | 호출 대상: `assert.ok`, `roomActionFeedback`, `assert.equal`, `assert.match` |

### roomAutoPlayback.test.mjs

소스: [frontend/tests/roomAutoPlayback.test.mjs](../../frontend/tests/roomAutoPlayback.test.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

테스트 시나리오:

- response parser validates two revisions, status/reason, safe IDs, time and nullable fields
- GET and all three POST commands send exact headers, cookie and no body
- invalid request params never reach the server
- errors are not automatically retried and feedback distinguishes conflicts
- duplicate command blocked; 409 refetches but never replays rejected command
- applied command response wins over stale GET and older two-dimensional revisions
- notification has no snapshot and events are coalesced behind active REST GET
- authorization error denies and clears private data, disposal aborts pending response

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **snap** `(revision=0, autoPlaybackRevision=0, overrides={}) =>`<br>[frontend/tests/roomAutoPlayback.test.mjs:9](../../frontend/tests/roomAutoPlayback.test.mjs#L9) | 반환: `({ roomId: 3, autoPlaybackEnabled: false, stopReason: 'NONE', status: 'STOPPED', playbackItemId: null, videoId: null, currentPositionMs: 0, revision, autoPlaybackRevision, serverTime: '2026-11-06T01:00:00Z', ...overrides, })` |
| **playing** `(revision=3, autoPlaybackRevision=1) =>`<br>[frontend/tests/roomAutoPlayback.test.mjs:14](../../frontend/tests/roomAutoPlayback.test.mjs#L14) | 호출 대상: `snap`<br>반환: `snap(revision, autoPlaybackRevision, { autoPlaybackEnabled: true, status: 'PLAYING', playbackItemId: 12, videoId: 'dQw4w9WgXcQ', currentPositionMs: 15000, })` |
| **flush** `async () =>`<br>[frontend/tests/roomAutoPlayback.test.mjs:18](../../frontend/tests/roomAutoPlayback.test.mjs#L18) | 호출 대상: `Promise.resolve` |
| **event** `(roomId=3,type='AUTO_PLAYBACK_SETTINGS_CHANGED') =>`<br>[frontend/tests/roomAutoPlayback.test.mjs:19](../../frontend/tests/roomAutoPlayback.test.mjs#L19) | 호출 대상: `JSON.stringify`<br>반환: `JSON.stringify({roomId,type})` |
| **callback@21:100** `() =>`<br>[frontend/tests/roomAutoPlayback.test.mjs:21](../../frontend/tests/roomAutoPlayback.test.mjs#L21) | 호출 대상: `assert.deepEqual`, `parseAutoPlayback`, `snap`, `playing`, `assert.equal`, `assert.throws` |
| **callback@35:20** `()=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:35](../../frontend/tests/roomAutoPlayback.test.mjs#L35) | 호출 대상: `parseAutoPlayback`<br>반환: `parseAutoPlayback(bad,3)` |
| **callback@36:66** `()=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:36](../../frontend/tests/roomAutoPlayback.test.mjs#L36) | 호출 대상: `parseAutoPlayback`, `snap`<br>반환: `parseAutoPlayback(snap(),invalidRoom)` |
| **callback@39:80** `async t =>`<br>[frontend/tests/roomAutoPlayback.test.mjs:39](../../frontend/tests/roomAutoPlayback.test.mjs#L39) | 호출 대상: `t.mock.method`, `getAutoPlayback`, `changeAutoPlayback`, `assert.deepEqual`, `['start','stop','skip'].map` |
| **callback@41:36** `async(url,init)=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:41](../../frontend/tests/roomAutoPlayback.test.mjs#L41) | 호출 대상: `requests.push`, `init.headers.get`, `assert.equal`, `Response.json`, `snap`<br>반환: `Response.json(snap())` |
| **callback@52:36** `a=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:52](../../frontend/tests/roomAutoPlayback.test.mjs#L52) | 반환: `[ˋ/api/study-rooms/3/auto-playback/${a}ˋ,'POST','5','9']` |
| **callback@56:55** `async t =>`<br>[frontend/tests/roomAutoPlayback.test.mjs:56](../../frontend/tests/roomAutoPlayback.test.mjs#L56) | 호출 대상: `t.mock.method`, `assert.rejects`, `changeAutoPlayback`, `assert.equal` |
| **callback@58:36** `async()=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:58](../../frontend/tests/roomAutoPlayback.test.mjs#L58) | 호출 대상: `Response.json`, `snap`<br>반환: `Response.json(snap())` |
| **callback@68:83** `async t =>`<br>[frontend/tests/roomAutoPlayback.test.mjs:68](../../frontend/tests/roomAutoPlayback.test.mjs#L68) | 호출 대상: `t.mock.method`, `assert.rejects`, `changeAutoPlayback`, `assert.equal`, `assert.ok`, `autoPlaybackFeedback` |
| **callback@71:38** `async()=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:71](../../frontend/tests/roomAutoPlayback.test.mjs#L71) | 호출 대상: `Response.json`<br>반환: `Response.json({detail:'error'},{status})` |
| **callback@72:59** `error=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:72](../../frontend/tests/roomAutoPlayback.test.mjs#L72) | 반환: `error instanceof ApiError && error.status===status` |
| **callback@76:36** `async()=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:76](../../frontend/tests/roomAutoPlayback.test.mjs#L76) | 호출 대상: `Response.json`, `snap`<br>반환: `Response.json(snap(),{status:201})` |
| **callback@80:85** `async () =>`<br>[frontend/tests/roomAutoPlayback.test.mjs:80](../../frontend/tests/roomAutoPlayback.test.mjs#L80) | 호출 대상: `createRoomAutoPlayback`, `c.start`, `flush`, `c.execute`, `assert.equal`, `assert.rejects`, `resolveCommand.reject`, `assert.match`, `c.dispose` |
| **callback@82:36** `s=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:82](../../frontend/tests/roomAutoPlayback.test.mjs#L82) | 값 변경: `state=s` |
| **callback@82:50** `()=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:82](../../frontend/tests/roomAutoPlayback.test.mjs#L82) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@82:68** `async()=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:82](../../frontend/tests/roomAutoPlayback.test.mjs#L82) | 호출 대상: `snap`<br>반환: `snap(3,2)` |
| **callback@83:5** `()=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:83](../../frontend/tests/roomAutoPlayback.test.mjs#L83) | 반환: `new Promise((resolve,reject)=>{resolveCommand={resolve,reject};})` |
| **callback@83:37** `(resolve,reject)=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:83](../../frontend/tests/roomAutoPlayback.test.mjs#L83) | 값 변경: `resolveCommand={resolve,reject}` |
| **callback@90:32** `e=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:90](../../frontend/tests/roomAutoPlayback.test.mjs#L90) | 반환: `e.status===409` |
| **callback@97:90** `async () =>`<br>[frontend/tests/roomAutoPlayback.test.mjs:97](../../frontend/tests/roomAutoPlayback.test.mjs#L97) | 호출 대상: `createRoomAutoPlayback`, `c.start`, `c.apply`, `playing`, `resolve`, `flush`, `assert.equal`, `assert.deepEqual`, `c.dispose` |
| **callback@99:36** `s=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:99](../../frontend/tests/roomAutoPlayback.test.mjs#L99) | 값 변경: `state=s` |
| **callback@99:50** `()=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:99](../../frontend/tests/roomAutoPlayback.test.mjs#L99) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@99:68** `()=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:99](../../frontend/tests/roomAutoPlayback.test.mjs#L99) | 반환: `new Promise(r=>{resolve=r;})` |
| **callback@99:84** `r=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:99](../../frontend/tests/roomAutoPlayback.test.mjs#L99) | 값 변경: `resolve=r` |
| **callback@110:86** `async () =>`<br>[frontend/tests/roomAutoPlayback.test.mjs:110](../../frontend/tests/roomAutoPlayback.test.mjs#L110) | 호출 대상: `createRoomAutoPlayback`, `c.start`, `event`, `JSON.stringify`, `c.receive`, `assert.equal`, `resolve`, `snap`, `flush`, `playing`, `c.dispose` |
| **callback@112:36** `s=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:112](../../frontend/tests/roomAutoPlayback.test.mjs#L112) | 값 변경: `state=s` |
| **callback@112:50** `()=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:112](../../frontend/tests/roomAutoPlayback.test.mjs#L112) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@112:68** `()=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:112](../../frontend/tests/roomAutoPlayback.test.mjs#L112) | 반환: `new Promise(r=>resolve=r)` |
| **callback@112:100** `r=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:112](../../frontend/tests/roomAutoPlayback.test.mjs#L112) | 값 변경: `resolve=r`<br>반환: `resolve=r` |
| **callback@124:94** `async () =>`<br>[frontend/tests/roomAutoPlayback.test.mjs:124](../../frontend/tests/roomAutoPlayback.test.mjs#L124) | 호출 대상: `createRoomAutoPlayback`, `c.start`, `c.dispose`, `resolve`, `playing`, `flush`, `assert.equal`, `d.start`, `d.dispose` |
| **callback@126:36** `s=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:126](../../frontend/tests/roomAutoPlayback.test.mjs#L126) | 값 변경: `state=s` |
| **callback@126:50** `()=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:126](../../frontend/tests/roomAutoPlayback.test.mjs#L126) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@126:68** `(_,s)=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:126](../../frontend/tests/roomAutoPlayback.test.mjs#L126) | 값 변경: `signal=s`<br>반환: `new Promise(r=>resolve=r)` |
| **callback@126:104** `r=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:126](../../frontend/tests/roomAutoPlayback.test.mjs#L126) | 값 변경: `resolve=r`<br>반환: `resolve=r` |
| **callback@129:36** `s=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:129](../../frontend/tests/roomAutoPlayback.test.mjs#L129) | 값 변경: `state=s` |
| **callback@129:50** `()=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:129](../../frontend/tests/roomAutoPlayback.test.mjs#L129) | 반환: `denied++` |
| **callback@129:63** `async()=>`<br>[frontend/tests/roomAutoPlayback.test.mjs:129](../../frontend/tests/roomAutoPlayback.test.mjs#L129) | 예외: `new ApiError(403,'','')` |

### roomAutoPlaybackControls.test.mjs

소스: [frontend/tests/roomAutoPlaybackControls.test.mjs](../../frontend/tests/roomAutoPlaybackControls.test.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

테스트 시나리오:

- manual controls require matching snapshots and never control a FIFO item
- owner can start an empty queue but not stop or skip when auto mode is off
- auto mode ON with empty queue allows stop; start and skip are not offered
- playing FIFO item permits STOP and SKIP but not another START
- paused managed queue can resume or skip; manual stop has auto disabled
- unrelated manual video cannot trigger auto START or SKIP
- membership and connection safety gates block all commands
- a newer playback revision disables commands until auto snapshot catches up
- current queue item cannot be skipped if the server is STOPPED

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **stopped** `(overrides={}) =>`<br>[frontend/tests/roomAutoPlaybackControls.test.mjs:5](../../frontend/tests/roomAutoPlaybackControls.test.mjs#L5) | 반환: `({ roomId:3, autoPlaybackEnabled:false, stopReason:'NONE', status:'STOPPED', playbackItemId:null, videoId:null, currentPositionMs:0, revision:0, autoPlaybackRevision:0, serverTime:'2026-11-06T01:00:00Z', ...overrides, })` |
| **playing** `(overrides={}) =>`<br>[frontend/tests/roomAutoPlaybackControls.test.mjs:9](../../frontend/tests/roomAutoPlaybackControls.test.mjs#L9) | 호출 대상: `stopped`<br>반환: `stopped({ autoPlaybackEnabled:true, status:'PLAYING', playbackItemId:12, videoId:'dQw4w9WgXcQ', revision:1, autoPlaybackRevision:1, ...overrides, })` |
| **availability** `(overrides={}) =>`<br>[frontend/tests/roomAutoPlaybackControls.test.mjs:13](../../frontend/tests/roomAutoPlaybackControls.test.mjs#L13) | 호출 대상: `autoPlaybackControls`, `stopped`<br>반환: `autoPlaybackControls({ owner:true, connected:true, watchEnabled:true, busy:false, latestPlaybackRevision:0, snapshot:stopped(), ...overrides, })` |
| **callback@18:81** `()=>`<br>[frontend/tests/roomAutoPlaybackControls.test.mjs:18](../../frontend/tests/roomAutoPlaybackControls.test.mjs#L18) | 호출 대상: `playing`, `assert.equal`, `manualPlaybackAllowed`, `stopped` |
| **callback@28:82** `()=>`<br>[frontend/tests/roomAutoPlaybackControls.test.mjs:28](../../frontend/tests/roomAutoPlaybackControls.test.mjs#L28) | 호출 대상: `assert.deepEqual`, `availability` |
| **callback@31:82** `()=>`<br>[frontend/tests/roomAutoPlaybackControls.test.mjs:31](../../frontend/tests/roomAutoPlaybackControls.test.mjs#L31) | 호출 대상: `availability`, `stopped`, `assert.deepEqual` |
| **callback@35:70** `()=>`<br>[frontend/tests/roomAutoPlaybackControls.test.mjs:35](../../frontend/tests/roomAutoPlaybackControls.test.mjs#L35) | 호출 대상: `availability`, `playing`, `assert.deepEqual` |
| **callback@39:79** `()=>`<br>[frontend/tests/roomAutoPlaybackControls.test.mjs:39](../../frontend/tests/roomAutoPlaybackControls.test.mjs#L39) | 호출 대상: `playing`, `availability`, `assert.deepEqual` |
| **callback@46:65** `()=>`<br>[frontend/tests/roomAutoPlaybackControls.test.mjs:46](../../frontend/tests/roomAutoPlaybackControls.test.mjs#L46) | 호출 대상: `playing`, `availability`, `assert.deepEqual`, `assert.match` |
| **callback@52:66** `()=>`<br>[frontend/tests/roomAutoPlaybackControls.test.mjs:52](../../frontend/tests/roomAutoPlaybackControls.test.mjs#L52) | 호출 대상: `availability`, `playing`, `assert.deepEqual`<br>분기 조건: `override.snapshot===null` |
| **callback@58:83** `()=>`<br>[frontend/tests/roomAutoPlaybackControls.test.mjs:58](../../frontend/tests/roomAutoPlaybackControls.test.mjs#L58) | 호출 대상: `availability`, `playing`, `assert.deepEqual`, `assert.match` |
| **callback@63:70** `()=>`<br>[frontend/tests/roomAutoPlaybackControls.test.mjs:63](../../frontend/tests/roomAutoPlaybackControls.test.mjs#L63) | 호출 대상: `availability`, `stopped`, `assert.equal` |

### roomAutoPlaybackStomp.test.mjs

소스: [frontend/tests/roomAutoPlaybackStomp.test.mjs](../../frontend/tests/roomAutoPlaybackStomp.test.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

테스트 시나리오:

- one socket subscribes auto-playback plus existing topics, invalidates snapshots, and disconnects cleanly
- auto command requires live shared STOMP session and uses current double revisions

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **playback** `(revision=1)=>`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:5](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L5) | 반환: `({roomId:3,status:'STOPPED',videoId:null,basePositionMs:0,anchorAt:null,currentPositionMs:0,revision,serverTime:'2026-11-06T01:00:00Z'})` |
| **auto** `(revision=1,autoPlaybackRevision=0)=>`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:6](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L6) | 반환: `({roomId:3,autoPlaybackEnabled:false,stopReason:'NONE',status:'STOPPED',playbackItemId:null,videoId:null,currentPositionMs:0,revision,autoPlaybackRevision,serverTime:'2026-11-06T01:00:00Z'})` |
| **playlist** `()=>`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:7](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L7) | 반환: `({roomId:3,watchEnabled:true,items:[]})` |
| **event** `type =>`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:8](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L8) | 호출 대상: `JSON.stringify`<br>반환: `JSON.stringify({roomId:3,type,revision:2})` |
| **flush** `async()=>`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:9](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L9) | 호출 대상: `Promise.resolve` |
| **callback@11:113** `async t=>`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:11](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L11) | 호출 대상: `t.mock.method`, `createChat`, `flush`, `assert.equal`, `assert.ok`, `requests.filter`, `handlers.get('/topic/rooms/3/auto-playback')`, `handlers.get`, `event`, `handlers.get('/topic/rooms/3/playback')`, `handlers.get('/topic/rooms/3/playlist')`, `c.disconnect` |
| **callback@13:35** `async(url)=>`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:13](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L13) | 호출 대상: `requests.push`, `assert.ok`, `handlers.has`, `url.endsWith`, `Response.json`, `auto`, `playback`, `playlist`<br>분기 조건: `url.endsWith('/auto-playback')`; `url.endsWith('/playback')`; `url.endsWith('/playlist')`<br>예외: `new Error(ˋUnexpected ${url}ˋ)`<br>반환: `Response.json(auto(requests.length))`; `Response.json(playback())`; `Response.json(playlist())` |
| **configure** `configure(c)`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:21](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L21) | 값 변경: `this.config=c` |
| **activate** `activate()`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:21](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L21) | 호출 대상: `this.config.onConnect` |
| **subscribe** `subscribe(topic,cb)`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:21](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L21) | 호출 대상: `handlers.set`<br>반환: `{unsubscribe(){removed.push(topic);}}` |
| **unsubscribe** `unsubscribe()`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:21](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L21) | 호출 대상: `removed.push` |
| **deactivate** `async deactivate()`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:21](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L21) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **message** `message()`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:22](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L22) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **status** `status()`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:22](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L22) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **playback** `playback()`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:22](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L22) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **playlist** `playlist()`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:22](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L22) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **autoPlayback** `s=>`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:22](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L22) | 값 변경: `autoState=s` |
| **makeClient** `()=>`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:23](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L23) | 반환: `client` |
| **authorize** `async()=>`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:23](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L23) | 반환: `true` |
| **callback@26:61** `x=>`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:26](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L26) | 호출 대상: `x.endsWith`<br>반환: `x.endsWith('/auto-playback')` |
| **callback@28:31** `x=>`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:28](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L28) | 호출 대상: `x.endsWith`<br>반환: `x.endsWith('/auto-playback')` |
| **callback@30:31** `x=>`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:30](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L30) | 호출 대상: `x.endsWith`<br>반환: `x.endsWith('/auto-playback')` |
| **callback@32:31** `x=>`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:32](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L32) | 호출 대상: `x.endsWith`<br>반환: `x.endsWith('/auto-playback')` |
| **callback@42:91** `async t =>`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:42](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L42) | 호출 대상: `t.mock.method`, `createChat`, `assert.rejects`, `c.changeAutoPlayback`, `flush`, `assert.equal`, `assert.deepEqual`, `c.disconnect` |
| **callback@44:35** `async (url,init={}) =>`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:44](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L44) | 호출 대상: `url.endsWith`, `requests.push`, `init.headers.get`, `Response.json`, `auto`, `playback`, `playlist`<br>분기 조건: `url.endsWith('/auto-playback') \|\| url.endsWith('/auto-playback/start')`; `init.method==='POST'`; `url.endsWith('/playback')`; `url.endsWith('/playlist')`<br>예외: `new Error(ˋUnexpected ${url}ˋ)`<br>반환: `Response.json({...auto(2,1),autoPlaybackEnabled:true})`; `Response.json(auto(1,0))`; `Response.json(playback())`; `Response.json(playlist())` |
| **configure** `configure(c)`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:56](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L56) | 값 변경: `this.config=c` |
| **activate** `activate()`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:56](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L56) | 호출 대상: `this.config.onConnect`<br>값 변경: `this.connected=true` |
| **subscribe** `subscribe()`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:56](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L56) | 반환: `{unsubscribe(){}}` |
| **unsubscribe** `unsubscribe()`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:56](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L56) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **deactivate** `async deactivate()`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:56](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L56) | 값 변경: `this.connected=false` |
| **message** `message()`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:58](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L58) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **status** `status()`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:58](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L58) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **autoPlayback** `s=>`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:58](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L58) | 값 변경: `autoState=s` |
| **makeClient** `()=>`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:59](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L59) | 반환: `client` |
| **authorize** `async()=>`<br>[frontend/tests/roomAutoPlaybackStomp.test.mjs:59](../../frontend/tests/roomAutoPlaybackStomp.test.mjs#L59) | 반환: `true` |

### roomBans.test.mjs

소스: [frontend/tests/roomBans.test.mjs](../../frontend/tests/roomBans.test.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

테스트 시나리오:

- ban and unban send cookie requests with no body and never parse 204; unban never joins
- ban list validates room and members and strips unrelated private fields
- unexpected success, missing records and denial remain errors
- confirmed ban join denial is not mistaken for wrong private-room password
- list ignores out-of-order responses and disposal aborts previous room requests
- list refresh failure clears previously loaded private identities
- study snapshot refresh after moderation is queued behind in-flight GET

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **callback@9:96** `async t =>`<br>[frontend/tests/roomBans.test.mjs:9](../../frontend/tests/roomBans.test.mjs#L9) | 호출 대상: `t.mock.method`, `banRoomMember`, `unbanRoomMember`, `assert.deepEqual` |
| **callback@11:38** `async (url, init) =>`<br>[frontend/tests/roomBans.test.mjs:11](../../frontend/tests/roomBans.test.mjs#L11) | 호출 대상: `requests.push`, `assert.equal`<br>반환: `{ ok: true, status: 204, json: () => assert.fail('no 204 JSON') }` |
| **json** `() =>`<br>[frontend/tests/roomBans.test.mjs:13](../../frontend/tests/roomBans.test.mjs#L13) | 호출 대상: `assert.fail`<br>반환: `assert.fail('no 204 JSON')` |
| **callback@18:81** `async t =>`<br>[frontend/tests/roomBans.test.mjs:18](../../frontend/tests/roomBans.test.mjs#L18) | 호출 대상: `t.mock.method`, `assert.deepEqual`, `fetchRoomBans`, `parseRoomBans`, `assert.throws` |
| **callback@20:38** `async (url, init) =>`<br>[frontend/tests/roomBans.test.mjs:20](../../frontend/tests/roomBans.test.mjs#L20) | 호출 대상: `assert.equal`, `Response.json`<br>반환: `Response.json({ roomId: 3, members: [{ ...member, email: 'private@example.test' }] })` |
| **callback@26:190** `() =>`<br>[frontend/tests/roomBans.test.mjs:26](../../frontend/tests/roomBans.test.mjs#L26) | 호출 대상: `parseRoomBans`<br>반환: `parseRoomBans(invalid, 3)` |
| **callback@28:70** `async t =>`<br>[frontend/tests/roomBans.test.mjs:28](../../frontend/tests/roomBans.test.mjs#L28) | 호출 대상: `t.mock.method`, `fetch.mock.mockImplementation`, `assert.rejects`, `banRoomMember`, `unbanRoomMember`, `assert.match`, `banFeedback` |
| **callback@31:35** `async () =>`<br>[frontend/tests/roomBans.test.mjs:31](../../frontend/tests/roomBans.test.mjs#L31) | 호출 대상: `Response.json`<br>반환: `Response.json({}, { status })` |
| **callback@38:83** `() =>`<br>[frontend/tests/roomBans.test.mjs:38](../../frontend/tests/roomBans.test.mjs#L38) | 호출 대상: `assert.deepEqual`, `roomJoinFeedback` |
| **callback@41:88** `async () =>`<br>[frontend/tests/roomBans.test.mjs:41](../../frontend/tests/roomBans.test.mjs#L41) | 호출 대상: `createRoomBanList`, `list.refresh`, `assert.equal`, `pending[1].resolve`, `pending[0].resolve`, `assert.deepEqual`, `states.at`, `list.dispose`, `pending[2].resolve` |
| **callback@43:37** `state =>`<br>[frontend/tests/roomBans.test.mjs:43](../../frontend/tests/roomBans.test.mjs#L43) | 호출 대상: `states.push`<br>반환: `states.push(state)` |
| **callback@43:66** `(_, signal) =>`<br>[frontend/tests/roomBans.test.mjs:43](../../frontend/tests/roomBans.test.mjs#L43) | 반환: `new Promise(resolve => pending.push({ resolve, signal }))` |
| **callback@43:93** `resolve =>`<br>[frontend/tests/roomBans.test.mjs:43](../../frontend/tests/roomBans.test.mjs#L43) | 호출 대상: `pending.push`<br>반환: `pending.push({ resolve, signal })` |
| **callback@53:74** `async () =>`<br>[frontend/tests/roomBans.test.mjs:53](../../frontend/tests/roomBans.test.mjs#L53) | 호출 대상: `createRoomBanList`, `list.refresh`, `assert.equal`, `assert.deepEqual`, `assert.match`, `list.dispose`<br>값 변경: `denied = true` |
| **callback@55:37** `next =>`<br>[frontend/tests/roomBans.test.mjs:55](../../frontend/tests/roomBans.test.mjs#L55) | 값 변경: `state = next` |
| **callback@55:64** `async () =>`<br>[frontend/tests/roomBans.test.mjs:55](../../frontend/tests/roomBans.test.mjs#L55) | 분기 조건: `denied`<br>예외: `new ApiError(403, 'ROOM_OWNER_ONLY', 'denied')`<br>반환: `{ roomId: 3, members: [member] }` |
| **callback@62:80** `async () =>`<br>[frontend/tests/roomBans.test.mjs:62](../../frontend/tests/roomBans.test.mjs#L62) | 호출 대상: `createRoomStudyStatus`, `status.start`, `status.refresh`, `finish`, `assert.equal`, `status.dispose` |
| **callback@65:43** `() =>`<br>[frontend/tests/roomBans.test.mjs:65](../../frontend/tests/roomBans.test.mjs#L65) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **callback@65:53** `() =>`<br>[frontend/tests/roomBans.test.mjs:65](../../frontend/tests/roomBans.test.mjs#L65) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@65:74** `async () =>`<br>[frontend/tests/roomBans.test.mjs:65](../../frontend/tests/roomBans.test.mjs#L65) | 분기 조건: `++calls === 1`<br>반환: `++calls === 1 ? new Promise(resolve => { finish = resolve; }) : snapshot` |
| **callback@65:114** `resolve =>`<br>[frontend/tests/roomBans.test.mjs:65](../../frontend/tests/roomBans.test.mjs#L65) | 값 변경: `finish = resolve` |
| **callback@66:83** `resolve =>`<br>[frontend/tests/roomBans.test.mjs:66](../../frontend/tests/roomBans.test.mjs#L66) | 호출 대상: `setTimeout`<br>반환: `setTimeout(resolve, 0)` |

### roomCapabilities.test.mjs

소스: [frontend/tests/roomCapabilities.test.mjs](../../frontend/tests/roomCapabilities.test.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

테스트 시나리오:

- optional APIs are validated before enabling topics; missing endpoints are not repeatedly requested
- timer clock supports zero, partial seconds and more than 100 hours

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **callback@5:108** `async t =>`<br>[frontend/tests/roomCapabilities.test.mjs:5](../../frontend/tests/roomCapabilities.test.mjs#L5) | 호출 대상: `t.mock.method`, `assert.deepEqual`, `detectRoomCapabilities`, `assert.rejects`, `assert.equal`<br>값 변경: `code = 200`; `code = 403`; `code = 404` |
| **callback@7:38** `async url =>`<br>[frontend/tests/roomCapabilities.test.mjs:7](../../frontend/tests/roomCapabilities.test.mjs#L7) | 호출 대상: `url.includes`, `url.endsWith`, `JSON.stringify`<br>분기 조건: `url.includes('chat-messages')`; `url.endsWith('/presence')`<br>반환: `new Response(JSON.stringify(data), { status: code, headers: { 'content-type': 'application/json' } })` |
| **callback@15:71** `e =>`<br>[frontend/tests/roomCapabilities.test.mjs:15](../../frontend/tests/roomCapabilities.test.mjs#L15) | 반환: `e.status === 403` |
| **callback@19:76** `() =>`<br>[frontend/tests/roomCapabilities.test.mjs:19](../../frontend/tests/roomCapabilities.test.mjs#L19) | 호출 대상: `assert.equal`, `timerClock` |

### roomJoin.test.mjs

소스: [frontend/tests/roomJoin.test.mjs](../../frontend/tests/roomJoin.test.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

테스트 시나리오:

- public join sends no body; private join sends only the unchanged password with session cookies
- join waits for the server, requires 200 and never retries failures
- private 403 guidance does not depend on server error body shape or expose its detail
- login, full room, another membership and explicit access policies retain distinct guidance
- password requirement reads both response flags while supporting legacy public rooms
- 429 uses rate-limit guidance regardless of response body and only retries on another explicit call
- server and network failures show service guidance without exposing backend details

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **callback@7:104** `async t =>`<br>[frontend/tests/roomJoin.test.mjs:7](../../frontend/tests/roomJoin.test.mjs#L7) | 호출 대상: `t.mock.method`, `rooms.join`, `assert.equal`, `calls[0].headers.has`, `assert.deepEqual`, `JSON.parse`, `calls[1].headers.get` |
| **callback@9:38** `async (url, init) =>`<br>[frontend/tests/roomJoin.test.mjs:9](../../frontend/tests/roomJoin.test.mjs#L9) | 호출 대상: `calls.push`, `assert.equal`, `Response.json`<br>반환: `Response.json({ id: 3, visibility: 'PRIVATE', passwordRequired: true })` |
| **callback@25:76** `async t =>`<br>[frontend/tests/roomJoin.test.mjs:25](../../frontend/tests/roomJoin.test.mjs#L25) | 호출 대상: `t.mock.method`, `rooms.join(3, 'password').then`, `rooms.join`, `Promise.resolve`, `assert.equal`, `release`, `Response.json`, `fetch.mock.mockImplementation`, `fetch.mock.callCount`, `assert.rejects` |
| **callback@28:52** `() =>`<br>[frontend/tests/roomJoin.test.mjs:28](../../frontend/tests/roomJoin.test.mjs#L28) | 반환: `new Promise(resolve => { release = resolve; })` |
| **callback@28:70** `resolve =>`<br>[frontend/tests/roomJoin.test.mjs:28](../../frontend/tests/roomJoin.test.mjs#L28) | 값 변경: `release = resolve` |
| **callback@29:50** `() =>`<br>[frontend/tests/roomJoin.test.mjs:29](../../frontend/tests/roomJoin.test.mjs#L29) | 값 변경: `settled = true` |
| **callback@36:35** `async () =>`<br>[frontend/tests/roomJoin.test.mjs:36](../../frontend/tests/roomJoin.test.mjs#L36) | 호출 대상: `Response.json`<br>분기 조건: `status === 204`<br>반환: `status === 204 ? new Response(null, { status }) : Response.json({}, { status })` |
| **callback@43:94** `async t =>`<br>[frontend/tests/roomJoin.test.mjs:43](../../frontend/tests/roomJoin.test.mjs#L43) | 호출 대상: `t.mock.method`, `Response.json`, `fetch.mock.mockImplementation`, `rooms.join`, `assert.fail`, `assert.equal`, `roomJoinFeedback`, `assert.match`, `assert.doesNotMatch` |
| **callback@44:52** `async () =>`<br>[frontend/tests/roomJoin.test.mjs:44](../../frontend/tests/roomJoin.test.mjs#L44) | 반환: `new Response(null, { status: 403 })` |
| **callback@46:35** `async () =>`<br>[frontend/tests/roomJoin.test.mjs:46](../../frontend/tests/roomJoin.test.mjs#L46) | 반환: `response` |
| **callback@57:100** `() =>`<br>[frontend/tests/roomJoin.test.mjs:57](../../frontend/tests/roomJoin.test.mjs#L57) | 호출 대상: `assert.equal`, `roomJoinFeedback`, `assert.match` |
| **callback@65:93** `() =>`<br>[frontend/tests/roomJoin.test.mjs:65](../../frontend/tests/roomJoin.test.mjs#L65) | 호출 대상: `assert.equal`, `requiresRoomPassword` |
| **callback@73:108** `async t =>`<br>[frontend/tests/roomJoin.test.mjs:73](../../frontend/tests/roomJoin.test.mjs#L73) | 호출 대상: `t.mock.method`, `Response.json`, `fetch.mock.mockImplementation`, `fetch.mock.callCount`, `assert.rejects`, `rooms.join`, `assert.equal` |
| **callback@80:35** `async () =>`<br>[frontend/tests/roomJoin.test.mjs:80](../../frontend/tests/roomJoin.test.mjs#L80) | 반환: `response` |
| **callback@82:50** `error =>`<br>[frontend/tests/roomJoin.test.mjs:82](../../frontend/tests/roomJoin.test.mjs#L82) | 호출 대상: `assert.deepEqual`, `roomJoinFeedback`<br>반환: `true` |
| **callback@92:33** `async () =>`<br>[frontend/tests/roomJoin.test.mjs:92](../../frontend/tests/roomJoin.test.mjs#L92) | 호출 대상: `Response.json`<br>반환: `Response.json({ id: 3 })` |
| **callback@97:92** `async t =>`<br>[frontend/tests/roomJoin.test.mjs:97](../../frontend/tests/roomJoin.test.mjs#L97) | 호출 대상: `t.mock.method`, `fetch.mock.mockImplementation`, `assert.rejects`, `rooms.join`, `assert.equal`, `fetch.mock.callCount` |
| **callback@100:35** `async () =>`<br>[frontend/tests/roomJoin.test.mjs:100](../../frontend/tests/roomJoin.test.mjs#L100) | 호출 대상: `Response.json`<br>반환: `Response.json({ title: 'ROOM_FULL', detail: 'Redis internal detail' }, { status })` |
| **callback@101:53** `error =>`<br>[frontend/tests/roomJoin.test.mjs:101](../../frontend/tests/roomJoin.test.mjs#L101) | 호출 대상: `assert.deepEqual`, `roomJoinFeedback`<br>반환: `true` |
| **callback@106:33** `async () =>`<br>[frontend/tests/roomJoin.test.mjs:106](../../frontend/tests/roomJoin.test.mjs#L106) | 예외: `new TypeError('Failed to fetch')` |
| **callback@107:51** `error =>`<br>[frontend/tests/roomJoin.test.mjs:107](../../frontend/tests/roomJoin.test.mjs#L107) | 호출 대상: `assert.deepEqual`, `roomJoinFeedback`<br>반환: `true` |

### roomKick.test.mjs

소스: [frontend/tests/roomKick.test.mjs](../../frontend/tests/roomKick.test.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

테스트 시나리오:

- kick posts encoded target with cookies and no body; never parses 204
- only owner can target another ordinary member
- kick rejects unexpected success and preserves server business errors
- closure membership check distinguishes retained, removed and moved membership
- network failures and invalid membership are not treated as kicks
- refresh after kick queues fresh roster and presence behind in-flight snapshot

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **callback@8:78** `async t =>`<br>[frontend/tests/roomKick.test.mjs:8](../../frontend/tests/roomKick.test.mjs#L8) | 호출 대상: `t.mock.method`, `kickStudyRoomMember` |
| **callback@9:38** `async (url, init) =>`<br>[frontend/tests/roomKick.test.mjs:9](../../frontend/tests/roomKick.test.mjs#L9) | 호출 대상: `assert.equal`<br>반환: `{ ok: true, status: 204, json() { assert.fail('204 has no JSON'); } }` |
| **json** `json()`<br>[frontend/tests/roomKick.test.mjs:13](../../frontend/tests/roomKick.test.mjs#L13) | 호출 대상: `assert.fail` |
| **callback@17:55** `() =>`<br>[frontend/tests/roomKick.test.mjs:17](../../frontend/tests/roomKick.test.mjs#L17) | 호출 대상: `assert.equal`, `canKickMember` |
| **callback@23:78** `async t =>`<br>[frontend/tests/roomKick.test.mjs:23](../../frontend/tests/roomKick.test.mjs#L23) | 호출 대상: `t.mock.method`, `assert.rejects`, `kickStudyRoomMember`, `assert.match`, `kickFeedback` |
| **callback@24:38** `async () =>`<br>[frontend/tests/roomKick.test.mjs:24](../../frontend/tests/roomKick.test.mjs#L24) | 반환: `new Response('{}', { status: 200 })` |
| **callback@26:38** `async () =>`<br>[frontend/tests/roomKick.test.mjs:26](../../frontend/tests/roomKick.test.mjs#L26) | 호출 대상: `JSON.stringify`<br>반환: `new Response(JSON.stringify({ title: 'ROOM_OWNER_ONLY' }), { status: 403, headers: { 'content-type': 'application/json' } })` |
| **callback@27:58** `e =>`<br>[frontend/tests/roomKick.test.mjs:27](../../frontend/tests/roomKick.test.mjs#L27) | 반환: `e instanceof ApiError && e.code === 'ROOM_OWNER_ONLY'` |
| **callback@31:87** `async t =>`<br>[frontend/tests/roomKick.test.mjs:31](../../frontend/tests/roomKick.test.mjs#L31) | 호출 대상: `t.mock.method`, `assert.equal`, `checkRoomMembership` |
| **callback@33:40** `async (url, init) =>`<br>[frontend/tests/roomKick.test.mjs:33](../../frontend/tests/roomKick.test.mjs#L33) | 호출 대상: `assert.equal`, `JSON.stringify`<br>반환: `new Response(JSON.stringify({ roomId }), { status: 200 })` |
| **callback@41:74** `async t =>`<br>[frontend/tests/roomKick.test.mjs:41](../../frontend/tests/roomKick.test.mjs#L41) | 호출 대상: `t.mock.method`, `assert.rejects`, `checkRoomMembership` |
| **callback@43:40** `async () =>`<br>[frontend/tests/roomKick.test.mjs:43](../../frontend/tests/roomKick.test.mjs#L43) | 반환: `response` |
| **callback@46:38** `async () =>`<br>[frontend/tests/roomKick.test.mjs:46](../../frontend/tests/roomKick.test.mjs#L46) | 예외: `new TypeError('offline')` |
| **callback@49:87** `async () =>`<br>[frontend/tests/roomKick.test.mjs:49](../../frontend/tests/roomKick.test.mjs#L49) | 호출 대상: `createRoomRoster`, `createRoomPresence`, `controller.start`, `controller.refresh`, `resolveFirst`, `tick`, `assert.equal`, `controller.dispose`<br>분기 조건: `kind === 'roster'` |
| **tick** `() =>`<br>[frontend/tests/roomKick.test.mjs:50](../../frontend/tests/roomKick.test.mjs#L50) | 반환: `new Promise(resolve => setTimeout(resolve, 0))` |
| **callback@50:34** `resolve =>`<br>[frontend/tests/roomKick.test.mjs:50](../../frontend/tests/roomKick.test.mjs#L50) | 호출 대상: `setTimeout`<br>반환: `setTimeout(resolve, 0)` |
| **fetcher** `async () =>`<br>[frontend/tests/roomKick.test.mjs:54](../../frontend/tests/roomKick.test.mjs#L54) | 분기 조건: `calls === 1`<br>반환: `calls === 1 ? new Promise(resolve => { resolveFirst = resolve; }) : snapshot` |
| **callback@54:77** `resolve =>`<br>[frontend/tests/roomKick.test.mjs:54](../../frontend/tests/roomKick.test.mjs#L54) | 값 변경: `resolveFirst = resolve` |
| **callback@55:64** `() =>`<br>[frontend/tests/roomKick.test.mjs:55](../../frontend/tests/roomKick.test.mjs#L55) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **callback@55:74** `() =>`<br>[frontend/tests/roomKick.test.mjs:55](../../frontend/tests/roomKick.test.mjs#L55) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **callback@55:123** `() =>`<br>[frontend/tests/roomKick.test.mjs:55](../../frontend/tests/roomKick.test.mjs#L55) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **callback@55:133** `() =>`<br>[frontend/tests/roomKick.test.mjs:55](../../frontend/tests/roomKick.test.mjs#L55) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |

### roomPlayback.test.mjs

소스: [frontend/tests/roomPlayback.test.mjs](../../frontend/tests/roomPlayback.test.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

테스트 시나리오:

- GET and five commands use exact cookie API contracts, numeric item ID and no body for pause/resume/stop
- runtime schema rejects invalid states, unsafe integers and cross-room snapshots
- missing, negative, fractional and unsafe command revisions never reach the server
- conflicting commands retain server revision; refresh recovers without replaying the rejected command
- late join and reconnect restore PLAYING, PAUSED and STOPPED without an event
- input converts fractional seconds to milliseconds without local clock assumptions
- invalid commands never call fetch; errors and unexpected statuses never trigger automatic retry
- burst invalidations queue one refresh; malformed/cross-room/old revisions do not query
- new mutation snapshot wins over an older GET; equal revision cannot rewind server snapshot time
- unknown state retries even equal event; 401/403 clear private data, network failure preserves it
- dispose aborts pending requests and ignores late responses, mutation snapshots and events
- one existing STOMP client subscribes before initial GET, handles playback/playlist/OFF and cleans up

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **snapshot** `(revision=0, overrides={}) =>`<br>[frontend/tests/roomPlayback.test.mjs:6](../../frontend/tests/roomPlayback.test.mjs#L6) | 반환: `({roomId:3,status:'STOPPED',videoId:null,basePositionMs:0,anchorAt:null,currentPositionMs:0,revision,serverTime:'2026-11-02T01:00:00Z',...overrides})` |
| **playing** `(revision=1) =>`<br>[frontend/tests/roomPlayback.test.mjs:7](../../frontend/tests/roomPlayback.test.mjs#L7) | 호출 대상: `snapshot`<br>반환: `snapshot(revision,{status:'PLAYING',videoId:'dQw4w9WgXcQ',basePositionMs:30000,anchorAt:'2026-11-02T00:59:50Z',currentPositionMs:40000})` |
| **event** `(revision,roomId=3)=>`<br>[frontend/tests/roomPlayback.test.mjs:8](../../frontend/tests/roomPlayback.test.mjs#L8) | 호출 대상: `JSON.stringify`<br>반환: `JSON.stringify({roomId,type:'PLAYBACK_CHANGED',revision})` |
| **flush** `async()=>`<br>[frontend/tests/roomPlayback.test.mjs:9](../../frontend/tests/roomPlayback.test.mjs#L9) | 호출 대상: `Promise.resolve` |
| **callback@11:112** `async t=>`<br>[frontend/tests/roomPlayback.test.mjs:11](../../frontend/tests/roomPlayback.test.mjs#L11) | 호출 대상: `t.mock.method`, `getPlayback`, `changePlayback`, `assert.deepEqual` |
| **callback@13:35** `async(url,init)=>`<br>[frontend/tests/roomPlayback.test.mjs:13](../../frontend/tests/roomPlayback.test.mjs#L13) | 호출 대상: `calls.push`, `JSON.parse`, `assert.equal`, `init.headers.get`, `Response.json`, `snapshot`<br>분기 조건: `init.method==='POST'`; `init.body`<br>반환: `Response.json(snapshot())` |
| **callback@18:88** `()=>`<br>[frontend/tests/roomPlayback.test.mjs:18](../../frontend/tests/roomPlayback.test.mjs#L18) | 호출 대상: `assert.deepEqual`, `parsePlayback`, `playing`, `snapshot`, `assert.throws`, `assert.equal` |
| **callback@20:288** `()=>`<br>[frontend/tests/roomPlayback.test.mjs:20](../../frontend/tests/roomPlayback.test.mjs#L20) | 호출 대상: `parsePlayback`<br>반환: `parsePlayback(bad,3)` |
| **callback@23:90** `async t=>`<br>[frontend/tests/roomPlayback.test.mjs:23](../../frontend/tests/roomPlayback.test.mjs#L23) | 호출 대상: `t.mock.method`, `assert.rejects`, `changePlayback`, `assert.equal` |
| **callback@24:47** `async()=>`<br>[frontend/tests/roomPlayback.test.mjs:24](../../frontend/tests/roomPlayback.test.mjs#L24) | 호출 대상: `Response.json`, `snapshot`<br>반환: `Response.json(snapshot())` |
| **callback@30:109** `async t=>`<br>[frontend/tests/roomPlayback.test.mjs:30](../../frontend/tests/roomPlayback.test.mjs#L30) | 호출 대상: `playing`, `t.mock.method`, `createRoomPlayback`, `c.start`, `flush`, `Promise.allSettled`, `changePlayback`, `assert.equal`, `c.apply`, `c.refresh`, `assert.deepEqual`, `c.dispose` |
| **callback@32:35** `async(url,init)=>`<br>[frontend/tests/roomPlayback.test.mjs:32](../../frontend/tests/roomPlayback.test.mjs#L32) | 호출 대상: `requests.push`, `init.headers.get`, `String`, `Response.json`, `snapshot`<br>분기 조건: `init.method==='POST'`; `init.headers.get('X-Playback-Revision')!==String(current.revision)`<br>값 변경: `current=snapshot(8,{status:'PAUSED',videoId:current.videoId,basePositionMs:40000,currentPositionMs:40000})`<br>반환: `Response.json({detail:'stale'},{status:409})`; `Response.json(current)` |
| **callback@40:31** `s=>`<br>[frontend/tests/roomPlayback.test.mjs:40](../../frontend/tests/roomPlayback.test.mjs#L40) | 값 변경: `state=s` |
| **callback@40:45** `()=>`<br>[frontend/tests/roomPlayback.test.mjs:40](../../frontend/tests/roomPlayback.test.mjs#L40) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@47:85** `async()=>`<br>[frontend/tests/roomPlayback.test.mjs:47](../../frontend/tests/roomPlayback.test.mjs#L47) | 호출 대상: `playing`, `snapshot`, `createRoomPlayback`, `c.start`, `flush`, `assert.deepEqual`, `c.dispose`, `assert.equal` |
| **callback@51:33** `s=>`<br>[frontend/tests/roomPlayback.test.mjs:51](../../frontend/tests/roomPlayback.test.mjs#L51) | 값 변경: `state=s` |
| **callback@51:47** `()=>`<br>[frontend/tests/roomPlayback.test.mjs:51](../../frontend/tests/roomPlayback.test.mjs#L51) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@51:65** `async()=>`<br>[frontend/tests/roomPlayback.test.mjs:51](../../frontend/tests/roomPlayback.test.mjs#L51) | 반환: `initial` |
| **callback@57:90** `()=>`<br>[frontend/tests/roomPlayback.test.mjs:57](../../frontend/tests/roomPlayback.test.mjs#L57) | 호출 대상: `assert.equal`, `playbackPositionInput`, `playbackPositionText`, `assert.throws` |
| **callback@59:100** `()=>`<br>[frontend/tests/roomPlayback.test.mjs:59](../../frontend/tests/roomPlayback.test.mjs#L59) | 호출 대상: `playbackPositionInput`<br>반환: `playbackPositionInput(value)` |
| **callback@61:104** `async t=>`<br>[frontend/tests/roomPlayback.test.mjs:61](../../frontend/tests/roomPlayback.test.mjs#L61) | 호출 대상: `t.mock.method`, `assert.rejects`, `changePlayback`, `assert.equal` |
| **callback@62:47** `async()=>`<br>[frontend/tests/roomPlayback.test.mjs:62](../../frontend/tests/roomPlayback.test.mjs#L62) | 호출 대상: `Response.json`, `snapshot`<br>반환: `Response.json(snapshot())` |
| **callback@65:91** `async()=>`<br>[frontend/tests/roomPlayback.test.mjs:65](../../frontend/tests/roomPlayback.test.mjs#L65) | 호출 대상: `Response.json`<br>반환: `Response.json({title:'ERROR',detail:'detail'},{status})` |
| **callback@65:228** `e=>`<br>[frontend/tests/roomPlayback.test.mjs:65](../../frontend/tests/roomPlayback.test.mjs#L65) | 반환: `e instanceof ApiError&&e.status===status` |
| **callback@66:35** `async()=>`<br>[frontend/tests/roomPlayback.test.mjs:66](../../frontend/tests/roomPlayback.test.mjs#L66) | 호출 대상: `Response.json`, `snapshot`<br>반환: `Response.json(snapshot(),{status:201})` |
| **callback@68:95** `async()=>`<br>[frontend/tests/roomPlayback.test.mjs:68](../../frontend/tests/roomPlayback.test.mjs#L68) | 호출 대상: `createRoomPlayback`, `c.start`, `event`, `JSON.stringify`, `c.receive`, `assert.equal`, `resolve`, `snapshot`, `flush`, `playing`, `c.dispose` |
| **callback@69:57** `s=>`<br>[frontend/tests/roomPlayback.test.mjs:69](../../frontend/tests/roomPlayback.test.mjs#L69) | 값 변경: `state=s` |
| **callback@69:71** `()=>`<br>[frontend/tests/roomPlayback.test.mjs:69](../../frontend/tests/roomPlayback.test.mjs#L69) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@69:89** `()=>`<br>[frontend/tests/roomPlayback.test.mjs:69](../../frontend/tests/roomPlayback.test.mjs#L69) | 반환: `new Promise(r=>{resolve=r;})` |
| **callback@69:121** `r=>`<br>[frontend/tests/roomPlayback.test.mjs:69](../../frontend/tests/roomPlayback.test.mjs#L69) | 값 변경: `resolve=r` |
| **callback@77:104** `async()=>`<br>[frontend/tests/roomPlayback.test.mjs:77](../../frontend/tests/roomPlayback.test.mjs#L77) | 호출 대상: `createRoomPlayback`, `c.start`, `c.apply`, `playing`, `resolve`, `snapshot`, `flush`, `assert.equal`, `c.dispose` |
| **callback@78:49** `s=>`<br>[frontend/tests/roomPlayback.test.mjs:78](../../frontend/tests/roomPlayback.test.mjs#L78) | 값 변경: `state=s` |
| **callback@78:63** `()=>`<br>[frontend/tests/roomPlayback.test.mjs:78](../../frontend/tests/roomPlayback.test.mjs#L78) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@78:81** `()=>`<br>[frontend/tests/roomPlayback.test.mjs:78](../../frontend/tests/roomPlayback.test.mjs#L78) | 반환: `new Promise(r=>{resolve=r;})` |
| **callback@78:97** `r=>`<br>[frontend/tests/roomPlayback.test.mjs:78](../../frontend/tests/roomPlayback.test.mjs#L78) | 값 변경: `resolve=r` |
| **callback@84:105** `async()=>`<br>[frontend/tests/roomPlayback.test.mjs:84](../../frontend/tests/roomPlayback.test.mjs#L84) | 호출 대상: `createRoomPlayback`, `c.start`, `flush`, `c.refresh`, `assert.equal`, `assert.ok`, `c.receive`, `event`, `c.dispose`, `d.start`, `d.refresh`, `d.dispose` |
| **callback@85:49** `s=>`<br>[frontend/tests/roomPlayback.test.mjs:85](../../frontend/tests/roomPlayback.test.mjs#L85) | 값 변경: `state=s` |
| **callback@85:63** `()=>`<br>[frontend/tests/roomPlayback.test.mjs:85](../../frontend/tests/roomPlayback.test.mjs#L85) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@85:81** `async()=>`<br>[frontend/tests/roomPlayback.test.mjs:85](../../frontend/tests/roomPlayback.test.mjs#L85) | 호출 대상: `snapshot`<br>분기 조건: `calls===2`<br>예외: `new Error('offline')`<br>반환: `snapshot(4)` |
| **callback@87:80** `s=>`<br>[frontend/tests/roomPlayback.test.mjs:87](../../frontend/tests/roomPlayback.test.mjs#L87) | 값 변경: `state=s` |
| **callback@87:94** `()=>`<br>[frontend/tests/roomPlayback.test.mjs:87](../../frontend/tests/roomPlayback.test.mjs#L87) | 반환: `denied++` |
| **callback@87:107** `async()=>`<br>[frontend/tests/roomPlayback.test.mjs:87](../../frontend/tests/roomPlayback.test.mjs#L87) | 예외: `new ApiError(status,'','')` |
| **callback@89:98** `async()=>`<br>[frontend/tests/roomPlayback.test.mjs:89](../../frontend/tests/roomPlayback.test.mjs#L89) | 호출 대상: `createRoomPlayback`, `c.start`, `c.receive`, `event`, `c.dispose`, `resolve`, `playing`, `flush`, `c.apply`, `assert.equal` |
| **callback@90:64** `s=>`<br>[frontend/tests/roomPlayback.test.mjs:90](../../frontend/tests/roomPlayback.test.mjs#L90) | 값 변경: `state=s` |
| **callback@90:78** `()=>`<br>[frontend/tests/roomPlayback.test.mjs:90](../../frontend/tests/roomPlayback.test.mjs#L90) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@90:96** `(_,s)=>`<br>[frontend/tests/roomPlayback.test.mjs:90](../../frontend/tests/roomPlayback.test.mjs#L90) | 값 변경: `signal=s`<br>반환: `new Promise(r=>{resolve=r;})` |
| **callback@90:140** `r=>`<br>[frontend/tests/roomPlayback.test.mjs:90](../../frontend/tests/roomPlayback.test.mjs#L90) | 값 변경: `resolve=r` |
| **callback@93:109** `async t=>`<br>[frontend/tests/roomPlayback.test.mjs:93](../../frontend/tests/roomPlayback.test.mjs#L93) | 호출 대상: `t.mock.method`, `open`, `flush`, `assert.equal`, `handlers.get('/topic/rooms/3/playback')`, `handlers.get`, `event`, `handlers.get('/topic/rooms/3/playlist')`, `JSON.stringify`, `handlers.get('/topic/rooms/3/watch-settings')`, `c.disconnect`, `next.disconnect` |
| **callback@95:35** `async(url)=>`<br>[frontend/tests/roomPlayback.test.mjs:95](../../frontend/tests/roomPlayback.test.mjs#L95) | 호출 대상: `url.endsWith`, `Response.json`, `assert.ok`, `handlers.has`, `snapshot`<br>분기 조건: `url.endsWith('/playlist')`<br>반환: `Response.json({roomId:3,watchEnabled:true,items:[]})`; `Response.json(snapshot(gets))` |
| **configure** `configure(c)`<br>[frontend/tests/roomPlayback.test.mjs:99](../../frontend/tests/roomPlayback.test.mjs#L99) | 값 변경: `this.c=c` |
| **activate** `activate()`<br>[frontend/tests/roomPlayback.test.mjs:99](../../frontend/tests/roomPlayback.test.mjs#L99) | 호출 대상: `this.c.onConnect` |
| **subscribe** `subscribe(topic,cb)`<br>[frontend/tests/roomPlayback.test.mjs:99](../../frontend/tests/roomPlayback.test.mjs#L99) | 호출 대상: `handlers.set`<br>반환: `{unsubscribe(){removed.push(topic);}}` |
| **unsubscribe** `unsubscribe()`<br>[frontend/tests/roomPlayback.test.mjs:99](../../frontend/tests/roomPlayback.test.mjs#L99) | 호출 대상: `removed.push` |
| **deactivate** `async deactivate()`<br>[frontend/tests/roomPlayback.test.mjs:99](../../frontend/tests/roomPlayback.test.mjs#L99) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **open** `()=>`<br>[frontend/tests/roomPlayback.test.mjs:100](../../frontend/tests/roomPlayback.test.mjs#L100) | 호출 대상: `createChat`<br>반환: `createChat(3,'me',{message(){},status(){},playlist(){},playback:s=>{state=s;}},{makeClient:()=>{clients++;return client;},authorize:async()=>true,location:{protocol:'https:',host:'example.test'}})` |
| **message** `message()`<br>[frontend/tests/roomPlayback.test.mjs:100](../../frontend/tests/roomPlayback.test.mjs#L100) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **status** `status()`<br>[frontend/tests/roomPlayback.test.mjs:100](../../frontend/tests/roomPlayback.test.mjs#L100) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **playlist** `playlist()`<br>[frontend/tests/roomPlayback.test.mjs:100](../../frontend/tests/roomPlayback.test.mjs#L100) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **playback** `s=>`<br>[frontend/tests/roomPlayback.test.mjs:100](../../frontend/tests/roomPlayback.test.mjs#L100) | 값 변경: `state=s` |
| **makeClient** `()=>`<br>[frontend/tests/roomPlayback.test.mjs:100](../../frontend/tests/roomPlayback.test.mjs#L100) | 반환: `client` |
| **authorize** `async()=>`<br>[frontend/tests/roomPlayback.test.mjs:100](../../frontend/tests/roomPlayback.test.mjs#L100) | 반환: `true` |

### roomPlaylist.test.mjs

소스: [frontend/tests/roomPlaylist.test.mjs](../../frontend/tests/roomPlaylist.test.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

테스트 시나리오:

- playlist REST uses cookie paths, precise payloads and statuses; DELETE never parses 204
- playlist parses authoritative snapshots and rejects unsafe identity, wrong room and duplicate data
- URL guard rejects fake hosts, credentials and non-HTTPS; final video parsing remains server-side
- mutations never retry and propagate 400/401/403/404/409/5xx; unexpected success rejected
- both event types coalesce behind initial fetch; event values never override snapshots
- disposal aborts and ignores late room responses; denied snapshots clear private data
- failed snapshot preserves previous data, supports manual retry and does not poll
- existing STOMP client subscribes both topics before GET, cleans up and reloads on next connection

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **snapshot** `(items = [], enabled = false) =>`<br>[frontend/tests/roomPlaylist.test.mjs:7](../../frontend/tests/roomPlaylist.test.mjs#L7) | 반환: `({roomId: 3, watchEnabled: enabled, items})` |
| **flush** `async () =>`<br>[frontend/tests/roomPlaylist.test.mjs:8](../../frontend/tests/roomPlaylist.test.mjs#L8) | 호출 대상: `Promise.resolve` |
| **callback@10:97** `async t =>`<br>[frontend/tests/roomPlaylist.test.mjs:10](../../frontend/tests/roomPlaylist.test.mjs#L10) | 호출 대상: `t.mock.method`, `getPlaylist`, `addPlaylistVideo`, `deletePlaylistVideo`, `reorderPlaylist`, `setWatchEnabled`, `assert.deepEqual` |
| **callback@13:38** `async (url, init) =>`<br>[frontend/tests/roomPlaylist.test.mjs:13](../../frontend/tests/roomPlaylist.test.mjs#L13) | 호출 대상: `calls.push`, `JSON.parse`, `assert.equal`, `Response.json`, `url.endsWith`, `snapshot`<br>분기 조건: `init.method === 'DELETE'`; `init.method === 'POST'`; `url.endsWith('watch-settings')`<br>반환: `{ ok:true, status:204, json() { assert.fail('no 204 JSON'); } }`; `Response.json(item, {status:201})`; `Response.json(url.endsWith('watch-settings') ? {roomId:3, watchEnabled:true} : snapshot())` |
| **json** `json()`<br>[frontend/tests/roomPlaylist.test.mjs:16](../../frontend/tests/roomPlaylist.test.mjs#L16) | 호출 대상: `assert.fail` |
| **callback@31:108** `() =>`<br>[frontend/tests/roomPlaylist.test.mjs:31](../../frontend/tests/roomPlaylist.test.mjs#L31) | 호출 대상: `assert.deepEqual`, `parsePlaylist`, `snapshot`, `assert.throws`, `assert.equal`, `canDeletePlaylistItem` |
| **callback@34:201** `() =>`<br>[frontend/tests/roomPlaylist.test.mjs:34](../../frontend/tests/roomPlaylist.test.mjs#L34) | 호출 대상: `parsePlaylist`<br>반환: `parsePlaylist(value,3)` |
| **callback@40:106** `() =>`<br>[frontend/tests/roomPlaylist.test.mjs:40](../../frontend/tests/roomPlaylist.test.mjs#L40) | 호출 대상: `assert.equal`, `youtubeUrl`, `assert.throws` |
| **callback@42:248** `() =>`<br>[frontend/tests/roomPlaylist.test.mjs:42](../../frontend/tests/roomPlaylist.test.mjs#L42) | 호출 대상: `youtubeUrl`<br>반환: `youtubeUrl(url)` |
| **callback@45:98** `async t =>`<br>[frontend/tests/roomPlaylist.test.mjs:45](../../frontend/tests/roomPlaylist.test.mjs#L45) | 호출 대상: `t.mock.method`, `assert.rejects`, `addPlaylistVideo`, `assert.equal`, `assert.match`, `playlistFeedback` |
| **callback@48:38** `async () =>`<br>[frontend/tests/roomPlaylist.test.mjs:48](../../frontend/tests/roomPlaylist.test.mjs#L48) | 호출 대상: `Response.json`<br>반환: `Response.json({title:'ERROR',detail:'server detail'},{status})` |
| **callback@49:78** `e =>`<br>[frontend/tests/roomPlaylist.test.mjs:49](../../frontend/tests/roomPlaylist.test.mjs#L49) | 반환: `e instanceof ApiError && e.status===status` |
| **callback@52:36** `async () =>`<br>[frontend/tests/roomPlaylist.test.mjs:52](../../frontend/tests/roomPlaylist.test.mjs#L52) | 호출 대상: `Response.json`<br>반환: `Response.json(item,{status:200})` |
| **callback@58:95** `async () =>`<br>[frontend/tests/roomPlaylist.test.mjs:58](../../frontend/tests/roomPlaylist.test.mjs#L58) | 호출 대상: `createRoomPlaylist`, `c.start`, `JSON.stringify`, `c.receive`, `assert.equal`, `resolve`, `snapshot`, `flush`, `c.dispose` |
| **callback@60:34** `s =>`<br>[frontend/tests/roomPlaylist.test.mjs:60](../../frontend/tests/roomPlaylist.test.mjs#L60) | 값 변경: `state=s` |
| **callback@60:50** `() =>`<br>[frontend/tests/roomPlaylist.test.mjs:60](../../frontend/tests/roomPlaylist.test.mjs#L60) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@60:70** `() =>`<br>[frontend/tests/roomPlaylist.test.mjs:60](../../frontend/tests/roomPlaylist.test.mjs#L60) | 반환: `new Promise(r => {resolve=r;})` |
| **callback@60:105** `r =>`<br>[frontend/tests/roomPlaylist.test.mjs:60](../../frontend/tests/roomPlaylist.test.mjs#L60) | 값 변경: `resolve=r` |
| **callback@71:94** `async () =>`<br>[frontend/tests/roomPlaylist.test.mjs:71](../../frontend/tests/roomPlaylist.test.mjs#L71) | 호출 대상: `createRoomPlaylist`, `c.start`, `c.dispose`, `resolve`, `snapshot`, `flush`, `assert.equal`, `d.start`, `d.refresh`, `d.dispose` |
| **callback@73:34** `s=>`<br>[frontend/tests/roomPlaylist.test.mjs:73](../../frontend/tests/roomPlaylist.test.mjs#L73) | 값 변경: `state=s` |
| **callback@73:48** `()=>`<br>[frontend/tests/roomPlaylist.test.mjs:73](../../frontend/tests/roomPlaylist.test.mjs#L73) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@73:66** `(_,s)=>`<br>[frontend/tests/roomPlaylist.test.mjs:73](../../frontend/tests/roomPlaylist.test.mjs#L73) | 값 변경: `signal=s`<br>반환: `new Promise(r=>{resolve=r;})` |
| **callback@73:102** `r=>`<br>[frontend/tests/roomPlaylist.test.mjs:73](../../frontend/tests/roomPlaylist.test.mjs#L73) | 값 변경: `resolve=r` |
| **callback@77:34** `s=>`<br>[frontend/tests/roomPlaylist.test.mjs:77](../../frontend/tests/roomPlaylist.test.mjs#L77) | 값 변경: `state=s` |
| **callback@77:48** `()=>`<br>[frontend/tests/roomPlaylist.test.mjs:77](../../frontend/tests/roomPlaylist.test.mjs#L77) | 반환: `deny++` |
| **callback@77:59** `async()=>`<br>[frontend/tests/roomPlaylist.test.mjs:77](../../frontend/tests/roomPlaylist.test.mjs#L77) | 예외: `new ApiError(status,'','')` |
| **callback@82:90** `async () =>`<br>[frontend/tests/roomPlaylist.test.mjs:82](../../frontend/tests/roomPlaylist.test.mjs#L82) | 호출 대상: `createRoomPlaylist`, `c.start`, `flush`, `c.refresh`, `assert.equal`, `assert.ok`, `c.dispose` |
| **callback@84:32** `s=>`<br>[frontend/tests/roomPlaylist.test.mjs:84](../../frontend/tests/roomPlaylist.test.mjs#L84) | 값 변경: `state=s` |
| **callback@84:46** `()=>`<br>[frontend/tests/roomPlaylist.test.mjs:84](../../frontend/tests/roomPlaylist.test.mjs#L84) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@84:64** `async()=>`<br>[frontend/tests/roomPlaylist.test.mjs:84](../../frontend/tests/roomPlaylist.test.mjs#L84) | 호출 대상: `snapshot`<br>분기 조건: `calls===2`<br>예외: `new Error('offline')`<br>반환: `snapshot([item])` |
| **callback@89:107** `async t =>`<br>[frontend/tests/roomPlaylist.test.mjs:89](../../frontend/tests/roomPlaylist.test.mjs#L89) | 호출 대상: `t.mock.method`, `create`, `flush`, `assert.equal`, `topics.get('/topic/rooms/3/watch-settings')`, `topics.get`, `JSON.stringify`, `c.disconnect`, `topics.get('/topic/rooms/3/playlist')`, `next.disconnect` |
| **callback@92:36** `async()=>`<br>[frontend/tests/roomPlaylist.test.mjs:92](../../frontend/tests/roomPlaylist.test.mjs#L92) | 호출 대상: `assert.ok`, `topics.has`, `Response.json`, `snapshot`<br>반환: `Response.json(snapshot())` |
| **configure** `configure(c)`<br>[frontend/tests/roomPlaylist.test.mjs:93](../../frontend/tests/roomPlaylist.test.mjs#L93) | 값 변경: `this.config=c` |
| **activate** `activate()`<br>[frontend/tests/roomPlaylist.test.mjs:93](../../frontend/tests/roomPlaylist.test.mjs#L93) | 호출 대상: `this.config.onConnect` |
| **subscribe** `subscribe(topic,cb)`<br>[frontend/tests/roomPlaylist.test.mjs:93](../../frontend/tests/roomPlaylist.test.mjs#L93) | 호출 대상: `topics.set`<br>반환: `{unsubscribe(){removed.push(topic);}}` |
| **unsubscribe** `unsubscribe()`<br>[frontend/tests/roomPlaylist.test.mjs:93](../../frontend/tests/roomPlaylist.test.mjs#L93) | 호출 대상: `removed.push` |
| **deactivate** `async deactivate()`<br>[frontend/tests/roomPlaylist.test.mjs:93](../../frontend/tests/roomPlaylist.test.mjs#L93) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **create** `()=>`<br>[frontend/tests/roomPlaylist.test.mjs:94](../../frontend/tests/roomPlaylist.test.mjs#L94) | 호출 대상: `createChat`<br>반환: `createChat(3,'member',{message(){},status(){},playlist:s=>{state=s;}},{makeClient:()=>{clients++;return client;},authorize:async()=>true,location:{protocol:'http:',host:'localhost'}})` |
| **message** `message()`<br>[frontend/tests/roomPlaylist.test.mjs:94](../../frontend/tests/roomPlaylist.test.mjs#L94) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **status** `status()`<br>[frontend/tests/roomPlaylist.test.mjs:94](../../frontend/tests/roomPlaylist.test.mjs#L94) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **playlist** `s=>`<br>[frontend/tests/roomPlaylist.test.mjs:94](../../frontend/tests/roomPlaylist.test.mjs#L94) | 값 변경: `state=s` |
| **makeClient** `()=>`<br>[frontend/tests/roomPlaylist.test.mjs:94](../../frontend/tests/roomPlaylist.test.mjs#L94) | 반환: `client` |
| **authorize** `async()=>`<br>[frontend/tests/roomPlaylist.test.mjs:94](../../frontend/tests/roomPlaylist.test.mjs#L94) | 반환: `true` |

### roomPlaylistQueuePolicy.test.mjs

소스: [frontend/tests/roomPlaylistQueuePolicy.test.mjs](../../frontend/tests/roomPlaylistQueuePolicy.test.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

테스트 시나리오:

- playing item is frozen; adjacent queued item cannot cross the playing slot, requests still include all IDs
- paused current item remains frozen until skip; queue privileges match owner/requester
- out-of-range indices and invalid moves never produce an order request
- current item must match the video as well as the item ID before any queue mutation
- owner offline preserves ability to submit; no false promise to autoplay
- AUTO ON with no current is distinguished from AUTO OFF and watch disabled
- unknown/errored/pending/disconnected/stale snapshots prohibit queue mutation
- queued item UI cannot assume a status field absent from the public DTO
- 409 feedback distinguishes deleting current item and reordering it without automatic retry
- the RoomPlaylist UI uses the shared revision-aware auto-playback command for skip, no delete-as-skip

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **auto** `(snapshot = current) =>`<br>[frontend/tests/roomPlaylistQueuePolicy.test.mjs:13](../../frontend/tests/roomPlaylistQueuePolicy.test.mjs#L13) | 반환: `({ snapshot, loading: false, pendingCommand: false, error: '', commandError: '' })` |
| **playback** `(snapshot = current) =>`<br>[frontend/tests/roomPlaylistQueuePolicy.test.mjs:14](../../frontend/tests/roomPlaylistQueuePolicy.test.mjs#L14) | 반환: `({ snapshot: {roomId: snapshot.roomId, status:snapshot.status, videoId:snapshot.videoId, revision:snapshot.revision}, loading: false, error: '', clock: null })` |
| **policy** `(p = playlist, x = auto(), y = playback(), connected = true) =>`<br>[frontend/tests/roomPlaylistQueuePolicy.test.mjs:15](../../frontend/tests/roomPlaylistQueuePolicy.test.mjs#L15) | 호출 대상: `playlistQueuePolicy`<br>반환: `playlistQueuePolicy(p, x, y, connected)` |
| **callback@17:116** `() =>`<br>[frontend/tests/roomPlaylistQueuePolicy.test.mjs:17](../../frontend/tests/roomPlaylistQueuePolicy.test.mjs#L17) | 호출 대상: `assert.equal`, `reorderedPlaylistIds`, `assert.deepEqual` |
| **callback@27:95** `() =>`<br>[frontend/tests/roomPlaylistQueuePolicy.test.mjs:27](../../frontend/tests/roomPlaylistQueuePolicy.test.mjs#L27) | 호출 대상: `policy`, `auto`, `playback`, `assert.equal`, `assert.match`, `canRemoveQueuedItem`, `reorderedPlaylistIds` |
| **callback@42:79** `() =>`<br>[frontend/tests/roomPlaylistQueuePolicy.test.mjs:42](../../frontend/tests/roomPlaylistQueuePolicy.test.mjs#L42) | 호출 대상: `assert.equal`, `reorderedPlaylistIds` |
| **callback@50:92** `() =>`<br>[frontend/tests/roomPlaylistQueuePolicy.test.mjs:50](../../frontend/tests/roomPlaylistQueuePolicy.test.mjs#L50) | 호출 대상: `policy`, `assert.equal`, `assert.match`, `canRemoveQueuedItem` |
| **callback@58:81** `() =>`<br>[frontend/tests/roomPlaylistQueuePolicy.test.mjs:58](../../frontend/tests/roomPlaylistQueuePolicy.test.mjs#L58) | 호출 대상: `policy`, `auto`, `playback`, `assert.match`, `assert.equal` |
| **callback@66:83** `() =>`<br>[frontend/tests/roomPlaylistQueuePolicy.test.mjs:66](../../frontend/tests/roomPlaylistQueuePolicy.test.mjs#L66) | 호출 대상: `policy`, `auto`, `playback`, `assert.match` |
| **callback@76:86** `() =>`<br>[frontend/tests/roomPlaylistQueuePolicy.test.mjs:76](../../frontend/tests/roomPlaylistQueuePolicy.test.mjs#L76) | 호출 대상: `auto`, `playback`, `policy`, `assert.equal`, `canRemoveQueuedItem` |
| **callback@97:80** `() =>`<br>[frontend/tests/roomPlaylistQueuePolicy.test.mjs:97](../../frontend/tests/roomPlaylistQueuePolicy.test.mjs#L97) | 호출 대상: `assert.equal`, `Object.hasOwn`, `policy`, `auto`, `playback` |
| **callback@102:100** `() =>`<br>[frontend/tests/roomPlaylistQueuePolicy.test.mjs:102](../../frontend/tests/roomPlaylistQueuePolicy.test.mjs#L102) | 호출 대상: `assert.match`, `playlistFeedback` |
| **callback@109:110** `async () =>`<br>[frontend/tests/roomPlaylistQueuePolicy.test.mjs:109](../../frontend/tests/roomPlaylistQueuePolicy.test.mjs#L109) | 호출 대상: `import`, `readFileSync`, `assert.match`, `assert.doesNotMatch` |

### roomRealtimeModeration.test.mjs

소스: [frontend/tests/roomRealtimeModeration.test.mjs](../../frontend/tests/roomRealtimeModeration.test.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

테스트 시나리오:

- roster invalidation uses the existing client, batches all snapshots and ignores disposed frames/responses

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **flush** `async () =>`<br>[frontend/tests/roomRealtimeModeration.test.mjs:5](../../frontend/tests/roomRealtimeModeration.test.mjs#L5) | 호출 대상: `Promise.resolve` |
| **callback@7:115** `async t =>`<br>[frontend/tests/roomRealtimeModeration.test.mjs:7](../../frontend/tests/roomRealtimeModeration.test.mjs#L7) | 호출 대상: `t.mock.method`, `createRoomRoster`, `createChat`, `flush`, `assert.equal`, `JSON.stringify`, `event`, `assert.deepEqual`, `calls.values`, `resolveSnapshots`, `chat.disconnect`, `roster.dispose` |
| **callback@10:38** `(url, init) =>`<br>[frontend/tests/roomRealtimeModeration.test.mjs:10](../../frontend/tests/roomRealtimeModeration.test.mjs#L10) | 호출 대상: `assert.equal`, `url.split('/').at`, `url.split`, `calls.set`, `calls.get`<br>반환: `new Promise(resolve => pending.set(key, body => resolve(Response.json(body))))` |
| **callback@14:24** `resolve =>`<br>[frontend/tests/roomRealtimeModeration.test.mjs:14](../../frontend/tests/roomRealtimeModeration.test.mjs#L14) | 호출 대상: `pending.set`<br>반환: `pending.set(key, body => resolve(Response.json(body)))` |
| **callback@14:52** `body =>`<br>[frontend/tests/roomRealtimeModeration.test.mjs:14](../../frontend/tests/roomRealtimeModeration.test.mjs#L14) | 호출 대상: `resolve`, `Response.json`<br>반환: `resolve(Response.json(body))` |
| **callback@16:38** `s =>`<br>[frontend/tests/roomRealtimeModeration.test.mjs:16](../../frontend/tests/roomRealtimeModeration.test.mjs#L16) | 값 변경: `rosterState = s` |
| **callback@16:65** `() =>`<br>[frontend/tests/roomRealtimeModeration.test.mjs:16](../../frontend/tests/roomRealtimeModeration.test.mjs#L16) | 호출 대상: `assert.fail`<br>반환: `assert.fail('unexpected denial')` |
| **configure** `configure(config)`<br>[frontend/tests/roomRealtimeModeration.test.mjs:19](../../frontend/tests/roomRealtimeModeration.test.mjs#L19) | 값 변경: `this.config = config` |
| **activate** `activate()`<br>[frontend/tests/roomRealtimeModeration.test.mjs:20](../../frontend/tests/roomRealtimeModeration.test.mjs#L20) | 호출 대상: `this.config.onConnect` |
| **subscribe** `subscribe(topic, receive)`<br>[frontend/tests/roomRealtimeModeration.test.mjs:21](../../frontend/tests/roomRealtimeModeration.test.mjs#L21) | 호출 대상: `handlers.set`<br>반환: `{ unsubscribe() { unsubscribed.push(topic); } }` |
| **unsubscribe** `unsubscribe()`<br>[frontend/tests/roomRealtimeModeration.test.mjs:21](../../frontend/tests/roomRealtimeModeration.test.mjs#L21) | 호출 대상: `unsubscribed.push` |
| **deactivate** `async deactivate()`<br>[frontend/tests/roomRealtimeModeration.test.mjs:22](../../frontend/tests/roomRealtimeModeration.test.mjs#L22) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **message** `message()`<br>[frontend/tests/roomRealtimeModeration.test.mjs:25](../../frontend/tests/roomRealtimeModeration.test.mjs#L25) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **refreshRoster** `() =>`<br>[frontend/tests/roomRealtimeModeration.test.mjs:25](../../frontend/tests/roomRealtimeModeration.test.mjs#L25) | 호출 대상: `roster.refresh` |
| **presence** `s =>`<br>[frontend/tests/roomRealtimeModeration.test.mjs:26](../../frontend/tests/roomRealtimeModeration.test.mjs#L26) | 값 변경: `presenceState = s` |
| **studyStatus** `s =>`<br>[frontend/tests/roomRealtimeModeration.test.mjs:26](../../frontend/tests/roomRealtimeModeration.test.mjs#L26) | 값 변경: `studyState = s` |
| **status** `status =>`<br>[frontend/tests/roomRealtimeModeration.test.mjs:27](../../frontend/tests/roomRealtimeModeration.test.mjs#L27) | 호출 대상: `roster.start`<br>분기 조건: `status === 'connected'` |
| **makeClient** `() =>`<br>[frontend/tests/roomRealtimeModeration.test.mjs:28](../../frontend/tests/roomRealtimeModeration.test.mjs#L28) | 반환: `client` |
| **authorize** `async () =>`<br>[frontend/tests/roomRealtimeModeration.test.mjs:28](../../frontend/tests/roomRealtimeModeration.test.mjs#L28) | 반환: `true` |
| **event** `body =>`<br>[frontend/tests/roomRealtimeModeration.test.mjs:32](../../frontend/tests/roomRealtimeModeration.test.mjs#L32) | 호출 대상: `handlers.get('/topic/rooms/3/members')`, `handlers.get`<br>반환: `handlers.get('/topic/rooms/3/members')({ body })` |
| **resolveSnapshots** `(removed, version) =>`<br>[frontend/tests/roomRealtimeModeration.test.mjs:36](../../frontend/tests/roomRealtimeModeration.test.mjs#L36) | 호출 대상: `pending.get('members')`, `pending.get`, `pending.get('study-status')`, `new Date().toISOString`, `pending.get('presence')`<br>분기 조건: `removed` |

### roomSettings.test.mjs

소스: [frontend/tests/roomSettings.test.mjs](../../frontend/tests/roomSettings.test.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

테스트 시나리오:

- visibility PATCH uses session cookies, strips PUBLIC password and preserves PRIVATE password
- password PATCH sends only newPassword unchanged and accepts empty 204
- settings require exact success status and never automatically retry failed mutations
- settings errors distinguish validation, authority, unavailable endpoint and service failure

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **callback@7:102** `async t =>`<br>[frontend/tests/roomSettings.test.mjs:7](../../frontend/tests/roomSettings.test.mjs#L7) | 호출 대상: `t.mock.method`, `rooms.changeVisibility`, `assert.equal`, `assert.deepEqual` |
| **callback@9:38** `async (url, init) =>`<br>[frontend/tests/roomSettings.test.mjs:9](../../frontend/tests/roomSettings.test.mjs#L9) | 호출 대상: `assert.equal`, `init.headers.get`, `JSON.parse`, `calls.push`, `Response.json`<br>반환: `Response.json({ id: 3, visibility: body.visibility, passwordRequired: body.visibility === 'PRIVATE' })` |
| **callback@25:79** `async t =>`<br>[frontend/tests/roomSettings.test.mjs:25](../../frontend/tests/roomSettings.test.mjs#L25) | 호출 대상: `t.mock.method`, `assert.equal`, `rooms.changePassword` |
| **callback@26:38** `async (url, init) =>`<br>[frontend/tests/roomSettings.test.mjs:26](../../frontend/tests/roomSettings.test.mjs#L26) | 호출 대상: `assert.equal`, `init.headers.get`, `assert.deepEqual`, `JSON.parse`<br>반환: `new Response(null, { status: 204 })` |
| **callback@37:94** `async t =>`<br>[frontend/tests/roomSettings.test.mjs:37](../../frontend/tests/roomSettings.test.mjs#L37) | 호출 대상: `t.mock.method`, `fetch.mock.mockImplementation`, `fetch.mock.callCount`, `assert.rejects`, `action`, `assert.equal`, `rooms.changeVisibility`, `rooms.changePassword` |
| **callback@39:25** `() =>`<br>[frontend/tests/roomSettings.test.mjs:39](../../frontend/tests/roomSettings.test.mjs#L39) | 호출 대상: `rooms.changeVisibility`<br>반환: `rooms.changeVisibility(3, { visibility: 'PUBLIC' })` |
| **callback@39:84** `() =>`<br>[frontend/tests/roomSettings.test.mjs:39](../../frontend/tests/roomSettings.test.mjs#L39) | 호출 대상: `rooms.changePassword`<br>반환: `rooms.changePassword(3, 'abcdefgh')` |
| **callback@41:37** `async () =>`<br>[frontend/tests/roomSettings.test.mjs:41](../../frontend/tests/roomSettings.test.mjs#L41) | 호출 대상: `Response.json`<br>반환: `Response.json({}, { status })` |
| **callback@43:38** `error =>`<br>[frontend/tests/roomSettings.test.mjs:43](../../frontend/tests/roomSettings.test.mjs#L43) | 반환: `error.status === status` |
| **callback@47:33** `async () =>`<br>[frontend/tests/roomSettings.test.mjs:47](../../frontend/tests/roomSettings.test.mjs#L47) | 반환: `new Response(null, { status: 204 })` |
| **callback@49:33** `async () =>`<br>[frontend/tests/roomSettings.test.mjs:49](../../frontend/tests/roomSettings.test.mjs#L49) | 호출 대상: `Response.json`<br>반환: `Response.json({})` |
| **callback@53:101** `() =>`<br>[frontend/tests/roomSettings.test.mjs:53](../../frontend/tests/roomSettings.test.mjs#L53) | 호출 대상: `assert.match`, `feedback`, `assert.equal`, `roomSettingsFeedback` |
| **feedback** `(status, code = '') =>`<br>[frontend/tests/roomSettings.test.mjs:54](../../frontend/tests/roomSettings.test.mjs#L54) | 호출 대상: `roomSettingsFeedback`<br>반환: `roomSettingsFeedback(new ApiError(status, code, 'untrusted detail'), 3)` |

### roomStudyStatus.test.mjs

소스: [frontend/tests/roomStudyStatus.test.mjs](../../frontend/tests/roomStudyStatus.test.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

테스트 시나리오:

- validates snapshot/event fields and rejects wrong room, duplicate members and invalid states
- REST uses session credentials and abort signal, errors do not mean IDLE
- buffers initial events and merges per member; subsequent events only replace that member
- failed initial fetch retries without losing events; permission errors stop and clear state
- late responses and events cannot cross connection lifetime; reconnect obtains fresh snapshot
- server time plus monotonic elapsed catches up without client clock skew; paused and idle do not tick
- all topics subscribe on one socket before REST; study status never sends and cleans up
- failed refresh cannot replay old buffered events over a later successful snapshot

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **member** `(status = 'STUDYING', memberId = 'a') =>`<br>[frontend/tests/roomStudyStatus.test.mjs:7](../../frontend/tests/roomStudyStatus.test.mjs#L7) | 분기 조건: `status === 'IDLE'`; `status === 'STUDYING'`<br>반환: `({ memberId, sessionId: status === 'IDLE' ? null : 41, status, accumulatedSeconds: status === 'IDLE' ? 0 : 600, lastResumedAt: status === 'STUDYING' ? '2026-10-20T02:25:00Z' : null })` |
| **snapshot** `(members = [member()]) =>`<br>[frontend/tests/roomStudyStatus.test.mjs:8](../../frontend/tests/roomStudyStatus.test.mjs#L8) | 반환: `({ roomId: 3, serverTime: time, members })` |
| **event** `(status, id = 'a') =>`<br>[frontend/tests/roomStudyStatus.test.mjs:9](../../frontend/tests/roomStudyStatus.test.mjs#L9) | 호출 대상: `member`<br>반환: `({ roomId: 3, occurredAt: time, member: member(status, id) })` |
| **flush** `async () =>`<br>[frontend/tests/roomStudyStatus.test.mjs:10](../../frontend/tests/roomStudyStatus.test.mjs#L10) | 호출 대상: `Promise.resolve` |
| **callback@12:102** `() =>`<br>[frontend/tests/roomStudyStatus.test.mjs:12](../../frontend/tests/roomStudyStatus.test.mjs#L12) | 호출 대상: `assert.deepEqual`, `parseStudySnapshot`, `snapshot`, `parseStudyEvent`, `event`, `member`, `assert.throws` |
| **callback@18:19** `() =>`<br>[frontend/tests/roomStudyStatus.test.mjs:18](../../frontend/tests/roomStudyStatus.test.mjs#L18) | 호출 대상: `parseStudySnapshot`<br>반환: `parseStudySnapshot(bad, 3)` |
| **callback@20:17** `() =>`<br>[frontend/tests/roomStudyStatus.test.mjs:20](../../frontend/tests/roomStudyStatus.test.mjs#L20) | 호출 대상: `parseStudyEvent`, `event`<br>반환: `parseStudyEvent({ ...event('PAUSED'), roomId: 4 }, 3)` |
| **callback@23:81** `async t =>`<br>[frontend/tests/roomStudyStatus.test.mjs:23](../../frontend/tests/roomStudyStatus.test.mjs#L23) | 호출 대상: `t.mock.method`, `assert.deepEqual`, `getRoomStudyStatus`, `snapshot`, `assert.equal`, `assert.rejects`<br>값 변경: `status = code` |
| **callback@25:38** `async (url, init) =>`<br>[frontend/tests/roomStudyStatus.test.mjs:25](../../frontend/tests/roomStudyStatus.test.mjs#L25) | 호출 대상: `JSON.stringify`, `snapshot`<br>값 변경: `call = { url, init }`<br>반환: `new Response(JSON.stringify(snapshot()), { status, headers: { 'content-type': 'application/json' } })` |
| **callback@31:105** `e =>`<br>[frontend/tests/roomStudyStatus.test.mjs:31](../../frontend/tests/roomStudyStatus.test.mjs#L31) | 반환: `e.status === code` |
| **callback@34:98** `async () =>`<br>[frontend/tests/roomStudyStatus.test.mjs:34](../../frontend/tests/roomStudyStatus.test.mjs#L34) | 호출 대상: `createRoomStudyStatus`, `controller.receive`, `JSON.stringify`, `event`, `controller.start`, `controller.refresh`, `assert.equal`, `resolve`, `snapshot`, `member`, `flush`, `latest.members.get`, `latest.members.has`, `controller.dispose` |
| **callback@36:47** `s =>`<br>[frontend/tests/roomStudyStatus.test.mjs:36](../../frontend/tests/roomStudyStatus.test.mjs#L36) | 값 변경: `latest = s` |
| **callback@36:69** `() =>`<br>[frontend/tests/roomStudyStatus.test.mjs:36](../../frontend/tests/roomStudyStatus.test.mjs#L36) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@36:90** `() =>`<br>[frontend/tests/roomStudyStatus.test.mjs:36](../../frontend/tests/roomStudyStatus.test.mjs#L36) | 반환: `new Promise(r => { resolve = r; })` |
| **callback@36:126** `r =>`<br>[frontend/tests/roomStudyStatus.test.mjs:36](../../frontend/tests/roomStudyStatus.test.mjs#L36) | 값 변경: `resolve = r` |
| **callback@36:153** `() =>`<br>[frontend/tests/roomStudyStatus.test.mjs:36](../../frontend/tests/roomStudyStatus.test.mjs#L36) | 반환: `1000` |
| **callback@51:100** `async () =>`<br>[frontend/tests/roomStudyStatus.test.mjs:51](../../frontend/tests/roomStudyStatus.test.mjs#L51) | 호출 대상: `createRoomStudyStatus`, `controller.start`, `controller.receive`, `JSON.stringify`, `event`, `flush`, `assert.equal`, `assert.ok`, `controller.refresh`, `latest.members.get` |
| **callback@53:47** `s =>`<br>[frontend/tests/roomStudyStatus.test.mjs:53](../../frontend/tests/roomStudyStatus.test.mjs#L53) | 값 변경: `latest = s` |
| **callback@53:69** `() =>`<br>[frontend/tests/roomStudyStatus.test.mjs:53](../../frontend/tests/roomStudyStatus.test.mjs#L53) | 반환: `denied++` |
| **callback@53:85** `async () =>`<br>[frontend/tests/roomStudyStatus.test.mjs:53](../../frontend/tests/roomStudyStatus.test.mjs#L53) | 호출 대상: `snapshot`<br>분기 조건: `calls === 1`; `calls === 2`<br>예외: `new Error('network')`; `new ApiError(403, '', 'denied')`<br>반환: `snapshot()` |
| **callback@63:102** `async () =>`<br>[frontend/tests/roomStudyStatus.test.mjs:63](../../frontend/tests/roomStudyStatus.test.mjs#L63) | 호출 대상: `createRoomStudyStatus`, `controller.start`, `controller.dispose`, `resolve`, `snapshot`, `flush`, `controller.receive`, `JSON.stringify`, `event`, `assert.equal`, `next.start`, `latest.members.get`, `next.dispose` |
| **callback@65:47** `s =>`<br>[frontend/tests/roomStudyStatus.test.mjs:65](../../frontend/tests/roomStudyStatus.test.mjs#L65) | 값 변경: `latest = s` |
| **callback@65:69** `() =>`<br>[frontend/tests/roomStudyStatus.test.mjs:65](../../frontend/tests/roomStudyStatus.test.mjs#L65) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@65:90** `(_, abort) =>`<br>[frontend/tests/roomStudyStatus.test.mjs:65](../../frontend/tests/roomStudyStatus.test.mjs#L65) | 값 변경: `signal = abort`<br>반환: `new Promise(r => { resolve = r; })` |
| **callback@65:141** `r =>`<br>[frontend/tests/roomStudyStatus.test.mjs:65](../../frontend/tests/roomStudyStatus.test.mjs#L65) | 값 변경: `resolve = r` |
| **callback@68:41** `s =>`<br>[frontend/tests/roomStudyStatus.test.mjs:68](../../frontend/tests/roomStudyStatus.test.mjs#L68) | 값 변경: `latest = s` |
| **callback@68:63** `() =>`<br>[frontend/tests/roomStudyStatus.test.mjs:68](../../frontend/tests/roomStudyStatus.test.mjs#L68) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@68:84** `async () =>`<br>[frontend/tests/roomStudyStatus.test.mjs:68](../../frontend/tests/roomStudyStatus.test.mjs#L68) | 호출 대상: `snapshot`, `member`<br>반환: `snapshot([member('IDLE')])` |
| **callback@72:110** `() =>`<br>[frontend/tests/roomStudyStatus.test.mjs:72](../../frontend/tests/roomStudyStatus.test.mjs#L72) | 호출 대상: `Date.parse`, `assert.equal`, `displayedStudySeconds`, `member`, `timedStudySeconds` |
| **callback@81:96** `async t =>`<br>[frontend/tests/roomStudyStatus.test.mjs:81](../../frontend/tests/roomStudyStatus.test.mjs#L81) | 호출 대상: `t.mock.method`, `createChat`, `flush`, `assert.deepEqual`, `order.slice`, `assert.ok`, `order.includes`, `callbacks.get('/topic/rooms/3/study-status')`, `callbacks.get`, `JSON.stringify`, `event`, `assert.equal`, `latest.members.get`, `chat.refreshStudyStatus`, `chat.disconnect` |
| **callback@83:38** `async url =>`<br>[frontend/tests/roomStudyStatus.test.mjs:83](../../frontend/tests/roomStudyStatus.test.mjs#L83) | 호출 대상: `order.push`, `JSON.stringify`, `url.endsWith`, `snapshot`<br>분기 조건: `url.endsWith('/presence')`<br>반환: `new Response(JSON.stringify(url.endsWith('/presence') ? { roomId: 3, version: 1, onlineCount: 1, onlineMemberIds: ['a'] } : snapshot()), { headers: { 'content-type': 'application/json' } })` |
| **configure** `configure(config)`<br>[frontend/tests/roomStudyStatus.test.mjs:87](../../frontend/tests/roomStudyStatus.test.mjs#L87) | 값 변경: `this.config = config` |
| **activate** `activate()`<br>[frontend/tests/roomStudyStatus.test.mjs:87](../../frontend/tests/roomStudyStatus.test.mjs#L87) | 호출 대상: `this.config.onConnect`<br>값 변경: `this.connected = true` |
| **subscribe** `subscribe(topic, callback)`<br>[frontend/tests/roomStudyStatus.test.mjs:88](../../frontend/tests/roomStudyStatus.test.mjs#L88) | 호출 대상: `order.push`, `callbacks.set`<br>반환: `{ unsubscribe() { removed.push(topic); } }` |
| **unsubscribe** `unsubscribe()`<br>[frontend/tests/roomStudyStatus.test.mjs:88](../../frontend/tests/roomStudyStatus.test.mjs#L88) | 호출 대상: `removed.push` |
| **publish** `publish(frame)`<br>[frontend/tests/roomStudyStatus.test.mjs:89](../../frontend/tests/roomStudyStatus.test.mjs#L89) | 호출 대상: `sent.push` |
| **deactivate** `async deactivate()`<br>[frontend/tests/roomStudyStatus.test.mjs:89](../../frontend/tests/roomStudyStatus.test.mjs#L89) | 값 변경: `this.connected = false` |
| **message** `message()`<br>[frontend/tests/roomStudyStatus.test.mjs:91](../../frontend/tests/roomStudyStatus.test.mjs#L91) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **status** `status()`<br>[frontend/tests/roomStudyStatus.test.mjs:91](../../frontend/tests/roomStudyStatus.test.mjs#L91) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **presence** `presence()`<br>[frontend/tests/roomStudyStatus.test.mjs:91](../../frontend/tests/roomStudyStatus.test.mjs#L91) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **studyStatus** `studyStatus(s)`<br>[frontend/tests/roomStudyStatus.test.mjs:91](../../frontend/tests/roomStudyStatus.test.mjs#L91) | 값 변경: `latest = s` |
| **makeClient** `() =>`<br>[frontend/tests/roomStudyStatus.test.mjs:92](../../frontend/tests/roomStudyStatus.test.mjs#L92) | 반환: `client` |
| **authorize** `async () =>`<br>[frontend/tests/roomStudyStatus.test.mjs:92](../../frontend/tests/roomStudyStatus.test.mjs#L92) | 반환: `true` |
| **callback@103:91** `async () =>`<br>[frontend/tests/roomStudyStatus.test.mjs:103](../../frontend/tests/roomStudyStatus.test.mjs#L103) | 호출 대상: `createRoomStudyStatus`, `controller.start`, `flush`, `controller.refresh`, `controller.receive`, `JSON.stringify`, `event`, `reject`, `assert.equal`, `latest.members.get`, `controller.dispose` |
| **callback@105:47** `s =>`<br>[frontend/tests/roomStudyStatus.test.mjs:105](../../frontend/tests/roomStudyStatus.test.mjs#L105) | 값 변경: `latest = s` |
| **callback@105:69** `() =>`<br>[frontend/tests/roomStudyStatus.test.mjs:105](../../frontend/tests/roomStudyStatus.test.mjs#L105) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@105:90** `async () =>`<br>[frontend/tests/roomStudyStatus.test.mjs:105](../../frontend/tests/roomStudyStatus.test.mjs#L105) | 호출 대상: `snapshot`, `member`<br>분기 조건: `calls === 2`<br>반환: `new Promise((_, r) => { reject = r; })`; `snapshot([member('IDLE')])` |
| **callback@106:50** `(_, r) =>`<br>[frontend/tests/roomStudyStatus.test.mjs:106](../../frontend/tests/roomStudyStatus.test.mjs#L106) | 값 변경: `reject = r` |

### roomVisibility.test.mjs

소스: [frontend/tests/roomVisibility.test.mjs](../../frontend/tests/roomVisibility.test.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

테스트 시나리오:

- private passwords count code points and UTF-8 bytes without trimming
- creation uses cookie POST and sends the private password unchanged only for PRIVATE
- create propagates server validation errors and requires 201
- available filter includes private rooms and excludes closed and full rooms

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **callback@5:78** `() =>`<br>[frontend/tests/roomVisibility.test.mjs:5](../../frontend/tests/roomVisibility.test.mjs#L5) | 호출 대상: `'😀'.repeat`, `'a'.repeat`, `'한'.repeat`, `assert.ok`, `privateRoomPasswordError`, `JSON.stringify`, `assert.equal` |
| **callback@14:93** `async t =>`<br>[frontend/tests/roomVisibility.test.mjs:14](../../frontend/tests/roomVisibility.test.mjs#L14) | 호출 대상: `t.mock.method`, `rooms.create`, `assert.deepEqual`, `assert.equal` |
| **callback@16:38** `async (url, init) =>`<br>[frontend/tests/roomVisibility.test.mjs:16](../../frontend/tests/roomVisibility.test.mjs#L16) | 호출 대상: `calls.push`, `JSON.parse`, `assert.equal`, `init.headers.get`, `Response.json`<br>반환: `Response.json({ id: 1, visibility: 'PRIVATE', passwordRequired: true }, { status: 201 })` |
| **callback@33:69** `async t =>`<br>[frontend/tests/roomVisibility.test.mjs:33](../../frontend/tests/roomVisibility.test.mjs#L33) | 호출 대상: `t.mock.method`, `assert.rejects`, `rooms.create`, `fetch.mock.mockImplementation` |
| **callback@34:52** `async () =>`<br>[frontend/tests/roomVisibility.test.mjs:34](../../frontend/tests/roomVisibility.test.mjs#L34) | 호출 대상: `Response.json`<br>반환: `Response.json({ title: 'Bad Request' }, { status: 400 })` |
| **callback@35:73** `err =>`<br>[frontend/tests/roomVisibility.test.mjs:35](../../frontend/tests/roomVisibility.test.mjs#L35) | 반환: `err.status === 400` |
| **callback@36:33** `async () =>`<br>[frontend/tests/roomVisibility.test.mjs:36](../../frontend/tests/roomVisibility.test.mjs#L36) | 호출 대상: `Response.json`<br>반환: `Response.json({ id: 1 })` |
| **callback@40:84** `() =>`<br>[frontend/tests/roomVisibility.test.mjs:40](../../frontend/tests/roomVisibility.test.mjs#L40) | 호출 대상: `assert.equal`, `isRoomAvailable`, `isPrivateRoom` |

### statistics-preview.mjs

소스: [frontend/tests/statistics-preview.mjs](../../frontend/tests/statistics-preview.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **json** `function json(res, data, status = 200)`<br>[frontend/tests/statistics-preview.mjs:10](../../frontend/tests/statistics-preview.mjs#L10) | 호출 대상: `res.writeHead`, `res.end`, `JSON.stringify` |
| **callback@13:14** `async (req, res) =>`<br>[frontend/tests/statistics-preview.mjs:13](../../frontend/tests/statistics-preview.mjs#L13) | 호출 대상: `json`, `path.startsWith`, `path.split('/').pop`, `path.split`, `Array.from`, `dailyStudyTimes.at`, `dailyStudyTimes.reduce`, `/^\/api\/study-sessions\/1\/(pause\|resume\|finish)$/.test`, `resolve`, `file.startsWith`, `res.writeHead`, `res.end`, `readFile`, `extname`<br>분기 조건: `path === '/api/study-rooms/members/me'`; `path === '/api/me'`; `path === '/api/study-sessions/me/active'`; `session && session.status !== 'COMPLETED'`; `path === '/api/study-sessions/me'`; `path.startsWith('/api/study-sessions/statistics/')`; `range === 'today'`; `range === 'week'`; `req.method === 'POST' && path === '/api/study-sessions'`; `req.method === 'POST' && session && /^\/api\/study-sessions\/1\/(pause\|resume\|finish)$/.test(path)`; `action === 'finish'`; `action === 'pause'`; `action === 'resume'`; `path.startsWith('/api/')`; `path.startsWith('/assets/')`; `!file.startsWith(root + sep)`; `extname(file) === '.js'`; `extname(file) === '.css'`<br>값 변경: `session = { id: 1, roomId: 1, memberId, status: 'STUDYING', startedAt: '2026-10-16T01:00:00Z', lastResumedAt: '2026-10-16T01:00:00Z', endedAt: null, accumulatedSeconds: 0, currentStudySeconds: 0 }`; `savedSeconds = action === 'finish' ? 360 : 120`; `session = { ...session, status: action === 'pause' ? 'PAUSED' : action === 'resume' ? 'STUDYING' : 'COMPLETED', currentStudySeconds: savedSeconds, accumulatedSeconds: savedSeconds }`<br>반환: `json(res, { roomId: 1 })`; `json(res, { id: memberId, name: '통계 화면 테스트' })`; `session && session.status !== 'COMPLETED' ? json(res, session) : json(res, { title: 'SESSION_NOT_FOUND' }, 404)`; `json(res, { content: [], page: { number: 0, totalPages: 0, totalElements: 0 } })`; `json(res, { startDate: dailyStudyTimes[0].date, endDate: dailyStudyTimes.at(-1).date, totalStudySeconds: dailyStudyTimes.reduce((sum, d) => sum + d.studySeconds, 0), dailyStudyTimes })`; `json(res, session, 201)`; `json(res, session)`; `json(res, { detail: 'Preview fixture does not implement this API.' }, 404)`; `res.end()` |
| **callback@24:59** `(_, i) =>`<br>[frontend/tests/statistics-preview.mjs:24](../../frontend/tests/statistics-preview.mjs#L24) | 호출 대상: `String(day).padStart`, `String`<br>분기 조건: `day === 16`; `day === 14`<br>반환: `{ date: ˋ2026-10-${String(day).padStart(2, '0')}ˋ, studySeconds: day === 16 ? savedSeconds : day === 14 ? 3600 : 0 }` |
| **callback@28:140** `(sum, d) =>`<br>[frontend/tests/statistics-preview.mjs:28](../../frontend/tests/statistics-preview.mjs#L28) | 반환: `sum + d.studySeconds` |
| **callback@47:30** `() =>`<br>[frontend/tests/statistics-preview.mjs:47](../../frontend/tests/statistics-preview.mjs#L47) | 호출 대상: `console.log`<br>반환: `console.log('Fixture UI: http://127.0.0.1:4174/study?roomId=1')` |

### stomp-fixture.mjs

소스: [frontend/tests/stomp-fixture.mjs](../../frontend/tests/stomp-fixture.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **attachChatFixture** `export function attachChatFixture(server, getMembership = () => 1)`<br>[frontend/tests/stomp-fixture.mjs:3](../../frontend/tests/stomp-fixture.mjs#L3) | 호출 대상: `wss.on`<br>반환: `{ disconnectUnauthorized() { for (const socket of wss.clients) { if ([...socket.subscriptions.values()].some(topic => !['chat', 'presence', 'study-status', 'members', 'playlist', 'watch-settings', 'playback', 'auto-playback'].some(name => topic === '/topic/rooms/' + getMembership() + '/' + name))) socket.close(1008); } }, close() { for (const socket of ws…` |
| **callback@3:59** `() =>`<br>[frontend/tests/stomp-fixture.mjs:3](../../frontend/tests/stomp-fixture.mjs#L3) | 반환: `1` |
| **presenceTopic** `() =>`<br>[frontend/tests/stomp-fixture.mjs:9](../../frontend/tests/stomp-fixture.mjs#L9) | 호출 대상: `getMembership`<br>반환: `"/topic/rooms/" + getMembership() + "/presence"` |
| **presence** `() =>`<br>[frontend/tests/stomp-fixture.mjs:10](../../frontend/tests/stomp-fixture.mjs#L10) | 호출 대상: `getMembership`<br>반환: `({ roomId: getMembership(), version, onlineMemberIds: online, onlineCount: online.length })` |
| **syncPresence** `function syncPresence()`<br>[frontend/tests/stomp-fixture.mjs:11](../../frontend/tests/stomp-fixture.mjs#L11) | 호출 대상: `[...wss.clients].some`, `JSON.stringify`, `presenceTopic`, `send`, `presence`<br>분기 조건: `present`; `JSON.stringify(next) === JSON.stringify(online)`; `peer.readyState !== WebSocket.OPEN`; `destination === presenceTopic()`<br>값 변경: `online = next` |
| **callback@12:43** `s =>`<br>[frontend/tests/stomp-fixture.mjs:12](../../frontend/tests/stomp-fixture.mjs#L12) | 호출 대상: `[...s.subscriptions.values()].includes`, `s.subscriptions.values`, `presenceTopic`<br>반환: `s.readyState === WebSocket.OPEN && [...s.subscriptions.values()].includes(presenceTopic())` |
| **send** `(socket, command, headers, body = '') =>`<br>[frontend/tests/stomp-fixture.mjs:23](../../frontend/tests/stomp-fixture.mjs#L23) | 호출 대상: `socket.send`, `Object.entries(headers).map(([k, v]) => k + ':' + v).join`, `Object.entries(headers).map`, `Object.entries`<br>반환: `socket.send(command + '\n' + Object.entries(headers).map(([k, v]) => k + ':' + v).join('\n') + '\n\n' + body + '\0')` |
| **callback@23:114** `([k, v]) =>`<br>[frontend/tests/stomp-fixture.mjs:23](../../frontend/tests/stomp-fixture.mjs#L23) | 반환: `k + ':' + v` |
| **callback@24:24** `socket =>`<br>[frontend/tests/stomp-fixture.mjs:24](../../frontend/tests/stomp-fixture.mjs#L24) | 호출 대상: `socket.on`<br>값 변경: `socket.subscriptions = new Map()` |
| **callback@27:26** `bytes =>`<br>[frontend/tests/stomp-fixture.mjs:27](../../frontend/tests/stomp-fixture.mjs#L27) | 호출 대상: `bytes.toString().split('\0').filter`, `bytes.toString().split`, `bytes.toString`, `raw.replace`, `frame.indexOf`, `frame.slice(0, split).split`, `frame.slice`, `Object.fromEntries`, `lines.map`, `send`, `['chat', 'presence', 'study-status', 'members', 'playlist', 'watch-settings', 'playback', 'auto-playback'].some`, `reject`, `socket.subscriptions.set`, `syncPresence`, `getMembership`, `JSON.parse`, `content.trim`, `new Date().toISOString`, `String`, `JSON.stringify`, `socket.subscriptions.delete`, `socket.close`<br>분기 조건: `command === 'CONNECT' \|\| command === 'STOMP'`; `command === 'SUBSCRIBE'`; `!['chat', 'presence', 'study-status', 'members', 'playlist', 'watch-settings', 'playback', 'auto-playback'].some(topic => headers.destination === '/topic/rooms/' + getMembership() + '/' + topic)`; `command === 'SEND'`; `headers.destination !== '/app/rooms/' + getMembership() + '/chat.send'`; `typeof content !== 'string' \|\| !content.trim() \|\| content.length > 500`; `peer.readyState !== WebSocket.OPEN`; `destination === topic`; `command === 'UNSUBSCRIBE'`; `command === 'DISCONNECT'`<br>값 변경: `content = JSON.parse(body).content` |
| **callback@28:61** `frame =>`<br>[frontend/tests/stomp-fixture.mjs:28](../../frontend/tests/stomp-fixture.mjs#L28) | 호출 대상: `frame.trim`<br>반환: `frame.trim()` |
| **callback@32:54** `line =>`<br>[frontend/tests/stomp-fixture.mjs:32](../../frontend/tests/stomp-fixture.mjs#L32) | 호출 대상: `line.indexOf`, `line.slice`<br>반환: `[line.slice(0, i), line.slice(i + 1)]` |
| **reject** `() =>`<br>[frontend/tests/stomp-fixture.mjs:34](../../frontend/tests/stomp-fixture.mjs#L34) | 호출 대상: `send`, `socket.close` |
| **callback@37:128** `topic =>`<br>[frontend/tests/stomp-fixture.mjs:37](../../frontend/tests/stomp-fixture.mjs#L37) | 호출 대상: `getMembership`<br>반환: `headers.destination === '/topic/rooms/' + getMembership() + '/' + topic` |
| **disconnectUnauthorized** `disconnectUnauthorized()`<br>[frontend/tests/stomp-fixture.mjs:59](../../frontend/tests/stomp-fixture.mjs#L59) | 호출 대상: `[...socket.subscriptions.values()].some`, `socket.subscriptions.values`, `socket.close`<br>분기 조건: `[...socket.subscriptions.values()].some(topic => !['chat', 'presence', 'study-status', 'members', 'playlist', 'watch-settings', 'playback', 'auto-playback'].some(name => topic === '/topic/rooms/' + getMembership() + '/' + name))` |
| **callback@61:53** `topic =>`<br>[frontend/tests/stomp-fixture.mjs:61](../../frontend/tests/stomp-fixture.mjs#L61) | 호출 대상: `['chat', 'presence', 'study-status', 'members', 'playlist', 'watch-settings', 'playback', 'auto-playback'].some`<br>반환: `!['chat', 'presence', 'study-status', 'members', 'playlist', 'watch-settings', 'playback', 'auto-playback'].some(name => topic === '/topic/rooms/' + getMembership() + '/' + name)` |
| **callback@61:175** `name =>`<br>[frontend/tests/stomp-fixture.mjs:61](../../frontend/tests/stomp-fixture.mjs#L61) | 호출 대상: `getMembership`<br>반환: `topic === '/topic/rooms/' + getMembership() + '/' + name` |
| **close** `close()`<br>[frontend/tests/stomp-fixture.mjs:64](../../frontend/tests/stomp-fixture.mjs#L64) | 호출 대상: `socket.terminate`<br>반환: `new Promise(resolve => wss.close(resolve))` |
| **callback@64:88** `resolve =>`<br>[frontend/tests/stomp-fixture.mjs:64](../../frontend/tests/stomp-fixture.mjs#L64) | 호출 대상: `wss.close`<br>반환: `wss.close(resolve)` |
| **publishRoomEvent** `publishRoomEvent(topic, event)`<br>[frontend/tests/stomp-fixture.mjs:66](../../frontend/tests/stomp-fixture.mjs#L66) | 호출 대상: `getMembership`, `send`, `JSON.stringify`<br>분기 조건: `peer.readyState !== WebSocket.OPEN`; `subscribed === destination` |
| **publishStudyStatus** `publishStudyStatus(member, roomId = getMembership())`<br>[frontend/tests/stomp-fixture.mjs:76](../../frontend/tests/stomp-fixture.mjs#L76) | 호출 대상: `new Date().toISOString`, `send`, `JSON.stringify`<br>분기 조건: `peer.readyState !== WebSocket.OPEN`; `destination === topic` |

### studyRoomChat.test.mjs

소스: [frontend/tests/studyRoomChat.test.mjs](../../frontend/tests/studyRoomChat.test.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

테스트 시나리오:

- same-origin ws/wss URLs, Java whitespace and UTF-16 limit
- server messages validate room and ID, deduplicate, and display Korean time
- authenticated connection subscribes only own room and sends content only without optimistic messages
- authorization failure and navigation during authorization never open sockets
- STOMP errors, transport errors and closure stop reconnects and reject further sends
- new connection waits for previous socket cleanup

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **tick** `() =>`<br>[frontend/tests/studyRoomChat.test.mjs:5](../../frontend/tests/studyRoomChat.test.mjs#L5) | 반환: `new Promise(resolve => setTimeout(resolve, 0))` |
| **callback@5:32** `resolve =>`<br>[frontend/tests/studyRoomChat.test.mjs:5](../../frontend/tests/studyRoomChat.test.mjs#L5) | 호출 대상: `setTimeout`<br>반환: `setTimeout(resolve, 0)` |
| **fixture** `function fixture(authorize = async () => true)`<br>[frontend/tests/studyRoomChat.test.mjs:6](../../frontend/tests/studyRoomChat.test.mjs#L6) | 호출 대상: `createChat`<br>반환: `{ chat, client, events, received, sent, subscriptions }` |
| **callback@6:30** `async () =>`<br>[frontend/tests/studyRoomChat.test.mjs:6](../../frontend/tests/studyRoomChat.test.mjs#L6) | 반환: `true` |
| **configure** `configure(config)`<br>[frontend/tests/studyRoomChat.test.mjs:10](../../frontend/tests/studyRoomChat.test.mjs#L10) | 값 변경: `this.config = config` |
| **activate** `activate()`<br>[frontend/tests/studyRoomChat.test.mjs:11](../../frontend/tests/studyRoomChat.test.mjs#L11) | 호출 대상: `this.config.onConnect`<br>값 변경: `this.connected = true` |
| **subscribe** `subscribe(destination, callback)`<br>[frontend/tests/studyRoomChat.test.mjs:12](../../frontend/tests/studyRoomChat.test.mjs#L12) | 호출 대상: `subscriptions.push`<br>값 변경: `this.receive = callback` |
| **publish** `publish(frame)`<br>[frontend/tests/studyRoomChat.test.mjs:13](../../frontend/tests/studyRoomChat.test.mjs#L13) | 호출 대상: `sent.push` |
| **deactivate** `async deactivate(options)`<br>[frontend/tests/studyRoomChat.test.mjs:14](../../frontend/tests/studyRoomChat.test.mjs#L14) | 호출 대상: `assert.deepEqual`<br>값 변경: `this.connected = false` |
| **message** `m =>`<br>[frontend/tests/studyRoomChat.test.mjs:16](../../frontend/tests/studyRoomChat.test.mjs#L16) | 호출 대상: `received.push`<br>반환: `received.push(m)` |
| **status** `(...args) =>`<br>[frontend/tests/studyRoomChat.test.mjs:16](../../frontend/tests/studyRoomChat.test.mjs#L16) | 호출 대상: `events.push`<br>반환: `events.push(args)` |
| **makeClient** `() =>`<br>[frontend/tests/studyRoomChat.test.mjs:17](../../frontend/tests/studyRoomChat.test.mjs#L17) | 반환: `client` |
| **callback@20:67** `() =>`<br>[frontend/tests/studyRoomChat.test.mjs:20](../../frontend/tests/studyRoomChat.test.mjs#L20) | 호출 대상: `assert.equal`, `chatUrl`, `assert.throws`, `chatContent`, `'😀'.repeat` |
| **callback@23:17** `() =>`<br>[frontend/tests/studyRoomChat.test.mjs:23](../../frontend/tests/studyRoomChat.test.mjs#L23) | 호출 대상: `chatContent`<br>반환: `chatContent(' \n\t\u3000')` |
| **callback@24:17** `() =>`<br>[frontend/tests/studyRoomChat.test.mjs:24](../../frontend/tests/studyRoomChat.test.mjs#L24) | 호출 대상: `chatContent`, `'😀'.repeat`<br>반환: `chatContent('😀'.repeat(251))` |
| **callback@25:17** `() =>`<br>[frontend/tests/studyRoomChat.test.mjs:25](../../frontend/tests/studyRoomChat.test.mjs#L25) | 호출 대상: `chatContent`, `'a'.repeat`<br>반환: `chatContent('a'.repeat(500) + ' ')` |
| **callback@29:84** `() =>`<br>[frontend/tests/studyRoomChat.test.mjs:29](../../frontend/tests/studyRoomChat.test.mjs#L29) | 호출 대상: `assert.deepEqual`, `parseChat`, `JSON.stringify`, `assert.throws`, `appendChat`, `assert.equal`, `chatTime`, `new Intl.DateTimeFormat("ko-KR", { timeZone: "Asia/Seoul", month: "numeric", day: "numeric", hour: "2-digit", minute: "2-digit" }).format` |
| **callback@31:17** `() =>`<br>[frontend/tests/studyRoomChat.test.mjs:31](../../frontend/tests/studyRoomChat.test.mjs#L31) | 호출 대상: `parseChat`, `JSON.stringify`<br>반환: `parseChat(JSON.stringify(message), 4)` |
| **callback@32:17** `() =>`<br>[frontend/tests/studyRoomChat.test.mjs:32](../../frontend/tests/studyRoomChat.test.mjs#L32) | 호출 대상: `parseChat`<br>반환: `parseChat('{}', 3)` |
| **callback@33:17** `() =>`<br>[frontend/tests/studyRoomChat.test.mjs:33](../../frontend/tests/studyRoomChat.test.mjs#L33) | 호출 대상: `parseChat`, `JSON.stringify`<br>반환: `parseChat(JSON.stringify({ ...message, createdAt: 'invalid' }), 3)` |
| **callback@38:110** `async () =>`<br>[frontend/tests/studyRoomChat.test.mjs:38](../../frontend/tests/studyRoomChat.test.mjs#L38) | 호출 대상: `fixture`, `tick`, `assert.deepEqual`, `assert.equal`, `f.chat.send`, `f.client.receive`, `JSON.stringify`, `f.chat.disconnect`, `assert.throws` |
| **callback@49:17** `() =>`<br>[frontend/tests/studyRoomChat.test.mjs:49](../../frontend/tests/studyRoomChat.test.mjs#L49) | 호출 대상: `f.chat.send`<br>반환: `f.chat.send('later')` |
| **callback@53:86** `async () =>`<br>[frontend/tests/studyRoomChat.test.mjs:53](../../frontend/tests/studyRoomChat.test.mjs#L53) | 호출 대상: `fixture`, `tick`, `assert.equal`, `denied.events.at`, `delayed.chat.disconnect`, `resolveAuth` |
| **callback@54:26** `async () =>`<br>[frontend/tests/studyRoomChat.test.mjs:54](../../frontend/tests/studyRoomChat.test.mjs#L54) | 반환: `false` |
| **callback@58:27** `() =>`<br>[frontend/tests/studyRoomChat.test.mjs:58](../../frontend/tests/studyRoomChat.test.mjs#L58) | 반환: `new Promise(resolve => { resolveAuth = resolve; })` |
| **callback@58:45** `resolve =>`<br>[frontend/tests/studyRoomChat.test.mjs:58](../../frontend/tests/studyRoomChat.test.mjs#L58) | 값 변경: `resolveAuth = resolve` |
| **callback@62:93** `async () =>`<br>[frontend/tests/studyRoomChat.test.mjs:62](../../frontend/tests/studyRoomChat.test.mjs#L62) | 호출 대상: `fixture`, `tick`, `f.client.config[callback]`, `assert.equal`, `assert.throws`, `f.chat.disconnect` |
| **callback@68:19** `() =>`<br>[frontend/tests/studyRoomChat.test.mjs:68](../../frontend/tests/studyRoomChat.test.mjs#L68) | 호출 대상: `f.chat.send`<br>반환: `f.chat.send('retry')` |
| **callback@73:58** `async () =>`<br>[frontend/tests/studyRoomChat.test.mjs:73](../../frontend/tests/studyRoomChat.test.mjs#L73) | 호출 대상: `fixture`, `tick`, `old.chat.disconnect`, `assert.equal`, `finish`, `next.chat.disconnect`<br>값 변경: `old.client.deactivate = () => new Promise(resolve => { finish = resolve; })` |
| **callback@76:27** `() =>`<br>[frontend/tests/studyRoomChat.test.mjs:76](../../frontend/tests/studyRoomChat.test.mjs#L76) | 반환: `new Promise(resolve => { finish = resolve; })` |
| **callback@76:45** `resolve =>`<br>[frontend/tests/studyRoomChat.test.mjs:76](../../frontend/tests/studyRoomChat.test.mjs#L76) | 값 변경: `finish = resolve` |

### studyRoomChatHistory.test.mjs

소스: [frontend/tests/studyRoomChatHistory.test.mjs](../../frontend/tests/studyRoomChatHistory.test.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

테스트 시나리오:

- initial REST race buffers live events, deduplicates and sorts; older pages stop at end
- disposal aborts request and ignores late history and live messages
- failed initial history retries without losing buffered events; permission errors clear and stop
- history API uses credentials, size/cursor/signal and validates contracts

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **message** `id =>`<br>[frontend/tests/studyRoomChatHistory.test.mjs:5](../../frontend/tests/studyRoomChatHistory.test.mjs#L5) | 반환: `({ id, roomId: 3, senderId: 'member', senderName: '회원', content: 'hello', createdAt: '2026-10-19T00:30:00Z' })` |
| **page** `(ids, hasNext = false) =>`<br>[frontend/tests/studyRoomChatHistory.test.mjs:6](../../frontend/tests/studyRoomChatHistory.test.mjs#L6) | 호출 대상: `ids.map`, `Math.min`<br>분기 조건: `hasNext`<br>반환: `({ messages: ids.map(message), hasNext, nextCursor: hasNext ? Math.min(...ids) : null })` |
| **callback@8:96** `async () =>`<br>[frontend/tests/studyRoomChatHistory.test.mjs:8](../../frontend/tests/studyRoomChatHistory.test.mjs#L8) | 호출 대상: `createChatHistory`, `history.load`, `history.receive`, `message`, `assert.equal`, `resolve`, `page`, `assert.deepEqual`, `snapshots.at(-1).messages.map`, `snapshots.at`, `history.dispose` |
| **callback@11:40** `(s, older) =>`<br>[frontend/tests/studyRoomChatHistory.test.mjs:11](../../frontend/tests/studyRoomChatHistory.test.mjs#L11) | 호출 대상: `snapshots.push`<br>반환: `snapshots.push({ ...s, older })` |
| **callback@11:87** `() =>`<br>[frontend/tests/studyRoomChatHistory.test.mjs:11](../../frontend/tests/studyRoomChatHistory.test.mjs#L11) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@11:108** `async (room, opts) =>`<br>[frontend/tests/studyRoomChatHistory.test.mjs:11](../../frontend/tests/studyRoomChatHistory.test.mjs#L11) | 호출 대상: `requests.push`<br>반환: `new Promise(r => { resolve = r; })` |
| **callback@13:24** `r =>`<br>[frontend/tests/studyRoomChatHistory.test.mjs:13](../../frontend/tests/studyRoomChatHistory.test.mjs#L13) | 값 변경: `resolve = r` |
| **callback@19:50** `m =>`<br>[frontend/tests/studyRoomChatHistory.test.mjs:19](../../frontend/tests/studyRoomChatHistory.test.mjs#L19) | 반환: `m.id` |
| **callback@22:50** `m =>`<br>[frontend/tests/studyRoomChatHistory.test.mjs:22](../../frontend/tests/studyRoomChatHistory.test.mjs#L22) | 반환: `m.id` |
| **callback@28:76** `async () =>`<br>[frontend/tests/studyRoomChatHistory.test.mjs:28](../../frontend/tests/studyRoomChatHistory.test.mjs#L28) | 호출 대상: `createChatHistory`, `history.load`, `history.dispose`, `assert.equal`, `resolve`, `page`, `history.receive`, `message` |
| **callback@31:40** `s =>`<br>[frontend/tests/studyRoomChatHistory.test.mjs:31](../../frontend/tests/studyRoomChatHistory.test.mjs#L31) | 호출 대상: `snapshots.push`<br>반환: `snapshots.push(s)` |
| **callback@31:64** `() =>`<br>[frontend/tests/studyRoomChatHistory.test.mjs:31](../../frontend/tests/studyRoomChatHistory.test.mjs#L31) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@31:85** `async (_, opts) =>`<br>[frontend/tests/studyRoomChatHistory.test.mjs:31](../../frontend/tests/studyRoomChatHistory.test.mjs#L31) | 값 변경: `signal = opts.signal`<br>반환: `new Promise(r => { resolve = r; })` |
| **callback@32:46** `r =>`<br>[frontend/tests/studyRoomChatHistory.test.mjs:32](../../frontend/tests/studyRoomChatHistory.test.mjs#L32) | 값 변경: `resolve = r` |
| **callback@41:105** `async () =>`<br>[frontend/tests/studyRoomChatHistory.test.mjs:41](../../frontend/tests/studyRoomChatHistory.test.mjs#L41) | 호출 대상: `createChatHistory`, `history.receive`, `message`, `history.load`, `assert.equal`, `assert.ok`, `assert.deepEqual`, `latest.messages.map` |
| **callback@43:40** `s =>`<br>[frontend/tests/studyRoomChatHistory.test.mjs:43](../../frontend/tests/studyRoomChatHistory.test.mjs#L43) | 값 변경: `latest = s` |
| **callback@43:62** `() =>`<br>[frontend/tests/studyRoomChatHistory.test.mjs:43](../../frontend/tests/studyRoomChatHistory.test.mjs#L43) | 반환: `denied++` |
| **callback@43:78** `async () =>`<br>[frontend/tests/studyRoomChatHistory.test.mjs:43](../../frontend/tests/studyRoomChatHistory.test.mjs#L43) | 호출 대상: `page`<br>분기 조건: `++attempt === 1`; `attempt === 2`<br>예외: `new Error('offline')`; `new ApiError(403, '', 'denied')`<br>반환: `page([2], true)` |
| **callback@50:40** `m =>`<br>[frontend/tests/studyRoomChatHistory.test.mjs:50](../../frontend/tests/studyRoomChatHistory.test.mjs#L50) | 반환: `m.id` |
| **callback@51:69** `m =>`<br>[frontend/tests/studyRoomChatHistory.test.mjs:51](../../frontend/tests/studyRoomChatHistory.test.mjs#L51) | 반환: `m.id` |
| **callback@52:62** `m =>`<br>[frontend/tests/studyRoomChatHistory.test.mjs:52](../../frontend/tests/studyRoomChatHistory.test.mjs#L52) | 반환: `m.id` |
| **callback@57:82** `async t =>`<br>[frontend/tests/studyRoomChatHistory.test.mjs:57](../../frontend/tests/studyRoomChatHistory.test.mjs#L57) | 호출 대상: `page`, `t.mock.method`, `getRoomChatHistory`, `assert.equal`, `assert.match`, `calls.at`, `assert.rejects`, `assert.deepEqual`, `message`<br>값 변경: `response = page([])`; `response = { ...page([1], true), nextCursor: 2 }`; `response = page([5])`; `response = { ...page([1]), messages: [{ ...message(1), roomId: 4 }] }` |
| **callback@60:38** `async (url, init) =>`<br>[frontend/tests/studyRoomChatHistory.test.mjs:60](../../frontend/tests/studyRoomChatHistory.test.mjs#L60) | 호출 대상: `calls.push`, `JSON.stringify`<br>반환: `new Response(JSON.stringify(response), { headers: { 'content-type': 'application/json' } })` |

### studyRoomPresence.test.mjs

소스: [frontend/tests/studyRoomPresence.test.mjs](../../frontend/tests/studyRoomPresence.test.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

테스트 시나리오:

- presence validates room, version, unique members and matching count
- cookie REST uses same-origin endpoint and cancellation signal
- newer full snapshots replace members; stale REST and equal events cannot roll back state
- late registration gets one bounded resync; dispose cancels timer and new connection accepts lower version
- dispose aborts REST and ignores delayed REST/socket events
- 401/403 stop resync; 404 never means zero online; network failures preserve version
- chat reuses one authorized socket, subscribes before REST, unsubscribes both and never SENDs presence

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **snapshot** `(version, ids = ['me'], roomId = 3) =>`<br>[frontend/tests/studyRoomPresence.test.mjs:6](../../frontend/tests/studyRoomPresence.test.mjs#L6) | 반환: `({ roomId, version, onlineMemberIds: ids, onlineCount: ids.length })` |
| **flush** `async () =>`<br>[frontend/tests/studyRoomPresence.test.mjs:7](../../frontend/tests/studyRoomPresence.test.mjs#L7) | 호출 대상: `Promise.resolve` |
| **callback@9:77** `() =>`<br>[frontend/tests/studyRoomPresence.test.mjs:9](../../frontend/tests/studyRoomPresence.test.mjs#L9) | 호출 대상: `assert.deepEqual`, `parsePresence`, `snapshot`, `assert.throws` |
| **callback@13:19** `() =>`<br>[frontend/tests/studyRoomPresence.test.mjs:13](../../frontend/tests/studyRoomPresence.test.mjs#L13) | 호출 대상: `parsePresence`<br>반환: `parsePresence(value, 3)` |
| **callback@17:71** `async t =>`<br>[frontend/tests/studyRoomPresence.test.mjs:17](../../frontend/tests/studyRoomPresence.test.mjs#L17) | 호출 대상: `t.mock.method`, `assert.deepEqual`, `getRoomPresence`, `snapshot`, `assert.equal`, `assert.rejects` |
| **callback@19:38** `async (url, init) =>`<br>[frontend/tests/studyRoomPresence.test.mjs:19](../../frontend/tests/studyRoomPresence.test.mjs#L19) | 호출 대상: `JSON.stringify`, `snapshot`<br>값 변경: `call = { url, init }`<br>반환: `new Response(JSON.stringify(snapshot(7)), { headers: { 'content-type': 'application/json' } })` |
| **callback@30:98** `async () =>`<br>[frontend/tests/studyRoomPresence.test.mjs:30](../../frontend/tests/studyRoomPresence.test.mjs#L30) | 호출 대상: `createRoomPresence`, `presence.start`, `presence.receive`, `JSON.stringify`, `snapshot`, `resolve`, `flush`, `assert.equal`, `assert.deepEqual`, `assert.ok`, `presence.dispose` |
| **callback@32:48** `s =>`<br>[frontend/tests/studyRoomPresence.test.mjs:32](../../frontend/tests/studyRoomPresence.test.mjs#L32) | 값 변경: `latest = s` |
| **callback@32:70** `() =>`<br>[frontend/tests/studyRoomPresence.test.mjs:32](../../frontend/tests/studyRoomPresence.test.mjs#L32) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@32:91** `() =>`<br>[frontend/tests/studyRoomPresence.test.mjs:32](../../frontend/tests/studyRoomPresence.test.mjs#L32) | 반환: `new Promise(r => { resolve = r; })` |
| **callback@32:109** `r =>`<br>[frontend/tests/studyRoomPresence.test.mjs:32](../../frontend/tests/studyRoomPresence.test.mjs#L32) | 값 변경: `resolve = r` |
| **callback@44:115** `async t =>`<br>[frontend/tests/studyRoomPresence.test.mjs:44](../../frontend/tests/studyRoomPresence.test.mjs#L44) | 호출 대상: `t.mock.timers.enable`, `createRoomPresence`, `presence.start`, `flush`, `t.mock.timers.tick`, `assert.equal`, `presence.dispose`, `next.start`, `next.dispose` |
| **callback@47:48** `s =>`<br>[frontend/tests/studyRoomPresence.test.mjs:47](../../frontend/tests/studyRoomPresence.test.mjs#L47) | 값 변경: `latest = s` |
| **callback@47:70** `() =>`<br>[frontend/tests/studyRoomPresence.test.mjs:47](../../frontend/tests/studyRoomPresence.test.mjs#L47) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@47:91** `async () =>`<br>[frontend/tests/studyRoomPresence.test.mjs:47](../../frontend/tests/studyRoomPresence.test.mjs#L47) | 호출 대상: `snapshot`<br>분기 조건: `++calls === 1`<br>반환: `++calls === 1 ? snapshot(90, []) : snapshot(91)` |
| **callback@53:44** `s =>`<br>[frontend/tests/studyRoomPresence.test.mjs:53](../../frontend/tests/studyRoomPresence.test.mjs#L53) | 값 변경: `latest = s` |
| **callback@53:66** `() =>`<br>[frontend/tests/studyRoomPresence.test.mjs:53](../../frontend/tests/studyRoomPresence.test.mjs#L53) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@53:87** `async () =>`<br>[frontend/tests/studyRoomPresence.test.mjs:53](../../frontend/tests/studyRoomPresence.test.mjs#L53) | 호출 대상: `snapshot`<br>반환: `snapshot(0)` |
| **callback@58:68** `async () =>`<br>[frontend/tests/studyRoomPresence.test.mjs:58](../../frontend/tests/studyRoomPresence.test.mjs#L58) | 호출 대상: `createRoomPresence`, `presence.start`, `presence.dispose`, `resolve`, `snapshot`, `flush`, `presence.receive`, `JSON.stringify`, `assert.equal` |
| **callback@60:48** `s =>`<br>[frontend/tests/studyRoomPresence.test.mjs:60](../../frontend/tests/studyRoomPresence.test.mjs#L60) | 값 변경: `latest = s` |
| **callback@60:81** `() =>`<br>[frontend/tests/studyRoomPresence.test.mjs:60](../../frontend/tests/studyRoomPresence.test.mjs#L60) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@60:102** `(_, s) =>`<br>[frontend/tests/studyRoomPresence.test.mjs:60](../../frontend/tests/studyRoomPresence.test.mjs#L60) | 값 변경: `signal = s`<br>반환: `new Promise(r => { resolve = r; })` |
| **callback@61:36** `r =>`<br>[frontend/tests/studyRoomPresence.test.mjs:61](../../frontend/tests/studyRoomPresence.test.mjs#L61) | 값 변경: `resolve = r` |
| **callback@68:93** `async () =>`<br>[frontend/tests/studyRoomPresence.test.mjs:68](../../frontend/tests/studyRoomPresence.test.mjs#L68) | 호출 대상: `createRoomPresence`, `presence.start`, `flush`, `assert.equal`, `assert.ok`, `presence.refresh`, `presence.dispose`, `presence.receive`, `JSON.stringify`, `snapshot`<br>분기 조건: `status === 404`<br>값 변경: `fail = true` |
| **callback@71:50** `s =>`<br>[frontend/tests/studyRoomPresence.test.mjs:71](../../frontend/tests/studyRoomPresence.test.mjs#L71) | 값 변경: `latest = s` |
| **callback@71:72** `() =>`<br>[frontend/tests/studyRoomPresence.test.mjs:71](../../frontend/tests/studyRoomPresence.test.mjs#L71) | 반환: `denied++` |
| **callback@71:88** `async () =>`<br>[frontend/tests/studyRoomPresence.test.mjs:71](../../frontend/tests/studyRoomPresence.test.mjs#L71) | 예외: `new ApiError(status, '', 'failed')` |
| **callback@79:48** `s =>`<br>[frontend/tests/studyRoomPresence.test.mjs:79](../../frontend/tests/studyRoomPresence.test.mjs#L79) | 값 변경: `latest = s` |
| **callback@79:70** `() =>`<br>[frontend/tests/studyRoomPresence.test.mjs:79](../../frontend/tests/studyRoomPresence.test.mjs#L79) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@79:91** `async () =>`<br>[frontend/tests/studyRoomPresence.test.mjs:79](../../frontend/tests/studyRoomPresence.test.mjs#L79) | 호출 대상: `snapshot`<br>분기 조건: `fail`<br>예외: `new Error('offline')`<br>반환: `snapshot(15)` |
| **callback@87:111** `async t =>`<br>[frontend/tests/studyRoomPresence.test.mjs:87](../../frontend/tests/studyRoomPresence.test.mjs#L87) | 호출 대상: `t.mock.method`, `createChat`, `flush`, `assert.deepEqual`, `order.slice`, `assert.equal`, `chat.send`, `sent.map`, `chat.disconnect`, `subscriptions[0].callback`, `JSON.stringify`, `snapshot` |
| **callback@90:38** `async url =>`<br>[frontend/tests/studyRoomPresence.test.mjs:90](../../frontend/tests/studyRoomPresence.test.mjs#L90) | 호출 대상: `order.push`, `JSON.stringify`, `snapshot`<br>반환: `new Response(JSON.stringify(snapshot(5)), { headers: { 'content-type': 'application/json' } })` |
| **configure** `configure(config)`<br>[frontend/tests/studyRoomPresence.test.mjs:95](../../frontend/tests/studyRoomPresence.test.mjs#L95) | 값 변경: `this.config = config` |
| **activate** `activate()`<br>[frontend/tests/studyRoomPresence.test.mjs:96](../../frontend/tests/studyRoomPresence.test.mjs#L96) | 호출 대상: `this.config.onConnect`<br>값 변경: `this.connected = true` |
| **subscribe** `subscribe(destination, callback)`<br>[frontend/tests/studyRoomPresence.test.mjs:97](../../frontend/tests/studyRoomPresence.test.mjs#L97) | 호출 대상: `order.push`, `subscriptions.push`<br>반환: `{ unsubscribe() { removed.push(destination); } }` |
| **unsubscribe** `unsubscribe()`<br>[frontend/tests/studyRoomPresence.test.mjs:99](../../frontend/tests/studyRoomPresence.test.mjs#L99) | 호출 대상: `removed.push` |
| **publish** `publish(frame)`<br>[frontend/tests/studyRoomPresence.test.mjs:101](../../frontend/tests/studyRoomPresence.test.mjs#L101) | 호출 대상: `sent.push` |
| **deactivate** `async deactivate()`<br>[frontend/tests/studyRoomPresence.test.mjs:102](../../frontend/tests/studyRoomPresence.test.mjs#L102) | 값 변경: `this.connected = false` |
| **message** `message()`<br>[frontend/tests/studyRoomPresence.test.mjs:104](../../frontend/tests/studyRoomPresence.test.mjs#L104) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **status** `status()`<br>[frontend/tests/studyRoomPresence.test.mjs:104](../../frontend/tests/studyRoomPresence.test.mjs#L104) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **presence** `presence(s)`<br>[frontend/tests/studyRoomPresence.test.mjs:104](../../frontend/tests/studyRoomPresence.test.mjs#L104) | 값 변경: `latest = s` |
| **makeClient** `() =>`<br>[frontend/tests/studyRoomPresence.test.mjs:105](../../frontend/tests/studyRoomPresence.test.mjs#L105) | 반환: `client` |
| **authorize** `async () =>`<br>[frontend/tests/studyRoomPresence.test.mjs:105](../../frontend/tests/studyRoomPresence.test.mjs#L105) | 반환: `true` |
| **callback@109:49** `f =>`<br>[frontend/tests/studyRoomPresence.test.mjs:109](../../frontend/tests/studyRoomPresence.test.mjs#L109) | 반환: `f.destination` |

### studySessions.test.mjs

소스: [frontend/tests/studySessions.test.mjs](../../frontend/tests/studySessions.test.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

테스트 시나리오:

- only active SESSION_NOT_FOUND is an empty state
- completed history supports deployed nested and legacy flat pages; empty is normal
- history 404 is never mistaken for empty history
- timer uses server seconds; only studying advances, including delayed ticks
- mutations use same-origin cookie endpoints and returned DTOs without retrying conflicts
- history sends zero-based page and cancellation signal

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **callback@5:57** `async t =>`<br>[frontend/tests/studySessions.test.mjs:5](../../frontend/tests/studySessions.test.mjs#L5) | 호출 대상: `t.mock.method`, `assert.equal`, `sessions.active`, `fetch.mock.mockImplementation`, `assert.rejects` |
| **callback@6:52** `async () =>`<br>[frontend/tests/studySessions.test.mjs:6](../../frontend/tests/studySessions.test.mjs#L6) | 호출 대상: `Response.json`<br>반환: `Response.json({ title: 'SESSION_NOT_FOUND' }, { status: 404 })` |
| **callback@9:35** `async () =>`<br>[frontend/tests/studySessions.test.mjs:9](../../frontend/tests/studySessions.test.mjs#L9) | 호출 대상: `Response.json`<br>반환: `Response.json({ title }, { status })` |
| **callback@10:45** `error =>`<br>[frontend/tests/studySessions.test.mjs:10](../../frontend/tests/studySessions.test.mjs#L10) | 반환: `error.status === status` |
| **callback@13:91** `() =>`<br>[frontend/tests/studySessions.test.mjs:13](../../frontend/tests/studySessions.test.mjs#L13) | 호출 대상: `assert.deepEqual`, `sessionPage`, `assert.throws` |
| **callback@17:17** `() =>`<br>[frontend/tests/studySessions.test.mjs:17](../../frontend/tests/studySessions.test.mjs#L17) | 호출 대상: `sessionPage`<br>반환: `sessionPage({ content: [] })` |
| **callback@19:57** `async t =>`<br>[frontend/tests/studySessions.test.mjs:19](../../frontend/tests/studySessions.test.mjs#L19) | 호출 대상: `t.mock.method`, `assert.rejects`, `sessions.history` |
| **callback@20:38** `async () =>`<br>[frontend/tests/studySessions.test.mjs:20](../../frontend/tests/studySessions.test.mjs#L20) | 호출 대상: `Response.json`<br>반환: `Response.json({ title: 'SESSION_NOT_FOUND' }, { status: 404 })` |
| **callback@21:45** `error =>`<br>[frontend/tests/studySessions.test.mjs:21](../../frontend/tests/studySessions.test.mjs#L21) | 반환: `error.status === 404` |
| **callback@23:84** `() =>`<br>[frontend/tests/studySessions.test.mjs:23](../../frontend/tests/studySessions.test.mjs#L23) | 호출 대상: `assert.equal`, `studySeconds`, `formatDuration` |
| **callback@32:97** `async t =>`<br>[frontend/tests/studySessions.test.mjs:32](../../frontend/tests/studySessions.test.mjs#L32) | 호출 대상: `t.mock.method`, `assert.deepEqual`, `sessions.start`, `sessions.pause`, `sessions.resume`, `sessions.finish`, `fetch.mock.mockImplementation`, `assert.rejects`, `assert.equal` |
| **callback@34:52** `async (url, init) =>`<br>[frontend/tests/studySessions.test.mjs:34](../../frontend/tests/studySessions.test.mjs#L34) | 호출 대상: `calls.push`, `assert.equal`, `init.headers.has`, `assert.deepEqual`, `JSON.parse`, `Response.json`<br>분기 조건: `url === '/api/study-sessions'`<br>반환: `Response.json(session)` |
| **callback@45:35** `async () =>`<br>[frontend/tests/studySessions.test.mjs:45](../../frontend/tests/studySessions.test.mjs#L45) | 호출 대상: `Response.json`<br>반환: `Response.json({ title }, { status: 409 })` |
| **callback@46:45** `error =>`<br>[frontend/tests/studySessions.test.mjs:46](../../frontend/tests/studySessions.test.mjs#L46) | 반환: `error.code === title` |
| **callback@50:63** `async t =>`<br>[frontend/tests/studySessions.test.mjs:50](../../frontend/tests/studySessions.test.mjs#L50) | 호출 대상: `t.mock.method`, `assert.equal`, `sessions.history` |
| **callback@52:38** `async (url, init) =>`<br>[frontend/tests/studySessions.test.mjs:52](../../frontend/tests/studySessions.test.mjs#L52) | 호출 대상: `assert.equal`, `Response.json`<br>반환: `Response.json({ content: [], page: { number: 2, totalPages: 3, totalElements: 41 } })` |

### studyStatistics.test.mjs

소스: [frontend/tests/studyStatistics.test.mjs](../../frontend/tests/studyStatistics.test.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

테스트 시나리오:

- each statistics range uses a cookie GET without member ID, body or query
- zero days and server Korean dates are preserved without client aggregation
- 401, 404 and server failures never become empty statistics
- cancelled range requests propagate cancellation
- duration handles zero, partial minutes and multi-day totals

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **callback@6:58** `(studySeconds, i) =>`<br>[frontend/tests/studyStatistics.test.mjs:6](../../frontend/tests/studyStatistics.test.mjs#L6) | 반환: `({ date: ˋ2026-10-${12 + i}ˋ, studySeconds })` |
| **callback@8:82** `async t =>`<br>[frontend/tests/studyStatistics.test.mjs:8](../../frontend/tests/studyStatistics.test.mjs#L8) | 호출 대상: `t.mock.method`, `assert.deepEqual`, `fetchStudyStatistics`, `fetch.mock.restore` |
| **callback@11:54** `async (url, init) =>`<br>[frontend/tests/studyStatistics.test.mjs:11](../../frontend/tests/studyStatistics.test.mjs#L11) | 호출 대상: `assert.equal`, `init.headers.has`, `Response.json`<br>반환: `Response.json(response)` |
| **callback@22:84** `async t =>`<br>[frontend/tests/studyStatistics.test.mjs:22](../../frontend/tests/studyStatistics.test.mjs#L22) | 호출 대상: `t.mock.method`, `assert.deepEqual`, `fetchStudyStatistics` |
| **callback@24:38** `async () =>`<br>[frontend/tests/studyStatistics.test.mjs:24](../../frontend/tests/studyStatistics.test.mjs#L24) | 호출 대상: `Response.json`<br>반환: `Response.json(zero)` |
| **callback@27:68** `async t =>`<br>[frontend/tests/studyStatistics.test.mjs:27](../../frontend/tests/studyStatistics.test.mjs#L27) | 호출 대상: `t.mock.method`, `fetch.mock.mockImplementation`, `assert.rejects`, `fetchStudyStatistics` |
| **callback@30:35** `async () =>`<br>[frontend/tests/studyStatistics.test.mjs:30](../../frontend/tests/studyStatistics.test.mjs#L30) | 반환: `new Response(null, { status })` |
| **callback@31:57** `error =>`<br>[frontend/tests/studyStatistics.test.mjs:31](../../frontend/tests/studyStatistics.test.mjs#L31) | 반환: `error.status === status` |
| **callback@33:33** `async () =>`<br>[frontend/tests/studyStatistics.test.mjs:33](../../frontend/tests/studyStatistics.test.mjs#L33) | 예외: `new TypeError('offline')` |
| **callback@36:57** `async t =>`<br>[frontend/tests/studyStatistics.test.mjs:36](../../frontend/tests/studyStatistics.test.mjs#L36) | 호출 대상: `controller.abort`, `t.mock.method`, `assert.rejects`, `fetchStudyStatistics` |
| **callback@38:38** `async () =>`<br>[frontend/tests/studyStatistics.test.mjs:38](../../frontend/tests/studyStatistics.test.mjs#L38) | 예외: `controller.signal.reason` |
| **callback@41:69** `() =>`<br>[frontend/tests/studyStatistics.test.mjs:41](../../frontend/tests/studyStatistics.test.mjs#L41) | 호출 대상: `assert.equal`, `formatStudyDuration` |

### youtubePlayer.test.mjs

소스: [frontend/tests/youtubePlayer.test.mjs](../../frontend/tests/youtubePlayer.test.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

테스트 시나리오:

- monotonic target uses bounded RTT; pause/stop never advance and unknown duration is not zero
- ready applies only latest snapshot; new videos load once, paused videos cue without seek
- playing drift threshold, buffering and two-second cooldown prevent repeated seeks
- paused correction pauses first, cues unstarted video, and clamps only a known duration
- autoplay block suppresses periodic attempts; click restores latest position locally
- STOPPED clears local video, late PLAYING is stopped, errors/ENDED never change server state
- disposed adapter ignores all late callbacks and snapshots; audio is local only
- YouTube error messages distinguish deleted videos, embed restrictions and identification
- equal revision and server time use request generation, while newer revision always wins
- official loader shares one script/promise, invokes ready and restores prior callback

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **snapshot** `(status='PLAYING', revision=1, videoId='dQw4w9WgXcQ')=>`<br>[frontend/tests/youtubePlayer.test.mjs:6](../../frontend/tests/youtubePlayer.test.mjs#L6) | 분기 조건: `status==='STOPPED'`; `status==='PLAYING'`<br>반환: `({roomId:3,status,videoId:status==='STOPPED'?null:videoId,basePositionMs:status==='STOPPED'?0:30000,currentPositionMs:status==='STOPPED'?0:30000,anchorAt:status==='PLAYING'?'2026-11-02T01:00:00Z':null,revision,serverTime:'2026-11-02T01:00:00Z'})` |
| **clock** `(status='PLAYING',revision=1,video)=>`<br>[frontend/tests/youtubePlayer.test.mjs:7](../../frontend/tests/youtubePlayer.test.mjs#L7) | 호출 대상: `makePlaybackClock`, `snapshot`<br>반환: `makePlaybackClock(snapshot(status,revision,video),0,0)` |
| **setup** `function setup()`<br>[frontend/tests/youtubePlayer.test.mjs:8](../../frontend/tests/youtubePlayer.test.mjs#L8) | 호출 대상: `createYouTubeSync`<br>반환: `{sync,player,calls,time:v=>{time=v;},feedback:()=>feedback}` |
| **loadVideoById** `loadVideoById(v)`<br>[frontend/tests/youtubePlayer.test.mjs:11](../../frontend/tests/youtubePlayer.test.mjs#L11) | 호출 대상: `calls.push` |
| **cueVideoById** `cueVideoById(v)`<br>[frontend/tests/youtubePlayer.test.mjs:11](../../frontend/tests/youtubePlayer.test.mjs#L11) | 호출 대상: `calls.push` |
| **playVideo** `playVideo()`<br>[frontend/tests/youtubePlayer.test.mjs:12](../../frontend/tests/youtubePlayer.test.mjs#L12) | 호출 대상: `calls.push` |
| **pauseVideo** `pauseVideo()`<br>[frontend/tests/youtubePlayer.test.mjs:12](../../frontend/tests/youtubePlayer.test.mjs#L12) | 호출 대상: `calls.push` |
| **stopVideo** `stopVideo()`<br>[frontend/tests/youtubePlayer.test.mjs:12](../../frontend/tests/youtubePlayer.test.mjs#L12) | 호출 대상: `calls.push` |
| **seekTo** `seekTo(s)`<br>[frontend/tests/youtubePlayer.test.mjs:13](../../frontend/tests/youtubePlayer.test.mjs#L13) | 호출 대상: `calls.push` |
| **getCurrentTime** `getCurrentTime()`<br>[frontend/tests/youtubePlayer.test.mjs:13](../../frontend/tests/youtubePlayer.test.mjs#L13) | 반환: `this.position` |
| **getDuration** `getDuration()`<br>[frontend/tests/youtubePlayer.test.mjs:13](../../frontend/tests/youtubePlayer.test.mjs#L13) | 반환: `this.duration` |
| **getPlayerState** `getPlayerState()`<br>[frontend/tests/youtubePlayer.test.mjs:13](../../frontend/tests/youtubePlayer.test.mjs#L13) | 반환: `this.state` |
| **setVolume** `setVolume(v)`<br>[frontend/tests/youtubePlayer.test.mjs:14](../../frontend/tests/youtubePlayer.test.mjs#L14) | 호출 대상: `calls.push` |
| **mute** `mute()`<br>[frontend/tests/youtubePlayer.test.mjs:14](../../frontend/tests/youtubePlayer.test.mjs#L14) | 호출 대상: `calls.push` |
| **unMute** `unMute()`<br>[frontend/tests/youtubePlayer.test.mjs:14](../../frontend/tests/youtubePlayer.test.mjs#L14) | 호출 대상: `calls.push` |
| **destroy** `destroy()`<br>[frontend/tests/youtubePlayer.test.mjs:14](../../frontend/tests/youtubePlayer.test.mjs#L14) | 호출 대상: `calls.push` |
| **callback@16:31** `s=>`<br>[frontend/tests/youtubePlayer.test.mjs:16](../../frontend/tests/youtubePlayer.test.mjs#L16) | 값 변경: `feedback=s` |
| **callback@16:48** `()=>`<br>[frontend/tests/youtubePlayer.test.mjs:16](../../frontend/tests/youtubePlayer.test.mjs#L16) | 반환: `time` |
| **time** `v=>`<br>[frontend/tests/youtubePlayer.test.mjs:17](../../frontend/tests/youtubePlayer.test.mjs#L17) | 값 변경: `time=v` |
| **feedback** `()=>`<br>[frontend/tests/youtubePlayer.test.mjs:17](../../frontend/tests/youtubePlayer.test.mjs#L17) | 반환: `feedback` |
| **callback@19:101** `()=>`<br>[frontend/tests/youtubePlayer.test.mjs:19](../../frontend/tests/youtubePlayer.test.mjs#L19) | 호출 대상: `assert.equal`, `targetPositionMs`, `makePlaybackClock`, `snapshot`, `clock` |
| **callback@25:97** `()=>`<br>[frontend/tests/youtubePlayer.test.mjs:25](../../frontend/tests/youtubePlayer.test.mjs#L25) | 호출 대상: `setup`, `x.sync.setClock`, `clock`, `assert.equal`, `x.sync.ready`, `assert.deepEqual`, `x.time`, `x.sync.tick`, `x.calls.at`, `x.calls.filter`<br>값 변경: `x.player.state=5` |
| **callback@30:30** `c=>`<br>[frontend/tests/youtubePlayer.test.mjs:30](../../frontend/tests/youtubePlayer.test.mjs#L30) | 반환: `c[0]==='load'` |
| **callback@32:90** `()=>`<br>[frontend/tests/youtubePlayer.test.mjs:32](../../frontend/tests/youtubePlayer.test.mjs#L32) | 호출 대상: `setup`, `x.sync.setClock`, `clock`, `x.sync.ready`, `x.time`, `x.sync.tick`, `assert.equal`, `assert.deepEqual`, `x.calls.at`<br>값 변경: `x.player.state=1`; `x.player.position=34`; `x.player.position=33.5`; `x.player.state=3` |
| **callback@40:95** `()=>`<br>[frontend/tests/youtubePlayer.test.mjs:40](../../frontend/tests/youtubePlayer.test.mjs#L40) | 호출 대상: `setup`, `x.sync.setClock`, `clock`, `x.sync.ready`, `x.time`, `assert.deepEqual`, `x.calls.slice`, `x.sync.tick`, `assert.equal`, `x.calls.at`<br>값 변경: `x.player.state=1`; `x.player.position=29`; `x.player.state=5`; `x.player.duration=32` |
| **callback@46:92** `()=>`<br>[frontend/tests/youtubePlayer.test.mjs:46](../../frontend/tests/youtubePlayer.test.mjs#L46) | 호출 대상: `setup`, `x.sync.setClock`, `clock`, `x.sync.ready`, `x.sync.onBlocked`, `x.time`, `x.sync.tick`, `assert.equal`, `x.feedback`, `x.sync.startLocally`, `assert.deepEqual`, `x.calls.slice` |
| **callback@51:100** `()=>`<br>[frontend/tests/youtubePlayer.test.mjs:51](../../frontend/tests/youtubePlayer.test.mjs#L51) | 호출 대상: `setup`, `x.sync.setClock`, `clock`, `x.sync.ready`, `x.sync.onError`, `x.time`, `x.sync.tick`, `assert.equal`, `assert.match`, `x.feedback`, `x.calls.at`, `x.sync.onStateChange` |
| **callback@57:87** `()=>`<br>[frontend/tests/youtubePlayer.test.mjs:57](../../frontend/tests/youtubePlayer.test.mjs#L57) | 호출 대상: `setup`, `x.sync.ready`, `x.sync.volume`, `assert.deepEqual`, `x.sync.dispose`, `x.sync.setClock`, `clock`, `x.sync.startLocally`, `x.sync.onBlocked`, `x.sync.onError`, `x.sync.tick`, `assert.equal` |
| **callback@61:97** `()=>`<br>[frontend/tests/youtubePlayer.test.mjs:61](../../frontend/tests/youtubePlayer.test.mjs#L61) | 호출 대상: `assert.match`, `youtubeErrorMessage` |
| **callback@65:96** `()=>`<br>[frontend/tests/youtubePlayer.test.mjs:65](../../frontend/tests/youtubePlayer.test.mjs#L65) | 호출 대상: `createRoomPlayback`, `beginPlaybackRequest`, `recordPlaybackResponse`, `snapshot`, `c.apply`, `assert.equal`, `c.dispose` |
| **callback@66:41** `s=>`<br>[frontend/tests/youtubePlayer.test.mjs:66](../../frontend/tests/youtubePlayer.test.mjs#L66) | 값 변경: `state=s` |
| **callback@66:55** `()=>`<br>[frontend/tests/youtubePlayer.test.mjs:66](../../frontend/tests/youtubePlayer.test.mjs#L66) | 호출 대상: `assert.fail`<br>반환: `assert.fail()` |
| **callback@72:93** `async t=>`<br>[frontend/tests/youtubePlayer.test.mjs:72](../../frontend/tests/youtubePlayer.test.mjs#L72) | 호출 대상: `t.after`, `loadYouTubeAPI`, `assert.equal`, `window.onYouTubeIframeAPIReady`<br>값 변경: `globalThis.window={onYouTubeIframeAPIReady:previous}`; `globalThis.document={querySelector:()=>null,createElement:()=>Object.assign(new EventTarget(),{remove(){}}),head:{appendChild:s=>scripts.push(s)}}`; `window.YT={Player:class {}}` |
| **previous** `()=>`<br>[frontend/tests/youtubePlayer.test.mjs:73](../../frontend/tests/youtubePlayer.test.mjs#L73) | 반환: `prior++` |
| **callback@75:10** `()=>`<br>[frontend/tests/youtubePlayer.test.mjs:75](../../frontend/tests/youtubePlayer.test.mjs#L75) | 분기 조건: `originalWindow===undefined`; `originalDocument===undefined`<br>값 변경: `globalThis.window=originalWindow`; `globalThis.document=originalDocument` |
| **querySelector** `()=>`<br>[frontend/tests/youtubePlayer.test.mjs:77](../../frontend/tests/youtubePlayer.test.mjs#L77) | 반환: `null` |
| **createElement** `()=>`<br>[frontend/tests/youtubePlayer.test.mjs:77](../../frontend/tests/youtubePlayer.test.mjs#L77) | 호출 대상: `Object.assign`<br>반환: `Object.assign(new EventTarget(),{remove(){}})` |
| **remove** `remove()`<br>[frontend/tests/youtubePlayer.test.mjs:77](../../frontend/tests/youtubePlayer.test.mjs#L77) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **appendChild** `s=>`<br>[frontend/tests/youtubePlayer.test.mjs:77](../../frontend/tests/youtubePlayer.test.mjs#L77) | 호출 대상: `scripts.push`<br>반환: `scripts.push(s)` |

## frontend

### vite.config.ts

소스: [frontend/vite.config.ts](../../frontend/vite.config.ts)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

직접 실행 함수 없음. 선언·상수·스타일/구성값 또는 타입 계약 모듈이다.
