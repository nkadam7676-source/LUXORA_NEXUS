import express, { Request, Response, NextFunction } from 'express';
import helmet from 'helmet';
import cors from 'cors';
import rateLimit from 'express-rate-limit';
import jwt from 'jsonwebtoken';
import argon2 from 'argon2';
import crypto from 'crypto';
import { z } from 'zod';
import { Pool, PoolClient } from 'pg';
import dotenv from 'dotenv';

dotenv.config();

const PORT = Number(process.env.PORT || 10000);
const HOST = '0.0.0.0';
const SANDBOX_MODE = process.env.SANDBOX_MODE !== 'false';
const REAL_MONEY_ENABLED = process.env.REAL_MONEY_ENABLED === 'true';
const JWT_SECRET = process.env.JWT_ACCESS_SECRET || '';

if (!JWT_SECRET || JWT_SECRET.length < 32) {
  console.warn('[WARN] JWT_ACCESS_SECRET is missing or short. Set a 64-byte secret in production.');
}

const dbUrl = process.env.DATABASE_URL || '';
const useDbSsl =
  process.env.DATABASE_SSL === 'true' ||
  (process.env.DATABASE_SSL !== 'false' && dbUrl.includes('render.com'));

const pool = new Pool({
  connectionString: dbUrl,
  ssl: useDbSsl ? { rejectUnauthorized: false } : false,
  max: 20,
  idleTimeoutMillis: 30000,
});

function isDatabaseConfigured(): boolean {
  const isRender = Boolean(process.env.RENDER) || process.env.NODE_ENV === 'production';
  const isPlaceholder =
    !dbUrl || dbUrl.includes('localhost') || dbUrl.includes('127.0.0.1') || dbUrl.includes('CHANGE_ME');
  return Boolean(dbUrl) && !(isRender && isPlaceholder);
}

function hasValidJwtSecret(): boolean {
  return Boolean(JWT_SECRET) && JWT_SECRET.length >= 32;
}

type AppRole = 'PUBLIC_USER' | 'WALLET_OPERATOR' | 'SUPER_ADMIN';

interface AuthPayload {
  sub: string;
  role: AppRole;
  sessionId: string;
  isEnvMaster?: boolean;
}

declare global {
  namespace Express {
    interface Request {
      auth?: AuthPayload;
    }
  }
}

const app = express();
app.set('trust proxy', 1);
app.use(helmet());
app.use(express.json({ limit: '256kb' }));
app.use(
  cors({
    origin: (process.env.CORS_ORIGINS || '').split(',').filter(Boolean),
    credentials: true,
  })
);

const authLimiter = rateLimit({
  windowMs: 15 * 60 * 1000,
  max: 30,
  standardHeaders: true,
  legacyHeaders: false,
  message: { ok: false, error: 'Too many authentication attempts. Try again later.' },
});

const apiLimiter = rateLimit({
  windowMs: 60 * 1000,
  max: 120,
  standardHeaders: true,
  legacyHeaders: false,
});

function requireAuth(...allowedRoles: AppRole[]) {
  return async (req: Request, res: Response, next: NextFunction) => {
    if (!hasValidJwtSecret()) {
      return res.status(503).json({
        ok: false,
        error: 'JWT_ACCESS_SECRET is missing or shorter than 32 chars in Render Environment.',
      });
    }
    const header = req.headers.authorization || '';
    const token = header.startsWith('Bearer ') ? header.slice(7) : '';
    if (!token) return res.status(401).json({ ok: false, error: 'Missing bearer token' });
    try {
      const payload = jwt.verify(token, JWT_SECRET) as AuthPayload;
      if (!allowedRoles.includes(payload.role)) {
        return res.status(403).json({ ok: false, error: 'Forbidden: insufficient role permission' });
      }
      if (isDatabaseConfigured()) {
        try {
          const sess = await pool.query(
            'SELECT id, revoked_at, expires_at FROM sessions WHERE id = $1 LIMIT 1',
            [payload.sessionId]
          );
          if (sess.rowCount === 0 || sess.rows[0].revoked_at || new Date(sess.rows[0].expires_at) < new Date()) {
            if (!payload.isEnvMaster) {
              return res.status(401).json({ ok: false, error: 'Session expired or revoked' });
            }
          }
        } catch (dbErr) {
          if (!payload.isEnvMaster) {
            console.error('[requireAuth] db error:', dbErr);
            return res.status(503).json({ ok: false, error: 'Database temporarily unavailable' });
          }
        }
      } else if (!payload.isEnvMaster) {
        return res.status(503).json({ ok: false, error: 'Database not configured on Render.' });
      }
      req.auth = payload;
      return next();
    } catch {
      return res.status(401).json({ ok: false, error: 'Invalid authentication token' });
    }
  };
}

