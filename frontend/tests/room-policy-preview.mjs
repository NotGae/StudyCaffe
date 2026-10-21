// Local-only UI fixtures. No requests are forwarded to the real backend or database.
// Build frontend first, then: node tests/room-policy-preview.mjs
import { createServer } from 'node:http';
import { attachChatFixture } from './stomp-fixture.mjs';
import { readFile } from 'node:fs/promises';
import { resolve, extname, sep } from 'node:path';
const root = resolve(import.meta.dirname, '../dist');
let session = null;
let savedSeconds = 0;
let membership = 1;
let authenticated = process.env.PREVIEW_AUTH !== "anonymous";
const roomRows = [1, 2].map(id => ({ id, ownerId: 'other-owner', name: `테스트 방 ${id}`, description: '회원당 한 방 정책 검증', memberCount: id === 1 ? 2 : 1, capacity: 5, status: 'ACTIVE', createdAt: '2026-10-16T01:00:00Z' }));
const memberId = '11111111-2222-3333-4444-555555555555';
function studyMember() {
  const idle = !session || session.status === 'COMPLETED';
  return { memberId, sessionId: idle ? null : session.id, status: idle ? 'IDLE' : session.status,
    accumulatedSeconds: idle ? 0 : session.accumulatedSeconds, lastResumedAt: idle ? null : session.lastResumedAt };
}
function json(res, data, status = 200) {
  res.writeHead(status, { 'Content-Type': 'application/json', 'Cache-Control': 'no-store' }); res.end(JSON.stringify(data));
}
const server = createServer(async (req, res) => {
  const url = new URL(req.url, 'http://127.0.0.1');
  const path = url.pathname;
  if (path === "/api/logout" && req.method === "POST") { authenticated = false; for (const socket of chatFixture.wss.clients) socket.close(1008); res.writeHead(204); return res.end(); }
  if (path === "/api/me" && !authenticated) return json(res, { detail: "Login required" }, 401);
  if (path.startsWith("/api/") && path !== "/api/me" && !(req.method === "GET" && /^\/api\/study-rooms(?:\/\d+)?$/.test(path)) && !authenticated) return json(res, { detail: "Login required" }, 401);
  if (process.env.PREVIEW_OPTIONAL === "off" && /\/(presence|study-status|chat-messages)$/.test(path)) return json(res, { detail: "Not implemented" }, 404);
  if (path === '/api/study-rooms/members/me') return json(res, { roomId: membership });
  const conflict = code => json(res, { title: code, detail: code }, 409);
  if (path === '/api/study-rooms' && req.method === 'GET') return json(res, { content: roomRows.filter(r => r.status === 'ACTIVE'), page: { number: 0, totalPages: 1, totalElements: roomRows.filter(r => r.status === 'ACTIVE').length } });
  if (path === '/api/study-rooms' && req.method === 'POST') {
    if (membership) return conflict('ROOM_ALREADY_IN_ANOTHER_ROOM');
    let body = ''; for await (const chunk of req) body += chunk;
    const input = JSON.parse(body);
    const room = { ...roomRows[0], ...input, id: 3, ownerId: memberId, memberCount: 1, status: 'ACTIVE' };
    roomRows.push(room); membership = 3; return json(res, room, 201);
  }
  const match = path.match(/^\/api\/study-rooms\/(\d+)(\/join|\/members\/me)?$/);
  if (match) {
    const id = Number(match[1]); const room = roomRows.find(r => r.id === id);
    if (!room) return json(res, { title: 'ROOM_NOT_FOUND' }, 404);
    if (req.method === 'GET') return json(res, room);
    if (req.method === 'PATCH') { let body = ''; for await (const chunk of req) body += chunk; Object.assign(room, JSON.parse(body)); return json(res, room); }
    if (match[2] === '/join') {
      if (membership === id) return conflict('ROOM_ALREADY_JOINED');
      if (membership) return conflict('ROOM_ALREADY_IN_ANOTHER_ROOM');
      membership = id; room.memberCount++; return json(res, room);
    }
    if (req.method === 'DELETE') {
      if (session && session.status !== 'COMPLETED') return conflict('ACTIVE_SESSION_EXISTS');
      if (match[2] === '/members/me') {
        if (room.ownerId === memberId) return conflict('ROOM_OWNER_CANNOT_LEAVE');
        if (membership !== id) return conflict('ROOM_NOT_JOINED');
      } else {
        if (room.ownerId !== memberId) return json(res, { title: 'ROOM_OWNER_ONLY' }, 403);
        if (room.memberCount > 1) return conflict('ROOM_HAS_MEMBERS');
        room.status = 'CLOSED';
      }
      membership = null; chatFixture.disconnectUnauthorized(); room.memberCount--; res.writeHead(204); return res.end();
    }
  }
  if (path === '/api/me') return json(res, { id: memberId, name: '통계 화면 테스트' });
  if (path === '/api/study-sessions/me/active') return session && session.status !== 'COMPLETED' ? json(res, session) : json(res, { title: 'SESSION_NOT_FOUND' }, 404);
  if (path === '/api/study-sessions/me') return json(res, { content: [], page: { number: 0, totalPages: 0, totalElements: 0 } });
  if (path.startsWith('/api/study-sessions/statistics/')) {
    const range = path.split('/').pop();
    const start = range === 'today' ? 16 : range === 'week' ? 12 : 1;
    const count = range === 'today' ? 1 : range === 'week' ? 7 : 31;
    const dailyStudyTimes = Array.from({ length: count }, (_, i) => {
      const day = start + i;
      return { date: `2026-10-${String(day).padStart(2, '0')}`, studySeconds: day === 16 ? savedSeconds : day === 14 ? 3600 : 0 };
    });
    return json(res, { startDate: dailyStudyTimes[0].date, endDate: dailyStudyTimes.at(-1).date, totalStudySeconds: dailyStudyTimes.reduce((sum, d) => sum + d.studySeconds, 0), dailyStudyTimes });
  }
  if (req.method === 'POST' && path === '/api/study-sessions') {
    session = { id: 1, roomId: membership, memberId, status: 'STUDYING', startedAt: new Date().toISOString(), lastResumedAt: new Date().toISOString(), endedAt: null, accumulatedSeconds: 0, currentStudySeconds: 0 };
    chatFixture.publishStudyStatus(studyMember());
    return json(res, session, 201);
  }
  if (req.method === 'POST' && session && /^\/api\/study-sessions\/1\/(pause|resume|finish)$/.test(path)) {
    const action = path.split('/').pop();
    savedSeconds = action === 'finish' ? 360 : 120;
    session = { ...session, status: action === 'pause' ? 'PAUSED' : action === 'resume' ? 'STUDYING' : 'COMPLETED', currentStudySeconds: savedSeconds, accumulatedSeconds: savedSeconds,
      lastResumedAt: action === 'resume' ? new Date().toISOString() : null };
    chatFixture.publishStudyStatus(studyMember());
    return json(res, session);
  }
  if (/^\/api\/study-rooms\/\d+\/presence$/.test(path)) {
    if (Number(path.split("/")[3]) !== membership) return json(res, { detail: "Not a member" }, 403);
    return json(res, chatFixture.presence());
  }
  if (/^\/api\/study-rooms\/\d+\/study-status$/.test(path)) {
    if (Number(path.split("/")[3]) !== membership) return json(res, { detail: "Not a member" }, 403);
    return json(res, { roomId: membership, serverTime: new Date().toISOString(), members: [studyMember(),
      { memberId: 'offline-member', sessionId: 99, status: 'PAUSED', accumulatedSeconds: 300, lastResumedAt: null }] });
  }
  if (/^\/api\/study-rooms\/\d+\/chat-messages$/.test(path)) return json(res, { messages: [], hasNext: false, nextCursor: null });
  if (path.startsWith('/api/')) return json(res, { detail: 'Preview fixture does not implement this API.' }, 404);
  const file = path.startsWith('/assets/') ? resolve(root, '.' + path) : resolve(root, 'index.html');
  if (!file.startsWith(root + sep)) { res.writeHead(403); return res.end(); }
  try {
    const bytes = await readFile(file);
    res.writeHead(200, { 'Content-Type': extname(file) === '.js' ? 'text/javascript' : extname(file) === '.css' ? 'text/css' : 'text/html' }); res.end(bytes);
  } catch { res.writeHead(404); res.end(); }
}).listen(Number(process.env.PREVIEW_PORT ?? 4175), '127.0.0.1', () => console.log(`Fixture UI: http://127.0.0.1:${process.env.PREVIEW_PORT ?? 4175}/study-rooms/1`));




const chatFixture = attachChatFixture(server, () => membership);




