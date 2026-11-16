import { beforeEach, afterEach } from 'node:test';

// Existing service tests start after browser bootstrap. CSRF tests cover bootstrap itself.
export function csrfCookieFixture() {
  let original;
  beforeEach(() => {
    original = Object.getOwnPropertyDescriptor(globalThis, 'document');
    Object.defineProperty(globalThis, 'document', { configurable: true, value: { cookie: 'XSRF-TOKEN=fixture-token' } });
  });
  afterEach(() => {
    if (original) Object.defineProperty(globalThis, 'document', original);
    else delete globalThis.document;
  });
}
