import fs from 'fs';
import path from 'path';
import { Pool } from 'pg';
import dotenv from 'dotenv';

dotenv.config();

async function run() {
  const dbUrl = process.env.DATABASE_URL;
  if (!dbUrl) {
    console.warn('[MIGRATE] DATABASE_URL not set; skipping automatic migration.');
    return;
  }

  const sqlPath = path.resolve(__dirname, '../../migrations/001_initial_schema.sql');
  if (!fs.existsSync(sqlPath)) {
    throw new Error(`Migration SQL not found at ${sqlPath}`);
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
    throw lastErr;
  } finally {
    await pool.end();
  }
}

run().catch((err) => {
  console.error('[MIGRATE ERROR]', err);
  process.exit(1);
});
