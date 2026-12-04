const { test } = require('node:test');
const assert = require('node:assert/strict');
const express = require('express');
const auth = require('../admin-auth.cjs');

test('admin authentication, CSRF, expiration, logout and rate limit', async () => {
  process.env.MASTER_PASSWORD = 'test-only-password';
  process.env.ADMIN_SESSION_SECRET = 'test-only-secret-32-characters-long';
  process.env.ADMIN_SESSION_TTL_SECONDS = '1';
  process.env.ADMIN_ALLOWED_ORIGINS = 'http://localhost:5173';
  process.env.NODE_ENV = 'test';
  const app = express();
  app.use('/admin', auth());
  delete process.env.MASTER_PASSWORD;
  app.use('/unconfigured', auth());
  const server = app.listen(0, '127.0.0.1');
  await new Promise(resolve => server.once('listening', resolve));
  const base = `http://127.0.0.1:${server.address().port}`;
  const request = (path, body, cookie, headers = {}) => fetch(base + path, {
    method: body === undefined ? 'GET' : 'POST',
    headers: { Origin: 'http://localhost:5173', 'Content-Type': 'application/json', 'X-Admin-Request': '1', ...(cookie ? { Cookie: cookie } : {}), ...headers },
    ...(body === undefined ? {} : { body: JSON.stringify(body) }),
  });
  try {
    assert.equal((await request('/unconfigured/login', {})).status, 503);
    assert.equal((await request('/admin/session')).status, 401);
    assert.equal((await request('/admin/stats')).status, 401);
    assert.equal((await request('/admin/login', {})).status, 400);
    assert.equal((await request('/admin/login', { password: 123 })).status, 400);
    assert.equal((await request('/admin/login', { password: 'wrong' })).status, 401);
    assert.equal((await request('/admin/login', {}, null, { Origin: 'https://evil.example' })).status, 403);
    assert.equal((await request('/admin/login', {}, null, { 'X-Admin-Request': '' })).status, 403);
    const login = await request('/admin/login', { password: 'test-only-password' });
    assert.equal(login.status, 200);
    const cookie = login.headers.get('set-cookie').split(';')[0];
    assert.match(login.headers.get('set-cookie'), /HttpOnly/);
    assert.equal((await request('/admin/session', undefined, cookie)).status, 200);
    assert.equal((await request('/admin/session', undefined, cookie + '0')).status, 401);
    assert.equal((await request('/admin/logout', {}, cookie)).status, 204);
    assert.equal((await request('/admin/session', undefined, cookie)).status, 401);
    const again = await request('/admin/login', { password: 'test-only-password' });
    const expiring = again.headers.get('set-cookie').split(';')[0];
    await new Promise(resolve => setTimeout(resolve, 1100));
    assert.equal((await request('/admin/session', undefined, expiring)).status, 401);
    let response;
    for (let i = 0; i < 10; i++) response = await request('/admin/login', { password: 'wrong' });
    assert.equal(response.status, 429);
    assert.ok(response.headers.get('retry-after'));
  } finally { await new Promise(resolve => server.close(resolve)); }
});
