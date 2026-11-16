import { csrfCookieFixture } from './csrf-fixture.mjs';
csrfCookieFixture();
import test from 'node:test';
import assert from 'node:assert/strict';
import { ApiError } from '../src/services/api.ts';
import { getPlayback, changePlayback, parsePlayback, createRoomPlayback, playbackPositionInput, playbackPositionText } from '../src/services/roomPlayback.ts';
import { createChat } from '../src/services/studyRoomChat.ts';
const snapshot = (revision=0, overrides={}) => ({roomId:3,status:'STOPPED',videoId:null,basePositionMs:0,anchorAt:null,currentPositionMs:0,revision,serverTime:'2026-11-02T01:00:00Z',...overrides});
const playing = (revision=1) => snapshot(revision,{status:'PLAYING',videoId:'dQw4w9WgXcQ',basePositionMs:30000,anchorAt:'2026-11-02T00:59:50Z',currentPositionMs:40000});
const event=(revision,roomId=3)=>JSON.stringify({roomId,type:'PLAYBACK_CHANGED',revision});
const flush=async()=>{for(let i=0;i<30;i++) await Promise.resolve();};

test('GET and five commands use exact cookie API contracts, numeric item ID and no body for pause/resume/stop',async t=>{
 const calls=[];const signal=new AbortController().signal;
 t.mock.method(globalThis,'fetch',async(url,init)=>{calls.push([url,init.method??'GET',init.body&&JSON.parse(init.body)]);assert.equal(init.credentials,'include');assert.equal(init.cache,'no-store');assert.equal(init.headers.get('X-Playback-Revision'),init.method==='POST'?'7':null);assert.equal(init.headers.get('Content-Type'),init.body?'application/json':null);assert.equal(init.signal,signal);return Response.json(snapshot());});
 await getPlayback(3,signal);
 for(const command of [{action:'play',itemId:12,positionMs:30000},{action:'pause'},{action:'resume'},{action:'seek',positionMs:60000},{action:'stop'}]) await changePlayback(3,command,7,signal);
 assert.deepEqual(calls,[['/api/study-rooms/3/playback','GET',undefined],['/api/study-rooms/3/playback/play','POST',{itemId:12,positionMs:30000}],['/api/study-rooms/3/playback/pause','POST',undefined],['/api/study-rooms/3/playback/resume','POST',undefined],['/api/study-rooms/3/playback/seek','POST',{positionMs:60000}],['/api/study-rooms/3/playback/stop','POST',undefined]]);
});
test('runtime schema rejects invalid states, unsafe integers and cross-room snapshots',()=>{
 assert.deepEqual(parsePlayback(playing(),3),playing());
 for(const bad of [null,{...snapshot(),roomId:4},snapshot(-1),snapshot(1,{videoId:'dQw4w9WgXcQ'}),playing(1.1),{...playing(),anchorAt:null},{...playing(),status:'PAUSED'},{...playing(),videoId:'../evil'},snapshot(1,{serverTime:'bad'}),snapshot(1,{currentPositionMs:NaN})]) assert.throws(()=>parsePlayback(bad,3));
 assert.equal(parsePlayback(snapshot(2,{status:'PAUSED',videoId:'dQw4w9WgXcQ',basePositionMs:1,currentPositionMs:1}),3).status,'PAUSED');
});
test('missing, negative, fractional and unsafe command revisions never reach the server',async t=>{
 let calls=0;t.mock.method(globalThis,'fetch',async()=>{calls++;return Response.json(snapshot());});
 for(const revision of [undefined,null,-1,0.5,NaN,Infinity,Number.MAX_SAFE_INTEGER+1,'7']) {
  await assert.rejects(changePlayback(3,{action:'stop'},revision));
 }
 assert.equal(calls,0);
});
test('conflicting commands retain server revision; refresh recovers without replaying the rejected command',async t=>{
 let current=playing(7),state;const requests=[];
 t.mock.method(globalThis,'fetch',async(url,init)=>{
  requests.push([init.method??'GET',init.headers.get('X-Playback-Revision')]);
  if(init.method==='POST') {
   if(init.headers.get('X-Playback-Revision')!==String(current.revision))return Response.json({detail:'stale'},{status:409});
   current=snapshot(8,{status:'PAUSED',videoId:current.videoId,basePositionMs:40000,currentPositionMs:40000});
  }
  return Response.json(current);
 });
 const c=createRoomPlayback(3,s=>{state=s;},()=>assert.fail());c.start();await flush();
 const results=await Promise.allSettled([changePlayback(3,{action:'pause'},state.snapshot.revision),changePlayback(3,{action:'pause'},state.snapshot.revision)]);
 assert.equal(results[0].status,'fulfilled');assert.equal(results[1].status,'rejected');assert.equal(results[1].reason.status,409);
 c.apply(results[0].value);await c.refresh();
 assert.equal(state.snapshot.revision,8);assert.equal(state.snapshot.status,'PAUSED');
 assert.deepEqual(requests,[['GET',null],['POST','7'],['POST','7'],['GET',null]]);c.dispose();
});
test('late join and reconnect restore PLAYING, PAUSED and STOPPED without an event',async()=>{
 for(const initial of [playing(23),snapshot(24,{status:'PAUSED',videoId:'dQw4w9WgXcQ',basePositionMs:60000,currentPositionMs:60000}),snapshot(25)]) {
  let state,calls=0;
  for(let connection=0;connection<2;connection++) {
   const c=createRoomPlayback(3,s=>{state=s;},()=>assert.fail(),async()=>{calls++;return initial;});
   c.start();await flush();assert.deepEqual(state.snapshot,initial);c.dispose();
  }
  assert.equal(calls,2);
 }
});
test('input converts fractional seconds to milliseconds without local clock assumptions',()=>{
 assert.equal(playbackPositionInput('30.125'),30125);assert.equal(playbackPositionInput('0'),0);assert.equal(playbackPositionText(3661000),'01:01:01');
 for(const value of ['','-1','NaN','Infinity','1.1234','1e10','999999999999999999']) assert.throws(()=>playbackPositionInput(value));
});
test('invalid commands never call fetch; errors and unexpected statuses never trigger automatic retry',async t=>{
 let calls=0;t.mock.method(globalThis,'fetch',async()=>{calls++;return Response.json(snapshot());});
 for(const command of [{action:'play',itemId:0,positionMs:0},{action:'play',itemId:1,positionMs:-1},{action:'seek',positionMs:0.1},{action:'unknown'}]) await assert.rejects(changePlayback(3,command,0));
 assert.equal(calls,0);
 for(const status of [400,401,403,404,409,500]) {let n=0;t.mock.method(globalThis,'fetch',async()=>{n++;return Response.json({title:'ERROR',detail:'detail'},{status});});await assert.rejects(changePlayback(3,{action:'stop'},0),e=>e instanceof ApiError&&e.status===status);assert.equal(n,1);}
 t.mock.method(globalThis,'fetch',async()=>Response.json(snapshot(),{status:201}));await assert.rejects(changePlayback(3,{action:'stop'},0));
});
test('burst invalidations queue one refresh; malformed/cross-room/old revisions do not query',async()=>{
 let resolve,calls=0,state;const c=createRoomPlayback(3,s=>{state=s;},()=>assert.fail(),()=>{calls++;return new Promise(r=>{resolve=r;});});
 c.start();
 for(const bad of ['broken','null',event(1,4),event(-1),event(1.2),JSON.stringify({roomId:3,type:'OTHER',revision:1})]) c.receive(bad);
 for(let i=1;i<=20;i++) c.receive(event(i));assert.equal(calls,1);
 resolve(snapshot(1));await flush();assert.equal(calls,2);
 resolve(playing(20));await flush();assert.equal(state.snapshot.revision,20);
 c.receive(event(20));c.receive(event(19));assert.equal(calls,2);c.dispose();
});
test('new mutation snapshot wins over an older GET; equal revision cannot rewind server snapshot time',async()=>{
 let resolve,state;const c=createRoomPlayback(3,s=>{state=s;},()=>assert.fail(),()=>new Promise(r=>{resolve=r;}));
 c.start();c.apply(playing(8));resolve(snapshot(7));await flush();assert.equal(state.snapshot.revision,8);assert.equal(state.snapshot.status,'PLAYING');
 c.apply({...playing(8),currentPositionMs:42000,serverTime:'2026-11-02T01:00:02Z'});
 c.apply(playing(8));assert.equal(state.snapshot.currentPositionMs,42000);
 c.apply(snapshot(7));assert.equal(state.snapshot.revision,8);c.dispose();
});
test('unknown state retries even equal event; 401/403 clear private data, network failure preserves it',async()=>{
 let state,calls=0;const c=createRoomPlayback(3,s=>{state=s;},()=>assert.fail(),async()=>{calls++;if(calls===2)throw new Error('offline');return snapshot(4);});
 c.start();await flush();await c.refresh();assert.equal(state.snapshot.revision,4);assert.ok(state.error);c.receive(event(4));await flush();assert.equal(calls,3);assert.equal(state.error,'');c.dispose();
 for(const status of [401,403]) {let denied=0,n=0;const d=createRoomPlayback(3,s=>{state=s;},()=>denied++,async()=>{n++;throw new ApiError(status,'','');});d.start();await flush();await d.refresh();assert.equal(denied,1);assert.equal(n,1);assert.equal(state.snapshot,null);d.dispose();}
});
test('dispose aborts pending requests and ignores late responses, mutation snapshots and events',async()=>{
 let resolve,signal,state,calls=0;const c=createRoomPlayback(3,s=>{state=s;},()=>assert.fail(),(_,s)=>{signal=s;calls++;return new Promise(r=>{resolve=r;});});
 c.start();c.receive(event(5));c.dispose();resolve(playing(5));await flush();c.apply(playing(6));c.receive(event(7));assert.equal(signal.aborted,true);assert.equal(state.snapshot,null);assert.equal(calls,1);
});
test('one existing STOMP client subscribes before initial GET, handles playback/playlist/OFF and cleans up',async t=>{
 const handlers=new Map(),removed=[];let clients=0,gets=0,state;
 t.mock.method(globalThis,'fetch',async(url)=>{
  if(url.endsWith('/playlist'))return Response.json({roomId:3,watchEnabled:true,items:[]});
  assert.ok(handlers.has('/topic/rooms/3/playback'));gets++;return Response.json(snapshot(gets));
 });
 const client={connected:true,configure(c){this.c=c;},activate(){this.c.onConnect();},subscribe(topic,cb){handlers.set(topic,cb);return{unsubscribe(){removed.push(topic);}};},async deactivate(){}};
 const open=()=>createChat(3,'me',{message(){},status(){},playlist(){},playback:s=>{state=s;}},{makeClient:()=>{clients++;return client;},authorize:async()=>true,location:{protocol:'https:',host:'example.test'}});
 const c=open();await flush();assert.equal(clients,1);assert.equal(handlers.size,4);assert.equal(gets,1);
 handlers.get('/topic/rooms/3/playback')({body:event(2)});await flush();assert.equal(gets,2);
 handlers.get('/topic/rooms/3/playlist')({body:JSON.stringify({roomId:3,type:'PLAYLIST_CHANGED'})});await flush();assert.equal(gets,3);
 handlers.get('/topic/rooms/3/watch-settings')({body:JSON.stringify({roomId:3,type:'WATCH_SETTINGS_CHANGED',watchEnabled:false})});await flush();assert.equal(gets,4);
 await c.disconnect();assert.equal(removed.length,4);assert.equal(state.snapshot,null);handlers.get('/topic/rooms/3/playback')({body:event(9)});await flush();assert.equal(gets,4);
 const next=open();await flush();assert.equal(gets,5);await next.disconnect();
});

