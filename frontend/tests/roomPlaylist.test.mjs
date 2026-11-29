import { csrfCookieFixture } from './csrf-fixture.mjs';
csrfCookieFixture();
import test from 'node:test';
import assert from 'node:assert/strict';
import { ApiError } from '../src/services/api.ts';
import { getPlaylist, addPlaylistVideo, deletePlaylistVideo, reorderPlaylist, setWatchEnabled, parsePlaylist, youtubeUrl, createRoomPlaylist, canDeletePlaylistItem, playlistFeedback } from '../src/services/roomPlaylist.ts';
import { createChat } from '../src/services/studyRoomChat.ts';
const item = { id: 1, videoId: 'dQw4w9WgXcQ', sortOrder: 0, addedBy: 'member', createdAt: '2026-10-29T00:00:00Z' };
const snapshot = (items = [], enabled = false) => ({roomId: 3, watchEnabled: enabled, items});
const flush = async () => { for(let i=0;i<30;i++) await Promise.resolve(); };

test('playlist REST uses cookie paths, precise payloads and statuses; DELETE never parses 204', async t => {
  const calls = [];
  const signal = new AbortController().signal;
  t.mock.method(globalThis, 'fetch', async (url, init) => {
    calls.push([url, init.method ?? 'GET', init.body && JSON.parse(init.body)]);
    assert.equal(init.credentials, 'include'); assert.equal(init.signal, signal);
    if (init.method === 'DELETE') return { ok:true, status:204, json() { assert.fail('no 204 JSON'); } };
    if (init.method === 'POST') return Response.json(item, {status:201});
    return Response.json(url.endsWith('watch-settings') ? {roomId:3, watchEnabled:true} : snapshot());
  });
  await getPlaylist(3, signal); await addPlaylistVideo(3, 'https://youtu.be/dQw4w9WgXcQ', signal);
  await deletePlaylistVideo(3, 1, signal); await reorderPlaylist(3, [2,1], signal); await setWatchEnabled(3, true, signal);
  assert.deepEqual(calls, [
    ['/api/study-rooms/3/playlist','GET',undefined],
    ['/api/study-rooms/3/playlist/items','POST',{url:'https://youtu.be/dQw4w9WgXcQ'}],
    ['/api/study-rooms/3/playlist/items/1','DELETE',undefined],
    ['/api/study-rooms/3/playlist/items/order','PATCH',{itemIds:[2,1]}],
    ['/api/study-rooms/3/watch-settings','PATCH',{enabled:true}],
  ]);
});

test('playlist parses authoritative snapshots and rejects unsafe identity, wrong room and duplicate data', () => {
  const second = {...item,id:2,videoId:'abcdefghijk',sortOrder:3};
  assert.deepEqual(parsePlaylist(snapshot([second,item]),3).items,[item,second]);
  for (const value of [null, {...snapshot(),roomId:4}, {...snapshot(),watchEnabled:'true'}, snapshot([item,item]), snapshot([{...item,videoId:'../evil'}]), snapshot([{...item,id:-1}])]) assert.throws(() => parsePlaylist(value,3));
  assert.equal(canDeletePlaylistItem('member','owner',item),true);
  assert.equal(canDeletePlaylistItem('owner','owner',item),true);
  assert.equal(canDeletePlaylistItem('third','owner',item),false);
});

test('URL guard rejects fake hosts, credentials and non-HTTPS; final video parsing remains server-side', () => {
  assert.equal(youtubeUrl(' https://youtu.be/dQw4w9WgXcQ '),'https://youtu.be/dQw4w9WgXcQ');
  assert.equal(youtubeUrl('https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=RD123'),'https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=RD123');
  assert.throws(() => youtubeUrl('https://youtube.com/playlist?list=RD1rIOBu1WsEI&playnext=1'), /재생목록이 아닌 단일 YouTube 영상 링크/);
  for (const url of ['https://youtube.com.evil.test/watch?v=dQw4w9WgXcQ','https://evil.test/youtube.com','http://youtube.com/watch?v=x','javascript:alert(1)','https://user@youtube.com/watch?v=x','https://youtube.com:444/watch?v=x']) assert.throws(() => youtubeUrl(url));
});

