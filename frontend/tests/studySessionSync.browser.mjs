// #19: shared isolated server + two same-context Chrome pages + native BroadcastChannel.
import test from 'node:test';
import assert from 'node:assert/strict';
import {createServer as httpServer} from 'node:http';
import {createServer as viteServer} from 'vite';
import {resolve} from 'node:path';
import {pathToFileURL} from 'node:url';
const deferred=()=>{let release;const promise=new Promise(r=>release=r);return {promise,release};};
const until=async fn=>{const deadline=Date.now()+10000;while(!fn()){if(Date.now()>deadline)throw new Error('fixture condition timeout');await new Promise(r=>setTimeout(r,20));}};
const entry=`import React from 'react';import {createRoot} from 'react-dom/client';
import {createBrowserRouter,RouterProvider,useRouteLoaderData} from 'react-router-dom';
import {ThemeProvider} from '/src/features/theme/ThemeProvider.tsx';import App from '/src/App.tsx';import StudyPage from '/src/pages/StudyPage.tsx';
import {FocusTimerPanel} from '/src/features/study/FocusTimerPanel.tsx';
import {useStudySession} from '/src/features/study/useStudySession.ts';
import {SessionHistory} from '/src/features/study/SessionHistory.tsx';
import {StudyStatistics} from '/src/features/study/StudyStatistics.tsx';
import {sessions} from '/src/services/studySessions.ts';import {loadRootData} from '/src/services/myStudyRoom.ts';
function Combined(){const s=useStudySession();return <><output data-testid='hook-state'>{s.loading?'loading':s.snapshot?.session.status??'NONE'}</output><output data-testid='pending'>{String(s.pending)}</output>
<button onClick={()=>void s.mutate(()=>sessions.pause(s.snapshot.session.id))}>fixture pause</button><button onClick={()=>void s.mutate(()=>sessions.finish(s.snapshot.session.id))}>fixture finish</button><button onClick={()=>void s.refresh()}>fixture refresh</button>
{!s.expired&&<><SessionHistory revision={s.historyVersion}/><StudyStatistics revision={s.statisticsVersion} studying={s.snapshot?.session.status==='STUDYING'}/></>}</>}
function Timer(){const {member,authStatus}=useRouteLoaderData('root');return authStatus==='authenticated'?<FocusTimerPanel key={member.id} roomId={1}/>:<p>fixture signed out</p>}
const router=createBrowserRouter([{id:'root',loader:({request})=>loadRootData(request.signal),shouldRevalidate:()=>true,element:<App/>,children:[{path:'/my-study',element:<StudyPage/>},{path:'/timer',element:<Timer/>},{path:'/combined',element:<Combined/>},{path:'/away',element:<p>fixture away</p>}]}]);
window.__auditRouter=router;createRoot(document.getElementById('root')).render(<ThemeProvider><RouterProvider router={router}/></ThemeProvider>);`;

