// Minimal local STOMP fixture for browser/network tests; no production backend or DB.
import { WebSocketServer, WebSocket } from 'ws';
export function attachChatFixture(server, getMembership = () => 1) {
  const wss = new WebSocketServer({ server, path: '/ws' });
  let nextId = 1;
  let version = 0;
  let online = [];
  const memberId = "11111111-2222-3333-4444-555555555555";
  const presenceTopic = () => "/topic/rooms/" + getMembership() + "/presence";
  const presence = () => ({ roomId: getMembership(), version, onlineMemberIds: online, onlineCount: online.length });
  function syncPresence() {
    const present = [...wss.clients].some(s => s.readyState === WebSocket.OPEN && [...s.subscriptions.values()].includes(presenceTopic()));
    const next = present ? [memberId] : [];
    if (JSON.stringify(next) === JSON.stringify(online)) return;
    online = next; version++;
    for (const peer of wss.clients) {
      if (peer.readyState !== WebSocket.OPEN) continue;
      for (const [id, destination] of peer.subscriptions) {
        if (destination === presenceTopic()) send(peer, "MESSAGE", { subscription: id, "message-id": "presence-" + version, destination, "content-type": "application/json" }, JSON.stringify(presence()));
      }
    }
  }
  const send = (socket, command, headers, body = '') => socket.send(command + '\n' + Object.entries(headers).map(([k, v]) => k + ':' + v).join('\n') + '\n\n' + body + '\0');
  wss.on('connection', socket => {
    socket.subscriptions = new Map();
    socket.on("close", syncPresence);
    socket.on('message', bytes => {
      for (const raw of bytes.toString().split('\0').filter(frame => frame.trim())) {
        const frame = raw.replace(/^\n+/, '');
        const split = frame.indexOf('\n\n');
        const [command, ...lines] = frame.slice(0, split).split('\n');
        const headers = Object.fromEntries(lines.map(line => { const i = line.indexOf(':'); return [line.slice(0, i), line.slice(i + 1)]; }));
        const body = frame.slice(split + 2);
        const reject = () => { send(socket, 'ERROR', { message: 'STOMP access denied' }); socket.close(1008); };
        if (command === 'CONNECT' || command === 'STOMP') send(socket, 'CONNECTED', { version: '1.2', 'heart-beat': '0,0' });
        else if (command === 'SUBSCRIBE') {
          if (!['chat', 'presence', 'study-status', 'members', 'playlist', 'watch-settings', 'playback', 'auto-playback'].some(topic => headers.destination === '/topic/rooms/' + getMembership() + '/' + topic)) { reject(); continue; }
          socket.subscriptions.set(headers.id, headers.destination);
          syncPresence();
        } else if (command === 'SEND') {
          if (headers.destination !== '/app/rooms/' + getMembership() + '/chat.send') { reject(); continue; }
          let content;
          try { content = JSON.parse(body).content; } catch { reject(); continue; }
          if (typeof content !== 'string' || !content.trim() || content.length > 500) { reject(); continue; }
          const message = { id: nextId++, roomId: getMembership(), senderId: '11111111-2222-3333-4444-555555555555', senderName: '채팅 테스트 회원', content: content.trim(), createdAt: new Date().toISOString() };
          const topic = '/topic/rooms/' + getMembership() + '/chat';
          for (const peer of wss.clients) {
            if (peer.readyState !== WebSocket.OPEN) continue;
            for (const [id, destination] of peer.subscriptions) {
              if (destination === topic) send(peer, 'MESSAGE', { subscription: id, 'message-id': String(message.id), destination, 'content-type': 'application/json' }, JSON.stringify(message));
            }
          }
        } else if (command === 'UNSUBSCRIBE') { socket.subscriptions.delete(headers.id); syncPresence(); }
        else if (command === 'DISCONNECT') socket.close();
      }
    });
  });
  return {
    disconnectUnauthorized() {
      for (const socket of wss.clients) {
        if ([...socket.subscriptions.values()].some(topic => !['chat', 'presence', 'study-status', 'members', 'playlist', 'watch-settings', 'playback', 'auto-playback'].some(name => topic === '/topic/rooms/' + getMembership() + '/' + name))) socket.close(1008);
      }
    },
    close() { for (const socket of wss.clients) socket.terminate(); return new Promise(resolve => wss.close(resolve)); },
    wss,
    publishRoomEvent(topic, event) {
      const destination = `/topic/rooms/${getMembership()}/${topic}`;
      for (const peer of wss.clients) {
        if (peer.readyState !== WebSocket.OPEN) continue;
        for (const [id, subscribed] of peer.subscriptions) {
          if (subscribed === destination) send(peer, "MESSAGE", { subscription: id, "message-id": `event-${nextId++}`, destination }, JSON.stringify(event));
        }
      }
    },
    presence,
    publishStudyStatus(member, roomId = getMembership()) {
      const topic = `/topic/rooms/${roomId}/study-status`;
      const event = { roomId, occurredAt: new Date().toISOString(), member };
      for (const peer of wss.clients) {
        if (peer.readyState !== WebSocket.OPEN) continue;
        for (const [id, destination] of peer.subscriptions) {
          if (destination === topic) send(peer, 'MESSAGE', { subscription: id, 'message-id': `study-${nextId++}`, destination, 'content-type': 'application/json' }, JSON.stringify(event));
        }
      }
    },
  };
}