function generateUid10(): string {
  const first = 1 + crypto.randomInt(0, 9);
  let rest = '';
  for (let i = 0; i < 9; i++) rest += crypto.randomInt(0, 10).toString();
  return `${first}${rest}`;
}

async function writeAudit(
  client: PoolClient,
  actorId: string,
  actorRole: string,
  action: string,
  target: string,
  metadata: Record<string, unknown>
) {
  await client.query(
    `INSERT INTO audit_logs (actor_id, actor_role, action, target_entity, metadata)
     VALUES ($1, $2, $3, $4, $5::jsonb)`,
    [actorId, actorRole, action, target, JSON.stringify(metadata)]
  );
}

// Root Endpoint (Prevents "Cannot GET /" when opening Render URL in browser)
app.get('/', (_req: Request, res: Response) => {
  return res.status(200).json({
    ok: true,
    service: 'luxora-nexus-backend',
    mode: SANDBOX_MODE && !REAL_MONEY_ENABLED ? 'sandbox' : 'restricted',
    health: '/health',
    message: 'Luxora Nexus API is live. Connect the Android apps to this HTTPS base URL.',
  });
});

// Health Check Endpoint (Required for Render deployment)
app.get('/health', async (_req: Request, res: Response) => {
  if (!isDatabaseConfigured()) {
    return res.status(200).json({
      status: 'degraded',
      service: 'luxora-nexus-backend',
      database: 'not_configured',
      jwtConfigured: hasValidJwtSecret(),
      masterAdminConfigured: Boolean((process.env.MASTER_ADMIN_USERNAME || '').trim()) && (process.env.MASTER_ADMIN_PASSWORD || '').length >= 8,
      masterWalletConfigured: Boolean((process.env.MASTER_WALLET_USERNAME || '').trim()) && (process.env.MASTER_WALLET_PASSWORD || '').length >= 8,
      hint: 'Set JWT_ACCESS_SECRET, MASTER_ADMIN_*, MASTER_WALLET_*, and DATABASE_URL in Render Environment.',
      mode: SANDBOX_MODE && !REAL_MONEY_ENABLED ? 'sandbox' : 'restricted',
      realMoneyEnabled: REAL_MONEY_ENABLED,
      timestamp: new Date().toISOString(),
    });
  }

  let dbStatus = 'disconnected';
  try {
    await pool.query('SELECT 1');
    dbStatus = 'connected';
  } catch {
    dbStatus = 'error';
  }
  const ok = dbStatus === 'connected';
  return res.status(ok ? 200 : 503).json({
    status: ok ? 'ok' : 'degraded',
    service: 'luxora-nexus-backend',
    database: dbStatus,
    jwtConfigured: hasValidJwtSecret(),
    masterAdminConfigured: Boolean((process.env.MASTER_ADMIN_USERNAME || '').trim()) && (process.env.MASTER_ADMIN_PASSWORD || '').length >= 8,
    masterWalletConfigured: Boolean((process.env.MASTER_WALLET_USERNAME || '').trim()) && (process.env.MASTER_WALLET_PASSWORD || '').length >= 8,
    mode: SANDBOX_MODE && !REAL_MONEY_ENABLED ? 'sandbox' : 'restricted',
    realMoneyEnabled: REAL_MONEY_ENABLED,
    timestamp: new Date().toISOString(),
  });
});

// Hourly Top 10 Leaderboard (Sandbox Promotional Rewards / Ledger Gain — masked for privacy)
const LEADERBOARD_CACHE_MS = 60 * 60 * 1000; // 1 hour
interface LeaderboardRow {
  rank: number;
  uidMasked: string;
  displayName: string;
  totalPaise: string;
}
let leaderboardCache: { updatedAtMs: number; nextRefreshAtMs: number; entries: LeaderboardRow[] } = {
  updatedAtMs: 0,
  nextRefreshAtMs: 0,
  entries: [],
};

