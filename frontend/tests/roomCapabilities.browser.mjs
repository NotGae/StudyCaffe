// #5 isolated real-React/browser verification; no production backend, DB or build.
// PLAYWRIGHT_MODULE must point to an already-installed Playwright index.mjs.
import test from 'node:test';
import assert from 'node:assert/strict';
import { createServer as httpServer } from 'node:http';
import { createServer as viteServer } from 'vite';
import { pathToFileURL } from 'node:url';
import { resolve } from 'node:path';
import { attachChatFixture } from './stomp-fixture.mjs';

const me = '11111111-2222-3333-4444-555555555555';
const optional = /\/(presence|study-status|chat-messages)$/;
const deferred = () => { let release; const promise = new Promise(r => release = r); return { promise, release }; };
const jsx = `import React,{useState} from 'react';
import {createRoot} from 'react-dom/client';
import {createMemoryRouter,RouterProvider} from 'react-router-dom';
import {RoomChat} from '/src/components/RoomChat.tsx';
function Harness(){const [room,setRoom]=useState(1);const [shown,setShown]=useState(true);
return <><button onClick={()=>setRoom(2)}>fixture room 2</button><button onClick={()=>setShown(false)}>fixture unmount</button>
{shown && <RoomChat roomId={room} memberId='${me}' ownerId='${me}' timer={<span>fixture timer</span>}/>}</>}
createRoot(document.getElementById('root')).render(<RouterProvider router={createMemoryRouter([{path:'/',loader:()=>null,element:<Harness/>}])}/>);`;

