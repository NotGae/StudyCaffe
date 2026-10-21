import test from 'node:test';
import assert from 'node:assert/strict';
import { chatUrl, chatContent, parseChat, appendChat, chatTime, createChat } from '../src/services/studyRoomChat.ts';
const message = { id: 1, roomId: 3, senderId: 'member', senderName: '회원', content: '<script>text</script>', createdAt: '2026-10-19T00:30:00Z' };
const tick = () => new Promise(resolve => setTimeout(resolve, 0));
function fixture(authorize = async () => true) {
  const events = [], received = [], sent = [], subscriptions = [];
  const client = {
    connected: false, config: null, activations: 0, stops: 0,
    configure(config) { this.config = config; },
    activate() { this.activations++; this.connected = true; this.config.onConnect(); },
    subscribe(destination, callback) { subscriptions.push(destination); this.receive = callback; },
    publish(frame) { sent.push(frame); },
    async deactivate(options) { assert.deepEqual(options, { force: true }); this.stops++; this.connected = false; },
  };
  const chat = createChat(3, 'member', { message: m => received.push(m), status: (...args) => events.push(args) },
    { makeClient: () => client, authorize, location: { protocol: 'https:', host: 'example.test:443' } });
  return { chat, client, events, received, sent, subscriptions };
}
test('same-origin ws/wss URLs, Java whitespace and UTF-16 limit', () => {
  assert.equal(chatUrl({ protocol: 'http:', host: 'localhost:3000' }), 'ws://localhost:3000/ws');
  assert.equal(chatUrl({ protocol: 'https:', host: 'study.example' }), 'wss://study.example/ws');
  assert.throws(() => chatContent(' \n\t\u3000'));
  assert.throws(() => chatContent('😀'.repeat(251)));
  assert.throws(() => chatContent('a'.repeat(500) + ' '));
  assert.equal(chatContent('😀'.repeat(250)).length, 500);
  assert.equal(chatContent('\u001chello\u3000'), 'hello');
});
test('server messages validate room and ID, deduplicate, and display Korean time', () => {
  assert.deepEqual(parseChat(JSON.stringify(message), 3), message);
  assert.throws(() => parseChat(JSON.stringify(message), 4));
  assert.throws(() => parseChat('{}', 3));
  assert.throws(() => parseChat(JSON.stringify({ ...message, createdAt: 'invalid' }), 3));
  const messages = appendChat([], message);
  assert.equal(appendChat(messages, message), messages);
  assert.equal(chatTime(message.createdAt), new Intl.DateTimeFormat("ko-KR", { timeZone: "Asia/Seoul", month: "numeric", day: "numeric", hour: "2-digit", minute: "2-digit" }).format(new Date(message.createdAt)));
});
test('authenticated connection subscribes only own room and sends content only without optimistic messages', async () => {
  const f = fixture(); await tick();
  assert.deepEqual(f.subscriptions, ['/topic/rooms/3/chat']);
  assert.deepEqual(f.client.config.connectHeaders, {});
  assert.equal(f.client.config.reconnectDelay, 0);
  f.chat.send(' hello ');
  assert.deepEqual(f.sent, [{ destination: '/app/rooms/3/chat.send', body: '{"content":"hello"}', headers: { 'content-type': 'application/json' } }]);
  assert.equal(f.received.length, 0);
  f.client.receive({ body: JSON.stringify(message) });
  assert.deepEqual(f.received, [message]);
  await f.chat.disconnect();
  assert.throws(() => f.chat.send('later'));
  f.client.receive({ body: JSON.stringify({ ...message, id: 2 }) });
  assert.equal(f.received.length, 1);
});
test('authorization failure and navigation during authorization never open sockets', async () => {
  const denied = fixture(async () => false); await tick();
  assert.equal(denied.client.activations, 0);
  assert.equal(denied.events.at(-1)[0], 'error');
  let resolveAuth;
  const delayed = fixture(() => new Promise(resolve => { resolveAuth = resolve; }));
  await tick(); await delayed.chat.disconnect(); resolveAuth(true); await tick();
  assert.equal(delayed.client.activations, 0);
});
test('STOMP errors, transport errors and closure stop reconnects and reject further sends', async () => {
  for (const callback of ['onStompError', 'onWebSocketError', 'onWebSocketClose']) {
    const f = fixture(); await tick();
    f.client.config[callback]({}); await tick();
    assert.equal(f.client.stops, 1);
    assert.equal(f.client.activations, 1);
    assert.throws(() => f.chat.send('retry'));
    await f.chat.disconnect();
    assert.equal(f.client.stops, 1);
  }
});
test('new connection waits for previous socket cleanup', async () => {
  const old = fixture(); await tick();
  let finish;
  old.client.deactivate = () => new Promise(resolve => { finish = resolve; });
  const closing = old.chat.disconnect();
  const next = fixture(); await tick();
  assert.equal(next.client.activations, 0);
  finish(); await closing; await tick();
  assert.equal(next.client.activations, 1);
  await next.chat.disconnect();
});