app.get('/api/v1/leaderboard/top10', apiLimiter, async (_req: Request, res: Response) => {
  const now = Date.now();
  if (leaderboardCache.updatedAtMs > 0 && now < leaderboardCache.nextRefreshAtMs) {
    return res.json({
      ok: true,
      sandbox: SANDBOX_MODE,
      updatedAt: new Date(leaderboardCache.updatedAtMs).toISOString(),
      nextRefreshAt: new Date(leaderboardCache.nextRefreshAtMs).toISOString(),
      entries: leaderboardCache.entries,
    });
  }
  try {
    const r = await pool.query(
      `SELECT uid, full_name, (balance_paise + reward_balance_paise) AS total_paise
       FROM users
       WHERE account_status != 'SUSPENDED'
       ORDER BY (balance_paise + reward_balance_paise) DESC, created_at ASC
       LIMIT 10`
    );
    const entries: LeaderboardRow[] = r.rows.map((row, idx) => {
      const uidStr = String(row.uid || '');
      const uidMasked = uidStr.length >= 4 ? `${uidStr.slice(0, 2)}****${uidStr.slice(-2)}` : '****';
      const rawName = String(row.full_name || 'Member').trim();
      const first = rawName.split(/\s+/)[0] || 'Member';
      const displayName = first.length > 10 ? `${first.slice(0, 10)}.` : first;
      return {
        rank: idx + 1,
        uidMasked,
        displayName,
        totalPaise: String(row.total_paise || '0'),
      };
    });
    leaderboardCache = {
      updatedAtMs: now,
      nextRefreshAtMs: now + LEADERBOARD_CACHE_MS,
      entries,
    };
    return res.json({
      ok: true,
      sandbox: SANDBOX_MODE,
      updatedAt: new Date(now).toISOString(),
      nextRefreshAt: new Date(now + LEADERBOARD_CACHE_MS).toISOString(),
      entries,
    });
  } catch {
    return res.json({
      ok: true,
      sandbox: SANDBOX_MODE,
      updatedAt: new Date(now).toISOString(),
      nextRefreshAt: new Date(now + LEADERBOARD_CACHE_MS).toISOString(),
      entries: [],
      note: 'Database not configured yet; connect Render PostgreSQL to populate live top 10 rankings.',
    });
  }
});

// ======================== PUBLIC USER AUTH (ZERO OTP) ========================
const registerSchema = z.object({
  fullName: z.string().min(2).max(120),
  email: z.string().email().max(200),
  password: z.string().min(8).max(128),
  referralCode: z.string().max(32).optional(),
});

app.post('/api/v1/auth/register', authLimiter, async (req: Request, res: Response) => {
  const parsed = registerSchema.safeParse(req.body);
  if (!parsed.success) return res.status(400).json({ ok: false, error: 'Invalid input', issues: parsed.error.issues });

  const { fullName, email, password, referralCode } = parsed.data;
  const cleanEmail = email.trim().toLowerCase();
  const passwordHash = await argon2.hash(password, { type: argon2.argon2id });
  const uid = generateUid10();
  const refCode = `LXN-${uid.slice(-4)}-${crypto.randomBytes(2).toString('hex').toUpperCase()}`;

  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    const exists = await client.query('SELECT uid FROM users WHERE LOWER(email) = $1', [cleanEmail]);
    if ((exists.rowCount ?? 0) > 0) {
      await client.query('ROLLBACK');
      return res.status(409).json({ ok: false, error: 'Email already registered' });
    }
    await client.query(
      `INSERT INTO users (uid, email, full_name, password_hash, role, account_status, email_verified, referral_code, referred_by_code)
       VALUES ($1, $2, $3, $4, 'PUBLIC_USER', 'PENDING_VERIFICATION', FALSE, $5, $6)`,
      [uid, cleanEmail, fullName.trim(), passwordHash, refCode, referralCode?.trim().toUpperCase() || null]
    );
    await client.query(`INSERT INTO user_profiles (user_uid, preferred_language) VALUES ($1, 'en')`, [uid]);
    const sessId = crypto.randomUUID();
    await client.query(
      `INSERT INTO sessions (id, subject_id, role, expires_at) VALUES ($1, $2, 'PUBLIC_USER', NOW() + INTERVAL '24 hours')`,
      [sessId, uid]
    );
    await writeAudit(client, uid, 'PUBLIC_USER', 'USER_REGISTERED', `users:${uid}`, { zeroOtp: true });
    await client.query('COMMIT');

    const token = jwt.sign({ sub: uid, role: 'PUBLIC_USER', sessionId: sessId }, JWT_SECRET, { expiresIn: '24h' });
    return res.status(201).json({ ok: true, uid, referralCode: refCode, token });
  } catch (err) {
    await client.query('ROLLBACK');
    console.error('[register]', err);
    return res.status(500).json({ ok: false, error: 'Registration failed' });
  } finally {
    client.release();
  }
});

