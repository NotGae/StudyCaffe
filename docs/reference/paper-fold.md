# paper-fold 파일·함수 참조

[문서 안내](../README.md) · [전체 파일 목록](files.md)

기준: 2026-11-09 현재 로컬 소스(미커밋 변경 포함). 메소드/함수는 Java Compiler Tree API와 TypeScript AST로 추출했다. **호출 대상 목록은 정적 구문 트리 탐색 결과이며 실제 실행 순서가 아니다.** 조건·예외·반환을 함께 읽는다. Java 상속 메소드와 Lombok/record 자동 생성 메소드는 직접 선언 목록에 중복 나열하지 않는다. Java record 구성요소와 Lombok 어노테이션은 타입/필드 목록에서 확인한다. TypeScript 익명 콜백은 위치로 식별한다. 긴 표현식은 일부 축약하며 링크의 원문이 최종 기준이다.


## paper-fold/app/api/records

### route.ts

소스: [paper-fold/app/api/records/route.ts](../../paper-fold/app/api/records/route.ts)

종이접기 랭킹 API. GET은 접기 횟수 내림차순·생성 시각 오름차순 상위 100개를 반환한다. POST는 Zod 입력 검증과 서버 simulate 재계산 후 UUID 중복 삽입을 무시하며 기록을 저장한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **GET** `export async function GET()`<br>[paper-fold/app/api/records/route.ts:7](../../paper-fold/app/api/records/route.ts#L7) | 호출 대상: `Response.json`, `getDb().select().from(records).orderBy(desc(records.folds),asc(records.created)).limit`, `getDb().select().from(records).orderBy`, `getDb().select().from`, `getDb().select`, `getDb`, `desc`, `asc`<br>반환: `Response.json(await getDb().select().from(records).orderBy(desc(records.folds),asc(records.created)).limit(100))`; `Response.json({error:'랭킹을 불러오지 못했어요.'},{status:503})` |
| **POST** `export async function POST(req:Request)`<br>[paper-fold/app/api/records/route.ts:8](../../paper-fold/app/api/records/route.ts#L8) | 호출 대상: `input.safeParse`, `req.json`, `Response.json`, `simulate`, `getDb().insert(records).values({id,name,width,height,thickness,folds:moves.length,created:Date.now()}).onConflictDoNothing`, `getDb().insert(records).values`, `getDb().insert`, `getDb`, `Date.now`<br>분기 조건: `!data.success`<br>값 변경: `data=input.safeParse(await req.json())`<br>반환: `Response.json({error:'잘못된 요청'},{status:400})`; `Response.json({error:'입력 범위를 확인해 주세요.'},{status:400})`; `Response.json({error:'유효하지 않은 접기 기록입니다.'},{status:400})`; `Response.json({ok:true})`; `Response.json({error:'저장하지 못했어요. 다시 시도해 주세요.'},{status:503})` |

## paper-fold/app

### chatgpt-auth.ts

소스: [paper-fold/app/chatgpt-auth.ts](../../paper-fold/app/chatgpt-auth.ts)

Sites 서버 요청의 인증 헤더를 읽고 로그인/로그아웃 경로 및 인증 필요 페이지 처리를 제공한다.

<details><summary>타입·인터페이스·enum</summary>

- `export type ChatGPTUser = { userId: string; displayName: string; email: string; fullName: string \| null; };`

</details>

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **getChatGPTUser** `export async function getChatGPTUser(): Promise<ChatGPTUser \| null>`<br>[paper-fold/app/chatgpt-auth.ts:21](../../paper-fold/app/chatgpt-auth.ts#L21) | 호출 대상: `headers`, `requestHeaders.get`, `safeDecodeURIComponent`<br>분기 조건: `!userId \|\| !email`; `encodedFullName && requestHeaders.get(USER_FULL_NAME_ENCODING_HEADER) === PERCENT_ENCODED_UTF8`<br>반환: `null`; `{ userId, displayName: fullName ?? email, email, fullName, }` |
| **requireChatGPTUser** `export async function requireChatGPTUser( returnTo: string, ): Promise<ChatGPTUser>`<br>[paper-fold/app/chatgpt-auth.ts:42](../../paper-fold/app/chatgpt-auth.ts#L42) | 호출 대상: `getChatGPTUser`, `redirect`, `chatGPTSignInPath`<br>분기 조건: `user`<br>반환: `user` |
| **chatGPTSignInPath** `export function chatGPTSignInPath(returnTo: string): string`<br>[paper-fold/app/chatgpt-auth.ts:51](../../paper-fold/app/chatgpt-auth.ts#L51) | 호출 대상: `safeRelativeReturnPath`, `encodeURIComponent`<br>반환: `ˋ${SIGN_IN_PATH}?return_to=${encodeURIComponent(safeReturnTo)}ˋ` |
| **chatGPTSignOutPath** `export function chatGPTSignOutPath(returnTo = "/"): string`<br>[paper-fold/app/chatgpt-auth.ts:56](../../paper-fold/app/chatgpt-auth.ts#L56) | 호출 대상: `safeRelativeReturnPath`, `encodeURIComponent`<br>반환: `ˋ${SIGN_OUT_PATH}?return_to=${encodeURIComponent(safeReturnTo)}ˋ` |
| **safeRelativeReturnPath** `function safeRelativeReturnPath(value: string): string`<br>[paper-fold/app/chatgpt-auth.ts:61](../../paper-fold/app/chatgpt-auth.ts#L61) | 호출 대상: `value.startsWith`, `isReservedAuthPath`<br>분기 조건: `!value.startsWith("/") \|\| value.startsWith("//")`; `url.origin !== "https://app.local"`; `isReservedAuthPath(url.pathname)`<br>값 변경: `url = new URL(value, "https://app.local")`<br>반환: `"/"`; `ˋ${url.pathname}${url.search}${url.hash}ˋ` |
| **isReservedAuthPath** `function isReservedAuthPath(pathname: string): boolean`<br>[paper-fold/app/chatgpt-auth.ts:76](../../paper-fold/app/chatgpt-auth.ts#L76) | 반환: `( pathname === SIGN_IN_PATH \|\| pathname === SIGN_OUT_PATH \|\| pathname === CALLBACK_PATH )` |
| **safeDecodeURIComponent** `function safeDecodeURIComponent(value: string): string \| null`<br>[paper-fold/app/chatgpt-auth.ts:84](../../paper-fold/app/chatgpt-auth.ts#L84) | 호출 대상: `decodeURIComponent`<br>반환: `decodeURIComponent(value)`; `null` |

### layout.tsx

소스: [paper-fold/app/layout.tsx](../../paper-fold/app/layout.tsx)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Layout** `export default function Layout({children}:{children:React.ReactNode})`<br>[paper-fold/app/layout.tsx:3](../../paper-fold/app/layout.tsx#L3) | 반환: `JSX 화면/컴포넌트` |

### page.tsx

소스: [paper-fold/app/page.tsx](../../paper-fold/app/page.tsx)

종이접기 시뮬레이터 화면. 크기·두께·접기 방향 입력, 시뮬레이션 결과와 랭킹 조회/저장을 결합한다.

<details><summary>타입·인터페이스·enum</summary>

- `type Row={id:string;name:string;width:number;height:number;thickness:number;folds:number};`

</details>

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Home** `export default function Home()`<br>[paper-fold/app/page.tsx:5](../../paper-fold/app/page.tsx#L5) | 호출 대상: `useState`, `useRef`, `simulate`, `useEffect`, `[['가로',w,W,'m'],['세로',h,H,'m'],['두께',t,T,'mm']].map`, `String(moves.length).padStart`, `String`, `Math.max`, `Math.sqrt`, `Math.min`, `Math.log2`, `fmt`, `rows.map`<br>분기 조건: `tab==='lab'`; `tab==='rank'`; `phase==='ready'`; `moves.length>=10`; `drag`; `phase==='finished'`; `saving`<br>반환: `JSX 화면/컴포넌트` |
| **refresh** `async function refresh()`<br>[paper-fold/app/page.tsx:9](../../paper-fold/app/page.tsx#L9) | 호출 대상: `fetch`, `Error`, `R`, `r.json`, `E`<br>분기 조건: `!r.ok`<br>예외: `Error()` |
| **callback@10:12** `()=>`<br>[paper-fold/app/page.tsx:10](../../paper-fold/app/page.tsx#L10) | 호출 대상: `refresh` |
| **finish** `function finish()`<br>[paper-fold/app/page.tsx:11](../../paper-fold/app/page.tsx#L11) | 호출 대상: `P`, `S`<br>분기 조건: `phase==='playing'` |
| **callback@12:12** `()=>`<br>[paper-fold/app/page.tsx:12](../../paper-fold/app/page.tsx#L12) | 호출 대상: `window.addEventListener`<br>반환: `()=>window.removeEventListener('keydown',key)` |
| **key** `(e:KeyboardEvent)=>`<br>[paper-fold/app/page.tsx:12](../../paper-fold/app/page.tsx#L12) | 호출 대상: `e.preventDefault`, `finish`<br>분기 조건: `e.key==='Enter'&&!(e.target instanceof HTMLInputElement)` |
| **callback@12:184** `()=>`<br>[paper-fold/app/page.tsx:12](../../paper-fold/app/page.tsx#L12) | 호출 대상: `window.removeEventListener`<br>반환: `window.removeEventListener('keydown',key)` |
| **create** `function create()`<br>[paper-fold/app/page.tsx:13](../../paper-fold/app/page.tsx#L13) | 호출 대상: `values.every`, `S`, `C`, `M`, `P`, `crypto.randomUUID`<br>분기 조건: `!values.every(Number.isFinite)\|\|+w<.01\|\|+w>10000\|\|+h<.01\|\|+h>10000\|\|+t<.001\|\|+t>10`<br>값 변경: `id.current=crypto.randomUUID()` |
| **fold** `function fold(axis:string)`<br>[paper-fold/app/page.tsx:14](../../paper-fold/app/page.tsx#L14) | 호출 대상: `simulate`, `M`, `A`, `setTimeout`, `S`<br>분기 조건: `phase!=='playing'`; `moves.length+1>=10` |
| **callback@14:161** `()=>`<br>[paper-fold/app/page.tsx:14](../../paper-fold/app/page.tsx#L14) | 호출 대상: `A`<br>반환: `A('')` |
| **save** `async function save()`<br>[paper-fold/app/page.tsx:15](../../paper-fold/app/page.tsx#L15) | 호출 대상: `name.trim`, `S`, `B`, `fetch`, `JSON.stringify`, `Error`, `P`, `refresh`<br>분기 조건: `!name.trim()`; `!r.ok`<br>예외: `Error()` |
| **fmt** `(n:number)=>`<br>[paper-fold/app/page.tsx:16](../../paper-fold/app/page.tsx#L16) | 호출 대상: `n.toLocaleString`<br>반환: `n.toLocaleString('ko-KR',{maximumFractionDigits:3})` |
| **callback@17:152** `()=>`<br>[paper-fold/app/page.tsx:17](../../paper-fold/app/page.tsx#L17) | 호출 대상: `Tab`<br>반환: `Tab('lab')` |
| **callback@17:234** `()=>`<br>[paper-fold/app/page.tsx:17](../../paper-fold/app/page.tsx#L17) | 호출 대상: `Tab`<br>반환: `Tab('rank')` |
| **callback@17:307** `()=>`<br>[paper-fold/app/page.tsx:17](../../paper-fold/app/page.tsx#L17) | 호출 대상: `I`<br>반환: `I(!info)` |
| **callback@19:216** `e=>`<br>[paper-fold/app/page.tsx:19](../../paper-fold/app/page.tsx#L19) | 호출 대상: `e.target.value.split`, `W`, `H`, `T` |
| **callback@19:552** `([label,value,set,unit])=>`<br>[paper-fold/app/page.tsx:19](../../paper-fold/app/page.tsx#L19) | 호출 대상: `String`<br>반환: `<label key={String(label)}>{String(label)}<div className="input-unit"><input aria-label={String(label)} disabled={phase==='playing'} type="number" step="any" value={String(value)} onChange={e=>(set as (v:string)=>void)(e.target.value)}/><span>{String(unit)}</span></div></label>` |
| **callback@19:768** `e=>`<br>[paper-fold/app/page.tsx:19](../../paper-fold/app/page.tsx#L19) | 호출 대상: `(set as (v:string)=>void)`<br>반환: `(set as (v:string)=>void)(e.target.value)` |
| **callback@20:1931** `e=>`<br>[paper-fold/app/page.tsx:20](../../paper-fold/app/page.tsx#L20) | 호출 대상: `e.currentTarget.setPointerCapture`, `D`<br>분기 조건: `phase!=='playing'`<br>값 변경: `start.current={x:e.clientX,y:e.clientY}` |
| **callback@20:2073** `e=>`<br>[paper-fold/app/page.tsx:20](../../paper-fold/app/page.tsx#L20) | 호출 대상: `Math.hypot`, `fold`, `Math.abs`, `D`<br>분기 조건: `start.current`; `Math.hypot(dx,dy)>35`; `Math.abs(dx)>Math.abs(dy)`<br>값 변경: `start.current=null` |
| **callback@20:2271** `()=>`<br>[paper-fold/app/page.tsx:20](../../paper-fold/app/page.tsx#L20) | 호출 대상: `D`<br>값 변경: `start.current=null` |
| **callback@20:2317** `e=>`<br>[paper-fold/app/page.tsx:20](../../paper-fold/app/page.tsx#L20) | 호출 대상: `['ArrowLeft','ArrowRight','ArrowUp','ArrowDown'].includes`, `e.preventDefault`, `fold`<br>분기 조건: `['ArrowLeft','ArrowRight','ArrowUp','ArrowDown'].includes(e.key)`; `e.key==='ArrowLeft'\|\|e.key==='ArrowRight'` |
| **callback@22:299** `e=>`<br>[paper-fold/app/page.tsx:22](../../paper-fold/app/page.tsx#L22) | 호출 대상: `N`<br>반환: `N(e.target.value)` |
| **callback@24:363** `(r,i)=>`<br>[paper-fold/app/page.tsx:24](../../paper-fold/app/page.tsx#L24) | 호출 대상: `String(i+1).padStart`, `String`, `r.name.slice`, `fmt`<br>반환: `<tr key={r.id}><td className="rank">{String(i+1).padStart(2,'0')}</td><td><span className="avatar">{r.name.slice(0,1)}</span>{r.name}</td><td>{fmt(r.width)} × {fmt(r.height)} m</td><td>{fmt(r.thickness)} mm</td><td><b className="score">{r.folds} 번</b></td></tr>` |

## paper-fold/build

### connector-preview-plugin.mjs

소스: [paper-fold/build/connector-preview-plugin.mjs](../../paper-fold/build/connector-preview-plugin.mjs)

Sites 실행을 위한 빌드/Worker/로컬 커넥터 지원 소스. 생성 산출물이 아닌 유지 대상 소스다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **connectorPreview** `export function connectorPreview()`<br>[paper-fold/build/connector-preview-plugin.mjs:24](../../paper-fold/build/connector-preview-plugin.mjs#L24) | 호출 대상: `randomUUID`<br>반환: `{ name: "sites-connector-preview", apply: "serve", config(config) { return { server: { host: config.server?.host ?? "127.0.0.1", strictPort: true, fs: { deny: [ ".env", ".env.*", "*.{crt,pem}", "**/.git/**", "**/.sites-runtime/**", ], }, watch: { ignored: ["**/.sites-runtime/**"] }, }, }; }, configResolved(config) { root = path.join(config.root, ".sites-r…` |
| **readSession** `async function readSession()`<br>[paper-fold/build/connector-preview-plugin.mjs:28](../../paper-fold/build/connector-preview-plugin.mjs#L28) | 호출 대상: `JSON.parse`, `readFile`, `path.join`, `/^[0-9a-f-]{36}$/.test`, `Date.now`, `Number.isInteger`<br>분기 조건: `!/^[0-9a-f-]{36}$/.test(session.id) \|\| (session.expiresAt !== null && !(session.expiresAt > Date.now()))`; `!Number.isInteger(session.timeoutMs) \|\| session.timeoutMs <= 0 \|\| session.timeoutMs > 2 ** 31 - 1`<br>예외: `new Error("Session ended")`; `new Error("Invalid session deadline")`<br>반환: `session` |
| **config** `config(config)`<br>[paper-fold/build/connector-preview-plugin.mjs:48](../../paper-fold/build/connector-preview-plugin.mjs#L48) | 반환: `{ server: { host: config.server?.host ?? "127.0.0.1", strictPort: true, fs: { deny: [ ".env", ".env.*", "*.{crt,pem}", "**/.git/**", "**/.sites-runtime/**", ], }, watch: { ignored: ["**/.sites-runtime/**"] }, }, }` |
| **configResolved** `configResolved(config)`<br>[paper-fold/build/connector-preview-plugin.mjs:66](../../paper-fold/build/connector-preview-plugin.mjs#L66) | 호출 대상: `path.join`<br>값 변경: `root = path.join(config.root, ".sites-runtime", "connector-preview")` |
| **resolveId** `resolveId(id)`<br>[paper-fold/build/connector-preview-plugin.mjs:69](../../paper-fold/build/connector-preview-plugin.mjs#L69) | 분기 조건: `id === moduleId`<br>반환: `resolvedId` |
| **load** `load(id, options)`<br>[paper-fold/build/connector-preview-plugin.mjs:72](../../paper-fold/build/connector-preview-plugin.mjs#L72) | 호출 대상: `JSON.stringify`<br>분기 조건: `id !== resolvedId`; `this.environment?.name === "client" \|\| (!this.environment && !options?.ssr)`<br>예외: `new Error( "Connected apps are only available in Site server routes.", )`<br>반환: `ˋexport default { async getContext() { try { const response = await fetch(${JSON.stringify(contextUrl)}, { headers: { "X-Sites-Preview": ${JSON.stringify(bridgeToken)} } }); return response.json(); } catch { return { status: "upstream_error" }; } }, async invoke(connectorId, actionName, args) { const response = await fetch(${JSON.stringify(url)}, { method…` |
| **configureServer** `configureServer(vite)`<br>[paper-fold/build/connector-preview-plugin.mjs:101](../../paper-fold/build/connector-preview-plugin.mjs#L101) | 호출 대상: `vite.middlewares.use`<br>값 변경: `server = vite` |
| **callback@103:45** `async (req, res) =>`<br>[paper-fold/build/connector-preview-plugin.mjs:103](../../paper-fold/build/connector-preview-plugin.mjs#L103) | 호출 대상: `res.setHeader`, `res.end`, `JSON.stringify`, `readSession`, `Array.isArray`, `session.connectorIds.every`, `session.connectorIds.map`<br>분기 조건: `req.method !== "GET" \|\| req.headers["x-sites-preview"] !== bridgeToken`; `!Array.isArray(session.connectorIds) \|\| !session.connectorIds.every((id) => typeof id === "string")`<br>값 변경: `res.statusCode = 403`<br>예외: `new Error("Missing selected connectors")` |
| **callback@119:41** `(id) =>`<br>[paper-fold/build/connector-preview-plugin.mjs:119](../../paper-fold/build/connector-preview-plugin.mjs#L119) | 반환: `typeof id === "string"` |
| **callback@125:52** `(connectorId) =>`<br>[paper-fold/build/connector-preview-plugin.mjs:125](../../paper-fold/build/connector-preview-plugin.mjs#L125) | 반환: `({ connectorId, policy: "enabled", tools: null, })` |
| **callback@136:38** `async (req, res) =>`<br>[paper-fold/build/connector-preview-plugin.mjs:136](../../paper-fold/build/connector-preview-plugin.mjs#L136) | 호출 대상: `res.setHeader`, `res.end`, `JSON.stringify`, `readSession`, `getRawBody`, `JSON.parse`, `new TextDecoder("utf-8", { fatal: true }).decode`, `path.join`, `randomUUID`, `writeFile`, `rename`, `Math.min`, `Date.now`, `readFile`, `access`, `delay`, `req.resume`, `Promise.all`, `[requestPath, requestPath && ˋ${requestPath}.tmpˋ, responsePath] .filter(Boolean) .map`, `[requestPath, requestPath && ˋ${requestPath}.tmpˋ, responsePath] .filter`<br>분기 조건: `req.method !== "POST" \|\| req.headers["x-sites-preview"] !== bridgeToken`; `error.code !== "ENOENT"`; `submitted`<br>값 변경: `res.statusCode = 403`; `requestPath = path.join(directory, ˋ${id}.requestˋ)`; `responsePath = path.join(directory, ˋ${id}.responseˋ)`; `submitted = true`<br>예외: `error` |
| **callback@192:20** `(file) =>`<br>[paper-fold/build/connector-preview-plugin.mjs:192](../../paper-fold/build/connector-preview-plugin.mjs#L192) | 호출 대상: `rm`<br>반환: `rm(file, { force: true })` |

### connector-preview-worker.mjs

소스: [paper-fold/build/connector-preview-worker.mjs](../../paper-fold/build/connector-preview-worker.mjs)

Sites 실행을 위한 빌드/Worker/로컬 커넥터 지원 소스. 생성 산출물이 아닌 유지 대상 소스다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **getContext** `async getContext()`<br>[paper-fold/build/connector-preview-worker.mjs:7](../../paper-fold/build/connector-preview-worker.mjs#L7) | 호출 대상: `binding.getContext`<br>반환: `binding.getContext?.() ?? { status: "binding_unavailable" }` |
| **invoke** `async invoke(connectorId, actionName, args)`<br>[paper-fold/build/connector-preview-worker.mjs:11](../../paper-fold/build/connector-preview-worker.mjs#L11) | 호출 대상: `binding.invoke`<br>반환: `binding.invoke(connectorId, actionName, args)` |
| **fetch** `fetch()`<br>[paper-fold/build/connector-preview-worker.mjs:15](../../paper-fold/build/connector-preview-worker.mjs#L15) | 반환: `new Response("Not found", { status: 404 })` |

### sites-vite-plugin.ts

소스: [paper-fold/build/sites-vite-plugin.ts](../../paper-fold/build/sites-vite-plugin.ts)

Sites 실행을 위한 빌드/Worker/로컬 커넥터 지원 소스. 생성 산출물이 아닌 유지 대상 소스다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **exists** `async function exists(path: string): Promise<boolean>`<br>[paper-fold/build/sites-vite-plugin.ts:20](../../paper-fold/build/sites-vite-plugin.ts#L20) | 호출 대상: `access`<br>분기 조건: `(error as NodeJS.ErrnoException).code === "ENOENT"`<br>예외: `error`<br>반환: `true`; `false` |
| **sites** `export function sites({ mockAuth = true } = {}): Plugin`<br>[paper-fold/build/sites-vite-plugin.ts:32](../../paper-fold/build/sites-vite-plugin.ts#L32) | 호출 대상: `process.cwd`<br>반환: `{ name: "sites", configResolved(config) { root = config.root; command = config.command; }, configureServer(server) { if (!mockAuth) return; const secure = Boolean(server.config.server.https); server.config.logger.info(ˋSites local sign-in: ${localEmail}ˋ); server.middlewares.use((request, response, next) => { for (const name of Object.keys(request.headers…` |
| **configResolved** `configResolved(config)`<br>[paper-fold/build/sites-vite-plugin.ts:38](../../paper-fold/build/sites-vite-plugin.ts#L38) | 값 변경: `root = config.root`; `command = config.command` |
| **configureServer** `configureServer(server)`<br>[paper-fold/build/sites-vite-plugin.ts:42](../../paper-fold/build/sites-vite-plugin.ts#L42) | 호출 대상: `Boolean`, `server.config.logger.info`, `server.middlewares.use`<br>분기 조건: `!mockAuth` |
| **callback@47:30** `(request, response, next) =>`<br>[paper-fold/build/sites-vite-plugin.ts:47](../../paper-fold/build/sites-vite-plugin.ts#L47) | 호출 대상: `Object.keys`, `name.startsWith`, `removeHeader`, `authPaths.has`, `(request.url ?? "/").split`, `respond`, `next`, `authority.hostname .replace(/^\[\|\]$/g, "") .toLowerCase`, `authority.hostname .replace`, `localHosts.has`, `localAddresses.has`, `(request.headers.cookie ?? "") .split(";") .map((cookie) => cookie.trim()) .filter`, `(request.headers.cookie ?? "") .split(";") .map`, `(request.headers.cookie ?? "") .split`, `cookies .filter((cookie) => cookie.startsWith(ˋ${localCookieName}=ˋ)) .map`, `cookies .filter`, `cookies.filter`, `setHeader`, `applicationCookies.join`, `[request.headers.purpose, request.headers["sec-purpose"]].some`, `response.setHeader`, `safeReturn`, `url.searchParams.get`, `response.end`<br>분기 조건: `name.startsWith("oai-authenticated-user-")`; `secure`; `authPaths.has((request.url ?? "/").split("?")[0])`; `!localHosts.has(hostname) \|\| !localAddresses.has(request.socket.remoteAddress ?? "") \|\| url.origin !== authority.origin`; `authPaths.has(url.pathname)`; `applicationCookies.length !== cookies.length`; `applicationCookies.length`; `url.pathname === "/callback"`; `!signIn && !signOut`; `signInCookies.length === 1 && signInCookies[0] === "1"`; `(request.headers.origin && request.headers.origin !== url.origin) \|\| request.headers["sec-fetch-site"] === "cross-site"`; `request.headers["next-router-prefetch"] !== undefined \|\| request.headers["x-middleware-prefetch"] === "1" \|\| [request.headers.purpose, request.headers["sec-purpose"]].some( (value) => typeof value === "string" && value .split(/[;,]/) .some((part) => part.trim().toLowerCase() === "prefetch"), )`; `request.method !== "GET" && (!signOut \|\| request.method !== "POST")`; `signIn`; `request.method === "POST"`; `signOut`<br>값 변경: `authority = new URL( ˋ${secure ? "https" : "http"}://${request.headers.host}ˋ, )`; `url = new URL(request.url ?? "/", authority)`; `response.statusCode = request.method === "POST" ? 303 : 302` |
| **callback@85:16** `(cookie) =>`<br>[paper-fold/build/sites-vite-plugin.ts:85](../../paper-fold/build/sites-vite-plugin.ts#L85) | 호출 대상: `cookie.trim`<br>반환: `cookie.trim()` |
| **callback@88:19** `(cookie) =>`<br>[paper-fold/build/sites-vite-plugin.ts:88](../../paper-fold/build/sites-vite-plugin.ts#L88) | 호출 대상: `cookie.startsWith`<br>반환: `cookie.startsWith(ˋ${localCookieName}=ˋ)` |
| **callback@89:16** `(cookie) =>`<br>[paper-fold/build/sites-vite-plugin.ts:89](../../paper-fold/build/sites-vite-plugin.ts#L89) | 호출 대상: `cookie.slice`<br>반환: `cookie.slice(localCookieName.length + 1)` |
| **callback@91:11** `(cookie) =>`<br>[paper-fold/build/sites-vite-plugin.ts:91](../../paper-fold/build/sites-vite-plugin.ts#L91) | 호출 대상: `cookie.startsWith`<br>반환: `!cookie.startsWith(ˋ${localCookieName}=ˋ)` |
| **callback@138:13** `(value) =>`<br>[paper-fold/build/sites-vite-plugin.ts:138](../../paper-fold/build/sites-vite-plugin.ts#L138) | 호출 대상: `value .split(/[;,]/) .some`, `value .split`<br>반환: `typeof value === "string" && value .split(/[;,]/) .some((part) => part.trim().toLowerCase() === "prefetch")` |
| **callback@142:23** `(part) =>`<br>[paper-fold/build/sites-vite-plugin.ts:142](../../paper-fold/build/sites-vite-plugin.ts#L142) | 호출 대상: `part.trim().toLowerCase`, `part.trim`<br>반환: `part.trim().toLowerCase() === "prefetch"` |
| **closeBundle** `async closeBundle()`<br>[paper-fold/build/sites-vite-plugin.ts:173](../../paper-fold/build/sites-vite-plugin.ts#L173) | 호출 대상: `resolve`, `rm`, `mkdir`, `cp`, `exists`<br>분기 조건: `command !== "build"`; `await exists(drizzleSource)` |
| **removeHeader** `function removeHeader(request: IncomingMessage, name: string): void`<br>[paper-fold/build/sites-vite-plugin.ts:193](../../paper-fold/build/sites-vite-plugin.ts#L193) | 호출 대상: `request.rawHeaders[index]?.toLowerCase`, `request.rawHeaders.splice`<br>분기 조건: `request.rawHeaders[index]?.toLowerCase() === name`<br>값 변경: `index -= 2` |
| **setHeader** `function setHeader( request: IncomingMessage, name: string, value: string, ): void`<br>[paper-fold/build/sites-vite-plugin.ts:202](../../paper-fold/build/sites-vite-plugin.ts#L202) | 호출 대상: `removeHeader`, `request.rawHeaders.push`<br>값 변경: `request.headers[name] = value` |
| **respond** `function respond(response: ServerResponse, status: number): void`<br>[paper-fold/build/sites-vite-plugin.ts:212](../../paper-fold/build/sites-vite-plugin.ts#L212) | 호출 대상: `response.setHeader`, `response.end`<br>값 변경: `response.statusCode = status` |
| **safeReturn** `function safeReturn(value: string \| null): string`<br>[paper-fold/build/sites-vite-plugin.ts:218](../../paper-fold/build/sites-vite-plugin.ts#L218) | 호출 대상: `value?.startsWith`, `value.startsWith`, `authPaths.has`<br>분기 조건: `!value?.startsWith("/") \|\| value.startsWith("//")`; `url.origin !== "http://localhost" \|\| authPaths.has(url.pathname)`<br>반환: `"/"`; `ˋ${url.pathname}${url.search}${url.hash}ˋ` |

### sites-worker.ts

소스: [paper-fold/build/sites-worker.ts](../../paper-fold/build/sites-worker.ts)

Sites 실행을 위한 빌드/Worker/로컬 커넥터 지원 소스. 생성 산출물이 아닌 유지 대상 소스다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **fetch** `fetch(request: Request, env: Cloudflare.Env, ctx: ExecutionContext<{ CONNECTORS?: ConnectorBinding }>)`<br>[paper-fold/build/sites-worker.ts:6](../../paper-fold/build/sites-worker.ts#L6) | 호출 대상: `Date.now`, `runWithConnectorBinding`<br>분기 조건: `import.meta.env.DEV && !binding && env.CONNECTORS`<br>값 변경: `binding = { async getContext() { if (Date.now() >= expiresAt) return { status: "request_context_expired" }; return preview.getContext?.() ?? { status: "binding_unavailable" }; }, async invoke(connectorId, actionName, args) { if (Date.now() >= expiresAt) { return { status: "request_context_expired", message: "This request has expired. Please try again." };…`<br>반환: `runWithConnectorBinding(binding, () => handler.fetch(request, env, ctx))` |
| **getContext** `async getContext()`<br>[paper-fold/build/sites-worker.ts:14](../../paper-fold/build/sites-worker.ts#L14) | 호출 대상: `Date.now`, `preview.getContext`<br>분기 조건: `Date.now() >= expiresAt`<br>반환: `{ status: "request_context_expired" }`; `preview.getContext?.() ?? { status: "binding_unavailable" }` |
| **invoke** `async invoke(connectorId, actionName, args)`<br>[paper-fold/build/sites-worker.ts:18](../../paper-fold/build/sites-worker.ts#L18) | 호출 대상: `Date.now`, `preview.invoke`<br>분기 조건: `Date.now() >= expiresAt`<br>반환: `{ status: "request_context_expired", message: "This request has expired. Please try again." }`; `preview.invoke(connectorId, actionName, args)` |
| **callback@26:45** `() =>`<br>[paper-fold/build/sites-worker.ts:26](../../paper-fold/build/sites-worker.ts#L26) | 호출 대상: `handler.fetch`<br>반환: `handler.fetch(request, env, ctx)` |

## paper-fold

### cloudflare-env.d.ts

소스: [paper-fold/cloudflare-env.d.ts](../../paper-fold/cloudflare-env.d.ts)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

<details><summary>타입·인터페이스·enum</summary>

- `interface Env { DB?: D1Database; BUCKET?: R2Bucket; }`

</details>

직접 실행 함수 없음. 선언·상수·스타일/구성값 또는 타입 계약 모듈이다.

## paper-fold/components

### connector-error.tsx

소스: [paper-fold/components/connector-error.tsx](../../paper-fold/components/connector-error.tsx)

connector-error React 컴포넌트. 아래 함수의 props/상태 및 이벤트 처리로 UI를 구성한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **ConnectorError** `export function ConnectorError({ error, connectorName, reconnectHref, }: { error: { status: string; message: string }; connectorName: string; reconnectHref: string; })`<br>[paper-fold/components/connector-error.tsx:6](../../paper-fold/components/connector-error.tsx#L6) | 호출 대상: `connectorErrorRecovery`<br>반환: `JSX 화면/컴포넌트` |

## paper-fold/components/ui

### accordion.tsx

소스: [paper-fold/components/ui/accordion.tsx](../../paper-fold/components/ui/accordion.tsx)

accordion UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Accordion, AccordionItem, AccordionTrigger, AccordionContent }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Accordion** `function Accordion({ ...props }: React.ComponentProps<typeof AccordionPrimitive.Root>)`<br>[paper-fold/components/ui/accordion.tsx:9](../../paper-fold/components/ui/accordion.tsx#L9) | 반환: `JSX 화면/컴포넌트` |
| **AccordionItem** `function AccordionItem({ className, ...props }: React.ComponentProps<typeof AccordionPrimitive.Item>)`<br>[paper-fold/components/ui/accordion.tsx:15](../../paper-fold/components/ui/accordion.tsx#L15) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **AccordionTrigger** `function AccordionTrigger({ className, children, ...props }: React.ComponentProps<typeof AccordionPrimitive.Trigger>)`<br>[paper-fold/components/ui/accordion.tsx:28](../../paper-fold/components/ui/accordion.tsx#L28) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **AccordionContent** `function AccordionContent({ className, children, ...props }: React.ComponentProps<typeof AccordionPrimitive.Content>)`<br>[paper-fold/components/ui/accordion.tsx:50](../../paper-fold/components/ui/accordion.tsx#L50) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### alert-dialog.tsx

소스: [paper-fold/components/ui/alert-dialog.tsx](../../paper-fold/components/ui/alert-dialog.tsx)

alert-dialog UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { AlertDialog, AlertDialogAction, AlertDialogCancel, AlertDialogContent, AlertDialogDescription, AlertDialogFooter, AlertDialogHeader, AlertDialogMedia, AlertDialogOverlay, AlertDialogPortal, AlertDialogTitle, AlertDialogTrigger, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **AlertDialog** `function AlertDialog({ ...props }: React.ComponentProps<typeof AlertDialogPrimitive.Root>)`<br>[paper-fold/components/ui/alert-dialog.tsx:9](../../paper-fold/components/ui/alert-dialog.tsx#L9) | 반환: `JSX 화면/컴포넌트` |
| **AlertDialogTrigger** `function AlertDialogTrigger({ ...props }: React.ComponentProps<typeof AlertDialogPrimitive.Trigger>)`<br>[paper-fold/components/ui/alert-dialog.tsx:15](../../paper-fold/components/ui/alert-dialog.tsx#L15) | 반환: `JSX 화면/컴포넌트` |
| **AlertDialogPortal** `function AlertDialogPortal({ ...props }: React.ComponentProps<typeof AlertDialogPrimitive.Portal>)`<br>[paper-fold/components/ui/alert-dialog.tsx:23](../../paper-fold/components/ui/alert-dialog.tsx#L23) | 반환: `JSX 화면/컴포넌트` |
| **AlertDialogOverlay** `function AlertDialogOverlay({ className, ...props }: React.ComponentProps<typeof AlertDialogPrimitive.Overlay>)`<br>[paper-fold/components/ui/alert-dialog.tsx:31](../../paper-fold/components/ui/alert-dialog.tsx#L31) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **AlertDialogContent** `function AlertDialogContent({ className, size = "default", ...props }: React.ComponentProps<typeof AlertDialogPrimitive.Content> & { size?: "default" \| "sm" })`<br>[paper-fold/components/ui/alert-dialog.tsx:47](../../paper-fold/components/ui/alert-dialog.tsx#L47) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **AlertDialogHeader** `function AlertDialogHeader({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/alert-dialog.tsx:70](../../paper-fold/components/ui/alert-dialog.tsx#L70) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **AlertDialogFooter** `function AlertDialogFooter({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/alert-dialog.tsx:86](../../paper-fold/components/ui/alert-dialog.tsx#L86) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **AlertDialogTitle** `function AlertDialogTitle({ className, ...props }: React.ComponentProps<typeof AlertDialogPrimitive.Title>)`<br>[paper-fold/components/ui/alert-dialog.tsx:102](../../paper-fold/components/ui/alert-dialog.tsx#L102) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **AlertDialogDescription** `function AlertDialogDescription({ className, ...props }: React.ComponentProps<typeof AlertDialogPrimitive.Description>)`<br>[paper-fold/components/ui/alert-dialog.tsx:118](../../paper-fold/components/ui/alert-dialog.tsx#L118) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **AlertDialogMedia** `function AlertDialogMedia({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/alert-dialog.tsx:131](../../paper-fold/components/ui/alert-dialog.tsx#L131) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **AlertDialogAction** `function AlertDialogAction({ className, variant = "default", size = "default", ...props }: React.ComponentProps<typeof AlertDialogPrimitive.Action> & Pick<React.ComponentProps<typeof Button>, "variant" \| "size">)`<br>[paper-fold/components/ui/alert-dialog.tsx:147](../../paper-fold/components/ui/alert-dialog.tsx#L147) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **AlertDialogCancel** `function AlertDialogCancel({ className, variant = "outline", size = "default", ...props }: React.ComponentProps<typeof AlertDialogPrimitive.Cancel> & Pick<React.ComponentProps<typeof Button>, "variant" \| "size">)`<br>[paper-fold/components/ui/alert-dialog.tsx:165](../../paper-fold/components/ui/alert-dialog.tsx#L165) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### alert.tsx

소스: [paper-fold/components/ui/alert.tsx](../../paper-fold/components/ui/alert.tsx)

alert UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Alert, AlertTitle, AlertDescription }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Alert** `function Alert({ className, variant, ...props }: React.ComponentProps<"div"> & VariantProps<typeof alertVariants>)`<br>[paper-fold/components/ui/alert.tsx:22](../../paper-fold/components/ui/alert.tsx#L22) | 호출 대상: `cn`, `alertVariants`<br>반환: `JSX 화면/컴포넌트` |
| **AlertTitle** `function AlertTitle({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/alert.tsx:37](../../paper-fold/components/ui/alert.tsx#L37) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **AlertDescription** `function AlertDescription({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/alert.tsx:50](../../paper-fold/components/ui/alert.tsx#L50) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### aspect-ratio.tsx

소스: [paper-fold/components/ui/aspect-ratio.tsx](../../paper-fold/components/ui/aspect-ratio.tsx)

aspect-ratio UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { AspectRatio }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **AspectRatio** `function AspectRatio({ ...props }: React.ComponentProps<typeof AspectRatioPrimitive.Root>)`<br>[paper-fold/components/ui/aspect-ratio.tsx:5](../../paper-fold/components/ui/aspect-ratio.tsx#L5) | 반환: `JSX 화면/컴포넌트` |

### attachment.tsx

소스: [paper-fold/components/ui/attachment.tsx](../../paper-fold/components/ui/attachment.tsx)

attachment UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Attachment, AttachmentGroup, AttachmentMedia, AttachmentContent, AttachmentTitle, AttachmentDescription, AttachmentActions, AttachmentAction, AttachmentTrigger, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Attachment** `function Attachment({ className, state = "done", size = "default", orientation = "horizontal", ...props }: React.ComponentProps<"div"> & VariantProps<typeof attachmentVariants> & { state?: "idle" \| "uploading" \| "processing" \| "error" \| "done" })`<br>[paper-fold/components/ui/attachment.tsx:26](../../paper-fold/components/ui/attachment.tsx#L26) | 호출 대상: `cn`, `attachmentVariants`<br>반환: `JSX 화면/컴포넌트` |
| **AttachmentMedia** `function AttachmentMedia({ className, variant = "icon", ...props }: React.ComponentProps<"div"> & VariantProps<typeof attachmentMediaVariants>)`<br>[paper-fold/components/ui/attachment.tsx:64](../../paper-fold/components/ui/attachment.tsx#L64) | 호출 대상: `cn`, `attachmentMediaVariants`<br>반환: `JSX 화면/컴포넌트` |
| **AttachmentContent** `function AttachmentContent({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/attachment.tsx:79](../../paper-fold/components/ui/attachment.tsx#L79) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **AttachmentTitle** `function AttachmentTitle({ className, ...props }: React.ComponentProps<"span">)`<br>[paper-fold/components/ui/attachment.tsx:95](../../paper-fold/components/ui/attachment.tsx#L95) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **AttachmentDescription** `function AttachmentDescription({ className, ...props }: React.ComponentProps<"span">)`<br>[paper-fold/components/ui/attachment.tsx:111](../../paper-fold/components/ui/attachment.tsx#L111) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **AttachmentActions** `function AttachmentActions({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/attachment.tsx:128](../../paper-fold/components/ui/attachment.tsx#L128) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **AttachmentAction** `function AttachmentAction({ className, variant, size = "icon-xs", ...props }: React.ComponentProps<typeof Button>)`<br>[paper-fold/components/ui/attachment.tsx:144](../../paper-fold/components/ui/attachment.tsx#L144) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **AttachmentTrigger** `function AttachmentTrigger({ className, asChild = false, type, ...props }: React.ComponentProps<"button"> & { asChild?: boolean })`<br>[paper-fold/components/ui/attachment.tsx:161](../../paper-fold/components/ui/attachment.tsx#L161) | 호출 대상: `cn`<br>분기 조건: `asChild`<br>반환: `JSX 화면/컴포넌트` |
| **AttachmentGroup** `function AttachmentGroup({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/attachment.tsx:181](../../paper-fold/components/ui/attachment.tsx#L181) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### avatar.tsx

소스: [paper-fold/components/ui/avatar.tsx](../../paper-fold/components/ui/avatar.tsx)

avatar UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Avatar, AvatarImage, AvatarFallback, AvatarBadge, AvatarGroup, AvatarGroupCount, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Avatar** `function Avatar({ className, size = "default", ...props }: React.ComponentProps<typeof AvatarPrimitive.Root> & { size?: "default" \| "sm" \| "lg" })`<br>[paper-fold/components/ui/avatar.tsx:8](../../paper-fold/components/ui/avatar.tsx#L8) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **AvatarImage** `function AvatarImage({ className, ...props }: React.ComponentProps<typeof AvatarPrimitive.Image>)`<br>[paper-fold/components/ui/avatar.tsx:28](../../paper-fold/components/ui/avatar.tsx#L28) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **AvatarFallback** `function AvatarFallback({ className, ...props }: React.ComponentProps<typeof AvatarPrimitive.Fallback>)`<br>[paper-fold/components/ui/avatar.tsx:41](../../paper-fold/components/ui/avatar.tsx#L41) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **AvatarBadge** `function AvatarBadge({ className, ...props }: React.ComponentProps<"span">)`<br>[paper-fold/components/ui/avatar.tsx:57](../../paper-fold/components/ui/avatar.tsx#L57) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **AvatarGroup** `function AvatarGroup({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/avatar.tsx:73](../../paper-fold/components/ui/avatar.tsx#L73) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **AvatarGroupCount** `function AvatarGroupCount({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/avatar.tsx:86](../../paper-fold/components/ui/avatar.tsx#L86) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### badge.tsx

소스: [paper-fold/components/ui/badge.tsx](../../paper-fold/components/ui/badge.tsx)

badge UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Badge, badgeVariants }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Badge** `function Badge({ className, variant = "default", asChild = false, ...props }: React.ComponentProps<"span"> & VariantProps<typeof badgeVariants> & { asChild?: boolean })`<br>[paper-fold/components/ui/badge.tsx:29](../../paper-fold/components/ui/badge.tsx#L29) | 호출 대상: `cn`, `badgeVariants`<br>분기 조건: `asChild`<br>반환: `JSX 화면/컴포넌트` |

### breadcrumb.tsx

소스: [paper-fold/components/ui/breadcrumb.tsx](../../paper-fold/components/ui/breadcrumb.tsx)

breadcrumb UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Breadcrumb, BreadcrumbList, BreadcrumbItem, BreadcrumbLink, BreadcrumbPage, BreadcrumbSeparator, BreadcrumbEllipsis, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Breadcrumb** `function Breadcrumb({ ...props }: React.ComponentProps<"nav">)`<br>[paper-fold/components/ui/breadcrumb.tsx:7](../../paper-fold/components/ui/breadcrumb.tsx#L7) | 반환: `JSX 화면/컴포넌트` |
| **BreadcrumbList** `function BreadcrumbList({ className, ...props }: React.ComponentProps<"ol">)`<br>[paper-fold/components/ui/breadcrumb.tsx:11](../../paper-fold/components/ui/breadcrumb.tsx#L11) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **BreadcrumbItem** `function BreadcrumbItem({ className, ...props }: React.ComponentProps<"li">)`<br>[paper-fold/components/ui/breadcrumb.tsx:24](../../paper-fold/components/ui/breadcrumb.tsx#L24) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **BreadcrumbLink** `function BreadcrumbLink({ asChild, className, ...props }: React.ComponentProps<"a"> & { asChild?: boolean })`<br>[paper-fold/components/ui/breadcrumb.tsx:34](../../paper-fold/components/ui/breadcrumb.tsx#L34) | 호출 대상: `cn`<br>분기 조건: `asChild`<br>반환: `JSX 화면/컴포넌트` |
| **BreadcrumbPage** `function BreadcrumbPage({ className, ...props }: React.ComponentProps<"span">)`<br>[paper-fold/components/ui/breadcrumb.tsx:52](../../paper-fold/components/ui/breadcrumb.tsx#L52) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **BreadcrumbSeparator** `function BreadcrumbSeparator({ children, className, ...props }: React.ComponentProps<"li">)`<br>[paper-fold/components/ui/breadcrumb.tsx:65](../../paper-fold/components/ui/breadcrumb.tsx#L65) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **BreadcrumbEllipsis** `function BreadcrumbEllipsis({ className, ...props }: React.ComponentProps<"span">)`<br>[paper-fold/components/ui/breadcrumb.tsx:83](../../paper-fold/components/ui/breadcrumb.tsx#L83) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### bubble.tsx

소스: [paper-fold/components/ui/bubble.tsx](../../paper-fold/components/ui/bubble.tsx)

bubble UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { BubbleGroup, Bubble, BubbleContent, BubbleReactions }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **BubbleGroup** `function BubbleGroup({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/bubble.tsx:7](../../paper-fold/components/ui/bubble.tsx#L7) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **Bubble** `function Bubble({ variant = "default", align = "start", className, ...props }: React.ComponentProps<"div"> & VariantProps<typeof bubbleVariants> & { align?: "start" \| "end" })`<br>[paper-fold/components/ui/bubble.tsx:44](../../paper-fold/components/ui/bubble.tsx#L44) | 호출 대상: `cn`, `bubbleVariants`<br>반환: `JSX 화면/컴포넌트` |
| **BubbleContent** `function BubbleContent({ asChild = false, className, ...props }: React.ComponentProps<"div"> & { asChild?: boolean })`<br>[paper-fold/components/ui/bubble.tsx:64](../../paper-fold/components/ui/bubble.tsx#L64) | 호출 대상: `cn`<br>분기 조건: `asChild`<br>반환: `JSX 화면/컴포넌트` |
| **BubbleReactions** `function BubbleReactions({ side = "bottom", align = "end", className, ...props }: React.ComponentProps<"div"> & { align?: "start" \| "end" side?: "top" \| "bottom" })`<br>[paper-fold/components/ui/bubble.tsx:105](../../paper-fold/components/ui/bubble.tsx#L105) | 호출 대상: `cn`, `bubbleReactionsVariants`<br>반환: `JSX 화면/컴포넌트` |

### button-group.tsx

소스: [paper-fold/components/ui/button-group.tsx](../../paper-fold/components/ui/button-group.tsx)

button-group UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { ButtonGroup, ButtonGroupSeparator, ButtonGroupText, buttonGroupVariants, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **ButtonGroup** `function ButtonGroup({ className, orientation, ...props }: React.ComponentProps<"div"> & VariantProps<typeof buttonGroupVariants>)`<br>[paper-fold/components/ui/button-group.tsx:24](../../paper-fold/components/ui/button-group.tsx#L24) | 호출 대상: `cn`, `buttonGroupVariants`<br>반환: `JSX 화면/컴포넌트` |
| **ButtonGroupText** `function ButtonGroupText({ className, asChild = false, ...props }: React.ComponentProps<"div"> & { asChild?: boolean })`<br>[paper-fold/components/ui/button-group.tsx:40](../../paper-fold/components/ui/button-group.tsx#L40) | 호출 대상: `cn`<br>분기 조건: `asChild`<br>반환: `JSX 화면/컴포넌트` |
| **ButtonGroupSeparator** `function ButtonGroupSeparator({ className, orientation = "vertical", ...props }: React.ComponentProps<typeof Separator>)`<br>[paper-fold/components/ui/button-group.tsx:60](../../paper-fold/components/ui/button-group.tsx#L60) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### button.tsx

소스: [paper-fold/components/ui/button.tsx](../../paper-fold/components/ui/button.tsx)

button UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Button, buttonVariants }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Button** `function Button({ className, variant = "default", size = "default", asChild = false, ...props }: React.ComponentProps<"button"> & VariantProps<typeof buttonVariants> & { asChild?: boolean })`<br>[paper-fold/components/ui/button.tsx:41](../../paper-fold/components/ui/button.tsx#L41) | 호출 대상: `cn`, `buttonVariants`<br>분기 조건: `asChild`<br>반환: `JSX 화면/컴포넌트` |

### calendar.tsx

소스: [paper-fold/components/ui/calendar.tsx](../../paper-fold/components/ui/calendar.tsx)

calendar UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Calendar, CalendarDayButton }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Calendar** `function Calendar({ className, classNames, showOutsideDays = true, captionLayout = "label", buttonVariant = "ghost", formatters, components, ...props }: React.ComponentProps<typeof DayPicker> & { buttonVariant?: React.ComponentProps<typeof Button>["variant"] })`<br>[paper-fold/components/ui/calendar.tsx:18](../../paper-fold/components/ui/calendar.tsx#L18) | 호출 대상: `getDefaultClassNames`, `cn`, `buttonVariants`<br>분기 조건: `captionLayout === "label"`; `props.showWeekNumber`<br>반환: `JSX 화면/컴포넌트` |
| **formatMonthDropdown** `(date) =>`<br>[paper-fold/components/ui/calendar.tsx:43](../../paper-fold/components/ui/calendar.tsx#L43) | 호출 대상: `date.toLocaleString`<br>반환: `date.toLocaleString("default", { month: "short" })` |
| **Root** `({ className, rootRef, ...props }) =>`<br>[paper-fold/components/ui/calendar.tsx:135](../../paper-fold/components/ui/calendar.tsx#L135) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **Chevron** `({ className, orientation, ...props }) =>`<br>[paper-fold/components/ui/calendar.tsx:145](../../paper-fold/components/ui/calendar.tsx#L145) | 호출 대상: `cn`<br>분기 조건: `orientation === "left"`; `orientation === "right"`<br>반환: `JSX 화면/컴포넌트` |
| **WeekNumber** `({ children, ...props }) =>`<br>[paper-fold/components/ui/calendar.tsx:166](../../paper-fold/components/ui/calendar.tsx#L166) | 반환: `JSX 화면/컴포넌트` |
| **CalendarDayButton** `function CalendarDayButton({ className, day, modifiers, ...props }: React.ComponentProps<typeof DayButton>)`<br>[paper-fold/components/ui/calendar.tsx:182](../../paper-fold/components/ui/calendar.tsx#L182) | 호출 대상: `getDefaultClassNames`, `React.useRef`, `React.useEffect`, `day.date.toLocaleDateString`, `cn`<br>반환: `JSX 화면/컴포넌트` |
| **callback@191:19** `() =>`<br>[paper-fold/components/ui/calendar.tsx:191](../../paper-fold/components/ui/calendar.tsx#L191) | 호출 대상: `ref.current?.focus`<br>분기 조건: `modifiers.focused` |

### card.tsx

소스: [paper-fold/components/ui/card.tsx](../../paper-fold/components/ui/card.tsx)

card UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Card, CardHeader, CardFooter, CardTitle, CardAction, CardDescription, CardContent, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Card** `function Card({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/card.tsx:5](../../paper-fold/components/ui/card.tsx#L5) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **CardHeader** `function CardHeader({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/card.tsx:18](../../paper-fold/components/ui/card.tsx#L18) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **CardTitle** `function CardTitle({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/card.tsx:31](../../paper-fold/components/ui/card.tsx#L31) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **CardDescription** `function CardDescription({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/card.tsx:41](../../paper-fold/components/ui/card.tsx#L41) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **CardAction** `function CardAction({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/card.tsx:51](../../paper-fold/components/ui/card.tsx#L51) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **CardContent** `function CardContent({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/card.tsx:64](../../paper-fold/components/ui/card.tsx#L64) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **CardFooter** `function CardFooter({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/card.tsx:74](../../paper-fold/components/ui/card.tsx#L74) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### carousel.tsx

소스: [paper-fold/components/ui/carousel.tsx](../../paper-fold/components/ui/carousel.tsx)

carousel UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

<details><summary>타입·인터페이스·enum</summary>

- `type CarouselApi = UseEmblaCarouselType[1]`
- `type UseCarouselParameters = Parameters<typeof useEmblaCarousel>`
- `type CarouselOptions = UseCarouselParameters[0]`
- `type CarouselPlugin = UseCarouselParameters[1]`
- `type CarouselProps = { opts?: CarouselOptions plugins?: CarouselPlugin orientation?: "horizontal" \| "vertical" setApi?: (api: CarouselApi) => void }`
- `type CarouselContextProps = { carouselRef: ReturnType<typeof useEmblaCarousel>[0] api: ReturnType<typeof useEmblaCarousel>[1] scrollPrev: () => void scrollNext: () => void canScrollPrev: boolean canScrollNext: boolean } & CarouselProps`

</details>

재노출: `export { type CarouselApi, Carousel, CarouselContent, CarouselItem, CarouselPrevious, CarouselNext, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **useCarousel** `function useCarousel()`<br>[paper-fold/components/ui/carousel.tsx:35](../../paper-fold/components/ui/carousel.tsx#L35) | 호출 대상: `React.useContext`<br>분기 조건: `!context`<br>예외: `new Error("useCarousel must be used within a <Carousel />")`<br>반환: `context` |
| **Carousel** `function Carousel({ orientation = "horizontal", opts, setApi, plugins, className, children, ...props }: React.ComponentProps<"div"> & CarouselProps)`<br>[paper-fold/components/ui/carousel.tsx:45](../../paper-fold/components/ui/carousel.tsx#L45) | 호출 대상: `useEmblaCarousel`, `React.useState`, `React.useCallback`, `React.useEffect`, `cn`<br>분기 조건: `orientation === "horizontal"`; `opts?.axis === "y"`<br>반환: `JSX 화면/컴포넌트` |
| **callback@64:38** `(api: CarouselApi) =>`<br>[paper-fold/components/ui/carousel.tsx:64](../../paper-fold/components/ui/carousel.tsx#L64) | 호출 대상: `setCanScrollPrev`, `api.canScrollPrev`, `setCanScrollNext`, `api.canScrollNext`<br>분기 조건: `!api` |
| **callback@70:40** `() =>`<br>[paper-fold/components/ui/carousel.tsx:70](../../paper-fold/components/ui/carousel.tsx#L70) | 호출 대상: `api?.scrollPrev` |
| **callback@74:40** `() =>`<br>[paper-fold/components/ui/carousel.tsx:74](../../paper-fold/components/ui/carousel.tsx#L74) | 호출 대상: `api?.scrollNext` |
| **callback@79:5** `(event: React.KeyboardEvent<HTMLDivElement>) =>`<br>[paper-fold/components/ui/carousel.tsx:79](../../paper-fold/components/ui/carousel.tsx#L79) | 호출 대상: `event.preventDefault`, `scrollPrev`, `scrollNext`<br>분기 조건: `event.key === "ArrowLeft"`; `event.key === "ArrowRight"` |
| **callback@91:19** `() =>`<br>[paper-fold/components/ui/carousel.tsx:91](../../paper-fold/components/ui/carousel.tsx#L91) | 호출 대상: `setApi`<br>분기 조건: `!api \|\| !setApi` |
| **callback@96:19** `() =>`<br>[paper-fold/components/ui/carousel.tsx:96](../../paper-fold/components/ui/carousel.tsx#L96) | 호출 대상: `onSelect`, `api.on`<br>분기 조건: `!api`<br>반환: `() => { api?.off("select", onSelect) }` |
| **callback@102:12** `() =>`<br>[paper-fold/components/ui/carousel.tsx:102](../../paper-fold/components/ui/carousel.tsx#L102) | 호출 대상: `api?.off` |
| **CarouselContent** `function CarouselContent({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/carousel.tsx:135](../../paper-fold/components/ui/carousel.tsx#L135) | 호출 대상: `useCarousel`, `cn`<br>분기 조건: `orientation === "horizontal"`<br>반환: `JSX 화면/컴포넌트` |
| **CarouselItem** `function CarouselItem({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/carousel.tsx:156](../../paper-fold/components/ui/carousel.tsx#L156) | 호출 대상: `useCarousel`, `cn`<br>분기 조건: `orientation === "horizontal"`<br>반환: `JSX 화면/컴포넌트` |
| **CarouselPrevious** `function CarouselPrevious({ className, variant = "outline", size = "icon", ...props }: React.ComponentProps<typeof Button>)`<br>[paper-fold/components/ui/carousel.tsx:174](../../paper-fold/components/ui/carousel.tsx#L174) | 호출 대상: `useCarousel`, `cn`<br>분기 조건: `orientation === "horizontal"`<br>반환: `JSX 화면/컴포넌트` |
| **CarouselNext** `function CarouselNext({ className, variant = "outline", size = "icon", ...props }: React.ComponentProps<typeof Button>)`<br>[paper-fold/components/ui/carousel.tsx:204](../../paper-fold/components/ui/carousel.tsx#L204) | 호출 대상: `useCarousel`, `cn`<br>분기 조건: `orientation === "horizontal"`<br>반환: `JSX 화면/컴포넌트` |

### chart.tsx

소스: [paper-fold/components/ui/chart.tsx](../../paper-fold/components/ui/chart.tsx)

chart UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

<details><summary>타입·인터페이스·enum</summary>

- `type TooltipNameType = number \| string`
- `export type ChartConfig = Record< string, { label?: React.ReactNode icon?: React.ComponentType } & ( \| { color?: string; theme?: never } \| { color?: never; theme: Record<keyof typeof THEMES, string> } ) >`
- `type ChartContextProps = { config: ChartConfig }`

</details>

재노출: `export { ChartContainer, ChartTooltip, ChartTooltipContent, ChartLegend, ChartLegendContent, ChartStyle, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **useChart** `function useChart()`<br>[paper-fold/components/ui/chart.tsx:34](../../paper-fold/components/ui/chart.tsx#L34) | 호출 대상: `React.useContext`<br>분기 조건: `!context`<br>예외: `new Error("useChart must be used within a <ChartContainer />")`<br>반환: `context` |
| **ChartContainer** `function ChartContainer({ id, className, children, config, initialDimension = INITIAL_DIMENSION, ...props }: React.ComponentProps<"div"> & { config: ChartConfig children: React.ComponentProps< typeof RechartsPrimitive.ResponsiveContainer >["children"] initialDimension?: { width: number height: number } })`<br>[paper-fold/components/ui/chart.tsx:44](../../paper-fold/components/ui/chart.tsx#L44) | 호출 대상: `React.useId`, `uniqueId.replace`, `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ChartStyle** `({ id, config }: { id: string; config: ChartConfig }) =>`<br>[paper-fold/components/ui/chart.tsx:86](../../paper-fold/components/ui/chart.tsx#L86) | 호출 대상: `Object.entries(config).filter`, `Object.entries`, `Object.entries(THEMES) .map(([theme, media]) => { const rule = ˋ [data-chart=${id}] { ${colorConfig .map(([key, itemConfig]) => { const color = itemConfig.theme?.[theme as keyof typeof itemConfig.theme] ?? itemConfig.color return color ? ˋ --color-${key}: ${color};ˋ : null }) .join("\n")} } ˋ return media ? ˋ@media ${media} {\n${rule}}\nˋ : rule }) .join`, `Object.entries(THEMES) .map`<br>분기 조건: `!colorConfig.length`<br>반환: `null`; `JSX 화면/컴포넌트` |
| **callback@88:5** `([, config]) =>`<br>[paper-fold/components/ui/chart.tsx:88](../../paper-fold/components/ui/chart.tsx#L88) | 반환: `config.theme ?? config.color` |
| **callback@99:16** `([theme, media]) =>`<br>[paper-fold/components/ui/chart.tsx:99](../../paper-fold/components/ui/chart.tsx#L99) | 호출 대상: `colorConfig .map(([key, itemConfig]) => { const color = itemConfig.theme?.[theme as keyof typeof itemConfig.theme] ?? itemConfig.color return color ? ˋ --color-${key}: ${color};ˋ : null }) .join`, `colorConfig .map`<br>분기 조건: `media`<br>반환: `media ? ˋ@media ${media} {\n${rule}}\nˋ : rule` |
| **callback@103:8** `([key, itemConfig]) =>`<br>[paper-fold/components/ui/chart.tsx:103](../../paper-fold/components/ui/chart.tsx#L103) | 분기 조건: `color`<br>반환: `color ? ˋ --color-${key}: ${color};ˋ : null` |
| **ChartTooltipContent** `function ChartTooltipContent({ active, payload, className, indicator = "dot", hideLabel = false, hideIndicator = false, label, labelFormatter, labelClassName, formatter, color, nameKey, labelKey, }: React.ComponentProps<typeof RechartsPrimitive.Tooltip> & React.ComponentProps<"div"> & { hideLabel?: boolean hideIndicator?: boolean indicator?: "line" \| "dot…`<br>[paper-fold/components/ui/chart.tsx:122](../../paper-fold/components/ui/chart.tsx#L122) | 호출 대상: `useChart`, `React.useMemo`, `cn`, `payload .filter((item) => item.type !== "none") .map`, `payload .filter`<br>분기 조건: `!active \|\| !payload?.length`; `!nestLabel`<br>반환: `null`; `JSX 화면/컴포넌트` |
| **callback@152:38** `() =>`<br>[paper-fold/components/ui/chart.tsx:152](../../paper-fold/components/ui/chart.tsx#L152) | 호출 대상: `getPayloadConfigFromPayload`, `cn`, `labelFormatter`<br>분기 조건: `hideLabel \|\| !payload?.length`; `!labelKey && typeof label === "string"`; `labelFormatter`; `!value`<br>반환: `null`; `JSX 화면/컴포넌트` |
| **callback@204:19** `(item) =>`<br>[paper-fold/components/ui/chart.tsx:204](../../paper-fold/components/ui/chart.tsx#L204) | 반환: `item.type !== "none"` |
| **callback@205:16** `(item, index) =>`<br>[paper-fold/components/ui/chart.tsx:205](../../paper-fold/components/ui/chart.tsx#L205) | 호출 대상: `getPayloadConfigFromPayload`, `cn`, `formatter`, `item.value.toLocaleString`, `String`<br>분기 조건: `formatter && item?.value !== undefined && item.name`; `itemConfig?.icon`; `nestLabel`; `typeof item.value === "number"`<br>반환: `JSX 화면/컴포넌트` |
| **ChartLegendContent** `function ChartLegendContent({ className, hideIcon = false, payload, verticalAlign = "bottom", nameKey, }: React.ComponentProps<"div"> & { hideIcon?: boolean nameKey?: string } & RechartsPrimitive.DefaultLegendContentProps)`<br>[paper-fold/components/ui/chart.tsx:278](../../paper-fold/components/ui/chart.tsx#L278) | 호출 대상: `useChart`, `cn`, `payload .filter((item) => item.type !== "none") .map`, `payload .filter`<br>분기 조건: `!payload?.length`; `verticalAlign === "top"`<br>반환: `null`; `JSX 화면/컴포넌트` |
| **callback@303:17** `(item) =>`<br>[paper-fold/components/ui/chart.tsx:303](../../paper-fold/components/ui/chart.tsx#L303) | 반환: `item.type !== "none"` |
| **callback@304:14** `(item, index) =>`<br>[paper-fold/components/ui/chart.tsx:304](../../paper-fold/components/ui/chart.tsx#L304) | 호출 대상: `getPayloadConfigFromPayload`, `cn`<br>분기 조건: `itemConfig?.icon && !hideIcon`<br>반환: `JSX 화면/컴포넌트` |
| **getPayloadConfigFromPayload** `function getPayloadConfigFromPayload( config: ChartConfig, payload: unknown, key: string )`<br>[paper-fold/components/ui/chart.tsx:334](../../paper-fold/components/ui/chart.tsx#L334) | 분기 조건: `typeof payload !== "object" \|\| payload === null`; `"payload" in payload && typeof payload.payload === "object" && payload.payload !== null`; `key in payload && typeof payload[key as keyof typeof payload] === "string"`; `payloadPayload && key in payloadPayload && typeof payloadPayload[key as keyof typeof payloadPayload] === "string"`; `configLabelKey in config`<br>값 변경: `configLabelKey = payload[key as keyof typeof payload] as string`; `configLabelKey = payloadPayload[ key as keyof typeof payloadPayload ] as string`<br>반환: `undefined`; `configLabelKey in config ? config[configLabelKey] : config[key]` |

### checkbox.tsx

소스: [paper-fold/components/ui/checkbox.tsx](../../paper-fold/components/ui/checkbox.tsx)

checkbox UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Checkbox }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Checkbox** `function Checkbox({ className, ...props }: React.ComponentProps<typeof CheckboxPrimitive.Root>)`<br>[paper-fold/components/ui/checkbox.tsx:9](../../paper-fold/components/ui/checkbox.tsx#L9) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### collapsible.tsx

소스: [paper-fold/components/ui/collapsible.tsx](../../paper-fold/components/ui/collapsible.tsx)

collapsible UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Collapsible, CollapsibleTrigger, CollapsibleContent }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Collapsible** `function Collapsible({ ...props }: React.ComponentProps<typeof CollapsiblePrimitive.Root>)`<br>[paper-fold/components/ui/collapsible.tsx:5](../../paper-fold/components/ui/collapsible.tsx#L5) | 반환: `JSX 화면/컴포넌트` |
| **CollapsibleTrigger** `function CollapsibleTrigger({ ...props }: React.ComponentProps<typeof CollapsiblePrimitive.CollapsibleTrigger>)`<br>[paper-fold/components/ui/collapsible.tsx:11](../../paper-fold/components/ui/collapsible.tsx#L11) | 반환: `JSX 화면/컴포넌트` |
| **CollapsibleContent** `function CollapsibleContent({ ...props }: React.ComponentProps<typeof CollapsiblePrimitive.CollapsibleContent>)`<br>[paper-fold/components/ui/collapsible.tsx:22](../../paper-fold/components/ui/collapsible.tsx#L22) | 반환: `JSX 화면/컴포넌트` |

### combobox.tsx

소스: [paper-fold/components/ui/combobox.tsx](../../paper-fold/components/ui/combobox.tsx)

combobox UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Combobox, ComboboxInput, ComboboxContent, ComboboxList, ComboboxItem, ComboboxGroup, ComboboxLabel, ComboboxCollection, ComboboxEmpty, ComboboxSeparator, ComboboxChips, ComboboxChip, ComboboxChipsInput, ComboboxTrigger, ComboboxValue, useComboboxAnchor, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **ComboboxValue** `function ComboboxValue({ ...props }: ComboboxPrimitive.Value.Props)`<br>[paper-fold/components/ui/combobox.tsx:18](../../paper-fold/components/ui/combobox.tsx#L18) | 반환: `JSX 화면/컴포넌트` |
| **ComboboxTrigger** `function ComboboxTrigger({ className, children, ...props }: ComboboxPrimitive.Trigger.Props)`<br>[paper-fold/components/ui/combobox.tsx:22](../../paper-fold/components/ui/combobox.tsx#L22) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ComboboxClear** `function ComboboxClear({ className, ...props }: ComboboxPrimitive.Clear.Props)`<br>[paper-fold/components/ui/combobox.tsx:42](../../paper-fold/components/ui/combobox.tsx#L42) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ComboboxInput** `function ComboboxInput({ className, children, disabled = false, showTrigger = true, showClear = false, ...props }: ComboboxPrimitive.Input.Props & { showTrigger?: boolean showClear?: boolean })`<br>[paper-fold/components/ui/combobox.tsx:55](../../paper-fold/components/ui/combobox.tsx#L55) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ComboboxContent** `function ComboboxContent({ className, side = "bottom", sideOffset = 6, align = "start", alignOffset = 0, anchor, ...props }: ComboboxPrimitive.Popup.Props & Pick< ComboboxPrimitive.Positioner.Props, "side" \| "align" \| "sideOffset" \| "alignOffset" \| "anchor" >)`<br>[paper-fold/components/ui/combobox.tsx:92](../../paper-fold/components/ui/combobox.tsx#L92) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ComboboxList** `function ComboboxList({ className, ...props }: ComboboxPrimitive.List.Props)`<br>[paper-fold/components/ui/combobox.tsx:129](../../paper-fold/components/ui/combobox.tsx#L129) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ComboboxItem** `function ComboboxItem({ className, children, ...props }: ComboboxPrimitive.Item.Props)`<br>[paper-fold/components/ui/combobox.tsx:142](../../paper-fold/components/ui/combobox.tsx#L142) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ComboboxGroup** `function ComboboxGroup({ className, ...props }: ComboboxPrimitive.Group.Props)`<br>[paper-fold/components/ui/combobox.tsx:169](../../paper-fold/components/ui/combobox.tsx#L169) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ComboboxLabel** `function ComboboxLabel({ className, ...props }: ComboboxPrimitive.GroupLabel.Props)`<br>[paper-fold/components/ui/combobox.tsx:179](../../paper-fold/components/ui/combobox.tsx#L179) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ComboboxCollection** `function ComboboxCollection({ ...props }: ComboboxPrimitive.Collection.Props)`<br>[paper-fold/components/ui/combobox.tsx:195](../../paper-fold/components/ui/combobox.tsx#L195) | 반환: `JSX 화면/컴포넌트` |
| **ComboboxEmpty** `function ComboboxEmpty({ className, ...props }: ComboboxPrimitive.Empty.Props)`<br>[paper-fold/components/ui/combobox.tsx:201](../../paper-fold/components/ui/combobox.tsx#L201) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ComboboxSeparator** `function ComboboxSeparator({ className, ...props }: ComboboxPrimitive.Separator.Props)`<br>[paper-fold/components/ui/combobox.tsx:214](../../paper-fold/components/ui/combobox.tsx#L214) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ComboboxChips** `function ComboboxChips({ className, ...props }: React.ComponentPropsWithRef<typeof ComboboxPrimitive.Chips> & ComboboxPrimitive.Chips.Props)`<br>[paper-fold/components/ui/combobox.tsx:227](../../paper-fold/components/ui/combobox.tsx#L227) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ComboboxChip** `function ComboboxChip({ className, children, showRemove = true, ...props }: ComboboxPrimitive.Chip.Props & { showRemove?: boolean })`<br>[paper-fold/components/ui/combobox.tsx:244](../../paper-fold/components/ui/combobox.tsx#L244) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ComboboxChipsInput** `function ComboboxChipsInput({ className, children, ...props }: ComboboxPrimitive.Input.Props)`<br>[paper-fold/components/ui/combobox.tsx:275](../../paper-fold/components/ui/combobox.tsx#L275) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **useComboboxAnchor** `function useComboboxAnchor()`<br>[paper-fold/components/ui/combobox.tsx:289](../../paper-fold/components/ui/combobox.tsx#L289) | 호출 대상: `React.useRef`<br>반환: `React.useRef<HTMLDivElement \| null>(null)` |

### command.tsx

소스: [paper-fold/components/ui/command.tsx](../../paper-fold/components/ui/command.tsx)

command UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Command, CommandDialog, CommandInput, CommandList, CommandEmpty, CommandGroup, CommandItem, CommandShortcut, CommandSeparator, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Command** `function Command({ className, ...props }: React.ComponentProps<typeof CommandPrimitive>)`<br>[paper-fold/components/ui/command.tsx:16](../../paper-fold/components/ui/command.tsx#L16) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **CommandDialog** `function CommandDialog({ title = "Command Palette", description = "Search for a command to run...", children, className, showCloseButton = true, ...props }: React.ComponentProps<typeof Dialog> & { title?: string description?: string className?: string showCloseButton?: boolean })`<br>[paper-fold/components/ui/command.tsx:32](../../paper-fold/components/ui/command.tsx#L32) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **CommandInput** `function CommandInput({ className, ...props }: React.ComponentProps<typeof CommandPrimitive.Input>)`<br>[paper-fold/components/ui/command.tsx:63](../../paper-fold/components/ui/command.tsx#L63) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **CommandList** `function CommandList({ className, ...props }: React.ComponentProps<typeof CommandPrimitive.List>)`<br>[paper-fold/components/ui/command.tsx:85](../../paper-fold/components/ui/command.tsx#L85) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **CommandEmpty** `function CommandEmpty({ ...props }: React.ComponentProps<typeof CommandPrimitive.Empty>)`<br>[paper-fold/components/ui/command.tsx:101](../../paper-fold/components/ui/command.tsx#L101) | 반환: `JSX 화면/컴포넌트` |
| **CommandGroup** `function CommandGroup({ className, ...props }: React.ComponentProps<typeof CommandPrimitive.Group>)`<br>[paper-fold/components/ui/command.tsx:113](../../paper-fold/components/ui/command.tsx#L113) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **CommandSeparator** `function CommandSeparator({ className, ...props }: React.ComponentProps<typeof CommandPrimitive.Separator>)`<br>[paper-fold/components/ui/command.tsx:129](../../paper-fold/components/ui/command.tsx#L129) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **CommandItem** `function CommandItem({ className, ...props }: React.ComponentProps<typeof CommandPrimitive.Item>)`<br>[paper-fold/components/ui/command.tsx:142](../../paper-fold/components/ui/command.tsx#L142) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **CommandShortcut** `function CommandShortcut({ className, ...props }: React.ComponentProps<"span">)`<br>[paper-fold/components/ui/command.tsx:158](../../paper-fold/components/ui/command.tsx#L158) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### context-menu.tsx

소스: [paper-fold/components/ui/context-menu.tsx](../../paper-fold/components/ui/context-menu.tsx)

context-menu UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { ContextMenu, ContextMenuTrigger, ContextMenuContent, ContextMenuItem, ContextMenuCheckboxItem, ContextMenuRadioItem, ContextMenuLabel, ContextMenuSeparator, ContextMenuShortcut, ContextMenuGroup, ContextMenuPortal, ContextMenuSub, ContextMenuSubContent, ContextMenuSubTrigger, ContextMenuRadioGroup, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **ContextMenu** `function ContextMenu({ ...props }: React.ComponentProps<typeof ContextMenuPrimitive.Root>)`<br>[paper-fold/components/ui/context-menu.tsx:9](../../paper-fold/components/ui/context-menu.tsx#L9) | 반환: `JSX 화면/컴포넌트` |
| **ContextMenuTrigger** `function ContextMenuTrigger({ ...props }: React.ComponentProps<typeof ContextMenuPrimitive.Trigger>)`<br>[paper-fold/components/ui/context-menu.tsx:15](../../paper-fold/components/ui/context-menu.tsx#L15) | 반환: `JSX 화면/컴포넌트` |
| **ContextMenuGroup** `function ContextMenuGroup({ ...props }: React.ComponentProps<typeof ContextMenuPrimitive.Group>)`<br>[paper-fold/components/ui/context-menu.tsx:23](../../paper-fold/components/ui/context-menu.tsx#L23) | 반환: `JSX 화면/컴포넌트` |
| **ContextMenuPortal** `function ContextMenuPortal({ ...props }: React.ComponentProps<typeof ContextMenuPrimitive.Portal>)`<br>[paper-fold/components/ui/context-menu.tsx:31](../../paper-fold/components/ui/context-menu.tsx#L31) | 반환: `JSX 화면/컴포넌트` |
| **ContextMenuSub** `function ContextMenuSub({ ...props }: React.ComponentProps<typeof ContextMenuPrimitive.Sub>)`<br>[paper-fold/components/ui/context-menu.tsx:39](../../paper-fold/components/ui/context-menu.tsx#L39) | 반환: `JSX 화면/컴포넌트` |
| **ContextMenuRadioGroup** `function ContextMenuRadioGroup({ ...props }: React.ComponentProps<typeof ContextMenuPrimitive.RadioGroup>)`<br>[paper-fold/components/ui/context-menu.tsx:45](../../paper-fold/components/ui/context-menu.tsx#L45) | 반환: `JSX 화면/컴포넌트` |
| **ContextMenuSubTrigger** `function ContextMenuSubTrigger({ className, inset, children, ...props }: React.ComponentProps<typeof ContextMenuPrimitive.SubTrigger> & { inset?: boolean })`<br>[paper-fold/components/ui/context-menu.tsx:56](../../paper-fold/components/ui/context-menu.tsx#L56) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ContextMenuSubContent** `function ContextMenuSubContent({ className, ...props }: React.ComponentProps<typeof ContextMenuPrimitive.SubContent>)`<br>[paper-fold/components/ui/context-menu.tsx:80](../../paper-fold/components/ui/context-menu.tsx#L80) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ContextMenuContent** `function ContextMenuContent({ className, ...props }: React.ComponentProps<typeof ContextMenuPrimitive.Content>)`<br>[paper-fold/components/ui/context-menu.tsx:96](../../paper-fold/components/ui/context-menu.tsx#L96) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ContextMenuItem** `function ContextMenuItem({ className, inset, variant = "default", ...props }: React.ComponentProps<typeof ContextMenuPrimitive.Item> & { inset?: boolean variant?: "default" \| "destructive" })`<br>[paper-fold/components/ui/context-menu.tsx:114](../../paper-fold/components/ui/context-menu.tsx#L114) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ContextMenuCheckboxItem** `function ContextMenuCheckboxItem({ className, children, checked, ...props }: React.ComponentProps<typeof ContextMenuPrimitive.CheckboxItem>)`<br>[paper-fold/components/ui/context-menu.tsx:137](../../paper-fold/components/ui/context-menu.tsx#L137) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ContextMenuRadioItem** `function ContextMenuRadioItem({ className, children, ...props }: React.ComponentProps<typeof ContextMenuPrimitive.RadioItem>)`<br>[paper-fold/components/ui/context-menu.tsx:163](../../paper-fold/components/ui/context-menu.tsx#L163) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ContextMenuLabel** `function ContextMenuLabel({ className, inset, ...props }: React.ComponentProps<typeof ContextMenuPrimitive.Label> & { inset?: boolean })`<br>[paper-fold/components/ui/context-menu.tsx:187](../../paper-fold/components/ui/context-menu.tsx#L187) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ContextMenuSeparator** `function ContextMenuSeparator({ className, ...props }: React.ComponentProps<typeof ContextMenuPrimitive.Separator>)`<br>[paper-fold/components/ui/context-menu.tsx:207](../../paper-fold/components/ui/context-menu.tsx#L207) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ContextMenuShortcut** `function ContextMenuShortcut({ className, ...props }: React.ComponentProps<"span">)`<br>[paper-fold/components/ui/context-menu.tsx:220](../../paper-fold/components/ui/context-menu.tsx#L220) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### dialog.tsx

소스: [paper-fold/components/ui/dialog.tsx](../../paper-fold/components/ui/dialog.tsx)

dialog UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Dialog, DialogClose, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogOverlay, DialogPortal, DialogTitle, DialogTrigger, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Dialog** `function Dialog({ ...props }: React.ComponentProps<typeof DialogPrimitive.Root>)`<br>[paper-fold/components/ui/dialog.tsx:10](../../paper-fold/components/ui/dialog.tsx#L10) | 반환: `JSX 화면/컴포넌트` |
| **DialogTrigger** `function DialogTrigger({ ...props }: React.ComponentProps<typeof DialogPrimitive.Trigger>)`<br>[paper-fold/components/ui/dialog.tsx:16](../../paper-fold/components/ui/dialog.tsx#L16) | 반환: `JSX 화면/컴포넌트` |
| **DialogPortal** `function DialogPortal({ ...props }: React.ComponentProps<typeof DialogPrimitive.Portal>)`<br>[paper-fold/components/ui/dialog.tsx:22](../../paper-fold/components/ui/dialog.tsx#L22) | 반환: `JSX 화면/컴포넌트` |
| **DialogClose** `function DialogClose({ ...props }: React.ComponentProps<typeof DialogPrimitive.Close>)`<br>[paper-fold/components/ui/dialog.tsx:28](../../paper-fold/components/ui/dialog.tsx#L28) | 반환: `JSX 화면/컴포넌트` |
| **DialogOverlay** `function DialogOverlay({ className, ...props }: React.ComponentProps<typeof DialogPrimitive.Overlay>)`<br>[paper-fold/components/ui/dialog.tsx:34](../../paper-fold/components/ui/dialog.tsx#L34) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **DialogContent** `function DialogContent({ className, children, showCloseButton = true, ...props }: React.ComponentProps<typeof DialogPrimitive.Content> & { showCloseButton?: boolean })`<br>[paper-fold/components/ui/dialog.tsx:50](../../paper-fold/components/ui/dialog.tsx#L50) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **DialogHeader** `function DialogHeader({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/dialog.tsx:84](../../paper-fold/components/ui/dialog.tsx#L84) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **DialogFooter** `function DialogFooter({ className, showCloseButton = false, children, ...props }: React.ComponentProps<"div"> & { showCloseButton?: boolean })`<br>[paper-fold/components/ui/dialog.tsx:94](../../paper-fold/components/ui/dialog.tsx#L94) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **DialogTitle** `function DialogTitle({ className, ...props }: React.ComponentProps<typeof DialogPrimitive.Title>)`<br>[paper-fold/components/ui/dialog.tsx:121](../../paper-fold/components/ui/dialog.tsx#L121) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **DialogDescription** `function DialogDescription({ className, ...props }: React.ComponentProps<typeof DialogPrimitive.Description>)`<br>[paper-fold/components/ui/dialog.tsx:134](../../paper-fold/components/ui/dialog.tsx#L134) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### direction.tsx

소스: [paper-fold/components/ui/direction.tsx](../../paper-fold/components/ui/direction.tsx)

direction UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { DirectionProvider, useDirection }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **DirectionProvider** `function DirectionProvider({ dir, direction, children, }: React.ComponentProps<typeof Direction.DirectionProvider> & { direction?: React.ComponentProps<typeof Direction.DirectionProvider>["dir"] })`<br>[paper-fold/components/ui/direction.tsx:6](../../paper-fold/components/ui/direction.tsx#L6) | 반환: `JSX 화면/컴포넌트` |

### drawer.tsx

소스: [paper-fold/components/ui/drawer.tsx](../../paper-fold/components/ui/drawer.tsx)

drawer UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Drawer, DrawerPortal, DrawerOverlay, DrawerTrigger, DrawerClose, DrawerContent, DrawerHeader, DrawerFooter, DrawerTitle, DrawerDescription, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Drawer** `function Drawer({ ...props }: React.ComponentProps<typeof DrawerPrimitive.Root>)`<br>[paper-fold/components/ui/drawer.tsx:8](../../paper-fold/components/ui/drawer.tsx#L8) | 반환: `JSX 화면/컴포넌트` |
| **DrawerTrigger** `function DrawerTrigger({ ...props }: React.ComponentProps<typeof DrawerPrimitive.Trigger>)`<br>[paper-fold/components/ui/drawer.tsx:14](../../paper-fold/components/ui/drawer.tsx#L14) | 반환: `JSX 화면/컴포넌트` |
| **DrawerPortal** `function DrawerPortal({ ...props }: React.ComponentProps<typeof DrawerPrimitive.Portal>)`<br>[paper-fold/components/ui/drawer.tsx:20](../../paper-fold/components/ui/drawer.tsx#L20) | 반환: `JSX 화면/컴포넌트` |
| **DrawerClose** `function DrawerClose({ ...props }: React.ComponentProps<typeof DrawerPrimitive.Close>)`<br>[paper-fold/components/ui/drawer.tsx:26](../../paper-fold/components/ui/drawer.tsx#L26) | 반환: `JSX 화면/컴포넌트` |
| **DrawerOverlay** `function DrawerOverlay({ className, ...props }: React.ComponentProps<typeof DrawerPrimitive.Overlay>)`<br>[paper-fold/components/ui/drawer.tsx:32](../../paper-fold/components/ui/drawer.tsx#L32) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **DrawerContent** `function DrawerContent({ className, children, ...props }: React.ComponentProps<typeof DrawerPrimitive.Content>)`<br>[paper-fold/components/ui/drawer.tsx:48](../../paper-fold/components/ui/drawer.tsx#L48) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **DrawerHeader** `function DrawerHeader({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/drawer.tsx:75](../../paper-fold/components/ui/drawer.tsx#L75) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **DrawerFooter** `function DrawerFooter({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/drawer.tsx:88](../../paper-fold/components/ui/drawer.tsx#L88) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **DrawerTitle** `function DrawerTitle({ className, ...props }: React.ComponentProps<typeof DrawerPrimitive.Title>)`<br>[paper-fold/components/ui/drawer.tsx:98](../../paper-fold/components/ui/drawer.tsx#L98) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **DrawerDescription** `function DrawerDescription({ className, ...props }: React.ComponentProps<typeof DrawerPrimitive.Description>)`<br>[paper-fold/components/ui/drawer.tsx:111](../../paper-fold/components/ui/drawer.tsx#L111) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### dropdown-menu.tsx

소스: [paper-fold/components/ui/dropdown-menu.tsx](../../paper-fold/components/ui/dropdown-menu.tsx)

dropdown-menu UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { DropdownMenu, DropdownMenuPortal, DropdownMenuTrigger, DropdownMenuContent, DropdownMenuGroup, DropdownMenuLabel, DropdownMenuItem, DropdownMenuCheckboxItem, DropdownMenuRadioGroup, DropdownMenuRadioItem, DropdownMenuSeparator, DropdownMenuShortcut, DropdownMenuSub, DropdownMenuSubTrigger, DropdownMenuSubContent, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **DropdownMenu** `function DropdownMenu({ ...props }: React.ComponentProps<typeof DropdownMenuPrimitive.Root>)`<br>[paper-fold/components/ui/dropdown-menu.tsx:9](../../paper-fold/components/ui/dropdown-menu.tsx#L9) | 반환: `JSX 화면/컴포넌트` |
| **DropdownMenuPortal** `function DropdownMenuPortal({ ...props }: React.ComponentProps<typeof DropdownMenuPrimitive.Portal>)`<br>[paper-fold/components/ui/dropdown-menu.tsx:15](../../paper-fold/components/ui/dropdown-menu.tsx#L15) | 반환: `JSX 화면/컴포넌트` |
| **DropdownMenuTrigger** `function DropdownMenuTrigger({ ...props }: React.ComponentProps<typeof DropdownMenuPrimitive.Trigger>)`<br>[paper-fold/components/ui/dropdown-menu.tsx:23](../../paper-fold/components/ui/dropdown-menu.tsx#L23) | 반환: `JSX 화면/컴포넌트` |
| **DropdownMenuContent** `function DropdownMenuContent({ className, sideOffset = 4, ...props }: React.ComponentProps<typeof DropdownMenuPrimitive.Content>)`<br>[paper-fold/components/ui/dropdown-menu.tsx:34](../../paper-fold/components/ui/dropdown-menu.tsx#L34) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **DropdownMenuGroup** `function DropdownMenuGroup({ ...props }: React.ComponentProps<typeof DropdownMenuPrimitive.Group>)`<br>[paper-fold/components/ui/dropdown-menu.tsx:54](../../paper-fold/components/ui/dropdown-menu.tsx#L54) | 반환: `JSX 화면/컴포넌트` |
| **DropdownMenuItem** `function DropdownMenuItem({ className, inset, variant = "default", ...props }: React.ComponentProps<typeof DropdownMenuPrimitive.Item> & { inset?: boolean variant?: "default" \| "destructive" })`<br>[paper-fold/components/ui/dropdown-menu.tsx:62](../../paper-fold/components/ui/dropdown-menu.tsx#L62) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **DropdownMenuCheckboxItem** `function DropdownMenuCheckboxItem({ className, children, checked, ...props }: React.ComponentProps<typeof DropdownMenuPrimitive.CheckboxItem>)`<br>[paper-fold/components/ui/dropdown-menu.tsx:85](../../paper-fold/components/ui/dropdown-menu.tsx#L85) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **DropdownMenuRadioGroup** `function DropdownMenuRadioGroup({ ...props }: React.ComponentProps<typeof DropdownMenuPrimitive.RadioGroup>)`<br>[paper-fold/components/ui/dropdown-menu.tsx:111](../../paper-fold/components/ui/dropdown-menu.tsx#L111) | 반환: `JSX 화면/컴포넌트` |
| **DropdownMenuRadioItem** `function DropdownMenuRadioItem({ className, children, ...props }: React.ComponentProps<typeof DropdownMenuPrimitive.RadioItem>)`<br>[paper-fold/components/ui/dropdown-menu.tsx:122](../../paper-fold/components/ui/dropdown-menu.tsx#L122) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **DropdownMenuLabel** `function DropdownMenuLabel({ className, inset, ...props }: React.ComponentProps<typeof DropdownMenuPrimitive.Label> & { inset?: boolean })`<br>[paper-fold/components/ui/dropdown-menu.tsx:146](../../paper-fold/components/ui/dropdown-menu.tsx#L146) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **DropdownMenuSeparator** `function DropdownMenuSeparator({ className, ...props }: React.ComponentProps<typeof DropdownMenuPrimitive.Separator>)`<br>[paper-fold/components/ui/dropdown-menu.tsx:166](../../paper-fold/components/ui/dropdown-menu.tsx#L166) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **DropdownMenuShortcut** `function DropdownMenuShortcut({ className, ...props }: React.ComponentProps<"span">)`<br>[paper-fold/components/ui/dropdown-menu.tsx:179](../../paper-fold/components/ui/dropdown-menu.tsx#L179) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **DropdownMenuSub** `function DropdownMenuSub({ ...props }: React.ComponentProps<typeof DropdownMenuPrimitive.Sub>)`<br>[paper-fold/components/ui/dropdown-menu.tsx:195](../../paper-fold/components/ui/dropdown-menu.tsx#L195) | 반환: `JSX 화면/컴포넌트` |
| **DropdownMenuSubTrigger** `function DropdownMenuSubTrigger({ className, inset, children, ...props }: React.ComponentProps<typeof DropdownMenuPrimitive.SubTrigger> & { inset?: boolean })`<br>[paper-fold/components/ui/dropdown-menu.tsx:201](../../paper-fold/components/ui/dropdown-menu.tsx#L201) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **DropdownMenuSubContent** `function DropdownMenuSubContent({ className, ...props }: React.ComponentProps<typeof DropdownMenuPrimitive.SubContent>)`<br>[paper-fold/components/ui/dropdown-menu.tsx:225](../../paper-fold/components/ui/dropdown-menu.tsx#L225) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### empty.tsx

소스: [paper-fold/components/ui/empty.tsx](../../paper-fold/components/ui/empty.tsx)

empty UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Empty, EmptyHeader, EmptyTitle, EmptyDescription, EmptyContent, EmptyMedia, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Empty** `function Empty({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/empty.tsx:5](../../paper-fold/components/ui/empty.tsx#L5) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **EmptyHeader** `function EmptyHeader({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/empty.tsx:18](../../paper-fold/components/ui/empty.tsx#L18) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **EmptyMedia** `function EmptyMedia({ className, variant = "default", ...props }: React.ComponentProps<"div"> & VariantProps<typeof emptyMediaVariants>)`<br>[paper-fold/components/ui/empty.tsx:46](../../paper-fold/components/ui/empty.tsx#L46) | 호출 대상: `cn`, `emptyMediaVariants`<br>반환: `JSX 화면/컴포넌트` |
| **EmptyTitle** `function EmptyTitle({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/empty.tsx:61](../../paper-fold/components/ui/empty.tsx#L61) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **EmptyDescription** `function EmptyDescription({ className, ...props }: React.ComponentProps<"p">)`<br>[paper-fold/components/ui/empty.tsx:71](../../paper-fold/components/ui/empty.tsx#L71) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **EmptyContent** `function EmptyContent({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/empty.tsx:84](../../paper-fold/components/ui/empty.tsx#L84) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### field.tsx

소스: [paper-fold/components/ui/field.tsx](../../paper-fold/components/ui/field.tsx)

field UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Field, FieldLabel, FieldDescription, FieldError, FieldGroup, FieldLegend, FieldSeparator, FieldSet, FieldContent, FieldTitle, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **FieldSet** `function FieldSet({ className, ...props }: React.ComponentProps<"fieldset">)`<br>[paper-fold/components/ui/field.tsx:10](../../paper-fold/components/ui/field.tsx#L10) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **FieldLegend** `function FieldLegend({ className, variant = "legend", ...props }: React.ComponentProps<"legend"> & { variant?: "legend" \| "label" })`<br>[paper-fold/components/ui/field.tsx:24](../../paper-fold/components/ui/field.tsx#L24) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **FieldGroup** `function FieldGroup({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/field.tsx:44](../../paper-fold/components/ui/field.tsx#L44) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **Field** `function Field({ className, orientation = "vertical", ...props }: React.ComponentProps<"div"> & VariantProps<typeof fieldVariants>)`<br>[paper-fold/components/ui/field.tsx:81](../../paper-fold/components/ui/field.tsx#L81) | 호출 대상: `cn`, `fieldVariants`<br>반환: `JSX 화면/컴포넌트` |
| **FieldContent** `function FieldContent({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/field.tsx:97](../../paper-fold/components/ui/field.tsx#L97) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **FieldLabel** `function FieldLabel({ className, ...props }: React.ComponentProps<typeof Label>)`<br>[paper-fold/components/ui/field.tsx:110](../../paper-fold/components/ui/field.tsx#L110) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **FieldTitle** `function FieldTitle({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/field.tsx:128](../../paper-fold/components/ui/field.tsx#L128) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **FieldDescription** `function FieldDescription({ className, ...props }: React.ComponentProps<"p">)`<br>[paper-fold/components/ui/field.tsx:141](../../paper-fold/components/ui/field.tsx#L141) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **FieldSeparator** `function FieldSeparator({ children, className, ...props }: React.ComponentProps<"div"> & { children?: React.ReactNode })`<br>[paper-fold/components/ui/field.tsx:156](../../paper-fold/components/ui/field.tsx#L156) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **FieldError** `function FieldError({ className, children, errors, ...props }: React.ComponentProps<"div"> & { errors?: Array<{ message?: string } \| undefined> })`<br>[paper-fold/components/ui/field.tsx:186](../../paper-fold/components/ui/field.tsx#L186) | 호출 대상: `useMemo`, `cn`<br>분기 조건: `!content`<br>반환: `null`; `JSX 화면/컴포넌트` |
| **callback@194:27** `() =>`<br>[paper-fold/components/ui/field.tsx:194](../../paper-fold/components/ui/field.tsx#L194) | 호출 대상: `new Map(errors.map((error) => [error?.message, error])).values`, `errors.map`, `uniqueErrors.map`<br>분기 조건: `children`; `!errors?.length`; `uniqueErrors?.length == 1`<br>반환: `children`; `null`; `uniqueErrors[0]?.message`; `JSX 화면/컴포넌트` |
| **callback@204:29** `(error) =>`<br>[paper-fold/components/ui/field.tsx:204](../../paper-fold/components/ui/field.tsx#L204) | 반환: `[error?.message, error]` |
| **callback@214:11** `(error, index) =>`<br>[paper-fold/components/ui/field.tsx:214](../../paper-fold/components/ui/field.tsx#L214) | 반환: `error?.message && <li key={index}>{error.message}</li>` |

### form.tsx

소스: [paper-fold/components/ui/form.tsx](../../paper-fold/components/ui/form.tsx)

form UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

<details><summary>타입·인터페이스·enum</summary>

- `type FormFieldContextValue< TFieldValues extends FieldValues = FieldValues, TName extends FieldPath<TFieldValues> = FieldPath<TFieldValues>, > = { name: TName }`
- `type FormItemContextValue = { id: string }`

</details>

재노출: `export { useFormField, Form, FormItem, FormLabel, FormControl, FormDescription, FormMessage, FormField, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **FormField** `< TFieldValues extends FieldValues = FieldValues, TName extends FieldPath<TFieldValues> = FieldPath<TFieldValues>, >({ ...props }: ControllerProps<TFieldValues, TName>) =>`<br>[paper-fold/components/ui/form.tsx:32](../../paper-fold/components/ui/form.tsx#L32) | 반환: `JSX 화면/컴포넌트` |
| **useFormField** `() =>`<br>[paper-fold/components/ui/form.tsx:45](../../paper-fold/components/ui/form.tsx#L45) | 호출 대상: `React.useContext`, `useFormContext`, `useFormState`, `getFieldState`<br>분기 조건: `!fieldContext`<br>예외: `new Error("useFormField should be used within <FormField>")`<br>반환: `{ id, name: fieldContext.name, formItemId: ˋ${id}-form-itemˋ, formDescriptionId: ˋ${id}-form-item-descriptionˋ, formMessageId: ˋ${id}-form-item-messageˋ, ...fieldState, }` |
| **FormItem** `function FormItem({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/form.tsx:76](../../paper-fold/components/ui/form.tsx#L76) | 호출 대상: `React.useId`, `cn`<br>반환: `JSX 화면/컴포넌트` |
| **FormLabel** `function FormLabel({ className, ...props }: React.ComponentProps<typeof LabelPrimitive.Root>)`<br>[paper-fold/components/ui/form.tsx:90](../../paper-fold/components/ui/form.tsx#L90) | 호출 대상: `useFormField`, `cn`<br>반환: `JSX 화면/컴포넌트` |
| **FormControl** `function FormControl({ ...props }: React.ComponentProps<typeof Slot.Root>)`<br>[paper-fold/components/ui/form.tsx:107](../../paper-fold/components/ui/form.tsx#L107) | 호출 대상: `useFormField`<br>분기 조건: `!error`<br>반환: `JSX 화면/컴포넌트` |
| **FormDescription** `function FormDescription({ className, ...props }: React.ComponentProps<"p">)`<br>[paper-fold/components/ui/form.tsx:125](../../paper-fold/components/ui/form.tsx#L125) | 호출 대상: `useFormField`, `cn`<br>반환: `JSX 화면/컴포넌트` |
| **FormMessage** `function FormMessage({ className, ...props }: React.ComponentProps<"p">)`<br>[paper-fold/components/ui/form.tsx:138](../../paper-fold/components/ui/form.tsx#L138) | 호출 대상: `useFormField`, `String`, `cn`<br>분기 조건: `error`; `!body`<br>반환: `null`; `JSX 화면/컴포넌트` |

### hover-card.tsx

소스: [paper-fold/components/ui/hover-card.tsx](../../paper-fold/components/ui/hover-card.tsx)

hover-card UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { HoverCard, HoverCardTrigger, HoverCardContent }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **HoverCard** `function HoverCard({ ...props }: React.ComponentProps<typeof HoverCardPrimitive.Root>)`<br>[paper-fold/components/ui/hover-card.tsx:8](../../paper-fold/components/ui/hover-card.tsx#L8) | 반환: `JSX 화면/컴포넌트` |
| **HoverCardTrigger** `function HoverCardTrigger({ ...props }: React.ComponentProps<typeof HoverCardPrimitive.Trigger>)`<br>[paper-fold/components/ui/hover-card.tsx:14](../../paper-fold/components/ui/hover-card.tsx#L14) | 반환: `JSX 화면/컴포넌트` |
| **HoverCardContent** `function HoverCardContent({ className, align = "center", sideOffset = 4, ...props }: React.ComponentProps<typeof HoverCardPrimitive.Content>)`<br>[paper-fold/components/ui/hover-card.tsx:22](../../paper-fold/components/ui/hover-card.tsx#L22) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### input-group.tsx

소스: [paper-fold/components/ui/input-group.tsx](../../paper-fold/components/ui/input-group.tsx)

input-group UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { InputGroup, InputGroupAddon, InputGroupButton, InputGroupText, InputGroupInput, InputGroupTextarea, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **InputGroup** `function InputGroup({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/input-group.tsx:11](../../paper-fold/components/ui/input-group.tsx#L11) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **InputGroupAddon** `function InputGroupAddon({ className, align = "inline-start", ...props }: React.ComponentProps<"div"> & VariantProps<typeof inputGroupAddonVariants>)`<br>[paper-fold/components/ui/input-group.tsx:60](../../paper-fold/components/ui/input-group.tsx#L60) | 호출 대상: `cn`, `inputGroupAddonVariants`<br>반환: `JSX 화면/컴포넌트` |
| **callback@71:16** `(e) =>`<br>[paper-fold/components/ui/input-group.tsx:71](../../paper-fold/components/ui/input-group.tsx#L71) | 호출 대상: `(e.target as HTMLElement).closest`, `e.currentTarget.parentElement?.querySelector("input")?.focus`, `e.currentTarget.parentElement?.querySelector`<br>분기 조건: `(e.target as HTMLElement).closest("button")` |
| **InputGroupButton** `function InputGroupButton({ className, type = "button", variant = "ghost", size = "xs", ...props }: Omit<React.ComponentProps<typeof Button>, "size"> & VariantProps<typeof inputGroupButtonVariants>)`<br>[paper-fold/components/ui/input-group.tsx:100](../../paper-fold/components/ui/input-group.tsx#L100) | 호출 대상: `cn`, `inputGroupButtonVariants`<br>반환: `JSX 화면/컴포넌트` |
| **InputGroupText** `function InputGroupText({ className, ...props }: React.ComponentProps<"span">)`<br>[paper-fold/components/ui/input-group.tsx:119](../../paper-fold/components/ui/input-group.tsx#L119) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **InputGroupInput** `function InputGroupInput({ className, ...props }: React.ComponentProps<"input">)`<br>[paper-fold/components/ui/input-group.tsx:131](../../paper-fold/components/ui/input-group.tsx#L131) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **InputGroupTextarea** `function InputGroupTextarea({ className, ...props }: React.ComponentProps<"textarea">)`<br>[paper-fold/components/ui/input-group.tsx:147](../../paper-fold/components/ui/input-group.tsx#L147) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### input-otp.tsx

소스: [paper-fold/components/ui/input-otp.tsx](../../paper-fold/components/ui/input-otp.tsx)

input-otp UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { InputOTP, InputOTPGroup, InputOTPSlot, InputOTPSeparator }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **InputOTP** `function InputOTP({ className, containerClassName, ...props }: React.ComponentProps<typeof OTPInput> & { containerClassName?: string })`<br>[paper-fold/components/ui/input-otp.tsx:9](../../paper-fold/components/ui/input-otp.tsx#L9) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **InputOTPGroup** `function InputOTPGroup({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/input-otp.tsx:29](../../paper-fold/components/ui/input-otp.tsx#L29) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **InputOTPSlot** `function InputOTPSlot({ index, className, ...props }: React.ComponentProps<"div"> & { index: number })`<br>[paper-fold/components/ui/input-otp.tsx:39](../../paper-fold/components/ui/input-otp.tsx#L39) | 호출 대상: `React.useContext`, `cn`<br>반환: `JSX 화면/컴포넌트` |
| **InputOTPSeparator** `function InputOTPSeparator({ ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/input-otp.tsx:69](../../paper-fold/components/ui/input-otp.tsx#L69) | 반환: `JSX 화면/컴포넌트` |

### input.tsx

소스: [paper-fold/components/ui/input.tsx](../../paper-fold/components/ui/input.tsx)

input UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Input }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Input** `function Input({ className, type, ...props }: React.ComponentProps<"input">)`<br>[paper-fold/components/ui/input.tsx:5](../../paper-fold/components/ui/input.tsx#L5) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### item.tsx

소스: [paper-fold/components/ui/item.tsx](../../paper-fold/components/ui/item.tsx)

item UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Item, ItemMedia, ItemContent, ItemActions, ItemGroup, ItemSeparator, ItemTitle, ItemDescription, ItemHeader, ItemFooter, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **ItemGroup** `function ItemGroup({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/item.tsx:8](../../paper-fold/components/ui/item.tsx#L8) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ItemSeparator** `function ItemSeparator({ className, ...props }: React.ComponentProps<typeof Separator>)`<br>[paper-fold/components/ui/item.tsx:19](../../paper-fold/components/ui/item.tsx#L19) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **Item** `function Item({ className, variant = "default", size = "default", asChild = false, ...props }: React.ComponentProps<"div"> & VariantProps<typeof itemVariants> & { asChild?: boolean })`<br>[paper-fold/components/ui/item.tsx:54](../../paper-fold/components/ui/item.tsx#L54) | 호출 대상: `cn`, `itemVariants`<br>분기 조건: `asChild`<br>반환: `JSX 화면/컴포넌트` |
| **ItemMedia** `function ItemMedia({ className, variant = "default", ...props }: React.ComponentProps<"div"> & VariantProps<typeof itemMediaVariants>)`<br>[paper-fold/components/ui/item.tsx:91](../../paper-fold/components/ui/item.tsx#L91) | 호출 대상: `cn`, `itemMediaVariants`<br>반환: `JSX 화면/컴포넌트` |
| **ItemContent** `function ItemContent({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/item.tsx:106](../../paper-fold/components/ui/item.tsx#L106) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ItemTitle** `function ItemTitle({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/item.tsx:119](../../paper-fold/components/ui/item.tsx#L119) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ItemDescription** `function ItemDescription({ className, ...props }: React.ComponentProps<"p">)`<br>[paper-fold/components/ui/item.tsx:132](../../paper-fold/components/ui/item.tsx#L132) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ItemActions** `function ItemActions({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/item.tsx:146](../../paper-fold/components/ui/item.tsx#L146) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ItemHeader** `function ItemHeader({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/item.tsx:156](../../paper-fold/components/ui/item.tsx#L156) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ItemFooter** `function ItemFooter({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/item.tsx:169](../../paper-fold/components/ui/item.tsx#L169) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### kbd.tsx

소스: [paper-fold/components/ui/kbd.tsx](../../paper-fold/components/ui/kbd.tsx)

kbd UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Kbd, KbdGroup }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Kbd** `function Kbd({ className, ...props }: React.ComponentProps<"kbd">)`<br>[paper-fold/components/ui/kbd.tsx:3](../../paper-fold/components/ui/kbd.tsx#L3) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **KbdGroup** `function KbdGroup({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/kbd.tsx:18](../../paper-fold/components/ui/kbd.tsx#L18) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### label.tsx

소스: [paper-fold/components/ui/label.tsx](../../paper-fold/components/ui/label.tsx)

label UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Label }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Label** `function Label({ className, ...props }: React.ComponentProps<typeof LabelPrimitive.Root>)`<br>[paper-fold/components/ui/label.tsx:8](../../paper-fold/components/ui/label.tsx#L8) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### marker.tsx

소스: [paper-fold/components/ui/marker.tsx](../../paper-fold/components/ui/marker.tsx)

marker UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Marker, MarkerIcon, MarkerContent, markerVariants }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Marker** `function Marker({ className, variant = "default", asChild = false, ...props }: React.ComponentProps<"div"> & VariantProps<typeof markerVariants> & { asChild?: boolean })`<br>[paper-fold/components/ui/marker.tsx:21](../../paper-fold/components/ui/marker.tsx#L21) | 호출 대상: `cn`, `markerVariants`<br>분기 조건: `asChild`<br>반환: `JSX 화면/컴포넌트` |
| **MarkerIcon** `function MarkerIcon({ className, ...props }: React.ComponentProps<"span">)`<br>[paper-fold/components/ui/marker.tsx:42](../../paper-fold/components/ui/marker.tsx#L42) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **MarkerContent** `function MarkerContent({ className, ...props }: React.ComponentProps<"span">)`<br>[paper-fold/components/ui/marker.tsx:56](../../paper-fold/components/ui/marker.tsx#L56) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### menubar.tsx

소스: [paper-fold/components/ui/menubar.tsx](../../paper-fold/components/ui/menubar.tsx)

menubar UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Menubar, MenubarPortal, MenubarMenu, MenubarTrigger, MenubarContent, MenubarGroup, MenubarSeparator, MenubarLabel, MenubarItem, MenubarShortcut, MenubarCheckboxItem, MenubarRadioGroup, MenubarRadioItem, MenubarSub, MenubarSubTrigger, MenubarSubContent, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Menubar** `function Menubar({ className, ...props }: React.ComponentProps<typeof MenubarPrimitive.Root>)`<br>[paper-fold/components/ui/menubar.tsx:9](../../paper-fold/components/ui/menubar.tsx#L9) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **MenubarMenu** `function MenubarMenu({ ...props }: React.ComponentProps<typeof MenubarPrimitive.Menu>)`<br>[paper-fold/components/ui/menubar.tsx:25](../../paper-fold/components/ui/menubar.tsx#L25) | 반환: `JSX 화면/컴포넌트` |
| **MenubarGroup** `function MenubarGroup({ ...props }: React.ComponentProps<typeof MenubarPrimitive.Group>)`<br>[paper-fold/components/ui/menubar.tsx:31](../../paper-fold/components/ui/menubar.tsx#L31) | 반환: `JSX 화면/컴포넌트` |
| **MenubarPortal** `function MenubarPortal({ ...props }: React.ComponentProps<typeof MenubarPrimitive.Portal>)`<br>[paper-fold/components/ui/menubar.tsx:37](../../paper-fold/components/ui/menubar.tsx#L37) | 반환: `JSX 화면/컴포넌트` |
| **MenubarRadioGroup** `function MenubarRadioGroup({ ...props }: React.ComponentProps<typeof MenubarPrimitive.RadioGroup>)`<br>[paper-fold/components/ui/menubar.tsx:43](../../paper-fold/components/ui/menubar.tsx#L43) | 반환: `JSX 화면/컴포넌트` |
| **MenubarTrigger** `function MenubarTrigger({ className, ...props }: React.ComponentProps<typeof MenubarPrimitive.Trigger>)`<br>[paper-fold/components/ui/menubar.tsx:51](../../paper-fold/components/ui/menubar.tsx#L51) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **MenubarContent** `function MenubarContent({ className, align = "start", alignOffset = -4, sideOffset = 8, ...props }: React.ComponentProps<typeof MenubarPrimitive.Content>)`<br>[paper-fold/components/ui/menubar.tsx:67](../../paper-fold/components/ui/menubar.tsx#L67) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **MenubarItem** `function MenubarItem({ className, inset, variant = "default", ...props }: React.ComponentProps<typeof MenubarPrimitive.Item> & { inset?: boolean variant?: "default" \| "destructive" })`<br>[paper-fold/components/ui/menubar.tsx:91](../../paper-fold/components/ui/menubar.tsx#L91) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **MenubarCheckboxItem** `function MenubarCheckboxItem({ className, children, checked, ...props }: React.ComponentProps<typeof MenubarPrimitive.CheckboxItem>)`<br>[paper-fold/components/ui/menubar.tsx:114](../../paper-fold/components/ui/menubar.tsx#L114) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **MenubarRadioItem** `function MenubarRadioItem({ className, children, ...props }: React.ComponentProps<typeof MenubarPrimitive.RadioItem>)`<br>[paper-fold/components/ui/menubar.tsx:140](../../paper-fold/components/ui/menubar.tsx#L140) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **MenubarLabel** `function MenubarLabel({ className, inset, ...props }: React.ComponentProps<typeof MenubarPrimitive.Label> & { inset?: boolean })`<br>[paper-fold/components/ui/menubar.tsx:164](../../paper-fold/components/ui/menubar.tsx#L164) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **MenubarSeparator** `function MenubarSeparator({ className, ...props }: React.ComponentProps<typeof MenubarPrimitive.Separator>)`<br>[paper-fold/components/ui/menubar.tsx:184](../../paper-fold/components/ui/menubar.tsx#L184) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **MenubarShortcut** `function MenubarShortcut({ className, ...props }: React.ComponentProps<"span">)`<br>[paper-fold/components/ui/menubar.tsx:197](../../paper-fold/components/ui/menubar.tsx#L197) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **MenubarSub** `function MenubarSub({ ...props }: React.ComponentProps<typeof MenubarPrimitive.Sub>)`<br>[paper-fold/components/ui/menubar.tsx:213](../../paper-fold/components/ui/menubar.tsx#L213) | 반환: `JSX 화면/컴포넌트` |
| **MenubarSubTrigger** `function MenubarSubTrigger({ className, inset, children, ...props }: React.ComponentProps<typeof MenubarPrimitive.SubTrigger> & { inset?: boolean })`<br>[paper-fold/components/ui/menubar.tsx:219](../../paper-fold/components/ui/menubar.tsx#L219) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **MenubarSubContent** `function MenubarSubContent({ className, ...props }: React.ComponentProps<typeof MenubarPrimitive.SubContent>)`<br>[paper-fold/components/ui/menubar.tsx:243](../../paper-fold/components/ui/menubar.tsx#L243) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### message-scroller.tsx

소스: [paper-fold/components/ui/message-scroller.tsx](../../paper-fold/components/ui/message-scroller.tsx)

message-scroller UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { MessageScrollerProvider, MessageScroller, MessageScrollerViewport, MessageScrollerContent, MessageScrollerItem, MessageScrollerButton, useMessageScroller, useMessageScrollerScrollable, useMessageScrollerVisibility, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **MessageScrollerProvider** `function MessageScrollerProvider( props: React.ComponentProps<typeof MessageScrollerPrimitive.Provider> )`<br>[paper-fold/components/ui/message-scroller.tsx:15](../../paper-fold/components/ui/message-scroller.tsx#L15) | 반환: `JSX 화면/컴포넌트` |
| **MessageScroller** `function MessageScroller({ className, ...props }: React.ComponentProps<typeof MessageScrollerPrimitive.Root>)`<br>[paper-fold/components/ui/message-scroller.tsx:21](../../paper-fold/components/ui/message-scroller.tsx#L21) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **MessageScrollerViewport** `function MessageScrollerViewport({ className, ...props }: React.ComponentProps<typeof MessageScrollerPrimitive.Viewport>)`<br>[paper-fold/components/ui/message-scroller.tsx:37](../../paper-fold/components/ui/message-scroller.tsx#L37) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **MessageScrollerContent** `function MessageScrollerContent({ className, ...props }: React.ComponentProps<typeof MessageScrollerPrimitive.Content>)`<br>[paper-fold/components/ui/message-scroller.tsx:53](../../paper-fold/components/ui/message-scroller.tsx#L53) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **MessageScrollerItem** `function MessageScrollerItem({ className, scrollAnchor = false, ...props }: React.ComponentProps<typeof MessageScrollerPrimitive.Item>)`<br>[paper-fold/components/ui/message-scroller.tsx:66](../../paper-fold/components/ui/message-scroller.tsx#L66) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **MessageScrollerButton** `function MessageScrollerButton({ direction = "end", className, children, render, variant = "secondary", size = "icon-sm", ...props }: React.ComponentProps<typeof MessageScrollerPrimitive.Button> & Pick<React.ComponentProps<typeof Button>, "variant" \| "size">)`<br>[paper-fold/components/ui/message-scroller.tsx:84](../../paper-fold/components/ui/message-scroller.tsx#L84) | 호출 대상: `cn`<br>분기 조건: `direction === "end"`<br>반환: `JSX 화면/컴포넌트` |

### message.tsx

소스: [paper-fold/components/ui/message.tsx](../../paper-fold/components/ui/message.tsx)

message UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { MessageGroup, Message, MessageAvatar, MessageContent, MessageFooter, MessageHeader, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **MessageGroup** `function MessageGroup({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/message.tsx:5](../../paper-fold/components/ui/message.tsx#L5) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **Message** `function Message({ className, align = "start", ...props }: React.ComponentProps<"div"> & { align?: "start" \| "end" })`<br>[paper-fold/components/ui/message.tsx:15](../../paper-fold/components/ui/message.tsx#L15) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **MessageAvatar** `function MessageAvatar({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/message.tsx:33](../../paper-fold/components/ui/message.tsx#L33) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **MessageContent** `function MessageContent({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/message.tsx:46](../../paper-fold/components/ui/message.tsx#L46) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **MessageHeader** `function MessageHeader({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/message.tsx:59](../../paper-fold/components/ui/message.tsx#L59) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **MessageFooter** `function MessageFooter({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/message.tsx:72](../../paper-fold/components/ui/message.tsx#L72) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### native-select.tsx

소스: [paper-fold/components/ui/native-select.tsx](../../paper-fold/components/ui/native-select.tsx)

native-select UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { NativeSelect, NativeSelectOptGroup, NativeSelectOption }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **NativeSelect** `function NativeSelect({ className, size = "default", ...props }: Omit<React.ComponentProps<"select">, "size"> & { size?: "sm" \| "default" })`<br>[paper-fold/components/ui/native-select.tsx:6](../../paper-fold/components/ui/native-select.tsx#L6) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **NativeSelectOption** `function NativeSelectOption({ className, ...props }: React.ComponentProps<"option">)`<br>[paper-fold/components/ui/native-select.tsx:36](../../paper-fold/components/ui/native-select.tsx#L36) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **NativeSelectOptGroup** `function NativeSelectOptGroup({ className, ...props }: React.ComponentProps<"optgroup">)`<br>[paper-fold/components/ui/native-select.tsx:49](../../paper-fold/components/ui/native-select.tsx#L49) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### navigation-menu.tsx

소스: [paper-fold/components/ui/navigation-menu.tsx](../../paper-fold/components/ui/navigation-menu.tsx)

navigation-menu UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { NavigationMenu, NavigationMenuList, NavigationMenuItem, NavigationMenuContent, NavigationMenuTrigger, NavigationMenuLink, NavigationMenuIndicator, NavigationMenuViewport, navigationMenuTriggerStyle, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **NavigationMenu** `function NavigationMenu({ className, children, viewport = true, ...props }: React.ComponentProps<typeof NavigationMenuPrimitive.Root> & { viewport?: boolean })`<br>[paper-fold/components/ui/navigation-menu.tsx:8](../../paper-fold/components/ui/navigation-menu.tsx#L8) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **NavigationMenuList** `function NavigationMenuList({ className, ...props }: React.ComponentProps<typeof NavigationMenuPrimitive.List>)`<br>[paper-fold/components/ui/navigation-menu.tsx:32](../../paper-fold/components/ui/navigation-menu.tsx#L32) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **NavigationMenuItem** `function NavigationMenuItem({ className, ...props }: React.ComponentProps<typeof NavigationMenuPrimitive.Item>)`<br>[paper-fold/components/ui/navigation-menu.tsx:48](../../paper-fold/components/ui/navigation-menu.tsx#L48) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **NavigationMenuTrigger** `function NavigationMenuTrigger({ className, children, ...props }: React.ComponentProps<typeof NavigationMenuPrimitive.Trigger>)`<br>[paper-fold/components/ui/navigation-menu.tsx:65](../../paper-fold/components/ui/navigation-menu.tsx#L65) | 호출 대상: `cn`, `navigationMenuTriggerStyle`<br>반환: `JSX 화면/컴포넌트` |
| **NavigationMenuContent** `function NavigationMenuContent({ className, ...props }: React.ComponentProps<typeof NavigationMenuPrimitive.Content>)`<br>[paper-fold/components/ui/navigation-menu.tsx:85](../../paper-fold/components/ui/navigation-menu.tsx#L85) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **NavigationMenuViewport** `function NavigationMenuViewport({ className, ...props }: React.ComponentProps<typeof NavigationMenuPrimitive.Viewport>)`<br>[paper-fold/components/ui/navigation-menu.tsx:102](../../paper-fold/components/ui/navigation-menu.tsx#L102) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **NavigationMenuLink** `function NavigationMenuLink({ className, ...props }: React.ComponentProps<typeof NavigationMenuPrimitive.Link>)`<br>[paper-fold/components/ui/navigation-menu.tsx:124](../../paper-fold/components/ui/navigation-menu.tsx#L124) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **NavigationMenuIndicator** `function NavigationMenuIndicator({ className, ...props }: React.ComponentProps<typeof NavigationMenuPrimitive.Indicator>)`<br>[paper-fold/components/ui/navigation-menu.tsx:140](../../paper-fold/components/ui/navigation-menu.tsx#L140) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### pagination.tsx

소스: [paper-fold/components/ui/pagination.tsx](../../paper-fold/components/ui/pagination.tsx)

pagination UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

<details><summary>타입·인터페이스·enum</summary>

- `type PaginationLinkProps = { isActive?: boolean } & Pick<React.ComponentProps<typeof Button>, "size"> & React.ComponentProps<"a">`

</details>

재노출: `export { Pagination, PaginationContent, PaginationLink, PaginationItem, PaginationPrevious, PaginationNext, PaginationEllipsis, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Pagination** `function Pagination({ className, ...props }: React.ComponentProps<"nav">)`<br>[paper-fold/components/ui/pagination.tsx:11](../../paper-fold/components/ui/pagination.tsx#L11) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **PaginationContent** `function PaginationContent({ className, ...props }: React.ComponentProps<"ul">)`<br>[paper-fold/components/ui/pagination.tsx:23](../../paper-fold/components/ui/pagination.tsx#L23) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **PaginationItem** `function PaginationItem({ ...props }: React.ComponentProps<"li">)`<br>[paper-fold/components/ui/pagination.tsx:36](../../paper-fold/components/ui/pagination.tsx#L36) | 반환: `JSX 화면/컴포넌트` |
| **PaginationLink** `function PaginationLink({ className, isActive, size = "icon", ...props }: PaginationLinkProps)`<br>[paper-fold/components/ui/pagination.tsx:45](../../paper-fold/components/ui/pagination.tsx#L45) | 호출 대상: `cn`, `buttonVariants`<br>분기 조건: `isActive`<br>반환: `JSX 화면/컴포넌트` |
| **PaginationPrevious** `function PaginationPrevious({ className, ...props }: React.ComponentProps<typeof PaginationLink>)`<br>[paper-fold/components/ui/pagination.tsx:68](../../paper-fold/components/ui/pagination.tsx#L68) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **PaginationNext** `function PaginationNext({ className, ...props }: React.ComponentProps<typeof PaginationLink>)`<br>[paper-fold/components/ui/pagination.tsx:85](../../paper-fold/components/ui/pagination.tsx#L85) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **PaginationEllipsis** `function PaginationEllipsis({ className, ...props }: React.ComponentProps<"span">)`<br>[paper-fold/components/ui/pagination.tsx:102](../../paper-fold/components/ui/pagination.tsx#L102) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### popover.tsx

소스: [paper-fold/components/ui/popover.tsx](../../paper-fold/components/ui/popover.tsx)

popover UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Popover, PopoverTrigger, PopoverContent, PopoverAnchor, PopoverHeader, PopoverTitle, PopoverDescription, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Popover** `function Popover({ ...props }: React.ComponentProps<typeof PopoverPrimitive.Root>)`<br>[paper-fold/components/ui/popover.tsx:8](../../paper-fold/components/ui/popover.tsx#L8) | 반환: `JSX 화면/컴포넌트` |
| **PopoverTrigger** `function PopoverTrigger({ ...props }: React.ComponentProps<typeof PopoverPrimitive.Trigger>)`<br>[paper-fold/components/ui/popover.tsx:14](../../paper-fold/components/ui/popover.tsx#L14) | 반환: `JSX 화면/컴포넌트` |
| **PopoverContent** `function PopoverContent({ className, align = "center", sideOffset = 4, ...props }: React.ComponentProps<typeof PopoverPrimitive.Content>)`<br>[paper-fold/components/ui/popover.tsx:20](../../paper-fold/components/ui/popover.tsx#L20) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **PopoverAnchor** `function PopoverAnchor({ ...props }: React.ComponentProps<typeof PopoverPrimitive.Anchor>)`<br>[paper-fold/components/ui/popover.tsx:42](../../paper-fold/components/ui/popover.tsx#L42) | 반환: `JSX 화면/컴포넌트` |
| **PopoverHeader** `function PopoverHeader({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/popover.tsx:48](../../paper-fold/components/ui/popover.tsx#L48) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **PopoverTitle** `function PopoverTitle({ className, ...props }: React.ComponentProps<"h2">)`<br>[paper-fold/components/ui/popover.tsx:58](../../paper-fold/components/ui/popover.tsx#L58) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **PopoverDescription** `function PopoverDescription({ className, ...props }: React.ComponentProps<"p">)`<br>[paper-fold/components/ui/popover.tsx:68](../../paper-fold/components/ui/popover.tsx#L68) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### progress.tsx

소스: [paper-fold/components/ui/progress.tsx](../../paper-fold/components/ui/progress.tsx)

progress UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Progress }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Progress** `function Progress({ className, value, ...props }: React.ComponentProps<typeof ProgressPrimitive.Root>)`<br>[paper-fold/components/ui/progress.tsx:8](../../paper-fold/components/ui/progress.tsx#L8) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### radio-group.tsx

소스: [paper-fold/components/ui/radio-group.tsx](../../paper-fold/components/ui/radio-group.tsx)

radio-group UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { RadioGroup, RadioGroupItem }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **RadioGroup** `function RadioGroup({ className, ...props }: React.ComponentProps<typeof RadioGroupPrimitive.Root>)`<br>[paper-fold/components/ui/radio-group.tsx:9](../../paper-fold/components/ui/radio-group.tsx#L9) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **RadioGroupItem** `function RadioGroupItem({ className, ...props }: React.ComponentProps<typeof RadioGroupPrimitive.Item>)`<br>[paper-fold/components/ui/radio-group.tsx:22](../../paper-fold/components/ui/radio-group.tsx#L22) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### resizable.tsx

소스: [paper-fold/components/ui/resizable.tsx](../../paper-fold/components/ui/resizable.tsx)

resizable UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { ResizableHandle, ResizablePanel, ResizablePanelGroup }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **ResizablePanelGroup** `function ResizablePanelGroup({ className, ...props }: ResizablePrimitive.GroupProps)`<br>[paper-fold/components/ui/resizable.tsx:8](../../paper-fold/components/ui/resizable.tsx#L8) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ResizablePanel** `function ResizablePanel({ ...props }: ResizablePrimitive.PanelProps)`<br>[paper-fold/components/ui/resizable.tsx:24](../../paper-fold/components/ui/resizable.tsx#L24) | 반환: `JSX 화면/컴포넌트` |
| **ResizableHandle** `function ResizableHandle({ withHandle, className, ...props }: ResizablePrimitive.SeparatorProps & { withHandle?: boolean })`<br>[paper-fold/components/ui/resizable.tsx:28](../../paper-fold/components/ui/resizable.tsx#L28) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### scroll-area.tsx

소스: [paper-fold/components/ui/scroll-area.tsx](../../paper-fold/components/ui/scroll-area.tsx)

scroll-area UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { ScrollArea, ScrollBar }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **ScrollArea** `function ScrollArea({ className, children, ...props }: React.ComponentProps<typeof ScrollAreaPrimitive.Root>)`<br>[paper-fold/components/ui/scroll-area.tsx:8](../../paper-fold/components/ui/scroll-area.tsx#L8) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ScrollBar** `function ScrollBar({ className, orientation = "vertical", ...props }: React.ComponentProps<typeof ScrollAreaPrimitive.ScrollAreaScrollbar>)`<br>[paper-fold/components/ui/scroll-area.tsx:31](../../paper-fold/components/ui/scroll-area.tsx#L31) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### select.tsx

소스: [paper-fold/components/ui/select.tsx](../../paper-fold/components/ui/select.tsx)

select UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Select, SelectContent, SelectGroup, SelectItem, SelectLabel, SelectScrollDownButton, SelectScrollUpButton, SelectSeparator, SelectTrigger, SelectValue, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Select** `function Select({ ...props }: React.ComponentProps<typeof SelectPrimitive.Root>)`<br>[paper-fold/components/ui/select.tsx:9](../../paper-fold/components/ui/select.tsx#L9) | 반환: `JSX 화면/컴포넌트` |
| **SelectGroup** `function SelectGroup({ ...props }: React.ComponentProps<typeof SelectPrimitive.Group>)`<br>[paper-fold/components/ui/select.tsx:15](../../paper-fold/components/ui/select.tsx#L15) | 반환: `JSX 화면/컴포넌트` |
| **SelectValue** `function SelectValue({ ...props }: React.ComponentProps<typeof SelectPrimitive.Value>)`<br>[paper-fold/components/ui/select.tsx:21](../../paper-fold/components/ui/select.tsx#L21) | 반환: `JSX 화면/컴포넌트` |
| **SelectTrigger** `function SelectTrigger({ className, size = "default", children, ...props }: React.ComponentProps<typeof SelectPrimitive.Trigger> & { size?: "sm" \| "default" })`<br>[paper-fold/components/ui/select.tsx:27](../../paper-fold/components/ui/select.tsx#L27) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **SelectContent** `function SelectContent({ className, children, position = "item-aligned", align = "center", ...props }: React.ComponentProps<typeof SelectPrimitive.Content>)`<br>[paper-fold/components/ui/select.tsx:53](../../paper-fold/components/ui/select.tsx#L53) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **SelectLabel** `function SelectLabel({ className, ...props }: React.ComponentProps<typeof SelectPrimitive.Label>)`<br>[paper-fold/components/ui/select.tsx:90](../../paper-fold/components/ui/select.tsx#L90) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **SelectItem** `function SelectItem({ className, children, ...props }: React.ComponentProps<typeof SelectPrimitive.Item>)`<br>[paper-fold/components/ui/select.tsx:103](../../paper-fold/components/ui/select.tsx#L103) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **SelectSeparator** `function SelectSeparator({ className, ...props }: React.ComponentProps<typeof SelectPrimitive.Separator>)`<br>[paper-fold/components/ui/select.tsx:130](../../paper-fold/components/ui/select.tsx#L130) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **SelectScrollUpButton** `function SelectScrollUpButton({ className, ...props }: React.ComponentProps<typeof SelectPrimitive.ScrollUpButton>)`<br>[paper-fold/components/ui/select.tsx:143](../../paper-fold/components/ui/select.tsx#L143) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **SelectScrollDownButton** `function SelectScrollDownButton({ className, ...props }: React.ComponentProps<typeof SelectPrimitive.ScrollDownButton>)`<br>[paper-fold/components/ui/select.tsx:161](../../paper-fold/components/ui/select.tsx#L161) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### separator.tsx

소스: [paper-fold/components/ui/separator.tsx](../../paper-fold/components/ui/separator.tsx)

separator UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Separator }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Separator** `function Separator({ className, orientation = "horizontal", decorative = true, ...props }: React.ComponentProps<typeof SeparatorPrimitive.Root>)`<br>[paper-fold/components/ui/separator.tsx:8](../../paper-fold/components/ui/separator.tsx#L8) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### sheet.tsx

소스: [paper-fold/components/ui/sheet.tsx](../../paper-fold/components/ui/sheet.tsx)

sheet UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Sheet, SheetTrigger, SheetClose, SheetContent, SheetHeader, SheetFooter, SheetTitle, SheetDescription, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Sheet** `function Sheet({ ...props }: React.ComponentProps<typeof SheetPrimitive.Root>)`<br>[paper-fold/components/ui/sheet.tsx:9](../../paper-fold/components/ui/sheet.tsx#L9) | 반환: `JSX 화면/컴포넌트` |
| **SheetTrigger** `function SheetTrigger({ ...props }: React.ComponentProps<typeof SheetPrimitive.Trigger>)`<br>[paper-fold/components/ui/sheet.tsx:13](../../paper-fold/components/ui/sheet.tsx#L13) | 반환: `JSX 화면/컴포넌트` |
| **SheetClose** `function SheetClose({ ...props }: React.ComponentProps<typeof SheetPrimitive.Close>)`<br>[paper-fold/components/ui/sheet.tsx:19](../../paper-fold/components/ui/sheet.tsx#L19) | 반환: `JSX 화면/컴포넌트` |
| **SheetPortal** `function SheetPortal({ ...props }: React.ComponentProps<typeof SheetPrimitive.Portal>)`<br>[paper-fold/components/ui/sheet.tsx:25](../../paper-fold/components/ui/sheet.tsx#L25) | 반환: `JSX 화면/컴포넌트` |
| **SheetOverlay** `function SheetOverlay({ className, ...props }: React.ComponentProps<typeof SheetPrimitive.Overlay>)`<br>[paper-fold/components/ui/sheet.tsx:31](../../paper-fold/components/ui/sheet.tsx#L31) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **SheetContent** `function SheetContent({ className, children, side = "right", showCloseButton = true, ...props }: React.ComponentProps<typeof SheetPrimitive.Content> & { side?: "top" \| "right" \| "bottom" \| "left" showCloseButton?: boolean })`<br>[paper-fold/components/ui/sheet.tsx:47](../../paper-fold/components/ui/sheet.tsx#L47) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **SheetHeader** `function SheetHeader({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/sheet.tsx:88](../../paper-fold/components/ui/sheet.tsx#L88) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **SheetFooter** `function SheetFooter({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/sheet.tsx:98](../../paper-fold/components/ui/sheet.tsx#L98) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **SheetTitle** `function SheetTitle({ className, ...props }: React.ComponentProps<typeof SheetPrimitive.Title>)`<br>[paper-fold/components/ui/sheet.tsx:108](../../paper-fold/components/ui/sheet.tsx#L108) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **SheetDescription** `function SheetDescription({ className, ...props }: React.ComponentProps<typeof SheetPrimitive.Description>)`<br>[paper-fold/components/ui/sheet.tsx:121](../../paper-fold/components/ui/sheet.tsx#L121) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### sidebar.tsx

소스: [paper-fold/components/ui/sidebar.tsx](../../paper-fold/components/ui/sidebar.tsx)

sidebar UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

<details><summary>타입·인터페이스·enum</summary>

- `type SidebarContextProps = { state: "expanded" \| "collapsed" open: boolean setOpen: (open: boolean) => void openMobile: boolean setOpenMobile: (open: boolean) => void isMobile: boolean toggleSidebar: () => void }`

</details>

재노출: `export { Sidebar, SidebarContent, SidebarFooter, SidebarGroup, SidebarGroupAction, SidebarGroupContent, SidebarGroupLabel, SidebarHeader, SidebarInput, SidebarInset, SidebarMenu, SidebarMenuAction, SidebarMenuBadge, SidebarMenuButton, SidebarMenuItem, SidebarMenuSkeleton, SidebarMenuSub, SidebarMenuSubButton, SidebarMenuSubItem, SidebarProvider, SidebarRail, SidebarSeparator, SidebarTrigger, useSidebar, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **useSidebar** `function useSidebar()`<br>[paper-fold/components/ui/sidebar.tsx:47](../../paper-fold/components/ui/sidebar.tsx#L47) | 호출 대상: `React.useContext`<br>분기 조건: `!context`<br>예외: `new Error("useSidebar must be used within a SidebarProvider.")`<br>반환: `context` |
| **SidebarProvider** `function SidebarProvider({ defaultOpen = true, open: openProp, onOpenChange: setOpenProp, className, style, children, ...props }: React.ComponentProps<"div"> & { defaultOpen?: boolean open?: boolean onOpenChange?: (open: boolean) => void })`<br>[paper-fold/components/ui/sidebar.tsx:56](../../paper-fold/components/ui/sidebar.tsx#L56) | 호출 대상: `useIsMobile`, `React.useState`, `React.useCallback`, `React.useEffect`, `React.useMemo`, `cn`<br>분기 조건: `open`<br>반환: `JSX 화면/컴포넌트` |
| **callback@77:5** `(value: boolean \| ((value: boolean) => boolean)) =>`<br>[paper-fold/components/ui/sidebar.tsx:77](../../paper-fold/components/ui/sidebar.tsx#L77) | 호출 대상: `value`, `setOpenProp`, `_setOpen`<br>분기 조건: `typeof value === "function"`; `setOpenProp`<br>값 변경: `document.cookie = ˋ${SIDEBAR_COOKIE_NAME}=${openState}; path=/; max-age=${SIDEBAR_COOKIE_MAX_AGE}ˋ` |
| **callback@92:43** `() =>`<br>[paper-fold/components/ui/sidebar.tsx:92](../../paper-fold/components/ui/sidebar.tsx#L92) | 호출 대상: `setOpenMobile`, `setOpen`<br>분기 조건: `isMobile`<br>반환: `isMobile ? setOpenMobile((open) => !open) : setOpen((open) => !open)` |
| **callback@93:37** `(open) =>`<br>[paper-fold/components/ui/sidebar.tsx:93](../../paper-fold/components/ui/sidebar.tsx#L93) | 반환: `!open` |
| **callback@93:64** `(open) =>`<br>[paper-fold/components/ui/sidebar.tsx:93](../../paper-fold/components/ui/sidebar.tsx#L93) | 반환: `!open` |
| **callback@97:19** `() =>`<br>[paper-fold/components/ui/sidebar.tsx:97](../../paper-fold/components/ui/sidebar.tsx#L97) | 호출 대상: `window.addEventListener`<br>반환: `() => window.removeEventListener("keydown", handleKeyDown)` |
| **handleKeyDown** `(event: KeyboardEvent) =>`<br>[paper-fold/components/ui/sidebar.tsx:98](../../paper-fold/components/ui/sidebar.tsx#L98) | 호출 대상: `event.preventDefault`, `toggleSidebar`<br>분기 조건: `event.key === SIDEBAR_KEYBOARD_SHORTCUT && (event.metaKey \|\| event.ctrlKey)` |
| **callback@109:12** `() =>`<br>[paper-fold/components/ui/sidebar.tsx:109](../../paper-fold/components/ui/sidebar.tsx#L109) | 호출 대상: `window.removeEventListener`<br>반환: `window.removeEventListener("keydown", handleKeyDown)` |
| **callback@117:5** `() =>`<br>[paper-fold/components/ui/sidebar.tsx:117](../../paper-fold/components/ui/sidebar.tsx#L117) | 반환: `({ state, open, setOpen, isMobile, openMobile, setOpenMobile, toggleSidebar, })` |
| **Sidebar** `function Sidebar({ side = "left", variant = "sidebar", collapsible = "offcanvas", className, children, ...props }: React.ComponentProps<"div"> & { side?: "left" \| "right" variant?: "sidebar" \| "floating" \| "inset" collapsible?: "offcanvas" \| "icon" \| "none" })`<br>[paper-fold/components/ui/sidebar.tsx:154](../../paper-fold/components/ui/sidebar.tsx#L154) | 호출 대상: `useSidebar`, `cn`<br>분기 조건: `collapsible === "none"`; `isMobile`; `state === "collapsed"`; `variant === "floating" \|\| variant === "inset"`; `side === "left"`<br>반환: `JSX 화면/컴포넌트` |
| **SidebarTrigger** `function SidebarTrigger({ className, onClick, ...props }: React.ComponentProps<typeof Button>)`<br>[paper-fold/components/ui/sidebar.tsx:256](../../paper-fold/components/ui/sidebar.tsx#L256) | 호출 대상: `useSidebar`, `cn`<br>반환: `JSX 화면/컴포넌트` |
| **callback@270:16** `(event) =>`<br>[paper-fold/components/ui/sidebar.tsx:270](../../paper-fold/components/ui/sidebar.tsx#L270) | 호출 대상: `onClick`, `toggleSidebar` |
| **SidebarRail** `function SidebarRail({ className, ...props }: React.ComponentProps<"button">)`<br>[paper-fold/components/ui/sidebar.tsx:282](../../paper-fold/components/ui/sidebar.tsx#L282) | 호출 대상: `useSidebar`, `cn`<br>반환: `JSX 화면/컴포넌트` |
| **SidebarInset** `function SidebarInset({ className, ...props }: React.ComponentProps<"main">)`<br>[paper-fold/components/ui/sidebar.tsx:307](../../paper-fold/components/ui/sidebar.tsx#L307) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **SidebarInput** `function SidebarInput({ className, ...props }: React.ComponentProps<typeof Input>)`<br>[paper-fold/components/ui/sidebar.tsx:321](../../paper-fold/components/ui/sidebar.tsx#L321) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **SidebarHeader** `function SidebarHeader({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/sidebar.tsx:335](../../paper-fold/components/ui/sidebar.tsx#L335) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **SidebarFooter** `function SidebarFooter({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/sidebar.tsx:346](../../paper-fold/components/ui/sidebar.tsx#L346) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **SidebarSeparator** `function SidebarSeparator({ className, ...props }: React.ComponentProps<typeof Separator>)`<br>[paper-fold/components/ui/sidebar.tsx:357](../../paper-fold/components/ui/sidebar.tsx#L357) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **SidebarContent** `function SidebarContent({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/sidebar.tsx:371](../../paper-fold/components/ui/sidebar.tsx#L371) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **SidebarGroup** `function SidebarGroup({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/sidebar.tsx:385](../../paper-fold/components/ui/sidebar.tsx#L385) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **SidebarGroupLabel** `function SidebarGroupLabel({ className, asChild = false, ...props }: React.ComponentProps<"div"> & { asChild?: boolean })`<br>[paper-fold/components/ui/sidebar.tsx:396](../../paper-fold/components/ui/sidebar.tsx#L396) | 호출 대상: `cn`<br>분기 조건: `asChild`<br>반환: `JSX 화면/컴포넌트` |
| **SidebarGroupAction** `function SidebarGroupAction({ className, asChild = false, ...props }: React.ComponentProps<"button"> & { asChild?: boolean })`<br>[paper-fold/components/ui/sidebar.tsx:417](../../paper-fold/components/ui/sidebar.tsx#L417) | 호출 대상: `cn`<br>분기 조건: `asChild`<br>반환: `JSX 화면/컴포넌트` |
| **SidebarGroupContent** `function SidebarGroupContent({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/sidebar.tsx:440](../../paper-fold/components/ui/sidebar.tsx#L440) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **SidebarMenu** `function SidebarMenu({ className, ...props }: React.ComponentProps<"ul">)`<br>[paper-fold/components/ui/sidebar.tsx:454](../../paper-fold/components/ui/sidebar.tsx#L454) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **SidebarMenuItem** `function SidebarMenuItem({ className, ...props }: React.ComponentProps<"li">)`<br>[paper-fold/components/ui/sidebar.tsx:465](../../paper-fold/components/ui/sidebar.tsx#L465) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **SidebarMenuButton** `function SidebarMenuButton({ asChild = false, isActive = false, variant = "default", size = "default", tooltip, className, ...props }: React.ComponentProps<"button"> & { asChild?: boolean isActive?: boolean tooltip?: string \| React.ComponentProps<typeof TooltipContent> } & VariantProps<typeof sidebarMenuButtonVariants>)`<br>[paper-fold/components/ui/sidebar.tsx:498](../../paper-fold/components/ui/sidebar.tsx#L498) | 호출 대상: `useSidebar`, `cn`, `sidebarMenuButtonVariants`<br>분기 조건: `asChild`; `!tooltip`; `typeof tooltip === "string"`<br>값 변경: `tooltip = { children: tooltip, }`<br>반환: `button`; `JSX 화면/컴포넌트` |
| **SidebarMenuAction** `function SidebarMenuAction({ className, asChild = false, showOnHover = false, ...props }: React.ComponentProps<"button"> & { asChild?: boolean showOnHover?: boolean })`<br>[paper-fold/components/ui/sidebar.tsx:548](../../paper-fold/components/ui/sidebar.tsx#L548) | 호출 대상: `cn`<br>분기 조건: `asChild`<br>반환: `JSX 화면/컴포넌트` |
| **SidebarMenuBadge** `function SidebarMenuBadge({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/sidebar.tsx:580](../../paper-fold/components/ui/sidebar.tsx#L580) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **SidebarMenuSkeleton** `function SidebarMenuSkeleton({ className, showIcon = false, ...props }: React.ComponentProps<"div"> & { showIcon?: boolean })`<br>[paper-fold/components/ui/sidebar.tsx:602](../../paper-fold/components/ui/sidebar.tsx#L602) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **SidebarMenuSub** `function SidebarMenuSub({ className, ...props }: React.ComponentProps<"ul">)`<br>[paper-fold/components/ui/sidebar.tsx:637](../../paper-fold/components/ui/sidebar.tsx#L637) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **SidebarMenuSubItem** `function SidebarMenuSubItem({ className, ...props }: React.ComponentProps<"li">)`<br>[paper-fold/components/ui/sidebar.tsx:652](../../paper-fold/components/ui/sidebar.tsx#L652) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **SidebarMenuSubButton** `function SidebarMenuSubButton({ asChild = false, size = "md", isActive = false, className, ...props }: React.ComponentProps<"a"> & { asChild?: boolean size?: "sm" \| "md" isActive?: boolean })`<br>[paper-fold/components/ui/sidebar.tsx:666](../../paper-fold/components/ui/sidebar.tsx#L666) | 호출 대상: `cn`<br>분기 조건: `asChild`<br>반환: `JSX 화면/컴포넌트` |

### skeleton.tsx

소스: [paper-fold/components/ui/skeleton.tsx](../../paper-fold/components/ui/skeleton.tsx)

skeleton UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Skeleton }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Skeleton** `function Skeleton({ className, ...props }: React.ComponentProps<"div">)`<br>[paper-fold/components/ui/skeleton.tsx:3](../../paper-fold/components/ui/skeleton.tsx#L3) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### slider.tsx

소스: [paper-fold/components/ui/slider.tsx](../../paper-fold/components/ui/slider.tsx)

slider UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Slider }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Slider** `function Slider({ className, defaultValue, value, min = 0, max = 100, ...props }: React.ComponentProps<typeof SliderPrimitive.Root>)`<br>[paper-fold/components/ui/slider.tsx:8](../../paper-fold/components/ui/slider.tsx#L8) | 호출 대상: `React.useMemo`, `cn`, `Array.from`<br>반환: `JSX 화면/컴포넌트` |
| **callback@17:5** `() =>`<br>[paper-fold/components/ui/slider.tsx:17](../../paper-fold/components/ui/slider.tsx#L17) | 호출 대상: `Array.isArray`<br>분기 조건: `Array.isArray(value)`; `Array.isArray(defaultValue)`<br>반환: `Array.isArray(value) ? value : Array.isArray(defaultValue) ? defaultValue : [min, max]` |
| **callback@52:47** `(_, index) =>`<br>[paper-fold/components/ui/slider.tsx:52](../../paper-fold/components/ui/slider.tsx#L52) | 반환: `( <SliderPrimitive.Thumb data-slot="slider-thumb" key={index} className="block size-4 shrink-0 rounded-full border border-primary bg-white shadow-sm ring-ring/50 transition-[color,box-shadow] hover:ring-4 focus-visible:ring-4 focus-visible:outline-hidden disabled:pointer-events-none disabled:opacity-50" /> )` |

### sonner.tsx

소스: [paper-fold/components/ui/sonner.tsx](../../paper-fold/components/ui/sonner.tsx)

sonner UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Toaster }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Toaster** `({ ...props }: ToasterProps) =>`<br>[paper-fold/components/ui/sonner.tsx:13](../../paper-fold/components/ui/sonner.tsx#L13) | 호출 대상: `useTheme`<br>반환: `JSX 화면/컴포넌트` |

### spinner.tsx

소스: [paper-fold/components/ui/spinner.tsx](../../paper-fold/components/ui/spinner.tsx)

spinner UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Spinner }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Spinner** `function Spinner({ className, ...props }: React.ComponentProps<"svg">)`<br>[paper-fold/components/ui/spinner.tsx:5](../../paper-fold/components/ui/spinner.tsx#L5) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### switch.tsx

소스: [paper-fold/components/ui/switch.tsx](../../paper-fold/components/ui/switch.tsx)

switch UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Switch }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Switch** `function Switch({ className, size = "default", ...props }: React.ComponentProps<typeof SwitchPrimitive.Root> & { size?: "sm" \| "default" })`<br>[paper-fold/components/ui/switch.tsx:8](../../paper-fold/components/ui/switch.tsx#L8) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### table.tsx

소스: [paper-fold/components/ui/table.tsx](../../paper-fold/components/ui/table.tsx)

table UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Table, TableHeader, TableBody, TableFooter, TableHead, TableRow, TableCell, TableCaption, }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Table** `function Table({ className, ...props }: React.ComponentProps<"table">)`<br>[paper-fold/components/ui/table.tsx:7](../../paper-fold/components/ui/table.tsx#L7) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **TableHeader** `function TableHeader({ className, ...props }: React.ComponentProps<"thead">)`<br>[paper-fold/components/ui/table.tsx:22](../../paper-fold/components/ui/table.tsx#L22) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **TableBody** `function TableBody({ className, ...props }: React.ComponentProps<"tbody">)`<br>[paper-fold/components/ui/table.tsx:32](../../paper-fold/components/ui/table.tsx#L32) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **TableFooter** `function TableFooter({ className, ...props }: React.ComponentProps<"tfoot">)`<br>[paper-fold/components/ui/table.tsx:42](../../paper-fold/components/ui/table.tsx#L42) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **TableRow** `function TableRow({ className, ...props }: React.ComponentProps<"tr">)`<br>[paper-fold/components/ui/table.tsx:55](../../paper-fold/components/ui/table.tsx#L55) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **TableHead** `function TableHead({ className, ...props }: React.ComponentProps<"th">)`<br>[paper-fold/components/ui/table.tsx:68](../../paper-fold/components/ui/table.tsx#L68) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **TableCell** `function TableCell({ className, ...props }: React.ComponentProps<"td">)`<br>[paper-fold/components/ui/table.tsx:81](../../paper-fold/components/ui/table.tsx#L81) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **TableCaption** `function TableCaption({ className, ...props }: React.ComponentProps<"caption">)`<br>[paper-fold/components/ui/table.tsx:94](../../paper-fold/components/ui/table.tsx#L94) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### tabs.tsx

소스: [paper-fold/components/ui/tabs.tsx](../../paper-fold/components/ui/tabs.tsx)

tabs UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Tabs, TabsList, TabsTrigger, TabsContent, tabsListVariants }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Tabs** `function Tabs({ className, orientation = "horizontal", ...props }: React.ComponentProps<typeof TabsPrimitive.Root>)`<br>[paper-fold/components/ui/tabs.tsx:9](../../paper-fold/components/ui/tabs.tsx#L9) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **TabsList** `function TabsList({ className, variant = "default", ...props }: React.ComponentProps<typeof TabsPrimitive.List> & VariantProps<typeof tabsListVariants>)`<br>[paper-fold/components/ui/tabs.tsx:43](../../paper-fold/components/ui/tabs.tsx#L43) | 호출 대상: `cn`, `tabsListVariants`<br>반환: `JSX 화면/컴포넌트` |
| **TabsTrigger** `function TabsTrigger({ className, ...props }: React.ComponentProps<typeof TabsPrimitive.Trigger>)`<br>[paper-fold/components/ui/tabs.tsx:59](../../paper-fold/components/ui/tabs.tsx#L59) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **TabsContent** `function TabsContent({ className, ...props }: React.ComponentProps<typeof TabsPrimitive.Content>)`<br>[paper-fold/components/ui/tabs.tsx:78](../../paper-fold/components/ui/tabs.tsx#L78) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### textarea.tsx

소스: [paper-fold/components/ui/textarea.tsx](../../paper-fold/components/ui/textarea.tsx)

textarea UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Textarea }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Textarea** `function Textarea({ className, ...props }: React.ComponentProps<"textarea">)`<br>[paper-fold/components/ui/textarea.tsx:5](../../paper-fold/components/ui/textarea.tsx#L5) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

### toggle-group.tsx

소스: [paper-fold/components/ui/toggle-group.tsx](../../paper-fold/components/ui/toggle-group.tsx)

toggle-group UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { ToggleGroup, ToggleGroupItem }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **ToggleGroup** `function ToggleGroup({ className, variant, size, spacing = 0, children, ...props }: React.ComponentProps<typeof ToggleGroupPrimitive.Root> & VariantProps<typeof toggleVariants> & { spacing?: number })`<br>[paper-fold/components/ui/toggle-group.tsx:20](../../paper-fold/components/ui/toggle-group.tsx#L20) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |
| **ToggleGroupItem** `function ToggleGroupItem({ className, children, variant, size, ...props }: React.ComponentProps<typeof ToggleGroupPrimitive.Item> & VariantProps<typeof toggleVariants>)`<br>[paper-fold/components/ui/toggle-group.tsx:51](../../paper-fold/components/ui/toggle-group.tsx#L51) | 호출 대상: `React.useContext`, `cn`, `toggleVariants`<br>반환: `JSX 화면/컴포넌트` |

### toggle.tsx

소스: [paper-fold/components/ui/toggle.tsx](../../paper-fold/components/ui/toggle.tsx)

toggle UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Toggle, toggleVariants }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **Toggle** `function Toggle({ className, variant, size, ...props }: React.ComponentProps<typeof TogglePrimitive.Root> & VariantProps<typeof toggleVariants>)`<br>[paper-fold/components/ui/toggle.tsx:31](../../paper-fold/components/ui/toggle.tsx#L31) | 호출 대상: `cn`, `toggleVariants`<br>반환: `JSX 화면/컴포넌트` |

### tooltip.tsx

소스: [paper-fold/components/ui/tooltip.tsx](../../paper-fold/components/ui/tooltip.tsx)

tooltip UI 프리미티브. props·스타일·접근성 속성을 결합해 재사용 컴포넌트를 제공한다. 실제 앱 사용 여부는 import에 따라 달라진다.

재노출: `export { Tooltip, TooltipTrigger, TooltipContent, TooltipProvider }`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **TooltipProvider** `function TooltipProvider({ delayDuration = 0, ...props }: React.ComponentProps<typeof TooltipPrimitive.Provider>)`<br>[paper-fold/components/ui/tooltip.tsx:8](../../paper-fold/components/ui/tooltip.tsx#L8) | 반환: `JSX 화면/컴포넌트` |
| **Tooltip** `function Tooltip({ ...props }: React.ComponentProps<typeof TooltipPrimitive.Root>)`<br>[paper-fold/components/ui/tooltip.tsx:21](../../paper-fold/components/ui/tooltip.tsx#L21) | 반환: `JSX 화면/컴포넌트` |
| **TooltipTrigger** `function TooltipTrigger({ ...props }: React.ComponentProps<typeof TooltipPrimitive.Trigger>)`<br>[paper-fold/components/ui/tooltip.tsx:27](../../paper-fold/components/ui/tooltip.tsx#L27) | 반환: `JSX 화면/컴포넌트` |
| **TooltipContent** `function TooltipContent({ className, sideOffset = 0, children, ...props }: React.ComponentProps<typeof TooltipPrimitive.Content>)`<br>[paper-fold/components/ui/tooltip.tsx:33](../../paper-fold/components/ui/tooltip.tsx#L33) | 호출 대상: `cn`<br>반환: `JSX 화면/컴포넌트` |

## paper-fold/db

### index.ts

소스: [paper-fold/db/index.ts](../../paper-fold/db/index.ts)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **getDb** `export function getDb()`<br>[paper-fold/db/index.ts:5](../../paper-fold/db/index.ts#L5) | 호출 대상: `drizzle`<br>분기 조건: `!env.DB`<br>예외: `new Error( "Cloudflare D1 binding ˋDBˋ is unavailable. Set the ˋd1ˋ field in .openai/hosting.json to ˋDBˋ or let your control plane inject the real binding values before using the database." )`<br>반환: `drizzle(env.DB, { schema })` |

### schema.ts

소스: [paper-fold/db/schema.ts](../../paper-fold/db/schema.ts)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

직접 실행 함수 없음. 선언·상수·스타일/구성값 또는 타입 계약 모듈이다.

## paper-fold

### drizzle.config.ts

소스: [paper-fold/drizzle.config.ts](../../paper-fold/drizzle.config.ts)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

직접 실행 함수 없음. 선언·상수·스타일/구성값 또는 타입 계약 모듈이다.

### eslint.config.mjs

소스: [paper-fold/eslint.config.mjs](../../paper-fold/eslint.config.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

직접 실행 함수 없음. 선언·상수·스타일/구성값 또는 타입 계약 모듈이다.

## paper-fold/examples/d1/app/api/notes

### route.ts

소스: [paper-fold/examples/d1/app/api/notes/route.ts](../../paper-fold/examples/d1/app/api/notes/route.ts)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **toRouteErrorMessage** `function toRouteErrorMessage(error: unknown)`<br>[paper-fold/examples/d1/app/api/notes/route.ts:5](../../paper-fold/examples/d1/app/api/notes/route.ts#L5) | 호출 대상: `combined.includes`<br>분기 조건: `error instanceof Error`; `error instanceof Error && error.cause instanceof Error`; `combined.includes("no such table") \|\| combined.includes('from "notes"')`<br>반환: `"The notes table is unavailable. Generate the migration locally with ˋnpm run db:generateˋ, then deploy so the platform can apply the generated SQL to the real D1 database."`; `message` |
| **GET** `export async function GET()`<br>[paper-fold/examples/d1/app/api/notes/route.ts:18](../../paper-fold/examples/d1/app/api/notes/route.ts#L18) | 호출 대상: `getDb`, `db .select() .from(notes) .orderBy(desc(notes.createdAt), desc(notes.id)) .limit`, `db .select() .from(notes) .orderBy`, `db .select() .from`, `db .select`, `desc`, `Response.json`, `toRouteErrorMessage`<br>반환: `Response.json({ notes: rows })`; `Response.json( { error: toRouteErrorMessage(error) }, { status: 500 } )` |
| **POST** `export async function POST(request: Request)`<br>[paper-fold/examples/d1/app/api/notes/route.ts:36](../../paper-fold/examples/d1/app/api/notes/route.ts#L36) | 호출 대상: `request.json`, `payload.title?.trim`, `payload.content?.trim`, `Response.json`, `getDb`, `db.insert(notes).values({ title, content }).returning`, `db.insert(notes).values`, `db.insert`, `toRouteErrorMessage`<br>분기 조건: `!title`<br>반환: `Response.json({ error: "title is required" }, { status: 400 })`; `Response.json({ note }, { status: 201 })`; `Response.json( { error: toRouteErrorMessage(error) }, { status: 500 } )` |

## paper-fold/examples/d1/db

### schema.ts

소스: [paper-fold/examples/d1/db/schema.ts](../../paper-fold/examples/d1/db/schema.ts)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

직접 실행 함수 없음. 선언·상수·스타일/구성값 또는 타입 계약 모듈이다.

## paper-fold/hooks

### use-mobile.ts

소스: [paper-fold/hooks/use-mobile.ts](../../paper-fold/hooks/use-mobile.ts)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **useIsMobile** `export function useIsMobile()`<br>[paper-fold/hooks/use-mobile.ts:5](../../paper-fold/hooks/use-mobile.ts#L5) | 호출 대상: `React.useState`, `React.useEffect`<br>반환: `!!isMobile` |
| **callback@8:19** `() =>`<br>[paper-fold/hooks/use-mobile.ts:8](../../paper-fold/hooks/use-mobile.ts#L8) | 호출 대상: `window.matchMedia`, `mql.addEventListener`, `setIsMobile`<br>반환: `() => mql.removeEventListener("change", onChange)` |
| **onChange** `() =>`<br>[paper-fold/hooks/use-mobile.ts:10](../../paper-fold/hooks/use-mobile.ts#L10) | 호출 대상: `setIsMobile` |
| **callback@15:12** `() =>`<br>[paper-fold/hooks/use-mobile.ts:15](../../paper-fold/hooks/use-mobile.ts#L15) | 호출 대상: `mql.removeEventListener`<br>반환: `mql.removeEventListener("change", onChange)` |

## paper-fold/lib

### connector-context.ts

소스: [paper-fold/lib/connector-context.ts](../../paper-fold/lib/connector-context.ts)

Sites 커넥터 호출 계약·요청 컨텍스트·오류·로컬 미리보기 연결을 제공하는 기반 모듈.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **runWithConnectorBinding** `export function runWithConnectorBinding<T>( binding: ConnectorBinding \| undefined, run: () => T, ): T`<br>[paper-fold/lib/connector-context.ts:8](../../paper-fold/lib/connector-context.ts#L8) | 호출 대상: `bindings.run`<br>반환: `bindings.run(binding, run)` |
| **getConnectorBinding** `export function getConnectorBinding(): ConnectorBinding \| undefined`<br>[paper-fold/lib/connector-context.ts:15](../../paper-fold/lib/connector-context.ts#L15) | 호출 대상: `bindings.getStore`<br>반환: `bindings.getStore()` |

### connector-contract.mts

소스: [paper-fold/lib/connector-contract.mts](../../paper-fold/lib/connector-contract.mts)

Sites 커넥터 호출 계약·요청 컨텍스트·오류·로컬 미리보기 연결을 제공하는 기반 모듈.

<details><summary>타입·인터페이스·enum</summary>

- `export type Json = \| null \| boolean \| number \| string \| Json[] \| { [key: string]: Json };`
- `export type ConnectorFailureStatus = \| "invalid_request" \| "request_context_expired" \| "reauthentication_required" \| "connector_access_disabled" \| "tool_not_found" \| "tool_not_allowed" \| "rate_limited" \| "tool_error" \| "upstream_error" \| "internal_error" // Starter-only: no runtime capability or active local preview session. \| "binding_unavailable";`
- `export type ConnectorContent = { content: Array<{ type: string; [key: string]: Json }>; structuredContent?: Json; };`
- `export type ConnectorResult = \| { status: "success"; result: ConnectorContent; requestId?: string; } \| { status: ConnectorFailureStatus; message: string; requestId?: string; retryAfterMs?: number; result?: ConnectorContent; };`
- `export type ConnectorBinding = { invoke( connectorId: string, actionName: string, args: { [key: string]: Json }, ): Promise<ConnectorResult>; getContext?(): Promise<ConnectorContext>; };`
- `export type ConnectorContext = \| { status: "success"; connectors: Array<{ connectorId: string; policy: "enabled" \| "disabled"; tools: Array<{ actionName: string; description?: string; inputSchema: Record<string, Json>; }> \| null; }>; } \| { status: \| "request_context_expired" \| "internal_error" \| "binding_unavailable" \| "upstream_error"; };`

</details>

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **createConnectors** `export function createConnectors(binding: ConnectorBinding \| undefined)`<br>[paper-fold/lib/connector-contract.mts:76](../../paper-fold/lib/connector-contract.mts#L76) | 반환: `{ async getContext(): Promise<ConnectorContext> { if (typeof window !== "undefined") { throw new Error( "Connected apps are only available in Site server routes.", ); } try { if (!binding?.getContext) return { status: "binding_unavailable" }; const context = await binding.getContext(); if ( context?.status === "success" && Array.isArray(context.connectors…` |
| **getContext** `async getContext(): Promise<ConnectorContext>`<br>[paper-fold/lib/connector-contract.mts:78](../../paper-fold/lib/connector-contract.mts#L78) | 호출 대상: `binding.getContext`, `Array.isArray`, `context.connectors.map`<br>분기 조건: `typeof window !== "undefined"`; `!binding?.getContext`; `context?.status === "success" && Array.isArray(context.connectors)`<br>예외: `new Error( "Connected apps are only available in Site server routes.", )`<br>반환: `{ status: "binding_unavailable" }`; `{ status: "success", connectors: context.connectors.map((connector) => { if ( !connector \|\| typeof connector.connectorId !== "string" \|\| !["enabled", "disabled"].includes(connector.policy) \|\| (connector.tools !== null && !Array.isArray(connector.tools)) ) { throw new Error("Invalid connector context"); } return { connectorId: connector.connectorId, policy…`; `{ status: context.status }`; `{ status: "upstream_error" }` |
| **callback@93:48** `(connector) =>`<br>[paper-fold/lib/connector-contract.mts:93](../../paper-fold/lib/connector-contract.mts#L93) | 호출 대상: `["enabled", "disabled"].includes`, `Array.isArray`, `connector.tools?.map`<br>분기 조건: `!connector \|\| typeof connector.connectorId !== "string" \|\| !["enabled", "disabled"].includes(connector.policy) \|\| (connector.tools !== null && !Array.isArray(connector.tools))`<br>예외: `new Error("Invalid connector context")`<br>반환: `{ connectorId: connector.connectorId, policy: connector.policy, tools: connector.tools?.map((tool) => { if ( !tool \|\| typeof tool.actionName !== "string" \|\| (tool.description !== undefined && typeof tool.description !== "string") \|\| !tool.inputSchema \|\| typeof tool.inputSchema !== "object" \|\| Array.isArray(tool.inputSchema) ) { throw new Error("Invalid co…` |
| **callback@106:40** `(tool) =>`<br>[paper-fold/lib/connector-contract.mts:106](../../paper-fold/lib/connector-contract.mts#L106) | 호출 대상: `Array.isArray`<br>분기 조건: `!tool \|\| typeof tool.actionName !== "string" \|\| (tool.description !== undefined && typeof tool.description !== "string") \|\| !tool.inputSchema \|\| typeof tool.inputSchema !== "object" \|\| Array.isArray(tool.inputSchema)`; `tool.description !== undefined`<br>예외: `new Error("Invalid connector tool")`<br>반환: `{ actionName: tool.actionName, ...(tool.description !== undefined ? { description: tool.description } : {}), inputSchema: tool.inputSchema, }` |
| **invoke** `async invoke( connectorId: string, actionName: string, args: { [key: string]: Json }, ): Promise<ConnectorResult>`<br>[paper-fold/lib/connector-contract.mts:143](../../paper-fold/lib/connector-contract.mts#L143) | 호출 대상: `binding.invoke`<br>분기 조건: `typeof window !== "undefined"`; `!binding`<br>예외: `new Error( "Connected apps are only available in Site server routes.", )`<br>반환: `{ status: "binding_unavailable", message: "This runtime does not provide connected apps for this request.", }`; `await binding.invoke(connectorId, actionName, args)`; `{ status: "upstream_error", message: "The app did not return a confirmed result. The action may have completed; check before trying again.", }` |

### connector-errors.mts

소스: [paper-fold/lib/connector-errors.mts](../../paper-fold/lib/connector-errors.mts)

Sites 커넥터 호출 계약·요청 컨텍스트·오류·로컬 미리보기 연결을 제공하는 기반 모듈.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **connectorResponse** `export function connectorResponse(result: unknown): Response`<br>[paper-fold/lib/connector-errors.mts:4](../../paper-fold/lib/connector-errors.mts#L4) | 호출 대상: `z .string() .regex(/^[A-Za-z0-9._:-]{1,128}$/) .optional() .catch`, `z .string() .regex(/^[A-Za-z0-9._:-]{1,128}$/) .optional`, `z .string() .regex`, `z .string`, `z.never().optional`, `z.never`, `z.object`, `z.array`, `z.object({ type: z.string() }).catchall`, `z.string`, `z.json`, `z.json().optional`, `z .string() .min(1) .refine`, `z .string() .min`, `z.string().min`, `z.number().int().nonnegative().safe().optional`, `z.number().int().nonnegative().safe`, `z.number().int().nonnegative`, `z.number().int`, `z.number`, `content.optional`, `z.literal`, `schema.safeParse`, `Response.json`<br>분기 조건: `result !== null && typeof result === "object" && "status" in result && result.status === "success"`; `parsed.success`<br>반환: `Response.json(parsed.data, { headers: { "Cache-Control": "private, no-store" }, })`; `Response.json( { status: "upstream_error", message: "The app did not return a confirmed result. The action may have completed; check before trying again.", }, { status: 502, headers: { "Cache-Control": "private, no-store" } }, )` |
| **callback@30:17** `(value) =>`<br>[paper-fold/lib/connector-errors.mts:30](../../paper-fold/lib/connector-errors.mts#L30) | 반환: `value !== "success"` |
| **connectorErrorRecovery** `export function connectorErrorRecovery( error: { status: string; message: string }, connectorName: string, reconnectHref: string, ): { message: string; action?: { label: string; href: string } }`<br>[paper-fold/lib/connector-errors.mts:70](../../paper-fold/lib/connector-errors.mts#L70) | 분기 조건: `error.status === "reauthentication_required"`<br>반환: `{ message: error.message, action: { label: ˋConnect ${connectorName}ˋ, href: reconnectHref }, }`; `{ message: error.message }` |

### connector-preview.d.ts

소스: [paper-fold/lib/connector-preview.d.ts](../../paper-fold/lib/connector-preview.d.ts)

Sites 커넥터 호출 계약·요청 컨텍스트·오류·로컬 미리보기 연결을 제공하는 기반 모듈.

<details><summary>타입·인터페이스·enum</summary>

- `interface Env { CONNECTORS?: import("./connector-contract.mjs").ConnectorBinding; }`

</details>

직접 실행 함수 없음. 선언·상수·스타일/구성값 또는 타입 계약 모듈이다.

### connectors.ts

소스: [paper-fold/lib/connectors.ts](../../paper-fold/lib/connectors.ts)

Sites 커넥터 호출 계약·요청 컨텍스트·오류·로컬 미리보기 연결을 제공하는 기반 모듈.

재노출: `export type { ConnectorContext, ConnectorResult, ConnectorFailureStatus, Json, } from "./connector-contract.mjs";`

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **connectorsForRequest** `export function connectorsForRequest()`<br>[paper-fold/lib/connectors.ts:5](../../paper-fold/lib/connectors.ts#L5) | 호출 대상: `createConnectors`, `getConnectorBinding`<br>반환: `createConnectors(getConnectorBinding())` |

### physics.ts

소스: [paper-fold/lib/physics.ts](../../paper-fold/lib/physics.ts)

종이 너비·높이를 mm로 변환하고 각 x/y 접기마다 두께와 곡률 비용을 적용한다. 더 접을 수 없는 길이면 거절한다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **simulate** `export function simulate(width:number,height:number,thickness:number,moves:string[])`<br>[paper-fold/lib/physics.ts:1](../../paper-fold/lib/physics.ts#L1) | 분기 조건: `axis!=='x'&&axis!=='y'`; `axis==='x'`; `length<=Math.PI*t*2`<br>값 변경: `w=(w-Math.PI*t)/2`; `h=(h-Math.PI*t)/2`; `t*=2`<br>예외: `new Error('잘못된 접기 방향')`; `new Error('이 방향으로는 더 접을 수 없어요.')`<br>반환: `{w,h,t}` |

### utils.ts

소스: [paper-fold/lib/utils.ts](../../paper-fold/lib/utils.ts)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **cn** `export function cn(...inputs: ClassValue[]): string`<br>[paper-fold/lib/utils.ts:4](../../paper-fold/lib/utils.ts#L4) | 호출 대상: `twMerge`, `clsx`<br>반환: `twMerge(clsx(inputs))` |

## paper-fold

### next-env.d.ts

소스: [paper-fold/next-env.d.ts](../../paper-fold/next-env.d.ts)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

직접 실행 함수 없음. 선언·상수·스타일/구성값 또는 타입 계약 모듈이다.

### next.config.ts

소스: [paper-fold/next.config.ts](../../paper-fold/next.config.ts)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

직접 실행 함수 없음. 선언·상수·스타일/구성값 또는 타입 계약 모듈이다.

### postcss.config.mjs

소스: [paper-fold/postcss.config.mjs](../../paper-fold/postcss.config.mjs)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

직접 실행 함수 없음. 선언·상수·스타일/구성값 또는 타입 계약 모듈이다.

## paper-fold/scripts/connector-preview

### connector-preview-session.mjs

소스: [paper-fold/scripts/connector-preview/connector-preview-session.mjs](../../paper-fold/scripts/connector-preview/connector-preview-session.mjs)

개발·검증·설치 실행 보조 스크립트. 함수별 호출과 조건을 아래에 기록했다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **callback@52:15** `([, value]) =>`<br>[paper-fold/scripts/connector-preview/connector-preview-session.mjs:52](../../paper-fold/scripts/connector-preview/connector-preview-session.mjs#L52) | 반환: `value !== undefined` |
| **callback@53:12** `([key, value]) =>`<br>[paper-fold/scripts/connector-preview/connector-preview-session.mjs:53](../../paper-fold/scripts/connector-preview/connector-preview-session.mjs#L53) | 호출 대상: `Number`<br>반환: `[key, Number(value)]` |
| **callback@65:3** `(message) =>`<br>[paper-fold/scripts/connector-preview/connector-preview-session.mjs:65](../../paper-fold/scripts/connector-preview/connector-preview-session.mjs#L65) | 반환: `new Promise((resolve, reject) => { process.stdout.write(ˋ${JSON.stringify(message)}\nˋ, (error) => error ? reject(error) : resolve(), ); })` |
| **callback@66:17** `(resolve, reject) =>`<br>[paper-fold/scripts/connector-preview/connector-preview-session.mjs:66](../../paper-fold/scripts/connector-preview/connector-preview-session.mjs#L66) | 호출 대상: `process.stdout.write`, `JSON.stringify` |
| **callback@67:60** `(error) =>`<br>[paper-fold/scripts/connector-preview/connector-preview-session.mjs:67](../../paper-fold/scripts/connector-preview/connector-preview-session.mjs#L67) | 호출 대상: `reject`, `resolve`<br>분기 조건: `error`<br>반환: `error ? reject(error) : resolve()` |
| **emit** `(method, params) =>`<br>[paper-fold/scripts/connector-preview/connector-preview-session.mjs:72](../../paper-fold/scripts/connector-preview/connector-preview-session.mjs#L72) | 호출 대상: `rpc.notify`<br>반환: `rpc.notify(method, params)` |
| **callback@76:21** `(grant) =>`<br>[paper-fold/scripts/connector-preview/connector-preview-session.mjs:76](../../paper-fold/scripts/connector-preview/connector-preview-session.mjs#L76) | 반환: `({ ...grant, async invoke(args) { const requestId = randomUUID(); // JSON-RPC owns response matching and pending-call cleanup. Do not put an // RPC timeout here: uncertain calls occupy their slot until they settle. const response = await rpc.requestAdvanced({ jsonrpc: "2.0", id: requestId, method: "invoke", params: { connectorId: grant.connectorId, action…` |
| **invoke** `async invoke(args)`<br>[paper-fold/scripts/connector-preview/connector-preview-session.mjs:78](../../paper-fold/scripts/connector-preview/connector-preview-session.mjs#L78) | 호출 대상: `randomUUID`, `rpc.requestAdvanced`, `emit`, `new Date().toISOString`<br>분기 조건: `!closing`; `response.error`<br>예외: `new Error("The agent did not confirm a connector result.")`<br>반환: `response.result` |
| **callback@111:44** `(grant) =>`<br>[paper-fold/scripts/connector-preview/connector-preview-session.mjs:111](../../paper-fold/scripts/connector-preview/connector-preview-session.mjs#L111) | 반환: `grant.connectorId` |
| **serve** `async function serve(name)`<br>[paper-fold/scripts/connector-preview/connector-preview-session.mjs:120](../../paper-fold/scripts/connector-preview/connector-preview-session.mjs#L120) | 호출 대상: `active.add`, `readFile`, `path.join`, `binding.fetch`, `name.replace`, `writeFile`, `response.text`, `rename`, `rm`, `active.delete`<br>분기 조건: `!closing` |
| **callback@145:28** `async () =>`<br>[paper-fold/scripts/connector-preview/connector-preview-session.mjs:145](../../paper-fold/scripts/connector-preview/connector-preview-session.mjs#L145) | 호출 대상: `readdir`, `/^[0-9a-f-]{36}\.request$/.test`, `active.has`, `serve`, `emit`, `close`<br>분기 조건: `closing \|\| scanning`; `/^[0-9a-f-]{36}\.request$/.test(name) && !active.has(name)`; `!closing`<br>값 변경: `scanning = true`; `scanning = false` |
| **callback@165:18** `() =>`<br>[paper-fold/scripts/connector-preview/connector-preview-session.mjs:165](../../paper-fold/scripts/connector-preview/connector-preview-session.mjs#L165) | 호출 대상: `close` |
| **callback@170:18** `(line) =>`<br>[paper-fold/scripts/connector-preview/connector-preview-session.mjs:170](../../paper-fold/scripts/connector-preview/connector-preview-session.mjs#L170) | 호출 대상: `driverMessageSchema.parse`, `JSON.parse`, `close`, `rpc.receive`, `emit`<br>분기 조건: `message.method === "stop"` |
| **close** `async function close()`<br>[paper-fold/scripts/connector-preview/connector-preview-session.mjs:182](../../paper-fold/scripts/connector-preview/connector-preview-session.mjs#L182) | 호출 대상: `clearInterval`, `clearTimeout`, `binding.close`, `rpc.rejectAllPendingRequests`, `rm`, `process.stdin.setRawMode`, `input.close`, `process.stdin.pause`, `emit`<br>분기 조건: `closing`; `process.stdin.isTTY`<br>값 변경: `closing = true` |
| **callback@196:19** `() =>`<br>[paper-fold/scripts/connector-preview/connector-preview-session.mjs:196](../../paper-fold/scripts/connector-preview/connector-preview-session.mjs#L196) | 호출 대상: `close` |
| **callback@199:26** `(chunk) =>`<br>[paper-fold/scripts/connector-preview/connector-preview-session.mjs:199](../../paper-fold/scripts/connector-preview/connector-preview-session.mjs#L199) | 호출 대상: `chunk.includes`, `close`<br>분기 조건: `chunk.includes(3)` |
| **callback@202:23** `() =>`<br>[paper-fold/scripts/connector-preview/connector-preview-session.mjs:202](../../paper-fold/scripts/connector-preview/connector-preview-session.mjs#L202) | 호출 대상: `close` |
| **callback@205:22** `() =>`<br>[paper-fold/scripts/connector-preview/connector-preview-session.mjs:205](../../paper-fold/scripts/connector-preview/connector-preview-session.mjs#L205) | 호출 대상: `close` |

### host-binding.mjs

소스: [paper-fold/scripts/connector-preview/host-binding.mjs](../../paper-fold/scripts/connector-preview/host-binding.mjs)

개발·검증·설치 실행 보조 스크립트. 함수별 호출과 조건을 아래에 기록했다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **failure** `(status) =>`<br>[paper-fold/scripts/connector-preview/host-binding.mjs:28](../../paper-fold/scripts/connector-preview/host-binding.mjs#L28) | 반환: `({ status, message: messages[status] })` |
| **reply** `(result) =>`<br>[paper-fold/scripts/connector-preview/host-binding.mjs:29](../../paper-fold/scripts/connector-preview/host-binding.mjs#L29) | 호출 대상: `Response.json`<br>반환: `Response.json(result, { headers: { "Cache-Control": "no-store" } })` |
| **createPreviewBinding** `export function createPreviewBinding({ tools, ...options })`<br>[paper-fold/scripts/connector-preview/host-binding.mjs:45](../../paper-fold/scripts/connector-preview/host-binding.mjs#L45) | 호출 대상: `sessionOptionsSchema.parse`, `grantSchema.safeParse`, `JSON.stringify`, `grants.has`, `grants.set`, `Date.now`, `setMaxListeners`, `setTimeout`, `expiry?.unref`<br>분기 조건: `!grantSchema.safeParse(grant).success \|\| typeof invoke !== "function"`; `grants.has(key)`; `lifetimeMs === undefined`<br>예외: `new Error( "Preview tools must be authenticated, resolved read actions.", )`; `new Error( "Ambiguous connector action; the host must resolve its connection first.", )`<br>반환: `{ close() { clearTimeout(expiry); ended.abort(); }, async fetch(request) { if (ended.signal.aborted \|\| Date.now() >= expiresAt) return reply(failure("binding_unavailable")); if ( request.method !== "POST" \|\| new URL(request.url).pathname !== "/invoke" ) return reply(failure("invalid_request")); let call; try { const body = await readBounded(request, 65536…` |
| **callback@69:20** `() =>`<br>[paper-fold/scripts/connector-preview/host-binding.mjs:69](../../paper-fold/scripts/connector-preview/host-binding.mjs#L69) | 호출 대상: `ended.abort`<br>반환: `ended.abort()` |
| **close** `close()`<br>[paper-fold/scripts/connector-preview/host-binding.mjs:75](../../paper-fold/scripts/connector-preview/host-binding.mjs#L75) | 호출 대상: `clearTimeout`, `ended.abort` |
| **fetch** `async fetch(request)`<br>[paper-fold/scripts/connector-preview/host-binding.mjs:79](../../paper-fold/scripts/connector-preview/host-binding.mjs#L79) | 호출 대상: `Date.now`, `reply`, `failure`, `readBounded`, `invocationSchema.parse`, `JSON.parse`, `grants.get`, `JSON.stringify`, `Promise.race`, `Promise.resolve() .then(() => invoke(call.arguments)) .then(publicResult) .finally`, `Promise.resolve() .then(() => invoke(call.arguments)) .then`, `Promise.resolve() .then`, `Promise.resolve`, `new TextEncoder().encode`, `clearTimeout`, `ended.signal.removeEventListener`<br>분기 조건: `ended.signal.aborted \|\| Date.now() >= expiresAt`; `request.method !== "POST" \|\| new URL(request.url).pathname !== "/invoke"`; `!invoke \|\| remaining === 0`; `active >= maxConcurrent`; `new TextEncoder().encode(JSON.stringify(result)).byteLength > 8 * 1024 * 1024`<br>값 변경: `call = invocationSchema.parse(JSON.parse(body))`<br>반환: `reply(failure("binding_unavailable"))`; `reply(failure("invalid_request"))`; `reply(failure("tool_not_allowed"))`; `reply(failure("rate_limited"))`; `reply(failure("upstream_error"))`; `reply(result)` |
| **callback@111:19** `() =>`<br>[paper-fold/scripts/connector-preview/host-binding.mjs:111](../../paper-fold/scripts/connector-preview/host-binding.mjs#L111) | 호출 대상: `invoke`<br>반환: `invoke(call.arguments)` |
| **callback@113:22** `() =>`<br>[paper-fold/scripts/connector-preview/host-binding.mjs:113](../../paper-fold/scripts/connector-preview/host-binding.mjs#L113) | 직접 실행 본문 없음. 인터페이스 계약/추상 선언이거나 빈 초기화·구현이다. |
| **callback@116:23** `(resolve) =>`<br>[paper-fold/scripts/connector-preview/host-binding.mjs:116](../../paper-fold/scripts/connector-preview/host-binding.mjs#L116) | 호출 대상: `setTimeout`<br>값 변경: `deadline = setTimeout( () => resolve(failure("upstream_error")), timeoutMs, )` |
| **callback@118:15** `() =>`<br>[paper-fold/scripts/connector-preview/host-binding.mjs:118](../../paper-fold/scripts/connector-preview/host-binding.mjs#L118) | 호출 대상: `resolve`, `failure`<br>반환: `resolve(failure("upstream_error"))` |
| **callback@122:23** `(resolve) =>`<br>[paper-fold/scripts/connector-preview/host-binding.mjs:122](../../paper-fold/scripts/connector-preview/host-binding.mjs#L122) | 호출 대상: `ended.signal.addEventListener`<br>값 변경: `onEnd = () => resolve(failure("upstream_error"))` |
| **callback@123:21** `() =>`<br>[paper-fold/scripts/connector-preview/host-binding.mjs:123](../../paper-fold/scripts/connector-preview/host-binding.mjs#L123) | 호출 대상: `resolve`, `failure`<br>반환: `resolve(failure("upstream_error"))` |
| **readBounded** `export async function readBounded(request, limit)`<br>[paper-fold/scripts/connector-preview/host-binding.mjs:145](../../paper-fold/scripts/connector-preview/host-binding.mjs#L145) | 호출 대상: `Readable.fromWeb`, `new TextDecoder("utf-8", { fatal: true }).decode`, `getRawBody`, `stream.destroy`<br>분기 조건: `!request.body`<br>예외: `new Error("Missing body")`<br>반환: `new TextDecoder("utf-8", { fatal: true }).decode( await getRawBody(stream, { limit }), )` |
| **publicResult** `function publicResult(result)`<br>[paper-fold/scripts/connector-preview/host-binding.mjs:159](../../paper-fold/scripts/connector-preview/host-binding.mjs#L159) | 호출 대상: `resultSchema.safeParse`, `failure`, `readRetryAfterMs`<br>분기 조건: `!parsed.success`; `result.structuredContent !== undefined`; `result.requestId === undefined`; `result.isError === true`; `detail?.error_code === "RATE_LIMITED"`; `retryAfterMs === undefined`; `invalidArguments`<br>값 변경: `result = parsed.data`<br>반환: `failure("upstream_error")`; `{ ...failure("rate_limited"), ...requestId, ...(retryAfterMs === undefined ? {} : { retryAfterMs }), }`; `{ ...failure(invalidArguments ? "invalid_request" : "tool_error"), result: payload, ...requestId, }`; `{ status: "success", result: payload, ...requestId }` |
| **readRetryAfterMs** `function readRetryAfterMs(value)`<br>[paper-fold/scripts/connector-preview/host-binding.mjs:199](../../paper-fold/scripts/connector-preview/host-binding.mjs#L199) | 호출 대상: `/^\d+$/.test`, `value.trim`, `Number`, `/^(Mon\|Tue\|Wed\|Thu\|Fri\|Sat\|Sun), \d{2} [A-Z][a-z]{2} \d{4} \d{2}:\d{2}:\d{2} GMT$/.test`, `Math.max`, `Date.parse`, `Date.now`, `Number.isSafeInteger`<br>분기 조건: `typeof value === "number" \|\| (typeof value === "string" && /^\d+$/.test(value.trim()))`; `typeof value === "string" && /^(Mon\|Tue\|Wed\|Thu\|Fri\|Sat\|Sun), \d{2} [A-Z][a-z]{2} \d{4} \d{2}:\d{2}:\d{2} GMT$/.test( value.trim(), )`; `Number.isSafeInteger(milliseconds) && milliseconds >= 0`<br>값 변경: `milliseconds = Number(value) * 1000`; `milliseconds = Math.max(0, Date.parse(value) - Date.now())`<br>반환: `Number.isSafeInteger(milliseconds) && milliseconds >= 0 ? milliseconds : undefined` |

### protocol.mjs

소스: [paper-fold/scripts/connector-preview/protocol.mjs](../../paper-fold/scripts/connector-preview/protocol.mjs)

개발·검증·설치 실행 보조 스크립트. 함수별 호출과 조건을 아래에 기록했다.

직접 실행 함수 없음. 선언·상수·스타일/구성값 또는 타입 계약 모듈이다.

## paper-fold/scripts

### execution-profile.mjs

소스: [paper-fold/scripts/execution-profile.mjs](../../paper-fold/scripts/execution-profile.mjs)

개발·검증·설치 실행 보조 스크립트. 함수별 호출과 조건을 아래에 기록했다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **readExecutionProfile** `export function readExecutionProfile()`<br>[paper-fold/scripts/execution-profile.mjs:3](../../paper-fold/scripts/execution-profile.mjs#L3) | 호출 대상: `JSON.parse`, `readFileSync`, `["managed-linux", "portable"].includes`<br>분기 조건: `error.code === "ENOENT"`; `!["managed-linux", "portable"].includes(settings?.executionProfile)`<br>값 변경: `settings = JSON.parse(readFileSync(new URL("../.sites-runtime/execution-profile.json", import.meta.url), "utf8"))`<br>예외: `error`; `new Error("Invalid local execution profile; rerun the Sites plugin's configure-execution-profile.mjs.")`<br>반환: `"portable"`; `settings.executionProfile` |

### install-ci.mjs

소스: [paper-fold/scripts/install-ci.mjs](../../paper-fold/scripts/install-ci.mjs)

개발·검증·설치 실행 보조 스크립트. 함수별 호출과 조건을 아래에 기록했다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **callback@17:8** `(key) =>`<br>[paper-fold/scripts/install-ci.mjs:17](../../paper-fold/scripts/install-ci.mjs#L17) | 반환: `key in process.env` |

### npm-install.mjs

소스: [paper-fold/scripts/npm-install.mjs](../../paper-fold/scripts/npm-install.mjs)

개발·검증·설치 실행 보조 스크립트. 함수별 호출과 조건을 아래에 기록했다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **callback@25:3** `constructor(registry)`<br>[paper-fold/scripts/npm-install.mjs:25](../../paper-fold/scripts/npm-install.mjs#L25) | 호출 대상: `["http:", "https:"].includes`<br>분기 조건: `["http:", "https:"].includes(value.protocol)`<br>값 변경: `this.registry = value` |
| **accept** `accept(line)`<br>[paper-fold/scripts/npm-install.mjs:32](../../paper-fold/scripts/npm-install.mjs#L32) | 호출 대상: `line.match`, `spec.replace`, `this.entries.has`, `["hit", "revalidated"].includes`, `this.entries.set`, `this.entries.get`<br>분기 조건: `!match`; `url.length > 4096 \|\| (this.entries.size >= MAX_PACKAGES && !this.entries.has(url))`<br>값 변경: `this.invalid = true` |
| **counts** `counts(lock)`<br>[paper-fold/scripts/npm-install.mjs:51](../../paper-fold/scripts/npm-install.mjs#L51) | 호출 대상: `Object.values(lock.packages) .map((pkg) => pkg?.resolved) .filter`, `Object.values(lock.packages) .map`, `Object.values`, `this.registry.href.replace`, `candidates.filter`, `matches.some`, `observed.add`<br>분기 조건: `this.invalid \|\| lock?.lockfileVersion !== 3 \|\| !lock.packages`; `!urls.size \|\| urls.size > MAX_PACKAGES`; `this.registry`; `locked.hostname === "registry.npmjs.org"`; `!matches.length \|\| matches.some((candidate) => observed.has(candidate))`; `matches.some((candidate) => this.entries.get(candidate))`<br>값 변경: `candidates = [ ...new Set([ url, new URL(locked.pathname, this.registry).href, this.registry.href.replace(/\/$/, "") + locked.pathname + locked.search, ]), ]`<br>반환: `{}`; `{ packages_reused: urls.size - downloaded, packages_downloaded: downloaded, }` |
| **callback@56:14** `(pkg) =>`<br>[paper-fold/scripts/npm-install.mjs:56](../../paper-fold/scripts/npm-install.mjs#L56) | 반환: `pkg?.resolved` |
| **callback@57:17** `(url) =>`<br>[paper-fold/scripts/npm-install.mjs:57](../../paper-fold/scripts/npm-install.mjs#L57) | 호출 대상: `/^https?:\/\//.test`<br>반환: `typeof url === "string" && /^https?:\/\//.test(url)` |
| **callback@80:41** `(candidate) =>`<br>[paper-fold/scripts/npm-install.mjs:80](../../paper-fold/scripts/npm-install.mjs#L80) | 호출 대상: `this.entries.has`<br>반환: `this.entries.has(candidate)` |
| **callback@85:22** `(candidate) =>`<br>[paper-fold/scripts/npm-install.mjs:85](../../paper-fold/scripts/npm-install.mjs#L85) | 호출 대상: `observed.has`<br>반환: `observed.has(candidate)` |
| **callback@90:24** `(candidate) =>`<br>[paper-fold/scripts/npm-install.mjs:90](../../paper-fold/scripts/npm-install.mjs#L90) | 호출 대상: `this.entries.get`<br>반환: `this.entries.get(candidate)` |
| **runNpmInstall** `export async function runNpmInstall(command, cacheSeed = "not_applicable")`<br>[paper-fold/scripts/npm-install.mjs:100](../../paper-fold/scripts/npm-install.mjs#L100) | 호출 대상: `openSync`, `fstatSync(descriptor).isFile`, `fstatSync`, `closeSync`, `args.indexOf`, `spawnSync`, `args.slice`, `configured.stdout.trim`, `["SIGINT", "SIGHUP", "SIGTERM"].map`, `spawn`, `createInterface`, `lines.on`, `child.once`, `lines.close`, `process.stderr.write`, `process.removeListener`, `progress.counts`, `JSON.parse`, `readFileSync`, `ftruncateSync`, `writeFileSync`, `JSON.stringify`<br>분기 조건: `process.env.SITES_INSTALL_REPORT_PATH && constants.O_NOFOLLOW`; `!fstatSync(descriptor).isFile()`; `descriptor !== undefined`; `descriptor !== undefined && installIndex >= 0`; `configured.status === 0`; `startError`; `result.code === 0 && !result.signal`<br>값 변경: `descriptor = openSync( process.env.SITES_INSTALL_REPORT_PATH, constants.O_WRONLY \| constants.O_NOFOLLOW \| constants.O_NONBLOCK, )`; `descriptor = undefined`; `registry = configured.stdout.trim()`; `result = await new Promise((resolve) => child.once("close", (code, signal) => { resolve({ code: startError ? (startError.code === "ENOENT" ? 127 : 1) : code, signal, }); }), )`; `result.signal ??= receivedSignal`; `counts = progress.counts( JSON.parse(readFileSync("node_modules/.package-lock.json", "utf8")), )`<br>반환: `result` |
| **callback@144:56** `(signal) =>`<br>[paper-fold/scripts/npm-install.mjs:144](../../paper-fold/scripts/npm-install.mjs#L144) | 호출 대상: `process.on`<br>반환: `[signal, handler]` |
| **handler** `() =>`<br>[paper-fold/scripts/npm-install.mjs:145](../../paper-fold/scripts/npm-install.mjs#L145) | 값 변경: `receivedSignal ??= signal` |
| **callback@158:22** `(line) =>`<br>[paper-fold/scripts/npm-install.mjs:158](../../paper-fold/scripts/npm-install.mjs#L158) | 호출 대상: `progress.accept`, `line.startsWith`, `process.stderr.write`<br>분기 조건: `!line.startsWith("npm http ")` |
| **callback@164:25** `(error) =>`<br>[paper-fold/scripts/npm-install.mjs:164](../../paper-fold/scripts/npm-install.mjs#L164) | 값 변경: `startError = error` |
| **callback@167:32** `(resolve) =>`<br>[paper-fold/scripts/npm-install.mjs:167](../../paper-fold/scripts/npm-install.mjs#L167) | 호출 대상: `child.once`<br>반환: `child.once("close", (code, signal) => { resolve({ code: startError ? (startError.code === "ENOENT" ? 127 : 1) : code, signal, }); })` |
| **callback@168:27** `(code, signal) =>`<br>[paper-fold/scripts/npm-install.mjs:168](../../paper-fold/scripts/npm-install.mjs#L168) | 호출 대상: `resolve`<br>분기 조건: `startError`; `startError.code === "ENOENT"` |

### pnpm-install.mjs

소스: [paper-fold/scripts/pnpm-install.mjs](../../paper-fold/scripts/pnpm-install.mjs)

개발·검증·설치 실행 보조 스크립트. 함수별 호출과 조건을 아래에 기록했다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **callback@42:3** `constructor(project)`<br>[paper-fold/scripts/pnpm-install.mjs:42](../../paper-fold/scripts/pnpm-install.mjs#L42) | 호출 대상: `path.resolve`<br>값 변경: `this.project = path.resolve(project)`; `this.reused = new Set()`; `this.downloaded = new Set()`; `this.complete = false`; `this.added = undefined`; `this.invalid = false` |
| **accept** `accept(event)`<br>[paper-fold/scripts/pnpm-install.mjs:51](../../paper-fold/scripts/pnpm-install.mjs#L51) | 호출 대상: `Number.isSafeInteger`, `["fetched", "found_in_store"].includes`, `this.reused.delete`, `this.downloaded.add`, `this.downloaded.has`, `this.reused.add`<br>분기 조건: `event?.name === "pnpm:stats" && event.prefix === this.project && Number.isSafeInteger(event.added) && event.added >= 0`; `event?.name === "pnpm:stage" && event.stage === "importing_done" && event.prefix === this.project`; `event?.name !== "pnpm:progress" \|\| event.requester !== this.project \|\| !["fetched", "found_in_store"].includes(event.status)`; `typeof event.packageId !== "string" \|\| !event.packageId \|\| event.packageId.length > 4096 \|\| this.reused.size + this.downloaded.size >= MAX_PACKAGES`; `event.status === "fetched"`; `!this.downloaded.has(event.packageId)`<br>값 변경: `this.added = event.added`; `this.complete = true`; `this.invalid = true` |
| **counts** `counts(success)`<br>[paper-fold/scripts/pnpm-install.mjs:71](../../paper-fold/scripts/pnpm-install.mjs#L71) | 분기 조건: `!success \|\| !this.complete \|\| !(this.added > 0) \|\| this.invalid \|\| this.reused.size + this.downloaded.size === 0`<br>반환: `{}`; `{ packages_reused: this.reused.size, packages_downloaded: this.downloaded.size }` |
| **openReport** `function openReport()`<br>[paper-fold/scripts/pnpm-install.mjs:78](../../paper-fold/scripts/pnpm-install.mjs#L78) | 호출 대상: `openSync`, `fstatSync(fd).isFile`, `fstatSync`, `closeSync`<br>분기 조건: `!report \|\| !constants.O_NOFOLLOW`; `fstatSync(fd).isFile()`; `fd !== undefined`<br>값 변경: `fd = openSync(report, constants.O_WRONLY \| constants.O_NOFOLLOW \| constants.O_NONBLOCK)`<br>반환: `undefined`; `fd` |
| **writeReport** `function writeReport(fd, report)`<br>[paper-fold/scripts/pnpm-install.mjs:90](../../paper-fold/scripts/pnpm-install.mjs#L90) | 호출 대상: `JSON.stringify`, `writeSync`, `ftruncateSync`, `Buffer.byteLength`<br>분기 조건: `fd === undefined` |
| **showLine** `function showLine(line, progress, failure)`<br>[paper-fold/scripts/pnpm-install.mjs:101](../../paper-fold/scripts/pnpm-install.mjs#L101) | 호출 대상: `JSON.parse`, `process.stdout.write`, `progress.accept`, `OPERATIONAL_FAILURE_CODES.has`, `["warn", "error", "info"].includes`, `output.write`<br>분기 조건: `event?.level === "error" && failure.code !== 65`; `event.name === "pnpm" && OPERATIONAL_FAILURE_CODES.has(event.err?.code)`; `event?.name === "pnpm:lifecycle" && typeof event.line === "string"`; `typeof message === "string" && ["warn", "error", "info"].includes(event.level)`; `event.level === "error"`<br>값 변경: `event = JSON.parse(line)`; `failure.code = event.name === "pnpm" && OPERATIONAL_FAILURE_CODES.has(event.err?.code) ? 70 : 65` |
| **openLock** `async function openLock(filename, waitSeconds)`<br>[paper-fold/scripts/pnpm-install.mjs:123](../../paper-fold/scripts/pnpm-install.mjs#L123) | 호출 대상: `openSync`, `fstatSync(fd).isFile`, `fstatSync`, `spawn`, `closeSync`<br>분기 조건: `!filename \|\| !constants.O_NOFOLLOW \|\| !constants.O_NONBLOCK`; `!fstatSync(fd).isFile()`; `code === 0`; `code === undefined`; `fd !== undefined`<br>값 변경: `fd = openSync(filename, constants.O_CREAT \| constants.O_RDWR \| constants.O_NOFOLLOW \| constants.O_NONBLOCK, 0o600)`<br>예외: `new Error("Unsupported lock")`; `new Error("Expected a regular lock file")`<br>반환: `{ status: "locked", fd }`; `{ status: code === undefined ? "unavailable" : "busy" }`; `{ status: "unavailable" }` |
| **callback@130:36** `(resolve) =>`<br>[paper-fold/scripts/pnpm-install.mjs:130](../../paper-fold/scripts/pnpm-install.mjs#L130) | 호출 대상: `child.once` |
| **callback@131:27** `() =>`<br>[paper-fold/scripts/pnpm-install.mjs:131](../../paper-fold/scripts/pnpm-install.mjs#L131) | 호출 대상: `resolve`<br>반환: `resolve(undefined)` |
| **holdInstallLocks** `async function holdInstallLocks(projectLock, sharedLock, waitSeconds)`<br>[paper-fold/scripts/pnpm-install.mjs:143](../../paper-fold/scripts/pnpm-install.mjs#L143) | 호출 대상: `createInterface`, `openLock`, `process.stdout.write`, `closeSync`, `requests.close`<br>분기 조건: `request === "shared" && project.fd !== undefined`; `request === "release-shared"`; `shared?.fd !== undefined`; `project.fd !== undefined`<br>값 변경: `shared ??= await openLock(sharedLock, waitSeconds)`; `shared = undefined` |
| **main** `async function main()`<br>[paper-fold/scripts/pnpm-install.mjs:170](../../paper-fold/scripts/pnpm-install.mjs#L170) | 호출 대상: `process.argv.slice`, `holdInstallLocks`, `CACHE_SEEDS.has`, `["project", "workspace", "unknown"].includes`, `STORE_STATES.has`, `openReport`, `writeReport`, `closeSync`, `process.stdout.write`, `JSON.stringify`, `["project", "workspace"].includes`, `path.isAbsolute`, `process.stderr.write`, `process.cwd`, `path.join`, `spawn`, `createInterface`, `lines.on`, `["SIGINT", "SIGHUP", "SIGTERM"].map`, `child.once`, `process.removeListener`, `lines.close`, `accessSync`, `readFileSync`, `writeFileSync`, `createHash("sha256").update(lock).digest`, `createHash("sha256").update`, `createHash`, `Object.assign`, `progress.counts`, `process.kill`<br>분기 조건: `argsIn[0] === "--hold-install-locks"`; `argsIn[0] === "--report-store"`; `!CACHE_SEEDS.has(cacheSeed) \|\| !["project", "workspace", "unknown"].includes(storeScope) \|\| !STORE_STATES.has(storeState)`; `fd !== undefined`; `stdout === "1"`; `!CACHE_SEEDS.has(cacheSeed) \|\| !["project", "workspace"].includes(storeScope) \|\| !STORE_STATES.has(storeState) \|\| storeState === "unavailable" \|\| !store \|\| !path.isAbsolute(store) \|\| !executable`; `spawnError`; `spawnError.code === "ENOENT"`; `result.code !== 0 && !result.signal`; `result.code === 0 && !result.signal`; `report.packages_reused !== undefined`; `result.signal`<br>값 변경: `process.exitCode = 64`; `result = await new Promise((resolve) => child.once("close", (code, signal) => { resolve({ code: spawnError ? (spawnError.code === "ENOENT" ? 127 : 1) : code, signal }); }))`; `result.signal ??= receivedSignal`; `result.code = spawnError.code === "ENOENT" ? 127 : 65`; `result.code = failure.code ?? 65`; `result = { code: 65, signal: receivedSignal ?? null }`; `process.exitCode = result.signal ? 128 + (osConstants.signals[result.signal] ?? 0) : result.code ?? 1` |
| **callback@212:22** `(line) =>`<br>[paper-fold/scripts/pnpm-install.mjs:212](../../paper-fold/scripts/pnpm-install.mjs#L212) | 호출 대상: `showLine`<br>반환: `showLine(line, progress, failure)` |
| **callback@214:64** `(signal) =>`<br>[paper-fold/scripts/pnpm-install.mjs:214](../../paper-fold/scripts/pnpm-install.mjs#L214) | 호출 대상: `process.on`<br>반환: `[signal, handler]` |
| **handler** `() =>`<br>[paper-fold/scripts/pnpm-install.mjs:215](../../paper-fold/scripts/pnpm-install.mjs#L215) | 값 변경: `receivedSignal ??= signal` |
| **callback@220:25** `(error) =>`<br>[paper-fold/scripts/pnpm-install.mjs:220](../../paper-fold/scripts/pnpm-install.mjs#L220) | 값 변경: `spawnError = error` |
| **callback@221:32** `(resolve) =>`<br>[paper-fold/scripts/pnpm-install.mjs:221](../../paper-fold/scripts/pnpm-install.mjs#L221) | 호출 대상: `child.once`<br>반환: `child.once("close", (code, signal) => { resolve({ code: spawnError ? (spawnError.code === "ENOENT" ? 127 : 1) : code, signal }); })` |
| **callback@221:65** `(code, signal) =>`<br>[paper-fold/scripts/pnpm-install.mjs:221](../../paper-fold/scripts/pnpm-install.mjs#L221) | 호출 대상: `resolve`<br>분기 조건: `spawnError`; `spawnError.code === "ENOENT"` |

### run-framework.mjs

소스: [paper-fold/scripts/run-framework.mjs](../../paper-fold/scripts/run-framework.mjs)

개발·검증·설치 실행 보조 스크립트. 함수별 호출과 조건을 아래에 기록했다.

직접 실행 함수 없음. 선언·상수·스타일/구성값 또는 타입 계약 모듈이다.

### sites-env.mjs

소스: [paper-fold/scripts/sites-env.mjs](../../paper-fold/scripts/sites-env.mjs)

개발·검증·설치 실행 보조 스크립트. 함수별 호출과 조건을 아래에 기록했다.

직접 실행 함수 없음. 선언·상수·스타일/구성값 또는 타입 계약 모듈이다.

### test-physics.mjs

소스: [paper-fold/scripts/test-physics.mjs](../../paper-fold/scripts/test-physics.mjs)

개발·검증·설치 실행 보조 스크립트. 함수별 호출과 조건을 아래에 기록했다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **callback@9:15** `()=>`<br>[paper-fold/scripts/test-physics.mjs:9](../../paper-fold/scripts/test-physics.mjs#L9) | 호출 대상: `simulate`<br>반환: `simulate(.01,.01,10,['x'])` |
| **callback@10:15** `()=>`<br>[paper-fold/scripts/test-physics.mjs:10](../../paper-fold/scripts/test-physics.mjs#L10) | 호출 대상: `simulate`<br>반환: `simulate(1,1,.1,['invalid'])` |
| **callback@11:36** `(_,i)=>`<br>[paper-fold/scripts/test-physics.mjs:11](../../paper-fold/scripts/test-physics.mjs#L11) | 분기 조건: `i%2`<br>반환: `i%2?'y':'x'` |

## paper-fold

### vite.config.ts

소스: [paper-fold/vite.config.ts](../../paper-fold/vite.config.ts)

아래 선언·함수·호출 흐름을 제공하는 모듈. 전체 경로로 실제 소스에 연결된다.

| 함수 / 위치 | 처리·조건·반환 |
| --- | --- |
| **callback@39:29** `async ({ command }) =>`<br>[paper-fold/vite.config.ts:39](../../paper-fold/vite.config.ts#L39) | 호출 대상: `import`, `vinext`, `sites`, `connectorPreview`, `cloudflare`<br>분기 조건: `managedLinux`; `isCodexSeatbeltSandbox`; `command === "serve"`<br>값 변경: `process.env.CLOUDFLARE_CF_FETCH_ENABLED ??= "false"`; `process.env.WRANGLER_SEND_METRICS ??= "false"`; `process.env.WRANGLER_WRITE_LOGS ??= "false"`; `process.env.WRANGLER_LOG_PATH ??= ".wrangler/logs"`; `process.env.WRANGLER_REGISTRY_PATH ??= ".wrangler/dev-registry"`; `process.env.MINIFLARE_REGISTRY_PATH ??= ".wrangler/registry"`<br>반환: `{ server: { ...(managedLinux ? { host: "0.0.0.0", allowedHosts: ["terminal.local"] } : {}), ...(isCodexSeatbeltSandbox ? { watch: { useFsEvents: false, usePolling: true } } : {}), }, plugins: [ vinext(), sites({ mockAuth: !managedLinux }), connectorPreview(), cloudflare({ viteEnvironment: { name: "rsc", childEnvironments: ["ssr"] }, inspectorPort: false, …` |
