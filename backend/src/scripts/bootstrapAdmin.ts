import argon2 from 'argon2';
import { Pool } from 'pg';
import dotenv from 'dotenv';

dotenv.config();

async function main() {
  const username = process.env.BOOTSTRAP_ADMIN_USERNAME?.trim();
  const password = process.env.BOOTSTRAP_ADMIN_PASSWORD;
  if (!username || !password || password.length < 12) {
    throw new Error('Set BOOTSTRAP_ADMIN_USERNAME and BOOTSTRAP_ADMIN_PASSWORD (min 12 chars) in environment.');
  }

  const pool = new Pool({
    connectionString: process.env.DATABASE_URL,
    ssl: process.env.DATABASE_SSL === 'true' ? { rejectUnauthorized: false } : false,
  });

  const passwordHash = await argon2.hash(password, { type: argon2.argon2id });
  await pool.query(
    `INSERT INTO admin_accounts (username, password_hash, must_change_password)
     VALUES ($1, $2, TRUE)
     ON CONFLICT (username) DO NOTHING`,
    [username, passwordHash]
  );
  console.log('[OK] Super Admin bootstrap complete (password change required on first login).');
  await pool.end();
}

main().catch((err) => {
  console.error('[ERROR]', err.message);
  process.exit(1);
});