test('#19 multi-tab study synchronization', {timeout:240000}, async t=>{
  const {chromium}=await import(pathToFileURL(process.env.PLAYWRIGHT_MODULE).href);
  const vite=await viteServer({configFile:false,root:resolve(import.meta.dirname,'..'),server:{middlewareMode:true,hmr:false},appType:'custom',plugins:[{name:'audit19',resolveId(id){if(id.endsWith('/__audit19.tsx'))return resolve(import.meta.dirname,'__audit19.tsx');},load(id){if(id.endsWith('/__audit19.tsx'))return entry;}}]});
  let state;
  const server=httpServer(async(req,res)=>{
    const path=new URL(req.url,'http://localhost').pathname;
    if(!path.startsWith('/api/')){if(['/my-study','/timer','/combined','/away'].includes(path)){res.setHeader('content-type','text/html');res.end('<div id="root"></div><script type="module" src="/__audit19.tsx"></script>');return;}return vite.middlewares(req,res);}
    const tab=req.headers['x-audit-tab']??'?';const row={tab,path,method:req.method};state.requests.push(row);
    const json=(data,status=200)=>{if(!res.destroyed){res.writeHead(status,{'content-type':'application/json','cache-control':'no-store'});res.end(JSON.stringify(data));}};
    if(path==='/api/csrf'){res.writeHead(204,{'set-cookie':'XSRF-TOKEN=audit19; Path=/'});res.end();return;}
    if(path==='/api/me')return json({id:state.user,name:state.user},state.auth?200:401);
    if(path==='/api/study-rooms/members/me')return json({roomId:1});
    const session=state.session?.memberId===state.user?state.session:null;
    if(req.method==='POST'){
      let action=path.split('/').at(-1);if(path==='/api/study-sessions')action='start';row.action=action;
      if(!state.auth)return json({title:'AUTH_REQUIRED'},401);
      if(action!=='start'&&(!session||session.status==='COMPLETED'))return json({title:'SESSION_NOT_ACTIVE'},409);
      const now=new Date().toISOString();
      if(action==='start')state.session={id:++state.nextId,roomId:1,memberId:state.user,status:'STUDYING',startedAt:now,lastResumedAt:now,endedAt:null,accumulatedSeconds:0,currentStudySeconds:0};
      if(action==='pause')state.session={...session,status:'PAUSED',lastResumedAt:null,accumulatedSeconds:120,currentStudySeconds:120};
      if(action==='resume')state.session={...session,status:'STUDYING',lastResumedAt:now,currentStudySeconds:120};
      if(action==='finish')state.session={...session,status:'COMPLETED',lastResumedAt:null,endedAt:now,accumulatedSeconds:240,currentStudySeconds:240};
      const body=structuredClone(state.session);const hold=state.mutationHold?.tab===tab&&state.mutationHold.action===action?state.mutationHold:null;
      if(hold)await hold.gate.promise;
      if(state.mutationFailure?.tab===tab&&state.mutationFailure.action===action)return json({title:'AFTER_COMMIT_FAILURE'},500);
      return json(body);
    }
    let body,status=200;
    if(!state.auth){body={title:'AUTH_REQUIRED'};status=401;}
    else if(path.endsWith('/me/active')){body=session?.status!=='COMPLETED'?session:null;if(!body){body={title:'SESSION_NOT_FOUND'};status=404;}}
    else if(path==='/api/study-sessions/me'){const content=session?.status==='COMPLETED'?[session]:[];body={content,page:{number:0,totalElements:content.length,totalPages:content.length?1:0}};}
    else if(path.includes('/statistics/')){const seconds=session?.currentStudySeconds??0;body={startDate:'2026-11-24',endDate:'2026-11-24',totalStudySeconds:seconds,dailyStudyTimes:[{date:'2026-11-24',studySeconds:seconds}]};}
    else return json({title:'UNEXPECTED_ENDPOINT'},404);
    body=structuredClone(body);const hold=state.readHold?.tab===tab?state.readHold:null;if(hold)await hold.gate.promise;
    return json(body,status);
  });
  await new Promise(r=>server.listen(0,'127.0.0.1',r));const base=`http://127.0.0.1:${server.address().port}`;let browser;
  const history=p=>p.getByRole('region',{name:'완료한 공부 기록'});const stats=p=>p.getByRole('region',{name:'공부 시간 통계'});
  const counts=tab=>({active:state.requests.filter(r=>r.tab===tab&&r.path.endsWith('/me/active')).length,history:state.requests.filter(r=>r.tab===tab&&r.path==='/api/study-sessions/me').length,statistics:state.requests.filter(r=>r.tab===tab&&r.path.includes('/statistics/')).length,posts:state.requests.filter(r=>r.tab===tab&&r.method==='POST').length});
  const delta=(a,b)=>Object.fromEntries(Object.keys(a).map(k=>[k,a[k]-b[k]]));
  const empty=async p=>{await history(p).getByText('이 페이지에 완료한 공부 기록이 없습니다.').waitFor();await stats(p).getByText('이 기간에 집계된 공부 시간이 없습니다.').waitFor();};
  const completed=async p=>{await history(p).getByRole('cell',{name:'0시간 4분 0초',exact:true}).waitFor();await stats(p).getByText('(240초)',{exact:true}).first().waitFor();};
  const pause=async p=>p.getByRole('button',{name:'Ⅱ 일시정지',exact:true}).click();
  const finish=async p=>{await p.getByRole('button',{name:'공부 종료',exact:true}).click();await p.getByRole('button',{name:'기록하고 종료',exact:true}).click();};
  const start=async p=>{await p.getByRole('button',{name:'▷ 공부 시작',exact:true}).click();await p.getByRole('button',{name:'Ⅱ 일시정지',exact:true}).waitFor();};
  const broadcast=async(p,n=1)=>p.evaluate(n=>{const c=new BroadcastChannel('notgae-study');for(let i=0;i<n;i++)c.postMessage('changed');c.close();},n);
  const resumeEvents=async p=>p.evaluate(()=>{window.dispatchEvent(new Event('focus'));window.dispatchEvent(new Event('pageshow'));document.dispatchEvent(new Event('visibilitychange'));});
  async function scenario(name,fn,{combined=false,unsupported=false}={}){if(process.env.AUDIT19_CASE&&!name.includes(process.env.AUDIT19_CASE))return;await t.test(name,async st=>{
    state={user:'user-1',auth:true,session:null,nextId:0,requests:[],readHold:null,mutationHold:null,mutationFailure:null};const context=await browser.newContext();
    await context.addCookies([{name:'JSESSIONID',value:'audit-shared-session',url:base}]);const a=await context.newPage(),b=await context.newPage();
    await a.setExtraHTTPHeaders({'x-audit-tab':'A'});await b.setExtraHTTPHeaders({'x-audit-tab':'B'});a.setDefaultTimeout(10000);b.setDefaultTimeout(10000);const errors=[];
    for(const p of [a,b]){p.on('pageerror',e=>errors.push(e.message));await p.addInitScript(({unsupported})=>{
      window.__bc={sent:0,received:0,closed:0};window.__readAborts=0;
      const Native=window.BroadcastChannel;
      window.BroadcastChannel=unsupported?class{constructor(){throw new Error('fixture unsupported');}}:class extends Native{constructor(name){super(name);this.addEventListener('message',()=>window.__bc.received++);}postMessage(value){window.__bc.sent++;super.postMessage(value);}close(){window.__bc.closed++;super.close();}};
      if(unsupported==='absent')delete window.BroadcastChannel;
      const nativeFetch=window.fetch;window.fetch=(url,init)=>{if(String(url).startsWith('/api/study-sessions')&&(!init?.method||init.method==='GET'))init?.signal?.addEventListener('abort',()=>window.__readAborts++,{once:true});return nativeFetch(url,init);};
    },{unsupported:p===a?unsupported:false});}
    const gates=[];try{await a.goto(base+(combined?'/combined':'/my-study'));await empty(a);await b.goto(base+'/timer');await b.getByRole('button',{name:'▷ 공부 시작',exact:true}).waitFor();await fn(a,b,st,gates);assert.deepEqual(errors,[]);}
    finally{for(const g of gates)g.release();st.diagnostic(JSON.stringify({A:counts('A'),B:counts('B'),channelA:await a.evaluate(()=>window.__bc).catch(()=>null),channelB:await b.evaluate(()=>window.__bc).catch(()=>null),abortsA:await a.evaluate(()=>window.__readAborts).catch(()=>null),actions:state.requests.filter(r=>r.method==='POST').map(r=>({tab:r.tab,action:r.action}))}));await context.close();}
  });}
  try{
    browser=await chromium.launch({executablePath:process.env.CHROME_PATH??'C:/Program Files/Google/Chrome/Application/chrome.exe',headless:true});t.diagnostic(`Chrome ${browser.version()}; native BroadcastChannel, shared BrowserContext; backend is fixture only`);
    await scenario('A/B: start pause resume finish updates actual StudyPage in other tab',async(a,b,st)=>{
      const initial=counts('A');await start(b);await a.getByText('지금 공부 중이에요.',{exact:true}).waitFor();st.diagnostic(JSON.stringify({afterStart:delta(counts('A'),initial)}));
      const beforePause=counts('A');await pause(b);await a.getByText('잠시 쉬고 있어요.',{exact:true}).waitFor();await stats(a).getByText('(120초)',{exact:true}).first().waitFor();st.diagnostic(JSON.stringify({afterPause:delta(counts('A'),beforePause)}));
      await b.getByRole('button',{name:'▷ 공부 재개',exact:true}).click();await a.getByText('지금 공부 중이에요.',{exact:true}).waitFor();
      const beforeFinish=counts('A');await finish(b);await completed(a);assert.equal(await a.getByText('지금 공부 중이에요.',{exact:true}).count(),0);assert.equal(state.session.status,'COMPLETED');
      assert.ok((await a.evaluate(()=>window.__bc.received))>=4);assert.equal((await b.evaluate(()=>window.__bc.sent)),4);st.diagnostic(JSON.stringify({afterFinish:delta(counts('A'),beforeFinish)}));
    });
    await scenario('B: finish directly from PAUSED clears active session',async(a,b)=>{await start(b);await pause(b);await a.getByText('잠시 쉬고 있어요.',{exact:true}).waitFor();await finish(b);await completed(a);assert.equal(await a.getByText('잠시 쉬고 있어요.',{exact:true}).count(),0);});
    await scenario('B/C: duplicate native messages and resume events do not multiply in-flight requests',async(a,b,st,gates)=>{
      await start(b);await a.getByText('지금 공부 중이에요.',{exact:true}).waitFor();await a.waitForTimeout(150);const before=counts('A');const gate=deferred();gates.push(gate);state.readHold={tab:'A',gate};
      await broadcast(b,5);await a.waitForTimeout(300);const messages=delta(counts('A'),before);await resumeEvents(a);await a.waitForTimeout(150);const total=delta(counts('A'),before);assert.ok(total.active<=1&&total.history<=1&&total.statistics<=1,'resume events share the pending reads');st.diagnostic(JSON.stringify({duplicateMessages:messages,withResumeEvents:total}));
      state.readHold=null;gate.release();await a.getByText('지금 공부 중이에요.',{exact:true}).waitFor();await stats(a).getByText('통계 불러오는 중…',{exact:true}).waitFor({state:'hidden'});st.diagnostic('released pending responses: latest STUDYING UI and statistics loading cleared');assert.ok(messages.active<=1&&messages.history<=1&&messages.statistics<=1,'duplicate notification burst should coalesce while reads are pending');
    });
    await scenario('C: changes during initial and trailing reads converge to latest completed state',async(a,b,st,gates)=>{
      await start(b);await a.getByText('지금 공부 중이에요.',{exact:true}).waitFor();await a.waitForTimeout(150);
      const before=counts('A');const first=deferred(),second=deferred();gates.push(first,second);
      state.readHold={tab:'A',gate:first};await broadcast(b);await until(()=>counts('A').active===before.active+1);
      await pause(b);await a.waitForTimeout(150);assert.equal(counts('A').active,before.active+1);
      state.readHold={tab:'A',gate:second};first.release();await until(()=>counts('A').active===before.active+2);
      await finish(b);await a.waitForTimeout(150);assert.equal(counts('A').active,before.active+2);
      state.readHold=null;second.release();await completed(a);await until(()=>counts('A').active===before.active+3);
      await a.getByText('잠시 쉬고 있어요.',{exact:true}).waitFor({state:'hidden'});
      assert.equal(state.session.status,'COMPLETED');st.diagnostic(JSON.stringify({twoChangesDuringReads:delta(counts('A'),before)}));
    });
    await scenario('C: hidden receiver preserves native notification until visible (synthetic visibility)',async(a,b,st)=>{
      await start(b);await a.getByText('지금 공부 중이에요.',{exact:true}).waitFor();await a.waitForTimeout(150);await a.evaluate(()=>{Object.defineProperty(document,'visibilityState',{configurable:true,get:()=> 'hidden'});document.dispatchEvent(new Event('visibilitychange'));});const before=counts('A');
      await finish(b);await until(()=>state.session.status==='COMPLETED');await a.waitForTimeout(150);assert.ok((await a.evaluate(()=>window.__bc.received))>=2);assert.deepEqual(counts('A'),before);
      await a.evaluate(()=>Object.defineProperty(document,'visibilityState',{configurable:true,get:()=> 'visible'}));await resumeEvents(a);await completed(a);st.diagnostic(JSON.stringify({onRestore:delta(counts('A'),before),realOSTabVisibility:'NOT VERIFIED'}));
    });
    await scenario('D: notification during mutation retained; stale mutation response cannot win',async(a,b,st,gates)=>{
      await start(b);await a.getByTestId('hook-state').filter({hasText:'STUDYING'}).waitFor();const gate=deferred();gates.push(gate);state.mutationHold={tab:'A',action:'pause',gate};await a.getByRole('button',{name:'fixture pause',exact:true}).click();await until(()=>state.session.status==='PAUSED');
      const before=counts('A');await finish(b);await a.waitForTimeout(200);assert.equal(await a.getByTestId('pending').innerText(),'true');assert.equal(counts('A').active,before.active);
      gate.release();state.mutationHold=null;await completed(a);await a.getByTestId('hook-state').filter({hasText:'NONE'}).waitFor();assert.equal(counts('A').posts,1);
    },{combined:true});
    for(const missing of ['constructor','absent'])await scenario(`E: BroadcastChannel ${missing} fallback refreshes records on resume`,async(a,b)=>{
      if(missing==='absent')assert.equal(await a.evaluate(()=>typeof window.BroadcastChannel),'undefined');
      await start(b);await finish(b);await empty(a);await resumeEvents(a);await completed(a);
    },{unsupported:missing});
    await scenario('F: 401 removes old records and statistics',async(a,b)=>{
      await start(b);await finish(b);await completed(a);state.auth=false;await broadcast(b);await a.getByRole('heading',{name:'나의 기록을 만나보세요'}).waitFor();assert.equal(await history(a).count(),0);assert.equal(await stats(a).count(),0);
    });
    await scenario('F: old user delayed reads aborted on identity change',async(a,b,st,gates)=>{
      await start(b);await finish(b);await completed(a);const gate=deferred();gates.push(gate);state.readHold={tab:'A',gate};const before=counts('A');await broadcast(b);await until(()=>counts('A').history>before.history);
      state.readHold=null;state.user='user-2';await a.evaluate(()=>{void window.__auditRouter.revalidate();});await empty(a);gate.release();await a.waitForTimeout(150);await empty(a);assert.ok(await a.evaluate(()=>window.__readAborts)>0);
    });
    await scenario('F: unmount aborts reads and closes channel',async(a,b,st,gates)=>{
      const gate=deferred();gates.push(gate);state.readHold={tab:'A',gate};const before=counts('A');await broadcast(b);await until(()=>counts('A').history>before.history);
      await a.evaluate(()=>{void window.__auditRouter.navigate('/away');});await a.getByText('fixture away').waitFor();state.readHold=null;gate.release();await a.waitForTimeout(150);assert.equal(await history(a).count(),0);assert.ok(await a.evaluate(()=>window.__readAborts)>=3);assert.ok((await a.evaluate(()=>window.__bc.closed))>=1);
    });
    await scenario('F: repeated finish clicks and committed-error response never replay POST',async(a,b,st,gates)=>{
      await start(b);await a.getByTestId('hook-state').filter({hasText:'STUDYING'}).waitFor();const gate=deferred();gates.push(gate);state.mutationHold={tab:'A',action:'finish',gate};state.mutationFailure={tab:'A',action:'finish'};
      await a.getByRole('button',{name:'fixture finish',exact:true}).evaluate(el=>{for(let i=0;i<5;i++)el.click();});await until(()=>state.session.status==='COMPLETED');assert.equal(counts('A').posts,1);
      gate.release();state.mutationHold=null;await a.getByTestId('hook-state').filter({hasText:'NONE'}).waitFor();await a.waitForTimeout(150);assert.equal(counts('A').posts,1);
    },{combined:true});
  }finally{await browser?.close();await new Promise(r=>server.close(r));await vite.close();}
});
