import { csrfCookieFixture } from './csrf-fixture.mjs';
csrfCookieFixture();
import test from 'node:test';
import assert from 'node:assert/strict';
import { ApiError } from '../src/services/api.ts';
import {
  parseAutoPlayback, getAutoPlayback, changeAutoPlayback, createRoomAutoPlayback,
  autoPlaybackFeedback,
} from '../src/services/roomAutoPlayback.ts';

const snap = (revision=0, autoPlaybackRevision=0, overrides={}) => ({
  roomId: 3, autoPlaybackEnabled: false, stopReason: 'NONE', status: 'STOPPED',
  playbackItemId: null, videoId: null, currentPositionMs: 0,
  revision, autoPlaybackRevision, serverTime: '2026-11-06T01:00:00Z', ...overrides,
});
const playing = (revision=3, autoPlaybackRevision=1) => snap(revision, autoPlaybackRevision, {
  autoPlaybackEnabled: true, status: 'PLAYING', playbackItemId: 12,
  videoId: 'dQw4w9WgXcQ', currentPositionMs: 15000,
});
const flush = async () => { for(let i=0;i<35;i++) await Promise.resolve(); };
const event = (roomId=3,type='AUTO_PLAYBACK_SETTINGS_CHANGED') => JSON.stringify({roomId,type});

test('response parser validates two revisions, status/reason, safe IDs, time and nullable fields', () => {
  assert.deepEqual(parseAutoPlayback(snap(),3),snap());
  assert.deepEqual(parseAutoPlayback(playing(),3),playing());
  assert.equal(parseAutoPlayback(snap(7,2,{status:'PAUSED',videoId:'dQw4w9WgXcQ',currentPositionMs:1}),3).status,'PAUSED');
  assert.equal(parseAutoPlayback(snap(7,2,{status:'PLAYING',videoId:'dQw4w9WgXcQ',currentPositionMs:1}),3).playbackItemId,null); // Manual playback is allowed.
  for(const bad of [null, {}, snap(0,0,{roomId:4}), snap(-1), snap(0,-1), snap(1.1),
    snap(1,0.1), snap(1,2,{autoPlaybackEnabled:'true'}), snap(1,2,{stopReason:'BAD'}),
    snap(1,2,{status:'BROKEN'}), snap(1,2,{currentPositionMs:-1}),
    snap(1,2,{playbackItemId:0}), snap(1,2,{playbackItemId:1}),
    snap(1,2,{videoId:'../secret'}),snap(1,2,{serverTime:'tomorrow'}),
    snap(1,2,{serverTime:'2026-11-31T01:00:00Z'}),
    snap(1,2,{videoId:'dQw4w9WgXcQ'}),
    { ...playing(1,0),videoId:null },
    { ...playing(1,0),status:'STOPPED' },
  ]) assert.throws(()=>parseAutoPlayback(bad,3));
  for(const invalidRoom of [-1, 0, 0.1, NaN, '3']) assert.throws(()=>parseAutoPlayback(snap(),invalidRoom));
});

test('GET and all three POST commands send exact headers, cookie and no body', async t => {
  const requests = []; const signal = new AbortController().signal;
  t.mock.method(globalThis,'fetch',async(url,init)=>{
    requests.push([url,init.method??'GET',init.headers.get('X-Playback-Revision'),init.headers.get('X-Auto-Playback-Revision')]);
    assert.equal(init.credentials,'include'); assert.equal(init.signal,signal);
    assert.equal(init.headers.get('Content-Type'),null);
    assert.equal(init.body,undefined);
    return Response.json(snap());
  });
  await getAutoPlayback(3,signal);
  for(const action of ['start','stop','skip']) await changeAutoPlayback(3,action,5,9,signal);
  assert.deepEqual(requests,[
    ['/api/study-rooms/3/auto-playback','GET',null,null],
    ...['start','stop','skip'].map(a=>[`/api/study-rooms/3/auto-playback/${a}`,'POST','5','9']),
  ]);
});