const loginSchema = z.object({
  email: z.string().email(),
  password: z.string().min(1),
});

app.post('/api/v1/auth/login', authLimiter, async (req: Request, res: Response) => {
  const parsed = loginSchema.safeParse(req.body);
  if (!parsed.success) return res.status(400).json({ ok: false, error: 'Invalid credentials format' });

  const cleanEmail = parsed.data.email.trim().toLowerCase();
  const result = await pool.query('SELECT * FROM users WHERE LOWER(email) = $1 LIMIT 1', [cleanEmail]);
  if (result.rowCount === 0) return res.status(401).json({ ok: false, error: 'Invalid email or password' });

  const user = result.rows[0];
  if (user.locked_until && new Date(user.locked_until) > new Date()) {
    return res.status(423).json({ ok: false, error: 'Account temporarily locked due to failed attempts' });
  }
  if (user.account_status === 'SUSPENDED') {
    return res.status(403).json({ ok: false, error: 'Account suspended' });
  }

  const valid = await argon2.verify(user.password_hash, parsed.data.password);
  if (!valid) {
    const attempts = Number(user.failed_login_attempts) + 1;
    const lockSql = attempts >= 5 ? "NOW() + INTERVAL '15 minutes'" : 'NULL';
    await pool.query(`UPDATE users SET failed_login_attempts = $1, locked_until = ${lockSql} WHERE uid = $2`, [attempts, user.uid]);
    return res.status(401).json({ ok: false, error: 'Invalid email or password' });
  }

  const sessId = crypto.randomUUID();
  await pool.query('UPDATE users SET failed_login_attempts = 0, locked_until = NULL WHERE uid = $1', [user.uid]);
  await pool.query(
    `INSERT INTO sessions (id, subject_id, role, expires_at) VALUES ($1, $2, 'PUBLIC_USER', NOW() + INTERVAL '24 hours')`,
    [sessId, user.uid]
  );
  const token = jwt.sign({ sub: user.uid, role: 'PUBLIC_USER', sessionId: sessId }, JWT_SECRET, { expiresIn: '24h' });
  return res.json({ ok: true, uid: user.uid, token, emailVerified: user.email_verified });
});

app.post('/api/v1/auth/forgot-password', authLimiter, async (req: Request, res: Response) => {
  const email = String(req.body?.email || '').trim().toLowerCase();
  if (!email.includes('@')) return res.status(400).json({ ok: false, error: 'Invalid email address' });
  // Always return generic response to prevent account enumeration
  return res.json({ ok: true, message: 'If registered, a secure password reset link has been queued.' });
});

// ======================== DOUBLE-ENTRY SANDBOX LEDGER ========================
const sandboxTxSchema = z.object({
  amountPaise: z.number().int().min(1000).max(10_000_000),
  paymentRail: z.string().min(2).max(60),
  description: z.string().max(180).optional(),
});