test('#5 real React capability recovery', { timeout: 240000 }, async t => {
  const { chromium } = await import(pathToFileURL(process.env.PLAYWRIGHT_MODULE).href);
  const vite = await viteServer({ configFile: false, root: resolve(import.meta.dirname, '..'),
    server: { middlewareMode: true, hmr: false }, appType: 'custom',
    plugins: [{name:'audit-harness',resolveId(id){if(id.endsWith('/__audit.tsx')) return resolve(import.meta.dirname,'__audit.tsx');},load(id){if(id.endsWith('/__audit.tsx'))return jsx;}}] });
  let state;
  const server = httpServer(async (req, res) => {
    const path = new URL(req.url, 'http://localhost').pathname;
    if (path === '/') { res.setHeader('content-type', 'text/html'); res.end('<div id="root"></div><script type="module" src="/__audit.tsx"></script>'); return; }
    if (!path.startsWith('/api/')) return vite.middlewares(req, res);
    state.requests.push(path);
    const json = (data, code = 200) => { if (!res.destroyed) { res.writeHead(code, {'content-type':'application/json','cache-control':'no-store'}); res.end(JSON.stringify(data)); } };
    const roomId = Number(path.match(/study-rooms\/(\d+)/)?.[1] ?? state.room);
    if (optional.test(path)) {
      const mode = state.mode; const gate = state.gate;
      if (gate) await gate.promise;
      if (mode !== 200) return json({detail:'isolated failure'}, mode);
      if (path.endsWith('/presence')) return json({roomId,version:10,onlineMemberIds:[me],onlineCount:1});
      if (path.endsWith('/study-status')) return json({roomId,serverTime:new Date().toISOString(),members:[{memberId:me,sessionId:1,status:'PAUSED',accumulatedSeconds:120,lastResumedAt:null}]});
      return json({messages:[{id:100,roomId,senderId:me,senderName:'Audit member',content:'history room '+roomId,createdAt:new Date().toISOString()}],nextCursor:null,hasNext:false});
    }
    if(path === '/api/csrf'){res.writeHead(204,{'set-cookie':'XSRF-TOKEN=audit-fixture; Path=/'});res.end();return;}
    if(path === '/api/me') return json({id:me,name:'Audit member'});
    if(path === '/api/study-rooms/members/me') return json({roomId:state.room});
    if(/\/study-rooms\/\d+$/.test(path)) return json({id:roomId,ownerId:me,name:'Audit room',status:'ACTIVE',capacity:5,memberCount:1});
    if(path.endsWith('/members')) return json({roomId,members:[{memberId:me,name:'Audit member',profileImage:null}]});
    if(path.endsWith('/playlist')) return json({roomId,watchEnabled:false,items:[]});
    if(path.endsWith('/auto-playback')) return json({roomId,autoPlaybackEnabled:false,stopReason:'NONE',status:'STOPPED',playbackItemId:null,videoId:null,currentPositionMs:0,revision:0,autoPlaybackRevision:0,serverTime:new Date().toISOString()});
    if(path.endsWith('/playback')) return json({roomId,status:'STOPPED',videoId:null,basePositionMs:0,anchorAt:null,currentPositionMs:0,revision:0,serverTime:new Date().toISOString()});
    return json({detail:'Unexpected fixture API: '+path},404);
  });
  const stomp = attachChatFixture(server, () => state.room);
  await new Promise(r => server.listen(0,'127.0.0.1',r));
  const url = `http://127.0.0.1:${server.address().port}`;
  let browser;
  const count = (room=1) => state.requests.filter(p=>p.includes(`/study-rooms/${room}/`) && optional.test(p)).length;
  async function scenario(name, mode, fn) {
    await t.test(name, async st => {
      state={room:1,mode,requests:[],gate:null};
      const context=await browser.newContext(); const page=await context.newPage();
      const errors=[];page.on('pageerror',e=>errors.push(e.message));
      await page.addInitScript(()=>{window.__aborted=0;const native=window.fetch;window.fetch=(input,init)=>{init?.signal?.addEventListener('abort',()=>window.__aborted++,{once:true});return native(input,init);};});
      try { await fn(page,st); assert.deepEqual(errors,[]); }
      finally { state.gate?.release(); st.diagnostic(JSON.stringify({requests:state.requests,optionalGets:count(),aborted:await page.evaluate(()=>window.__aborted).catch(()=>null)}));await context.close(); }
    });
  }
  async function connected(page, room=1) {
    await page.getByText('● 연결됨',{exact:true}).waitFor();
    await page.getByText('history room '+room,{exact:true}).waitFor();
    await page.getByRole('region',{name:`스터디룸 ${room} 참여자`}).getByText('일시정지',{exact:true}).waitFor();
    assert.equal(await page.locator('#chat-content').isEnabled(),true);
    assert.equal(await page.getByRole('button',{name:'다시 확인',exact:true}).count(),0);
  }
  async function send(page,text){await page.locator('#chat-content').fill(text);await page.getByRole('button',{name:'전송',exact:true}).click();await page.getByRole('log').getByText(text,{exact:true}).waitFor();}
  try {
    browser=await chromium.launch({executablePath:process.env.CHROME_PATH??'C:/Program Files/Google/Chrome/Application/chrome.exe',headless:true});
    t.diagnostic(`Chrome ${browser.version()}; isolated Vite source server, no production build`);
    for(const mode of [500,'network']) await scenario(`${mode} failure -> button -> UI and STOMP recovery`,mode===500?500:200,async(page,st)=>{
      let blocked = 0;
      if(mode==='network') await page.route('**/api/study-rooms/1/*',route=> { if(optional.test(new URL(route.request().url()).pathname)){blocked++;return route.abort('failed');}return route.continue(); });
      await page.goto(url); await page.getByRole('button',{name:'다시 확인',exact:true}).waitFor();
      assert.match(await page.getByRole('alert').first().innerText(),/방 기능을 확인하지 못했습니다/);
      assert.equal(await page.locator('#chat-content').isDisabled(),true);
      assert.equal(stomp.wss.clients.size,0);
      if(mode===500) assert.equal(count(),3);
      else {assert.equal(blocked,3);st.diagnostic(`Initial network failures: ${blocked}`);}
      state.mode=200; if(mode==='network') await page.unrouteAll();
      await page.getByRole('button',{name:'다시 확인',exact:true}).click(); await connected(page);await send(page,'recovered '+mode);
      st.diagnostic('Recovery: presence + study status + history rendered; chat SEND/echo via actual fixture socket.');
      if(mode===500){for(const socket of stomp.wss.clients) socket.terminate();await page.getByText(/초 후 다시 연결합니다/).waitFor();await connected(page);await send(page,'after reconnect');}
    });
    for(const code of [401,403]) await scenario(`${code} access error is not unsupported cache`,code,async page=>{
      await page.goto(url);await page.getByRole('button',{name:'다시 확인',exact:true}).waitFor();
      assert.match(await page.getByRole('alert').first().innerText(),/방 접근 권한/);
      assert.equal(stomp.wss.clients.size,0);state.mode=200;
      await page.getByRole('button',{name:'다시 확인',exact:true}).click();await connected(page);
    });
    for(const code of [404,501]) await scenario(`${code} cache skips repeated requests but must not disable another room`,code,async(page,st)=>{
      await page.goto(url);await page.getByText('● 연결됨',{exact:true}).waitFor();assert.equal(count(),3);
      const cached=await page.evaluate(async()=>{const {detectRoomCapabilities}=await import('/src/services/roomCapabilities.ts');return detectRoomCapabilities(1,new AbortController().signal);});
      assert.deepEqual(cached,{presence:false,studyStatus:false,history:false});assert.equal(count(),3);
      state.room=2;state.mode=200;await page.getByRole('button',{name:'fixture room 2'}).click();await page.getByRole('region',{name:'스터디룸 2 참여자'}).waitFor();
      const next=await page.evaluate(async()=>{const {detectRoomCapabilities}=await import('/src/services/roomCapabilities.ts');return detectRoomCapabilities(2,new AbortController().signal);});
      st.diagnostic(JSON.stringify({otherRoomCapabilities:next,otherRoomRequests:count(2),participantUI:await page.getByRole('region',{name:'스터디룸 2 참여자'}).innerText()}));
      assert.deepEqual(next,{presence:true,studyStatus:true,history:true},'room 1 unsupported cache must not suppress room 2');
      await connected(page,2);
    });
    await scenario('retry burst must coalesce in-flight capability requests',500,async(page,st)=>{
      await page.goto(url);const retry=page.getByRole('button',{name:'다시 확인',exact:true});await retry.waitFor();
      state.mode=200;state.gate=deferred();const before=count();
      // Physical clicks do not auto-wait for a disabled button to become enabled.
      await retry.scrollIntoViewIfNeeded();
      const box=await retry.boundingBox();
      for(let i=0;i<5;i++){await page.mouse.click(box.x+box.width/2,box.y+box.height/2);await page.waitForTimeout(60);}
      assert.equal(await page.getByRole('button',{name:'확인 중…',exact:true}).isDisabled(),true);
      const added=count()-before;state.gate.release();state.gate=null;await connected(page);
      st.diagnostic(`5 clicks generated ${added} capability GETs`);assert.ok(added<=3,'one in-flight probe should serve repeated clicks');assert.equal(added,3);
    });
    await scenario('failed retry releases pending state for the next user retry',500,async page=>{
      await page.goto(url);const retry=page.getByRole('button',{name:'다시 확인',exact:true});await retry.waitFor();
      await retry.click();await page.getByRole('button',{name:'다시 확인',exact:true}).waitFor();
      assert.equal(count(),6);
      assert.equal(await retry.isEnabled(),true);
      state.mode=200;await retry.click();await connected(page);await send(page,'second retry recovered');
    });
    for(const action of ['room','unmount']) await scenario(`delayed capability response after ${action} is ignored and aborted`,200,async(page,st)=>{
      state.gate=deferred();const old=state.gate;await page.goto(url);await page.waitForFunction(()=>document.querySelector('#chat-content'));
      await new Promise(r=>setTimeout(r,250));
      state.gate=null;
      if(action==='room'){state.room=2;await page.getByRole('button',{name:'fixture room 2'}).click();await connected(page,2);}else await page.getByRole('button',{name:'fixture unmount'}).click();
      old.release();await page.waitForTimeout(200);
      assert.ok(await page.evaluate(()=>window.__aborted)>=3);
      assert.equal(await page.getByText('history room 1',{exact:true}).count(),0);
      if(action==='unmount'){assert.equal(await page.locator('#chat-content').count(),0);assert.equal(stomp.wss.clients.size,0);}
      st.diagnostic('AbortSignal fired; delayed previous response did not render.');
    });
    await scenario('visibility handler refreshes snapshots only on visible restoration (synthetic event)',200,async(page,st)=>{
      await page.goto(url);await connected(page);await page.waitForTimeout(300);const before=count();
      await page.evaluate(()=>{Object.defineProperty(document,'visibilityState',{configurable:true,get:()=> 'hidden'});document.dispatchEvent(new Event('visibilitychange'));});
      await page.waitForTimeout(100);assert.equal(count(),before);
      await page.evaluate(()=>{Object.defineProperty(document,'visibilityState',{configurable:true,get:()=> 'visible'});document.dispatchEvent(new Event('visibilitychange'));});
      await page.waitForTimeout(250);assert.equal(count()-before,2);await connected(page);st.diagnostic('Real OS tab background/throttling NOT VERIFIED.');
    });
  } finally {await browser?.close();await stomp.close();await new Promise(r=>server.close(r));await vite.close();}
});
