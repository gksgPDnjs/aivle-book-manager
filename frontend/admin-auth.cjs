const crypto = require('node:crypto');
const express = require('express');
const buildStats = require('./admin-stats.cjs');

module.exports = function adminAuth({ getBooks = () => [] } = {}) {
  const app = express.Router();
  const production = process.env.NODE_ENV === 'production';
  const origins = new Set((process.env.ADMIN_ALLOWED_ORIGINS || (production ? '' : 'http://localhost:5173')).split(',').map(x => x.trim()).filter(Boolean));
  const secret = process.env.ADMIN_SESSION_SECRET;
  const password = process.env.MASTER_PASSWORD;
  const ready = password && secret && Buffer.byteLength(secret) >= 32 && origins.size;
  const ttl = Number(process.env.ADMIN_SESSION_TTL_SECONDS || 3600);
  if (!Number.isFinite(ttl) || ttl < 1 || ttl > 86400) throw new Error('Invalid ADMIN_SESSION_TTL_SECONDS');
  const sessions = new Map();
  const attempts = new Map();
  const cookieName = production ? '__Secure-admin_session' : 'admin_session';
  const cookieOptions = { httpOnly: true, secure: production, sameSite: production ? 'none' : 'lax', path: '/admin' };
  const digest = value => crypto.createHash('sha256').update(value).digest();
  const equal = (a, b) => crypto.timingSafeEqual(digest(a), digest(b));
  const sign = id => crypto.createHmac('sha256', secret).update(id).digest('hex');
  const cleanup = () => {
    const now = Date.now();
    for (const [key, entry] of sessions) if (entry.expiresAt <= now) sessions.delete(key);
    for (const [key, entry] of attempts) if (entry.reset <= now) attempts.delete(key);
  };
  const timer = setInterval(cleanup, 60000);
  timer.unref();

  app.use((req, res, next) => {
    res.set('Cache-Control', 'no-store');
    res.vary('Origin');
    const origin = req.get('Origin');
    if (origin && !origins.has(origin)) return res.status(403).json({ message: '허용되지 않은 출처입니다.' });
    if (origin) {
      res.set('Access-Control-Allow-Origin', origin);
      res.set('Access-Control-Allow-Credentials', 'true');
    }
    if (req.method === 'OPTIONS') {
      res.set('Access-Control-Allow-Methods', 'GET, POST, OPTIONS');
      res.set('Access-Control-Allow-Headers', 'Content-Type, X-Admin-Request');
      return res.sendStatus(204);
    }
    if (!ready) return res.status(503).json({ message: '관리자 인증 서버 설정이 필요합니다.' });
    // Custom header + exact Origin allowlist blocks form submissions and cross-site CSRF.
    if (!['GET', 'HEAD'].includes(req.method) && (!origins.has(origin) || req.get('X-Admin-Request') !== '1' || !req.is('application/json'))) {
      return res.status(403).json({ message: '인증 요청 출처와 형식을 확인해 주세요.' });
    }
    next();
  });
  app.use(express.json({ limit: '2kb' }));
  const sessionId = req => {
    const raw = (req.get('Cookie') || '').split(';').map(x => x.trim()).find(x => x.startsWith(`${cookieName}=`));
    if (!raw) return null;
    const value = raw.slice(cookieName.length + 1);
    if (!/^[a-f0-9]{64}\.[a-f0-9]{64}$/.test(value)) return null;
    const [id, signature] = value.split('.');
    return equal(signature, sign(id)) ? id : null;
  };
  app.post('/login', (req, res) => {
    cleanup();
    const key = req.ip;
    let attempt = attempts.get(key);
    if (!attempt) {
      if (attempts.size >= 10000) return res.status(429).json({ message: '잠시 후 다시 시도해 주세요.' });
      attempt = { count: 0, reset: Date.now() + 15 * 60000 };
      attempts.set(key, attempt);
    }
    if (++attempt.count > 10) {
      res.set('Retry-After', String(Math.ceil((attempt.reset - Date.now()) / 1000)));
      return res.status(429).json({ message: '시도 횟수를 초과했습니다. 15분 후 다시 시도해 주세요.' });
    }
    const input = req.body?.password;
    if (typeof input !== 'string' || !input.length || Buffer.byteLength(input) > 1024) return res.status(400).json({ message: '비밀번호를 올바른 문자열로 입력해 주세요.' });
    if (!equal(input, password)) return res.status(401).json({ message: '비밀번호가 올바르지 않습니다.' });
    if (sessions.size >= 10000) return res.status(503).json({ message: '잠시 후 다시 시도해 주세요.' });
    sessions.delete(sessionId(req));
    const id = crypto.randomBytes(32).toString('hex');
    const expiresAt = Date.now() + ttl * 1000;
    sessions.set(id, { expiresAt });
    res.cookie(cookieName, `${id}.${sign(id)}`, { ...cookieOptions, maxAge: ttl * 1000 });
    res.json({ authenticated: true, expiresAt });
  });
  // All remaining admin endpoints, including future statistics, require a live session.
  app.use((req, res, next) => {
    const id = sessionId(req);
    const session = sessions.get(id);
    if (!session || session.expiresAt <= Date.now()) {
      sessions.delete(id);
      res.clearCookie(cookieName, cookieOptions);
      return res.status(401).json({ message: '관리자 로그인이 필요합니다.' });
    }
    req.adminSession = { id, ...session };
    next();
  });
  app.get('/session', (req, res) => res.json({ authenticated: true, expiresAt: req.adminSession.expiresAt }));
  app.get('/stats', (req, res) => {
    const period = req.query.period ?? 'all';
    const category = req.query.category ?? '';
    if (!['all', '7', '30'].includes(period) || typeof category !== 'string') {
      return res.status(400).json({ message: '통계 필터가 올바르지 않습니다.' });
    }
    return res.json(buildStats(getBooks(), { period, category }));
  });
  app.post('/logout', (req, res) => {
    sessions.delete(req.adminSession.id);
    res.clearCookie(cookieName, cookieOptions);
    res.sendStatus(204);
  });
  app.use((req, res) => res.status(404).json({ message: '아직 제공하지 않는 관리자 API입니다.' }));
  app.use((error, req, res, next) => {
    if (res.headersSent) return next(error);
    res.status(error.type === 'entity.too.large' ? 413 : 400).json({ message: '인증 요청 형식이 올바르지 않습니다.' });
  });
  return app;
};