app.post('/api/v1/transactions/sandbox-deposit', apiLimiter, requireAuth('PUBLIC_USER'), async (req: Request, res: Response) => {
  if (!SANDBOX_MODE) return res.status(403).json({ ok: false, error: 'Sandbox deposits disabled' });
  const idempotencyKey = String(req.headers['idempotency-key'] || '').trim();
  if (idempotencyKey.length < 8) return res.status(400).json({ ok: false, error: 'Idempotency-Key header required' });

  const parsed = sandboxTxSchema.safeParse(req.body);
  if (!parsed.success) return res.status(400).json({ ok: false, error: 'Invalid deposit request' });

  const uid = req.auth!.sub;
  const { amountPaise, paymentRail, description } = parsed.data;
  const txId = `TXN-${crypto.randomBytes(6).toString('hex').toUpperCase()}`;

  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    const dup = await client.query('SELECT transaction_id, status FROM transactions WHERE idempotency_key = $1', [idempotencyKey]);
    if ((dup.rowCount ?? 0) > 0) {
      await client.query('ROLLBACK');
      return res.status(409).json({ ok: false, error: 'Duplicate transaction prevented', existing: dup.rows[0] });
    }
    const u = await client.query('SELECT balance_paise FROM users WHERE uid = $1 FOR UPDATE', [uid]);
    const newBal = BigInt(u.rows[0].balance_paise) + BigInt(amountPaise);

    await client.query(
      `INSERT INTO transactions (transaction_id, user_uid, idempotency_key, type, amount_paise, status, description, payment_rail, is_sandbox)
       VALUES ($1, $2, $3, 'DEPOSIT', $4, 'COMPLETED', $5, $6, TRUE)`,
      [txId, uid, idempotencyKey, amountPaise, description || 'Sandbox Test Deposit', paymentRail]
    );
    await client.query(
      `INSERT INTO ledger_entries (transaction_id, user_uid, account_code, direction, amount_paise, balance_after_paise)
       VALUES ($1, $2, 'SYSTEM:SANDBOX_CLEARING', 'DEBIT', $3, $4),
              ($1, $2, $5, 'CREDIT', $3, $6)`,
      [txId, uid, amountPaise, -amountPaise, `USER_WALLET:${uid}`, newBal.toString()]
    );
    await client.query('UPDATE users SET balance_paise = $1 WHERE uid = $2', [newBal.toString(), uid]);
    await writeAudit(client, uid, 'PUBLIC_USER', 'SANDBOX_DEPOSIT', `transactions:${txId}`, { amountPaise, idempotencyKey });
    await client.query('COMMIT');
    return res.status(201).json({ ok: true, transactionId: txId, status: 'COMPLETED', balancePaise: newBal.toString() });
  } catch (err) {
    await client.query('ROLLBACK');
    console.error('[sandbox-deposit]', err);
    return res.status(500).json({ ok: false, error: 'Deposit transaction failed' });
  } finally {
    client.release();
  }
});

app.post('/api/v1/transactions/sandbox-withdraw', apiLimiter, requireAuth('PUBLIC_USER'), async (req: Request, res: Response) => {
  if (!SANDBOX_MODE) return res.status(403).json({ ok: false, error: 'Sandbox withdrawals disabled' });
  const idempotencyKey = String(req.headers['idempotency-key'] || '').trim();
  if (idempotencyKey.length < 8) return res.status(400).json({ ok: false, error: 'Idempotency-Key header required' });

  const parsed = sandboxTxSchema.safeParse(req.body);
  if (!parsed.success) return res.status(400).json({ ok: false, error: 'Invalid withdrawal request' });

  const uid = req.auth!.sub;
  const { amountPaise, paymentRail, description } = parsed.data;
  const txId = `TXN-${crypto.randomBytes(6).toString('hex').toUpperCase()}`;

  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    const dup = await client.query('SELECT transaction_id, status FROM transactions WHERE idempotency_key = $1', [idempotencyKey]);
    if ((dup.rowCount ?? 0) > 0) {
      await client.query('ROLLBACK');
      return res.status(409).json({ ok: false, error: 'Duplicate transaction prevented', existing: dup.rows[0] });
    }
    const u = await client.query('SELECT balance_paise FROM users WHERE uid = $1 FOR UPDATE', [uid]);
    const currentBal = BigInt(u.rows[0].balance_paise);
    if (currentBal < BigInt(amountPaise)) {
      await client.query('ROLLBACK');
      return res.status(400).json({ ok: false, error: 'Insufficient sandbox balance' });
    }
    const newBal = currentBal - BigInt(amountPaise);

    await client.query(
      `INSERT INTO transactions (transaction_id, user_uid, idempotency_key, type, amount_paise, status, description, payment_rail, is_sandbox)
       VALUES ($1, $2, $3, 'WITHDRAWAL', $4, 'PENDING', $5, $6, TRUE)`,
      [txId, uid, idempotencyKey, amountPaise, description || 'Sandbox Test Withdrawal', paymentRail]
    );
    await client.query(
      `INSERT INTO ledger_entries (transaction_id, user_uid, account_code, direction, amount_paise, balance_after_paise)
       VALUES ($1, $2, $3, 'DEBIT', $4, $5),
              ($1, $2, 'SYSTEM:WITHDRAWAL_ESCROW', 'CREDIT', $4, $4)`,
      [txId, uid, `USER_WALLET:${uid}`, amountPaise, newBal.toString()]
    );
    await client.query('UPDATE users SET balance_paise = $1 WHERE uid = $2', [newBal.toString(), uid]);
    await writeAudit(client, uid, 'PUBLIC_USER', 'SANDBOX_WITHDRAWAL', `transactions:${txId}`, { amountPaise, idempotencyKey });
    await client.query('COMMIT');
    return res.status(201).json({ ok: true, transactionId: txId, status: 'PENDING', balancePaise: newBal.toString() });
  } catch (err) {
    await client.query('ROLLBACK');
    console.error('[sandbox-withdraw]', err);
    return res.status(500).json({ ok: false, error: 'Withdrawal transaction failed' });
  } finally {
    client.release();
  }
});

