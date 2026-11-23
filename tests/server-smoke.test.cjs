const { test } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const { spawn } = require('node:child_process');
const net = require('node:net');

test('real server CRUD isolation and session invalidation after restart', async () => {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'book-auth-'));
  fs.writeFileSync(path.join(dir, 'db.json'), JSON.stringify({ books: [] }));
  const probe = net.createServer();
  await new Promise(resolve => probe.listen(0, '127.0.0.1', resolve));
  const port = probe.address().port;
  await new Promise(resolve => probe.close(resolve));
  let child;
  const base = `http://127.0.0.1:${port}`;
  const start = async () => {
    child = spawn(process.execPath, [path.resolve('server.cjs')], {
      cwd: dir, stdio: 'ignore',
      env: { ...process.env, PORT: String(port), NODE_ENV: 'production', MASTER_PASSWORD: 'test-master-password', ADMIN_PASSWORD: 'unused-admin-password', ADMIN_SESSION_SECRET: 'test-only-secret-at-least-32-bytes', ADMIN_ALLOWED_ORIGINS: 'https://app.example.com' },
    });
    for (let i = 0; i < 100; i++) {
      try { if ((await fetch(base + '/books')).ok) return; } catch { /* wait for startup */ }
      if (child.exitCode !== null) throw new Error('Server exited during startup');
      await new Promise(resolve => setTimeout(resolve, 50));
    }
    throw new Error('Server startup timeout');
  };
  const stop = async () => { if (child && child.exitCode === null) { const done = new Promise(resolve => child.once('exit', resolve)); child.kill(); await done; } };
  const json = { 'Content-Type': 'application/json' };
  try {
    await start();
    const create = await fetch(base + '/books', { method: 'POST', headers: json, body: JSON.stringify({ title: 'Test', author: 'Test author', content: 'Test content', genre: '소설/시', password: 'book-password' }) });
    assert.equal(create.status, 201);
    const book = await create.json();
    assert.equal(book.passwordHash, undefined);
    assert.equal((await fetch(base + `/books/${book.id}/verify`, { method: 'POST', headers: json, body: JSON.stringify({ password: 'book-password' }) })).status, 200);
    assert.equal((await fetch(base + `/books/${book.id}`, { method: 'PATCH', headers: { ...json, 'X-Book-Password': 'book-password' }, body: JSON.stringify({ title: 'Changed' }) })).status, 200);
    assert.equal((await fetch(base + `/books/${book.id}/favorite`, { method: 'PATCH' })).status, 200);
    assert.equal((await fetch(base + `/books/${book.id}`, { method: 'DELETE', headers: { 'X-Book-Password': 'book-password' } })).status, 200);
    const adminHeaders = { ...json, Origin: 'https://app.example.com', 'X-Admin-Request': '1' };
    const oldPassword = await fetch(base + '/admin/login', { method: 'POST', headers: adminHeaders, body: JSON.stringify({ password: 'unused-admin-password' }) });
    assert.equal(oldPassword.status, 401);
    const login = await fetch(base + '/admin/login', { method: 'POST', headers: adminHeaders, body: JSON.stringify({ password: 'test-master-password' }) });
    assert.equal(login.status, 200);
    const cookie = login.headers.get('set-cookie');
    assert.match(cookie, /Secure/);
    assert.match(cookie, /SameSite=None/);
    assert.equal(login.headers.get('access-control-allow-origin'), 'https://app.example.com');
    assert.equal(login.headers.get('access-control-allow-credentials'), 'true');
    const statsResponse = await fetch(base + '/admin/stats?period=7', { headers: { Cookie: cookie.split(';')[0] } });
    assert.equal(statsResponse.status, 200);
    assert.equal((await statsResponse.json()).total, 0);
    assert.equal((await fetch(base + '/admin/stats?period=invalid', { headers: { Cookie: cookie.split(';')[0] } })).status, 400);
    await stop();
    await start();
    assert.equal((await fetch(base + '/admin/session', { headers: { Cookie: cookie.split(';')[0] } })).status, 401);
  } finally {
    await stop();
    // Only this test's freshly-created temporary directory is removed.
    fs.rmSync(dir, { recursive: true });
  }
});
