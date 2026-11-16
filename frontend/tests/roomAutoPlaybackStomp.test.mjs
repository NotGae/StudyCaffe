import test from 'node:test';
import assert from 'node:assert/strict';
import { createChat } from '../src/services/studyRoomChat.ts';
import { csrfCookieFixture } from './csrf-fixture.mjs';

csrfCookieFixture();

const playback = (revision=1)=>({roomId:3,status:'STOPPED',videoId:null,basePositionMs:0,anchorAt:null,currentPositionMs:0,revision,serverTime:'2026-11-06T01:00:00Z'});
const auto = (revision=1,autoPlaybackRevision=0)=>({roomId:3,autoPlaybackEnabled:false,stopReason:'NONE',status:'STOPPED',playbackItemId:null,videoId:null,currentPositionMs:0,revision,autoPlaybackRevision,serverTime:'2026-11-06T01:00:00Z'});
const playlist = ()=>({roomId:3,watchEnabled:true,items:[]});
const event = type => JSON.stringify({roomId:3,type,revision:2});
const flush = async()=>{for(let i=0;i<50;i++)await Promise.resolve();};

test('one socket subscribes auto-playback plus existing topics, invalidates snapshots, and disconnects cleanly',async t=>{
 const handlers=new Map(),removed=[],requests=[]; let clients=0,autoState;
 t.mock.method(globalThis,'fetch',async(url)=>{
   requests.push(url);
   assert.ok(handlers.has('/topic/rooms/3/auto-playback')); // Subscribe before initial REST GET
   if(url.endsWith('/auto-playback'))return Response.json(auto(requests.length));
   if(url.endsWith('/playback'))return Response.json(playback());
   if(url.endsWith('/playlist'))return Response.json(playlist());
   throw new Error(`Unexpected ${url}`);
 });
 const client={connected:true,configure(c){this.config=c;},activate(){this.config.onConnect();},subscribe(topic,cb){handlers.set(topic,cb);return {unsubscribe(){removed.push(topic);}};},async deactivate(){}};
 const c=createChat(3,'member',{message(){},status(){},playback(){},playlist(){},autoPlayback:s=>{autoState=s;}},
   {makeClient:()=>{clients++;return client;},authorize:async()=>true,location:{protocol:'https:',host:'example.test'}});
 await flush();
 assert.equal(clients,1);assert.equal(handlers.size,5);
 assert.ok(autoState.snapshot);const before=requests.filter(x=>x.endsWith('/auto-playback')).length;
 handlers.get('/topic/rooms/3/auto-playback')({body:event('AUTO_PLAYBACK_SETTINGS_CHANGED')});await flush();
 assert.equal(requests.filter(x=>x.endsWith('/auto-playback')).length,before+1);
 handlers.get('/topic/rooms/3/playback')({body:event('PLAYBACK_CHANGED')});await flush();
 assert.equal(requests.filter(x=>x.endsWith('/auto-playback')).length,before+2);
 handlers.get('/topic/rooms/3/playlist')({body:event('PLAYLIST_CHANGED')});await flush();
 assert.equal(requests.filter(x=>x.endsWith('/auto-playback')).length,before+3);
 const count=requests.length;
 handlers.get('/topic/rooms/3/auto-playback')({body:event('WRONG')});await flush();
 assert.equal(requests.length,count);
 await c.disconnect();assert.equal(removed.length,5);
 assert.equal(autoState.snapshot,null);
 handlers.get('/topic/rooms/3/auto-playback')({body:event('AUTO_PLAYBACK_SETTINGS_CHANGED')});await flush();
 assert.equal(requests.length,count);
});

test('auto command requires live shared STOMP session and uses current double revisions', async t => {
 const requests=[];
 t.mock.method(globalThis,'fetch',async (url,init={}) => {
   if(url.endsWith('/auto-playback') || url.endsWith('/auto-playback/start')) {
     if(init.method==='POST') {
       assert.equal(init.headers.get('X-XSRF-TOKEN'), 'fixture-token');
       requests.push({url,rev:init.headers.get('X-Playback-Revision'),autoRev:init.headers.get('X-Auto-Playback-Revision')});
       return Response.json({...auto(2,1),autoPlaybackEnabled:true});
     }
     return Response.json(auto(1,0));
   }
   if(url.endsWith('/playback')) return Response.json(playback());
   if(url.endsWith('/playlist')) return Response.json(playlist());
   throw new Error(`Unexpected ${url}`);
 });
 const client={connected:false,configure(c){this.config=c;},activate(){this.connected=true;this.config.onConnect();},subscribe(){return {unsubscribe(){}};},async deactivate(){this.connected=false;}};
 let autoState;
 const c=createChat(3,'member',{message(){},status(){},autoPlayback:s=>{autoState=s;}},
   {makeClient:()=>client,authorize:async()=>true,location:{protocol:'https:',host:'example.test'}});
 await assert.rejects(c.changeAutoPlayback('start'),/연결/);
 await flush();
 assert.equal(autoState.snapshot.revision,1);
 await c.changeAutoPlayback('start');
 assert.deepEqual(requests,[{url:'/api/study-rooms/3/auto-playback/start',rev:'1',autoRev:'0'}]);
 assert.equal(autoState.snapshot.autoPlaybackRevision,1);
 await c.disconnect();
 await assert.rejects(c.changeAutoPlayback('skip'),/연결/);
 assert.equal(requests.length,1);
});