function matchesMasterEnv(
  inputUser: string,
  inputPass: string,
  envUserKey: string,
  envPassKey: string
): boolean {
  const expectedUser = (process.env[envUserKey] || '').trim();
  const expectedPass = process.env[envPassKey] || '';
  if (!expectedUser || expectedPass.length < 8) return false;
  const userHashA = crypto.createHash('sha256').update(inputUser.trim()).digest();
  const userHashB = crypto.createHash('sha256').update(expectedUser).digest();
  const passHashA = crypto.createHash('sha256').update(inputPass).digest();
  const passHashB = crypto.createHash('sha256').update(expectedPass).digest();
  return crypto.timingSafeEqual(userHashA, userHashB) && crypto.timingSafeEqual(passHashA, passHashB);
}

// ======================== WALLET OPERATOR ROUTES ========================
const operatorLoginSchema = z.object({ username: z.string().min(3), password: z.string().min(1) });
app.post('/api/v1/wallet/auth/login', authLimiter, async (req: Request, res: Response) => {
  try {
    const parsed = operatorLoginSchema.safeParse(req.body);
    if (!parsed.success) return res.status(400).json({ ok: false, error: 'Invalid input' });

    if (!hasValidJwtSecret()) {
      return res.status(503).json({
        ok: false,
        error: 'Server JWT_ACCESS_SECRET missing (set a 32+ char secret in Render Environment).',
      });
    }

    const isEnvMaster = matchesMasterEnv(
      parsed.data.username,
      parsed.data.password,
      'MASTER_WALLET_USERNAME',
      'MASTER_WALLET_PASSWORD'
    );

    let subjectId = 'master-wallet-owner';
    let mustChangePassword = false;

    if (!isEnvMaster) {
      if (!isDatabaseConfigured()) {
        return res.status(401).json({
          ok: false,
          error: 'Invalid credentials (check MASTER_WALLET_USERNAME & MASTER_WALLET_PASSWORD on Render).',
        });
      }
      const r = await pool.query('SELECT * FROM wallet_operators WHERE username = $1 AND is_active = TRUE', [parsed.data.username]);
      if (r.rowCount === 0) return res.status(401).json({ ok: false, error: 'Invalid credentials' });
      const op = r.rows[0];
      if (!(await argon2.verify(op.password_hash, parsed.data.password))) {
        return res.status(401).json({ ok: false, error: 'Invalid credentials' });
      }
      subjectId = op.id;
      mustChangePassword = op.must_change_password;
    }

    const sessId = crypto.randomUUID();
    if (isDatabaseConfigured()) {
      try {
        await pool.query(
          `INSERT INTO sessions (id, subject_id, role, expires_at) VALUES ($1, $2, 'WALLET_OPERATOR', NOW() + INTERVAL '8 hours')`,
          [sessId, subjectId]
        );
      } catch (sessErr) {
        if (!isEnvMaster) throw sessErr;
        console.warn('[wallet-login] Could not persist master session to DB, issuing stateless owner token.');
      }
    }
    const token = jwt.sign(
      { sub: subjectId, role: 'WALLET_OPERATOR', sessionId: sessId, isEnvMaster },
      JWT_SECRET,
      { expiresIn: '8h' }
    );
    return res.json({ ok: true, token, mustChangePassword });
  } catch (err) {
    console.error('[wallet-login]', err);
    return res.status(503).json({
      ok: false,
      error: 'Wallet login unavailable. Check Render DATABASE_URL and MASTER_WALLET_* env vars.',
    });
  }
});

