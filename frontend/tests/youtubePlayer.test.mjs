import test from 'node:test';
import assert from 'node:assert/strict';
import { makePlaybackClock, targetPositionMs, beginPlaybackRequest, recordPlaybackResponse } from '../src/services/playbackClock.ts';
import { createYouTubeSync, youtubeErrorMessage, loadYouTubeAPI } from '../src/services/youtubePlayer.ts';
import { createRoomPlayback } from '../src/services/roomPlayback.ts';
const snapshot=(status='PLAYING', revision=1, videoId='dQw4w9WgXcQ')=>({roomId:3,status,videoId:status==='STOPPED'?null:videoId,basePositionMs:status==='STOPPED'?0:30000,currentPositionMs:status==='STOPPED'?0:30000,anchorAt:status==='PLAYING'?'2026-11-02T01:00:00Z':null,revision,serverTime:'2026-11-02T01:00:00Z'});
const clock=(status='PLAYING',revision=1,video)=>makePlaybackClock(snapshot(status,revision,video),0,0);
function setup() {
 let time=0,feedback;const calls=[];
 const player={state:-1,position:0,duration:0,
  loadVideoById(v){calls.push(['load',v]);},cueVideoById(v){calls.push(['cue',v]);},
  playVideo(){calls.push(['play']);},pauseVideo(){calls.push(['pause']);},stopVideo(){calls.push(['stop']);},
  seekTo(s){calls.push(['seek',s]);},getCurrentTime(){return this.position;},getDuration(){return this.duration;},getPlayerState(){return this.state;},
  setVolume(v){calls.push(['volume',v]);},mute(){calls.push(['mute']);},unMute(){calls.push(['unmute']);},destroy(){calls.push(['destroy']);},
 };
 const sync=createYouTubeSync(s=>{feedback=s;},()=>time);
 return {sync,player,calls,time:v=>{time=v;},feedback:()=>feedback};
}
test('monotonic target uses bounded RTT; pause/stop never advance and unknown duration is not zero',()=>{
 assert.equal(targetPositionMs(makePlaybackClock(snapshot(),0,10000),11000),31750);
 assert.equal(targetPositionMs(makePlaybackClock(snapshot(),100,50),0),30000);
 assert.equal(targetPositionMs(clock('PAUSED'),999999),30000);
 assert.equal(targetPositionMs(clock('STOPPED'),999999),0);
});
test('ready applies only latest snapshot; new videos load once, paused videos cue without seek',()=>{
 const x=setup();x.sync.setClock(clock());x.sync.setClock(clock('PAUSED',2,'abcdefghijk'));assert.equal(x.calls.length,0);
 x.sync.ready(x.player);assert.deepEqual(x.calls,[['cue',{videoId:'abcdefghijk',startSeconds:30}]]);
 x.player.state=5;x.time(5000);x.sync.tick();assert.equal(x.calls.length,1);
 x.sync.setClock(clock('PLAYING',3,'dQw4w9WgXcQ'));assert.equal(x.calls.at(-1)[0],'load');
 assert.equal(x.calls.filter(c=>c[0]==='load').length,1);
});
test('playing drift threshold, buffering and two-second cooldown prevent repeated seeks',()=>{
 const x=setup();x.sync.setClock(clock());x.sync.ready(x.player);x.player.state=1;
 x.time(1000);x.sync.tick();assert.equal(x.calls.length,1);
 x.time(5000);x.player.position=34;x.sync.tick();assert.equal(x.calls.length,1);
 x.player.position=33.5;x.sync.tick();assert.deepEqual(x.calls.at(-1),['seek',35]);
 x.time(6000);x.sync.tick();assert.equal(x.calls.length,2);
 x.time(10000);x.player.state=3;x.sync.tick();assert.equal(x.calls.length,2);
});
test('paused correction pauses first, cues unstarted video, and clamps only a known duration',()=>{
 const x=setup();x.sync.setClock(clock());x.sync.ready(x.player);x.player.state=1;x.player.position=29;x.time(5000);
 x.sync.setClock(clock('PAUSED',2));assert.deepEqual(x.calls.slice(-2),[['pause'],['seek',30]]);
 x.player.state=5;x.time(10000);x.sync.tick();assert.equal(x.calls.at(-1)[0],'cue');
 x.player.state=1;x.player.duration=32;x.time(15000);x.sync.setClock(clock('PLAYING',3));assert.deepEqual(x.calls.at(-1),['seek',32]);
});
test('autoplay block suppresses periodic attempts; click restores latest position locally',()=>{
 const x=setup();x.sync.setClock(clock());x.sync.ready(x.player);x.sync.onBlocked();x.time(20000);x.sync.tick();assert.equal(x.calls.length,1);assert.equal(x.feedback().blocked,true);
 x.sync.startLocally();assert.deepEqual(x.calls.slice(-2),[['seek',50],['play']]);assert.equal(x.feedback().blocked,false);
 x.sync.setClock(clock('PAUSED',2));const n=x.calls.length;x.sync.startLocally();assert.equal(x.calls.length,n);
});
test('STOPPED clears local video, late PLAYING is stopped, errors/ENDED never change server state',()=>{
 const x=setup();x.sync.setClock(clock());x.sync.ready(x.player);x.sync.onError(153);x.time(5000);x.sync.tick();assert.equal(x.calls.length,1);assert.match(x.feedback().error,/153/);
 x.sync.setClock(clock('STOPPED',2));assert.equal(x.calls.at(-1)[0],'stop');assert.equal(x.feedback().error,'');
 x.sync.onStateChange(1);assert.equal(x.calls.at(-1)[0],'stop');
 x.sync.setClock(clock('PLAYING',3));x.sync.onStateChange(0);const n=x.calls.length;x.time(30000);x.sync.tick();assert.equal(x.calls.length,n);assert.equal(x.feedback().ended,true);
});
test('disposed adapter ignores all late callbacks and snapshots; audio is local only',()=>{
 const x=setup();x.sync.ready(x.player);x.sync.volume(120,true);assert.deepEqual(x.calls,[['volume',100],['mute']]);
 x.sync.dispose();x.sync.setClock(clock());x.sync.ready(x.player);x.sync.startLocally();x.sync.onBlocked();x.sync.onError(100);x.sync.tick();x.sync.volume(20,false);assert.equal(x.calls.length,2);
});
test('YouTube error messages distinguish deleted videos, embed restrictions and identification',()=>{
 assert.match(youtubeErrorMessage(100),/삭제/);for(const code of [101,150])assert.match(youtubeErrorMessage(code),/외부 사이트/);
 assert.match(youtubeErrorMessage(153),/Referer/);assert.match(youtubeErrorMessage(5),/5/);
});
test('equal revision and server time use request generation, while newer revision always wins',()=>{
 let state;const c=createRoomPlayback(3,s=>{state=s;},()=>assert.fail());
 const old=beginPlaybackRequest(),next=beginPlaybackRequest();
 const newer=recordPlaybackResponse(snapshot(),next),older=recordPlaybackResponse(snapshot(),old);
 c.apply(newer);const applied=state.clock;c.apply(older);assert.equal(state.clock,applied);
 c.apply(recordPlaybackResponse(snapshot('PAUSED',2),old));assert.equal(state.snapshot.revision,2);c.dispose();
});
test('official loader shares one script/promise, invokes ready and restores prior callback',async t=>{
 const scripts=[];let prior=0;const previous=()=>prior++;
 const originalWindow=globalThis.window,originalDocument=globalThis.document;
 t.after(()=>{if(originalWindow===undefined)delete globalThis.window;else globalThis.window=originalWindow;if(originalDocument===undefined)delete globalThis.document;else globalThis.document=originalDocument;});
 globalThis.window={onYouTubeIframeAPIReady:previous};
 globalThis.document={querySelector:()=>null,createElement:()=>Object.assign(new EventTarget(),{remove(){}}),head:{appendChild:s=>scripts.push(s)}};
 const first=loadYouTubeAPI(),second=loadYouTubeAPI();assert.equal(first,second);assert.equal(scripts.length,1);assert.equal(scripts[0].src,'https://www.youtube.com/iframe_api');
 window.YT={Player:class {}};window.onYouTubeIframeAPIReady();assert.equal(await first,window.YT);assert.equal(prior,1);assert.equal(window.onYouTubeIframeAPIReady,previous);
});
