// Local-only UI fixtures. No requests are forwarded to the real backend or database.
// Build frontend first, then: node tests/statistics-preview.mjs
import { createServer } from 'node:http';
import { readFile } from 'node:fs/promises';
import { resolve, extname, sep } from 'node:path';
const root = resolve(import.meta.dirname, '../dist');
let session = null;
let savedSeconds = 0;
const memberId = '11111111-2222-3333-4444-555555555555';
function json(res, data, status = 200) {
  res.writeHead(status, { 'Content-Type': 'application/json', 'Cache-Control': 'no-store' }); res.end(JSON.stringify(data));
}
createServer(async (req, res) => {
  const url = new URL(req.url, 'http://127.0.0.1');
  const path = url.pathname;
  if (path === '/api/study-rooms/members/me') return json(res, { roomId: 1 });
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
    session = { id: 1, roomId: 1, memberId, status: 'STUDYING', startedAt: '2026-10-16T01:00:00Z', lastResumedAt: '2026-10-16T01:00:00Z', endedAt: null, accumulatedSeconds: 0, currentStudySeconds: 0 };
    return json(res, session, 201);
  }
  if (req.method === 'POST' && session && /^\/api\/study-sessions\/1\/(pause|resume|finish)$/.test(path)) {
    const action = path.split('/').pop();
    savedSeconds = action === 'finish' ? 360 : 120;
    session = { ...session, status: action === 'pause' ? 'PAUSED' : action === 'resume' ? 'STUDYING' : 'COMPLETED', currentStudySeconds: savedSeconds, accumulatedSeconds: savedSeconds };
    return json(res, session);
  }
  if (path.startsWith('/api/')) return json(res, { detail: 'Preview fixture does not implement this API.' }, 404);
  const file = path.startsWith('/assets/') ? resolve(root, '.' + path) : resolve(root, 'index.html');
  if (!file.startsWith(root + sep)) { res.writeHead(403); return res.end(); }
  try {
    const bytes = await readFile(file);
    res.writeHead(200, { 'Content-Type': extname(file) === '.js' ? 'text/javascript' : extname(file) === '.css' ? 'text/css' : 'text/html' }); res.end(bytes);
  } catch { res.writeHead(404); res.end(); }
}).listen(4174, '127.0.0.1', () => console.log('Fixture UI: http://127.0.0.1:4174/study?roomId=1'));