app.get('/api/v1/wallet/users/:uid', apiLimiter, requireAuth('WALLET_OPERATOR', 'SUPER_ADMIN'), async (req: Request, res: Response) => {
  try {
    if (!isDatabaseConfigured()) {
      return res.status(503).json({ ok: false, error: 'Connect Render PostgreSQL DATABASE_URL to look up users.' });
    }
    const r = await pool.query(
      `SELECT uid, full_name, account_status, balance_paise, reward_balance_paise, referral_code, created_at
       FROM users WHERE uid = $1`,
      [req.params.uid]
    );
    if (r.rowCount === 0) return res.status(404).json({ ok: false, error: 'User not found' });
    const txs = await pool.query('SELECT * FROM transactions WHERE user_uid = $1 ORDER BY created_at DESC LIMIT 50', [req.params.uid]);
    return res.json({ ok: true, user: r.rows[0], transactions: txs.rows });
  } catch (err) {
    console.error('[wallet-lookup]', err);
    return res.status(503).json({ ok: false, error: 'Database lookup failed. Check DATABASE_URL on Render.' });
  }
});

// ======================== SUPER ADMIN ROUTES ========================
app.post('/api/v1/admin/auth/login', authLimiter, async (req: Request, res: Response) => {
  try {
    const parsed = operatorLoginSchema.safeParse(req.body);
    if (!parsed.success) return res.status(400).json({ ok: false, error: 'Invalid input' });

    if (!hasValidJwtSecret()) {
      return res.status(503).json({
        ok: false,
        error: 'Server JWT_ACCESS_SECRET missing (set a 32+ char secret in Render Environment).',
      });
    }

    const isEnvMaster = matchesMasterEnv(
      parsed.data.username,
      parsed.data.password,
      'MASTER_ADMIN_USERNAME',
      'MASTER_ADMIN_PASSWORD'
    );

    let subjectId = 'master-admin-owner';
    let mustChangePassword = false;

    if (!isEnvMaster) {
      if (!isDatabaseConfigured()) {
        return res.status(401).json({
          ok: false,
          error: 'Invalid credentials (check MASTER_ADMIN_USERNAME & MASTER_ADMIN_PASSWORD on Render).',
        });
      }
      const r = await pool.query('SELECT * FROM admin_accounts WHERE username = $1 AND is_active = TRUE', [parsed.data.username]);
      if (r.rowCount === 0) return res.status(401).json({ ok: false, error: 'Invalid credentials' });
      const adm = r.rows[0];
      if (!(await argon2.verify(adm.password_hash, parsed.data.password))) {
        return res.status(401).json({ ok: false, error: 'Invalid credentials' });
      }
      subjectId = adm.id;
      mustChangePassword = adm.must_change_password;
    }

    const sessId = crypto.randomUUID();
    if (isDatabaseConfigured()) {
      try {
        await pool.query(
          `INSERT INTO sessions (id, subject_id, role, expires_at) VALUES ($1, $2, 'SUPER_ADMIN', NOW() + INTERVAL '4 hours')`,
          [sessId, subjectId]
        );
      } catch (sessErr) {
        if (!isEnvMaster) throw sessErr;
        console.warn('[admin-login] Could not persist master session to DB, issuing stateless owner token.');
      }
    }
    const token = jwt.sign(
      { sub: subjectId, role: 'SUPER_ADMIN', sessionId: sessId, isEnvMaster },
      JWT_SECRET,
      { expiresIn: '4h' }
    );
    return res.json({ ok: true, token, mustChangePassword });
  } catch (err) {
    console.error('[admin-login]', err);
    return res.status(503).json({
      ok: false,
      error: 'Admin login unavailable. Check Render DATABASE_URL and MASTER_ADMIN_* env vars.',
    });
  }
});

