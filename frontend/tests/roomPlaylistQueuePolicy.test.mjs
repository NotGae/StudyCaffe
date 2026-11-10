import test from 'node:test';
import assert from 'node:assert/strict';
import { playlistQueuePolicy, canRemoveQueuedItem, reorderedPlaylistIds } from '../src/services/roomPlaylistQueuePolicy.ts';
import { ApiError } from '../src/services/api.ts';
import { playlistFeedback } from '../src/services/roomPlaylist.ts';

const a = { id: 11, videoId: 'aaaaaaaaaaa', sortOrder: 0, addedBy: 'guest', createdAt: '2026-11-06T00:00:00Z' };
const b = { id: 12, videoId: 'bbbbbbbbbbb', sortOrder: 1, addedBy: 'other', createdAt: '2026-11-06T00:00:00Z' };
const c = { id: 13, videoId: 'ccccccccccc', sortOrder: 2, addedBy: 'guest', createdAt: '2026-11-06T00:00:00Z' };
const playlist = { roomId: 7, watchEnabled: true, items: [a, b, c] };
const current = { roomId: 7, autoPlaybackEnabled: true, stopReason: 'NONE', status: 'PLAYING', playbackItemId: a.id,
  videoId: a.videoId, currentPositionMs: 900, revision: 1, autoPlaybackRevision: 1, serverTime: '2026-11-06T00:00:01Z' };
const auto = (snapshot = current) => ({ snapshot, loading: false, pendingCommand: false, error: '', commandError: '' });
const playback = (snapshot = current) => ({ snapshot: {roomId: snapshot.roomId, status:snapshot.status, videoId:snapshot.videoId, revision:snapshot.revision}, loading: false, error: '', clock: null });
const policy = (p = playlist, x = auto(), y = playback(), connected = true) => playlistQueuePolicy(p, x, y, connected);

test('playing item is frozen; adjacent queued item cannot cross the playing slot, requests still include all IDs', () => {
  assert.equal(reorderedPlaylistIds(playlist.items, 0, 1, a.id), null);
  assert.equal(reorderedPlaylistIds(playlist.items, 1, -1, a.id), null);
  assert.deepEqual(reorderedPlaylistIds(playlist.items, 1, 1, a.id), [a.id, c.id, b.id]);
  assert.deepEqual(reorderedPlaylistIds(playlist.items, 2, -1, a.id), [a.id, c.id, b.id]);
  assert.equal(reorderedPlaylistIds(playlist.items, 2, 1, a.id), null);
  assert.equal(reorderedPlaylistIds(playlist.items, -1, 1, a.id), null);
  assert.deepEqual(reorderedPlaylistIds(playlist.items, 0, 1, null), [b.id, a.id, c.id]);
});

test('paused current item remains frozen until skip; queue privileges match owner/requester', () => {
  const paused = {...current, status: 'PAUSED', autoPlaybackEnabled:false, stopReason: 'MANUAL'};
  const p = policy(playlist, auto(paused), playback(paused));
  assert.equal(p.canManageItems, true);
  assert.equal(p.currentItemId, a.id);
  assert.match(p.title, /일시정지/);
  assert.equal(canRemoveQueuedItem('owner','owner',a,p),false);
  assert.equal(canRemoveQueuedItem('guest','owner',a,p),false);
  assert.equal(canRemoveQueuedItem('guest','owner',c,p),true);
  assert.equal(canRemoveQueuedItem('owner','owner',b,p),true);
  assert.equal(canRemoveQueuedItem('guest','owner',b,p),false);
  assert.equal(canRemoveQueuedItem('other','owner',b,p),true);
  assert.equal(reorderedPlaylistIds(playlist.items,0,1,a.id),null);
});

test('out-of-range indices and invalid moves never produce an order request', () => {
  for (const index of [-1, playlist.items.length, NaN, 1.5]) {
    for (const step of [-1, 1]) assert.equal(reorderedPlaylistIds(playlist.items,index,step,null),null);
  }
  for (const step of [0, 2, -2, NaN]) assert.equal(reorderedPlaylistIds(playlist.items,1,step,null),null);
  assert.equal(reorderedPlaylistIds([],0,1,null),null);
});

