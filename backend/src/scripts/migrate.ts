import fs from 'fs';
import path from 'path';
import { Pool } from 'pg';
import dotenv from 'dotenv';

dotenv.config();

async function run() {
  const dbUrl = (process.env.DATABASE_URL || '').trim();
  const isRender = Boolean(process.env.RENDER) || process.env.NODE_ENV === 'production';
  const isLocalPlaceholder =
    dbUrl.includes('localhost') || dbUrl.includes('127.0.0.1') || dbUrl.includes('CHANGE_ME');

  if (!dbUrl || (isRender && isLocalPlaceholder)) {
    console.warn(
      '[MIGRATE WARN] DATABASE_URL is missing or still points to localhost/placeholder. ' +
        'Set your real Render PostgreSQL Internal Database URL in Render -> Environment -> DATABASE_URL. ' +
        'Starting server without schema migration so /health can report status.'
    );
    return;
  }

  const sqlPath = path.resolve(__dirname, '../../migrations/001_initial_schema.sql');
  if (!fs.existsSync(sqlPath)) {
    console.warn(`[MIGRATE WARN] Migration SQL not found at ${sqlPath}; skipping.`);
    return;
  }
  const sql = fs.readFileSync(sqlPath, 'utf8');

  const useDbSsl =
    process.env.DATABASE_SSL === 'true' ||
    (process.env.DATABASE_SSL !== 'false' && dbUrl.includes('render.com'));

  const pool = new Pool({
    connectionString: dbUrl,
    ssl: useDbSsl ? { rejectUnauthorized: false } : false,
  });

  try {
    let lastErr: unknown = null;
    for (let attempt = 1; attempt <= 5; attempt++) {
      try {
        await pool.query(sql);
        console.log('[MIGRATE] Schema migration 001_initial_schema.sql applied successfully.');
        return;
      } catch (err) {
        lastErr = err;
        console.warn(`[MIGRATE] Attempt ${attempt}/5 failed, retrying in 2s...`);
        await new Promise((r) => setTimeout(r, 2000));
      }
    }
    console.error('[MIGRATE ERROR] Could not apply migration after 5 attempts:', lastErr);
    if (!isRender) {
      process.exitCode = 1;
    }
  } finally {
    await pool.end();
  }
}

run().catch((err) => {
  console.error('[MIGRATE ERROR]', err);
});