app.get('/api/v1/admin/dashboard', apiLimiter, requireAuth('SUPER_ADMIN'), async (_req: Request, res: Response) => {
  if (!isDatabaseConfigured()) {
    return res.json({
      ok: true,
      databaseConnected: false,
      users: { total: '0', active: '0', suspended: '0' },
      transactions: { total: '0', pending: '0', completed: '0', test_deposits_paise: '0' },
      auditLogs: [],
    });
  }
  try {
    const [users, txs, audits] = await Promise.all([
      pool.query(`SELECT COUNT(*) AS total,
                         COUNT(*) FILTER (WHERE account_status='ACTIVE') AS active,
                         COUNT(*) FILTER (WHERE account_status='SUSPENDED') AS suspended
                  FROM users`),
      pool.query(`SELECT COUNT(*) AS total,
                         COUNT(*) FILTER (WHERE status='PENDING') AS pending,
                         COUNT(*) FILTER (WHERE status='COMPLETED') AS completed,
                         COALESCE(SUM(amount_paise) FILTER (WHERE type='DEPOSIT' AND status='COMPLETED'), 0) AS test_deposits_paise
                  FROM transactions`),
      pool.query(`SELECT * FROM audit_logs ORDER BY created_at DESC LIMIT 30`),
    ]);
    return res.json({ ok: true, databaseConnected: true, users: users.rows[0], transactions: txs.rows[0], auditLogs: audits.rows });
  } catch (err) {
    console.error('[admin-dashboard]', err);
    return res.json({
      ok: true,
      databaseConnected: false,
      users: { total: '0', active: '0', suspended: '0' },
      transactions: { total: '0', pending: '0', completed: '0', test_deposits_paise: '0' },
      auditLogs: [],
    });
  }
});

app.patch('/api/v1/admin/users/:uid/status', apiLimiter, requireAuth('SUPER_ADMIN'), async (req: Request, res: Response) => {
  const status = String(req.body.status || '');
  if (!['ACTIVE', 'SUSPENDED'].includes(status)) return res.status(400).json({ ok: false, error: 'Invalid status' });
  if (!isDatabaseConfigured()) {
    return res.status(503).json({ ok: false, error: 'Connect Render PostgreSQL DATABASE_URL first.' });
  }
  try {
    const client = await pool.connect();
    try {
      await client.query('BEGIN');
      await client.query('UPDATE users SET account_status = $1 WHERE uid = $2', [status, req.params.uid]);
      await writeAudit(client, req.auth!.sub, 'SUPER_ADMIN', `USER_${status}`, `users:${req.params.uid}`, {});
      await client.query('COMMIT');
      return res.json({ ok: true, uid: req.params.uid, status });
    } catch (err) {
      await client.query('ROLLBACK');
      console.error('[admin-status]', err);
      return res.status(500).json({ ok: false, error: 'Update failed' });
    } finally {
      client.release();
    }
  } catch (err) {
    console.error('[admin-status-conn]', err);
    return res.status(503).json({ ok: false, error: 'Database unavailable' });
  }
});

// Global error guard prevents unhandled Express errors from turning into Render 502 crashes
app.use((err: Error, _req: Request, res: Response, _next: NextFunction) => {
  console.error('[EXPRESS ERROR]', err);
  if (res.headersSent) return;
  res.status(500).json({ ok: false, error: 'Internal server error' });
});

process.on('unhandledRejection', (reason) => {
  console.error('[UNHANDLED REJECTION]', reason);
});

app.listen(PORT, HOST, () => {
  console.log(
    `[LUXORA NEXUS] Backend listening on http://${HOST}:${PORT} ` +
      `(sandbox=${SANDBOX_MODE}, realMoney=${REAL_MONEY_ENABLED}, dbConfigured=${isDatabaseConfigured()}, jwtConfigured=${hasValidJwtSecret()})`
  );
});
