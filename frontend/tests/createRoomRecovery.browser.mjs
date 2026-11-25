// #17: actual app/router/root loader, isolated HTTP fixtures, installed Chrome/Playwright.
// Run from repository root with PLAYWRIGHT_MODULE pointing to an installed index.mjs.
import test from 'node:test';
import assert from 'node:assert/strict';
import { createServer as httpServer } from 'node:http';
import { createServer as viteServer } from 'vite';
import { pathToFileURL } from 'node:url';
import { resolve } from 'node:path';
const deferred=()=>{let release;const promise=new Promise(r=>release=r);return {promise,release};};
const ok=roomId=>({status:200,body:{roomId}});
const failure=status=>({status,body:{detail:'isolated membership failure'}});
async function until(fn){const end=Date.now()+10000;while(!fn()){if(Date.now()>end)throw new Error('Fixture observation timeout');await new Promise(r=>setTimeout(r,20));}}

test('#17 actual CreateRoomPage and root loader recovery', {timeout:240000}, async t=>{
  const {chromium}=await import(pathToFileURL(process.env.PLAYWRIGHT_MODULE).href);
  const vite=await viteServer({configFile:false,root:resolve(import.meta.dirname,'..'),server:{middlewareMode:true,hmr:false},appType:'spa'});
  let state;
  const server=httpServer(async(req,res)=>{
    const path=new URL(req.url,'http://localhost').pathname;
    if(!path.startsWith('/api/'))return vite.middlewares(req,res);
    const row={path,method:req.method};state.requests.push(row);
    const json=(body,status=200)=>{if(!res.destroyed){res.writeHead(status,{'content-type':'application/json','cache-control':'no-store'});res.end(JSON.stringify(body));}};
    if(path==='/api/csrf'){res.writeHead(204,{'set-cookie':'XSRF-TOKEN=audit17; Path=/'});res.end();return;}
    if(path==='/api/me')return json({id:'audit17-member',name:'Audit member'},state.auth);
    if(path==='/api/study-rooms/members/me'){
      const response=state.response;row.status=response.status;row.body=response.body;
      if(response.gate)await response.gate.promise;
      if(response.network){res.destroy();return;}
      if(response.raw!==undefined){if(!res.destroyed){res.writeHead(200,{'content-type':'application/json'});res.end(response.raw);}return;}
      return json(response.body,response.status);
    }
    if(path==='/api/study-rooms'&&req.method==='GET')return json({content:[],page:{number:0,totalPages:0,totalElements:0}});
    if(path==='/api/study-rooms'&&req.method==='POST')return json({title:'UNEXPECTED_CREATION'},409);
    return json({detail:'Unexpected fixture endpoint'},404);
  });
  await new Promise(r=>server.listen(0,'127.0.0.1',r));
  const base=`http://127.0.0.1:${server.address().port}`;
  let browser;
  const requests=()=>state.requests.filter(r=>r.path==='/api/study-rooms/members/me');
  const posts=()=>state.requests.filter(r=>r.method==='POST').length;
  const panel=page=>page.locator('section').filter({has:page.getByRole('heading',{name:'스터디룸 만들기',exact:true})});
  const retry=page=>panel(page).getByRole('button',{name:'소속 방 다시 확인',exact:true});
  const form=page=>panel(page).locator('form');
  async function unavailable(page){await retry(page).waitFor();assert.match(await panel(page).getByRole('alert').innerText(),/소속된 스터디룸을 확인하지 못했습니다/);assert.equal(await form(page).count(),0);assert.equal(posts(),0);}
  async function ready(page){await panel(page).getByLabel('방 이름',{exact:true}).waitFor();assert.equal(await panel(page).getByLabel('방 이름',{exact:true}).isEnabled(),true);assert.equal(await retry(page).count(),0);}
  const root=page=>page.evaluate(async()=>{const {default:router}=await import('/src/router/router.tsx');return router.state.loaderData.root;});
  async function revalidate(page){await page.evaluate(async()=>{const {default:router}=await import('/src/router/router.tsx');void router.revalidate();});}
  async function scenario(name,response,fn,auth=200){await t.test(name,async st=>{
    state={auth,response,requests:[]};const context=await browser.newContext({viewport:{width:1280,height:900}});const page=await context.newPage();page.setDefaultTimeout(10000);
    const errors=[];page.on('pageerror',e=>errors.push(e.message));const gates=[];
    await page.addInitScript(()=>{window.__membershipAborts=0;window.__membershipCalls=0;const native=window.fetch;window.fetch=(url,init)=>{if(url==='/api/study-rooms/members/me'){window.__membershipCalls++;init?.signal?.addEventListener('abort',()=>window.__membershipAborts++,{once:true});}return native(url,init);};});
    try{await fn(page,st,gates);assert.deepEqual(errors,[]);assert.equal(posts(),0);}
    finally{for(const g of gates)g.release();state.response.gate?.release();st.diagnostic(JSON.stringify({membership:requests(),authGets:state.requests.filter(r=>r.path==='/api/me').length,posts:posts(),aborts:await page.evaluate(()=>window.__membershipAborts).catch(()=>null),membershipFetchCalls:await page.evaluate(()=>window.__membershipCalls).catch(()=>null)}));await context.close();}
  });}
  try{
    browser=await chromium.launch({executablePath:process.env.CHROME_PATH??'C:/Program Files/Google/Chrome/Application/chrome.exe',headless:true});t.diagnostic(`Chrome ${browser.version()}; production router.tsx + main.tsx, no production build`);
    await scenario('A: logged-in membership 500 -> retry -> empty membership form',failure(500),async(page,st,gates)=>{
      await page.goto(base+'/study-rooms/new');await unavailable(page);assert.equal((await root(page)).authStatus,'authenticated');
      const gate=deferred();gates.push(gate);state.response={...ok(null),gate};const before=requests().length;await retry(page).click();await until(()=>requests().length===before+1);
      assert.equal(await panel(page).getByRole('button',{name:'확인 중…',exact:true}).isDisabled(),true);assert.equal(await form(page).count(),0);
      gate.release();await ready(page);assert.deepEqual((await root(page)).membership,{status:'ready',roomId:null});
    });
    await scenario('B: retry finds room 3 -> existing-room link, no creation',failure(500),async page=>{
      await page.goto(base+'/study-rooms/new');await unavailable(page);state.response=ok(3);await retry(page).click();
      const link=panel(page).getByRole('link',{name:'현재 스터디룸으로 이동'});await link.waitFor();assert.equal(await link.getAttribute('href'),'/study-rooms/3');assert.equal(await form(page).count(),0);
    });
    for(const auth of [false,true])await scenario(`C: 401 at ${auth?'authentication':'membership'} clears identity`,failure(401),async page=>{
      await page.goto(base+'/study-rooms/new');await panel(page).getByRole('link',{name:'로그인 후 방을 만들 수 있습니다.'}).waitFor();
      assert.equal(await form(page).count(),0);const data=await root(page);assert.equal(data.authStatus,'anonymous');assert.equal(data.member,null);
      assert.equal(data.membership.status,auth?'unchecked':'unauthorized');if(auth)assert.equal(requests().length,0);
    },auth?401:200);
    for(const code of [403,404,500,'network'])await scenario(`C: ${code} never becomes empty membership`,code==='network'?{network:true}:failure(code),async page=>{
      await page.goto(base+'/study-rooms/new');await unavailable(page);assert.deepEqual((await root(page)).membership,{status:'unavailable'});
      state.response=ok(null);await retry(page).click();await ready(page);
    });
    for(const [label,response] of [['invalid JSON',{raw:'not-json'}],['missing id',{}],['null body',null],['string id',{roomId:'3'}],['zero',{roomId:0}],['negative',{roomId:-1}],['fraction',{roomId:1.5}],['unsafe integer',{roomId:9007199254740992}]]){
      await scenario(`C: malformed ${label} remains unavailable`,label==='invalid JSON'?response:{status:200,body:response},async page=>{
        await page.goto(base+'/study-rooms/new');await unavailable(page);assert.deepEqual((await root(page)).membership,{status:'unavailable'});
        state.response=ok(null);await retry(page).click();await ready(page);
      });
    }
    await scenario('C: repeated failure releases retry button',failure(500),async page=>{
      await page.goto(base+'/study-rooms/new');await unavailable(page);await retry(page).click();await unavailable(page);assert.equal(requests().length,2);
      state.response=ok(null);await retry(page).click();await ready(page);assert.equal(requests().length,3);
    });
    await scenario('D: five physical retry clicks produce one membership request',failure(500),async(page,st,gates)=>{
      await page.goto(base+'/study-rooms/new');await unavailable(page);const gate=deferred();gates.push(gate);state.response={...ok(null),gate};
      await retry(page).scrollIntoViewIfNeeded();const box=await retry(page).boundingBox();const before=requests().length;
      for(let i=0;i<5;i++){await page.mouse.click(box.x+box.width/2,box.y+box.height/2);await page.waitForTimeout(40);}
      assert.equal(requests().length-before,1);assert.equal(await form(page).count(),0);assert.equal(await panel(page).getByRole('button',{name:'확인 중…',exact:true}).isDisabled(),true);
      gate.release();await ready(page);
    });
    await scenario('D: delayed retry cannot overwrite a newer root revalidation',failure(500),async(page,st,gates)=>{
      await page.goto(base+'/study-rooms/new');await unavailable(page);const gate=deferred();gates.push(gate);state.response={...ok(null),gate};
      const before=requests().length;await retry(page).click();await until(()=>requests().length===before+1);
      state.response=ok(3);await revalidate(page);await panel(page).getByRole('link',{name:'현재 스터디룸으로 이동'}).waitFor();
      gate.release();await page.waitForTimeout(150);assert.deepEqual((await root(page)).membership,{status:'ready',roomId:3});assert.equal(await form(page).count(),0);assert.ok(await page.evaluate(()=>window.__membershipAborts)>=1);
    });
    await scenario('D: navigation during retry aborts previous lookup and unmounts create page',failure(500),async(page,st,gates)=>{
      await page.goto(base+'/study-rooms/new');await unavailable(page);const gate=deferred();gates.push(gate);state.response={...ok(null),gate};
      const before=requests().length;await retry(page).click();await until(()=>requests().length===before+1);state.response=ok(3);
      await panel(page).getByRole('link',{name:'← 목록으로'}).click();await page.getByRole('heading',{name:'나에게 맞는 스터디룸 찾기'}).waitFor();
      gate.release();await page.waitForTimeout(150);assert.equal(await form(page).count(),0);assert.equal(new URL(page.url()).pathname,'/study-rooms');assert.equal((await root(page)).membership.roomId,3);assert.ok(await page.evaluate(()=>window.__membershipAborts)>=1);
    });
    await scenario('D: existing form cannot submit during membership revalidation',ok(null),async(page,st,gates)=>{
      await page.goto(base+'/study-rooms/new');await ready(page);await panel(page).getByLabel('방 이름',{exact:true}).fill('Blocked while revalidating');
      const gate=deferred();gates.push(gate);state.response={...ok(3),gate};const before=requests().length;await revalidate(page);await until(()=>requests().length===before+1);
      // Check the HTML fieldset property and inherited disabled state of actual controls.
      // Playwright isDisabled() is intended for form controls, not the fieldset container.
      await panel(page).getByRole('button',{name:'처리 중…',exact:true}).waitFor();
      assert.equal(await form(page).locator('fieldset').evaluate(el=>el.disabled),true);
      assert.equal(await panel(page).getByLabel('방 이름',{exact:true}).isDisabled(),true);
      assert.equal(await panel(page).getByRole('button',{name:'처리 중…',exact:true}).isDisabled(),true);
      await form(page).evaluate(el=>el.dispatchEvent(new Event('submit',{bubbles:true,cancelable:true})));assert.equal(posts(),0);
      gate.release();await panel(page).getByRole('link',{name:'현재 스터디룸으로 이동'}).waitFor();assert.equal(await form(page).count(),0);
    });
    await scenario('D: delayed first lookup is superseded by navigation',ok(null),async(page,st,gates)=>{
      const gate=deferred();gates.push(gate);state.response={...ok(null),gate};await page.goto(base+'/study-rooms/new');await until(()=>requests().length===1);assert.equal(await form(page).count(),0);
      state.response=ok(3);await page.evaluate(async()=>{const {default:router}=await import('/src/router/router.tsx');void router.navigate('/study-rooms');});
      await page.getByRole('heading',{name:'나에게 맞는 스터디룸 찾기'}).waitFor();gate.release();await page.waitForTimeout(150);
      assert.equal((await root(page)).membership.roomId,3);assert.equal(new URL(page.url()).pathname,'/study-rooms');assert.ok(await page.evaluate(()=>window.__membershipAborts)>=1);
    });
  }finally{await browser?.close();await new Promise(r=>server.close(r));await vite.close();}
});