test('mutations never retry and propagate 400/401/403/404/409/5xx; unexpected success rejected', async t => {
  for (const status of [400,401,403,404,409,500]) {
    let calls=0;
    t.mock.method(globalThis,'fetch',async () => { calls++; return Response.json({title:'ERROR',detail:'server detail'},{status}); });
    await assert.rejects(addPlaylistVideo(3,'https://youtu.be/dQw4w9WgXcQ'), e => e instanceof ApiError && e.status===status);
    assert.equal(calls,1);
  }
  t.mock.method(globalThis,'fetch',async () => Response.json(item,{status:200}));
  await assert.rejects(addPlaylistVideo(3,'https://youtu.be/dQw4w9WgXcQ'), /201|200/);
  assert.match(playlistFeedback(new ApiError(400,'',''),'order'),/최신 목록/);
  assert.match(playlistFeedback(new ApiError(401,'',''),'add'),/로그인/);
});

test('both event types coalesce behind initial fetch; event values never override snapshots', async () => {
  let resolve, calls=0, state;
  const c = createRoomPlaylist(3,s => {state=s;},() => assert.fail(),() => {calls++; return new Promise(r => {resolve=r;});});
  c.start();
  for (const body of ['bad','null',JSON.stringify({roomId:4,type:'PLAYLIST_CHANGED'}),JSON.stringify({roomId:3,type:'WATCH_SETTINGS_CHANGED',watchEnabled:'bad'})]) c.receive('playlist',body);
  for(let i=0;i<20;i++) c.receive('playlist',JSON.stringify({roomId:3,type:'PLAYLIST_CHANGED'}));
  c.receive('watch-settings',JSON.stringify({roomId:3,type:'WATCH_SETTINGS_CHANGED',watchEnabled:true}));
  assert.equal(calls,1); assert.equal(state.snapshot,null);
  resolve(snapshot([item],false)); await flush(); assert.equal(calls,2); assert.equal(state.snapshot.watchEnabled,false);
  resolve(snapshot([],true)); await flush(); assert.equal(state.snapshot.watchEnabled,true); assert.equal(state.snapshot.items.length,0);
  c.dispose();
});

test('disposal aborts and ignores late room responses; denied snapshots clear private data', async () => {
  let resolve, signal, state;
  const c = createRoomPlaylist(3,s=>{state=s;},()=>assert.fail(),(_,s)=>{signal=s;return new Promise(r=>{resolve=r;});});
  c.start(); c.dispose(); resolve(snapshot([item])); await flush(); assert.equal(signal.aborted,true); assert.equal(state.snapshot,null);
  for(const status of [401,403]) {
    let deny=0,calls=0;
    const d=createRoomPlaylist(3,s=>{state=s;},()=>deny++,async()=>{calls++; throw new ApiError(status,'','');});
    d.start(); await flush(); await d.refresh(); assert.equal(deny,1); assert.equal(calls,1); assert.equal(state.snapshot,null); d.dispose();
  }
});

test('failed snapshot preserves previous data, supports manual retry and does not poll', async () => {
  let state, calls=0;
  const c=createRoomPlaylist(3,s=>{state=s;},()=>assert.fail(),async()=>{calls++; if(calls===2) throw new Error('offline'); return snapshot([item]);});
  c.start(); await flush(); await c.refresh(); assert.equal(state.snapshot.items.length,1); assert.ok(state.error); assert.equal(calls,2);
  await c.refresh(); assert.equal(state.error,''); c.dispose();
});

test('existing STOMP client subscribes both topics before GET, cleans up and reloads on next connection', async t => {
  let clients=0,gets=0,state;
  const topics=new Map(),removed=[];
  t.mock.method(globalThis,'fetch',async()=>{assert.ok(topics.has('/topic/rooms/3/playlist')); assert.ok(topics.has('/topic/rooms/3/watch-settings')); gets++;return Response.json(snapshot());});
  const client={connected:true,configure(c){this.config=c;},activate(){this.config.onConnect();},subscribe(topic,cb){topics.set(topic,cb);return{unsubscribe(){removed.push(topic);}};},async deactivate(){}};
  const create=()=>createChat(3,'member',{message(){},status(){},playlist:s=>{state=s;}},{makeClient:()=>{clients++;return client;},authorize:async()=>true,location:{protocol:'http:',host:'localhost'}});
  const c=create(); await flush(); assert.equal(clients,1); assert.equal(gets,1); assert.equal(topics.size,3);
  topics.get('/topic/rooms/3/watch-settings')({body:JSON.stringify({roomId:3,type:'WATCH_SETTINGS_CHANGED',watchEnabled:true})});await flush();assert.equal(gets,2); assert.equal(state.snapshot.watchEnabled,false);
  await c.disconnect();assert.equal(removed.length,3);assert.equal(state.snapshot,null);
  topics.get('/topic/rooms/3/playlist')({body:JSON.stringify({roomId:3,type:'PLAYLIST_CHANGED'})});await flush();assert.equal(gets,2);
  const next=create();await flush();assert.equal(gets,3);await next.disconnect();
});
