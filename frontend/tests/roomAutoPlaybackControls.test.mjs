import test from 'node:test';
import assert from 'node:assert/strict';
import { autoPlaybackControls, manualPlaybackAllowed } from '../src/services/roomAutoPlaybackControls.ts';

const stopped = (overrides={}) => ({
  roomId:3, autoPlaybackEnabled:false, stopReason:'NONE', status:'STOPPED', playbackItemId:null,
  videoId:null, currentPositionMs:0, revision:0, autoPlaybackRevision:0, serverTime:'2026-11-06T01:00:00Z', ...overrides,
});
const playing = (overrides={}) => stopped({
  autoPlaybackEnabled:true, status:'PLAYING', playbackItemId:12,
  videoId:'dQw4w9WgXcQ', revision:1, autoPlaybackRevision:1, ...overrides,
});
const availability = (overrides={}) => autoPlaybackControls({
  owner:true, connected:true, watchEnabled:true, busy:false, latestPlaybackRevision:0,
  snapshot:stopped(), ...overrides,
});

test('manual controls require matching snapshots and never control a FIFO item',()=>{
  const manual=playing({autoPlaybackEnabled:false,playbackItemId:null});
  assert.equal(manualPlaybackAllowed(manual,1),true);
  assert.equal(manualPlaybackAllowed({...manual,status:'PAUSED'},1),true);
  for(const revision of [null,0,2]) assert.equal(manualPlaybackAllowed(manual,revision),false);
  for(const snapshot of [null,stopped(),playing(),playing({autoPlaybackEnabled:false,status:'PAUSED'})]) {
    assert.equal(manualPlaybackAllowed(snapshot,snapshot?.revision??null),false);
  }
});

test('owner can start an empty queue but not stop or skip when auto mode is off',()=>{
  assert.deepEqual([availability().start,availability().stop,availability().skip],[true,false,false]);
});
test('auto mode ON with empty queue allows stop; start and skip are not offered',()=>{
  const x=availability({snapshot:stopped({autoPlaybackEnabled:true,autoPlaybackRevision:1})});
  assert.deepEqual([x.start,x.stop,x.skip],[false,true,false]);
});
test('playing FIFO item permits STOP and SKIP but not another START',()=>{
  const x=availability({snapshot:playing(),latestPlaybackRevision:1});
  assert.deepEqual([x.start,x.stop,x.skip],[false,true,true]);
});
test('paused managed queue can resume or skip; manual stop has auto disabled',()=>{
  const paused=playing({autoPlaybackEnabled:false,status:'PAUSED',stopReason:'OWNER_OFFLINE',autoPlaybackRevision:2});
  const x=availability({snapshot:paused,latestPlaybackRevision:1});
  assert.deepEqual([x.start,x.stop,x.skip],[true,false,true]);
  const autoStillOn=availability({snapshot:{...paused,autoPlaybackEnabled:true}});
  assert.deepEqual([autoStillOn.start,autoStillOn.stop,autoStillOn.skip],[true,true,true]);
});
test('unrelated manual video cannot trigger auto START or SKIP',()=>{
  const manual=playing({autoPlaybackEnabled:false,playbackItemId:null});
  const x=availability({snapshot:manual,latestPlaybackRevision:1});
  assert.deepEqual([x.start,x.stop,x.skip],[false,false,false]);
  assert.match(x.reason,/수동 재생/);
});
test('membership and connection safety gates block all commands',()=>{
  for (const override of [{owner:false},{connected:false},{watchEnabled:false},{busy:true},{snapshot:null}]) {
    const x=availability({...override,snapshot:override.snapshot===null?null:playing()});
    assert.deepEqual([x.start,x.stop,x.skip],[false,false,false]);
  }
});
test('a newer playback revision disables commands until auto snapshot catches up',()=>{
  const x=availability({snapshot:playing({revision:3}),latestPlaybackRevision:4});
  assert.deepEqual([x.start,x.stop,x.skip],[false,false,false]);
  assert.match(x.reason,/새로고침/);
});
test('current queue item cannot be skipped if the server is STOPPED',()=>{
  const x=availability({snapshot:stopped({autoPlaybackEnabled:true})});
  assert.equal(x.skip,false);
});