test('current item must match the video as well as the item ID before any queue mutation', () => {
  const inconsistent = {...playlist,items:[{...a,videoId:b.videoId},b,c]};
  const result = policy(inconsistent);
  assert.equal(result.canManageItems,false);
  assert.match(result.syncWarning,/재조회/);
  assert.equal(canRemoveQueuedItem('owner','owner',c,result),false);
});

test('owner offline preserves ability to submit; no false promise to autoplay', () => {
  const offline = {...current, autoPlaybackEnabled:false, status:'PAUSED', stopReason:'OWNER_OFFLINE'};
  const p = policy(playlist, auto(offline), playback(offline));
  assert.match(p.title,/방장 연결 종료/);
  assert.match(p.description,/신청은 계속/);
  assert.equal(p.canManageItems,true);
});

test('AUTO ON with no current is distinguished from AUTO OFF and watch disabled', () => {
  const stopped = {...current, status:'STOPPED', videoId:null, playbackItemId:null, currentPositionMs:0};
  const waiting = policy(playlist,auto(stopped),playback(stopped));
  assert.match(waiting.title,/ON/);
  const manual = {...stopped,autoPlaybackEnabled:false,stopReason:'MANUAL'};
  assert.match(policy(playlist,auto(manual),playback(manual)).title,/OFF/);
  const off = policy({...playlist,watchEnabled:false},auto(manual),playback(manual));
  assert.match(off.title,/같이보기 OFF/);
});

test('unknown/errored/pending/disconnected/stale snapshots prohibit queue mutation', () => {
  for (const [p, x, y, connected] of [
    [playlist,auto(null),playback(),true],
    [playlist,{...auto(),loading:true},playback(),true],
    [playlist,{...auto(),pendingCommand:true},playback(),true],
    [playlist,{...auto(),error:'offline'},playback(),true],
    [playlist,auto(),{...playback(),loading:true},true],
    [playlist,auto(),{...playback(),error:'offline'},true],
    [playlist,auto(),playback(),false],
    [playlist,auto(),playback({...current,revision:2}),true],
    [playlist,auto(),playback({...current,videoId:b.videoId}),true],
    [playlist,auto(),playback({...current,status:'PAUSED'}),true],
    [{...playlist,roomId:8},auto(),playback(),true],
    [{...playlist,items:[b,c]},auto(),playback(),true],
  ]) {
    const result = policy(p,x,y,connected);
    assert.equal(result.canManageItems,false);
    assert.equal(canRemoveQueuedItem('owner','owner',b,result),false);
  }
});

test('queued item UI cannot assume a status field absent from the public DTO', () => {
  assert.equal(Object.hasOwn(a,'queueStatus'),false);
  assert.equal(policy(playlist,auto(),playback()).canManageItems,true);
});

test('409 feedback distinguishes deleting current item and reordering it without automatic retry', () => {
  const conflict = new ApiError(409,'CONFLICT','changed');
  assert.match(playlistFeedback(conflict,'delete'),/건너뛰기/);
  assert.match(playlistFeedback(conflict,'order'),/순서/);
  assert.match(playlistFeedback(conflict,'add'),/등록된/);
});

test('the RoomPlaylist UI uses the shared revision-aware auto-playback command for skip, no delete-as-skip', async () => {
  const { readFileSync } = await import('node:fs');
  const src = readFileSync(new URL('../src/components/RoomPlaylist.tsx',import.meta.url),'utf8');
  assert.match(src,/onAutoAction\("skip"\)/);
  assert.match(src,/canRemoveQueuedItem\(memberId, ownerId, latest, policy\)/);
  assert.match(src,/reorderedPlaylistIds\(snapshot\.items, index, step, policy\.currentItemId\)/);
  assert.doesNotMatch(src,/deletePlaylistVideo\(roomId, item\.id/);
});
