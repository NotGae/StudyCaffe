import test from 'node:test';
import assert from 'node:assert/strict';
import { createServer } from 'node:http';
import { Client } from '@stomp/stompjs';
import { WebSocket } from 'ws';
import { attachChatFixture } from './stomp-fixture.mjs';
test('real STOMP frames: two subscribers receive sender echo and each other; leave closes both sockets', async () => {
  let membership = 1;
  const server = createServer();
  const fixture = attachChatFixture(server, () => membership);
  await new Promise(resolve => server.listen(0, '127.0.0.1', resolve));
  const clients = [];
  try {
    const messages = [[], []];
    for (let i = 0; i < 2; i++) {
      const client = new Client({ webSocketFactory: () => new WebSocket('ws://127.0.0.1:' + server.address().port + '/ws'), reconnectDelay: 0, connectionTimeout: 1000 });
      clients.push(client);
      await new Promise((resolve, reject) => {
        client.onStompError = reject;
        client.onWebSocketError = reject;
        client.onConnect = () => { client.subscribe('/topic/rooms/1/chat', m => messages[i].push(JSON.parse(m.body))); resolve(); };
        client.activate();
      });
    }
    const until = async condition => {
      for (let i = 0; i < 100 && !condition(); i++) await new Promise(resolve => setTimeout(resolve, 10));
      assert.ok(condition(), 'condition must complete within one second');
    };
    await until(() => [...fixture.wss.clients].every(s => s.subscriptions.size === 1));
    for (const [i, client] of clients.entries()) client.publish({ destination: '/app/rooms/1/chat.send', body: JSON.stringify({ content: '회원 ' + i }), headers: { 'content-type': 'application/json' } });
    await until(() => messages.every(m => m.length === 2));
    assert.deepEqual(messages[0], messages[1]);
    assert.notEqual(messages[0][0].id, messages[0][1].id);
    assert.equal(messages[0][0].senderName, '채팅 테스트 회원');
    membership = null; fixture.disconnectUnauthorized();
    await until(() => clients.every(c => !c.connected));
    assert.equal(fixture.wss.clients.size, 0);
  } finally {
    await Promise.all(clients.map(c => c.deactivate({ force: true })));
    await fixture.close();
    await new Promise(resolve => server.close(resolve));
  }
});

test('presence counts two tabs as one member and drops only the last subscription', async () => {
  const server = createServer();
  const fixture = attachChatFixture(server);
  await new Promise(resolve => server.listen(0, '127.0.0.1', resolve));
  const clients = [], subscriptions = [], received = [];
  const until = async condition => {
    for (let i = 0; i < 100 && !condition(); i++) await new Promise(resolve => setTimeout(resolve, 10));
    assert.ok(condition());
  };
  try {
    for (let i = 0; i < 2; i++) {
      const client = new Client({ webSocketFactory: () => new WebSocket('ws://127.0.0.1:' + server.address().port + '/ws'), reconnectDelay: 0 });
      clients.push(client);
      await new Promise((resolve, reject) => {
        client.onWebSocketError = reject;
        client.onConnect = () => resolve(); client.activate();
      });
      assert.equal(fixture.presence().onlineCount, i === 0 ? 0 : 1);
      subscriptions.push(client.subscribe('/topic/rooms/1/presence', frame => received.push(JSON.parse(frame.body))));
      await until(() => [...fixture.wss.clients].filter(s => s.subscriptions.size).length === i + 1);
    }
    assert.equal(fixture.presence().onlineCount, 1);
    assert.equal(fixture.presence().version, 1);
    assert.equal(received.length, 1);
    subscriptions[0].unsubscribe();
    await until(() => [...fixture.wss.clients].filter(s => s.subscriptions.size).length === 1);
    assert.equal(fixture.presence().onlineCount, 1); assert.equal(fixture.presence().version, 1);
    subscriptions[1].unsubscribe(); await until(() => fixture.presence().onlineCount === 0);
    assert.equal(fixture.presence().version, 2);
  } finally {
    await Promise.all(clients.map(c => c.deactivate({ force: true })));
    await fixture.close(); await new Promise(resolve => server.close(resolve));
  }
});

test('study status transitions reach both subscribers and unauthorized room subscription is rejected', async () => {
  const server = createServer();
  const fixture = attachChatFixture(server);
  await new Promise(resolve => server.listen(0, '127.0.0.1', resolve));
  const clients = [], received = [[], []];
  const until = async condition => {
    for (let i = 0; i < 100 && !condition(); i++) await new Promise(resolve => setTimeout(resolve, 10));
    assert.ok(condition());
  };
  const makeClient = () => new Client({ webSocketFactory: () => new WebSocket('ws://127.0.0.1:' + server.address().port + '/ws'), reconnectDelay: 0, connectionTimeout: 1000 });
  try {
    for (let i = 0; i < 2; i++) {
      const client = makeClient(); clients.push(client);
      await new Promise((resolve, reject) => {
        client.onWebSocketError = reject;
        client.onConnect = () => { client.subscribe('/topic/rooms/1/study-status', frame => received[i].push(JSON.parse(frame.body))); resolve(); };
        client.activate();
      });
    }
    await until(() => [...fixture.wss.clients].every(s => s.subscriptions.size === 1));
    for (const status of ['STUDYING', 'PAUSED', 'STUDYING', 'IDLE']) fixture.publishStudyStatus({ memberId: 'member-a', sessionId: status === 'IDLE' ? null : 1, status, accumulatedSeconds: status === 'IDLE' ? 0 : 120, lastResumedAt: status === 'STUDYING' ? new Date().toISOString() : null });
    await until(() => received.every(events => events.length === 4));
    assert.deepEqual(received[0], received[1]);
    assert.deepEqual(received[0].map(e => e.member.status), ['STUDYING', 'PAUSED', 'STUDYING', 'IDLE']);
    assert.equal(fixture.presence().onlineCount, 0, 'study subscription does not imply online presence');
    const denied = makeClient(); clients.push(denied); let error = false;
    denied.onStompError = () => { error = true; };
    denied.onConnect = () => denied.subscribe('/topic/rooms/2/study-status', () => assert.fail());
    denied.activate(); await until(() => error);
  } finally {
    await Promise.all(clients.map(c => c.deactivate({ force: true })));
    await fixture.close(); await new Promise(resolve => server.close(resolve));
  }
});