test('invalid request params never reach the server', async t => {
  let calls=0;
  t.mock.method(globalThis,'fetch',async()=>{calls++;return Response.json(snap());});
  for(const invalid of [undefined,null,NaN,Infinity,-1,1.2,'3',Number.MAX_SAFE_INTEGER+1]) {
    await assert.rejects(changeAutoPlayback(3,'start',invalid,2));
    await assert.rejects(changeAutoPlayback(3,'start',0,invalid));
  }
  await assert.rejects(changeAutoPlayback(3,'invalid',0,0));
  await assert.rejects(changeAutoPlayback(-1,'start',0,0));
  assert.equal(calls,0);
});

test('errors are not automatically retried and feedback distinguishes conflicts', async t => {
  for (const status of [400,401,403,404,409,422,429,500]) {
    let calls=0;
    t.mock.method(globalThis,'fetch',async()=>{calls++;return Response.json({detail:'error'},{status});});
    await assert.rejects(changeAutoPlayback(3,'skip',0,0),error=>error instanceof ApiError && error.status===status);
    assert.equal(calls,1);
    assert.ok(autoPlaybackFeedback(new ApiError(status,'','')));
  }
  t.mock.method(globalThis,'fetch',async()=>Response.json(snap(),{status:201}));
  await assert.rejects(changeAutoPlayback(3,'start',0,0));
});

test('duplicate command blocked; 409 refetches but never replays rejected command', async () => {
  let state, resolveCommand, sends=0, gets=0;
  const c=createRoomAutoPlayback(3,s=>{state=s;},()=>assert.fail(),async()=>{gets++;return snap(3,2);},
    ()=>{sends++;return new Promise((resolve,reject)=>{resolveCommand={resolve,reject};});});
  c.start();await flush();
  const command=c.execute('start');
  assert.equal(state.pendingCommand,true);
  await assert.rejects(c.execute('start'),/최신 자동재생/);
  assert.equal(sends,1);
  resolveCommand.reject(new ApiError(409,'','revision conflict'));
  await assert.rejects(command,e=>e.status===409);await flush();
  assert.equal(gets,2);assert.equal(sends,1);
  assert.equal(state.snapshot.revision,3);
  assert.match(state.commandError,/revision|재생 상태/);
  c.dispose();
});

test('applied command response wins over stale GET and older two-dimensional revisions', async () => {
  let resolve, state;
  const c=createRoomAutoPlayback(3,s=>{state=s;},()=>assert.fail(),()=>new Promise(r=>{resolve=r;}));
  c.start(); c.apply(playing(6,3));
  resolve(playing(5,2));await flush();
  assert.equal(state.snapshot.revision,6);assert.equal(state.snapshot.autoPlaybackRevision,3);
  c.apply(playing(7,2)); c.apply(playing(5,4));
  assert.deepEqual(state.snapshot,playing(6,3));
  c.apply({...playing(6,3),serverTime:'2026-11-06T01:00:03Z',currentPositionMs:20000});
  c.apply(playing(6,3)); assert.equal(state.snapshot.currentPositionMs,20000);
  c.dispose();
});

test('notification has no snapshot and events are coalesced behind active REST GET', async () => {
  let state, resolve, calls=0;
  const c=createRoomAutoPlayback(3,s=>{state=s;},()=>assert.fail(),()=>{calls++;return new Promise(r=>resolve=r);});
  c.start();
  for(const bad of ['bad','null',event(4),event(3,'WRONG'),JSON.stringify({type:'AUTO_PLAYBACK_SETTINGS_CHANGED'})]) c.receive(bad);
  for(let i=0;i<20;i++) c.receive(event());
  assert.equal(calls,1);assert.equal(state.snapshot,null);
  resolve(snap(1,1));await flush(); assert.equal(calls,2);
  resolve(playing(2,2));await flush();
  assert.equal(state.snapshot.autoPlaybackEnabled,true);
  assert.equal(calls,2);
  c.dispose();
});

test('authorization error denies and clears private data, disposal aborts pending response', async () => {
  let state, resolve, signal, denied=0;
  const c=createRoomAutoPlayback(3,s=>{state=s;},()=>assert.fail(),(_,s)=>{signal=s;return new Promise(r=>resolve=r);});
  c.start();c.dispose();resolve(playing());await flush();
  assert.equal(signal.aborted,true);assert.equal(state.snapshot,null);
  const d=createRoomAutoPlayback(3,s=>{state=s;},()=>denied++,async()=>{throw new ApiError(403,'','');});
  d.start();await flush();
  assert.equal(denied,1);assert.equal(state.snapshot,null);
  d.dispose();
});
