import argon2 from 'argon2';
import { Pool } from 'pg';
import dotenv from 'dotenv';

dotenv.config();

async function main() {
  const username = process.env.OPERATOR_USERNAME?.trim();
  const displayName = process.env.OPERATOR_DISPLAY_NAME?.trim() || username;
  const password = process.env.OPERATOR_PASSWORD;
  if (!username || !password || password.length < 12) {
    throw new Error('Set OPERATOR_USERNAME and OPERATOR_PASSWORD (min 12 chars) in environment.');
  }

  const pool = new Pool({
    connectionString: process.env.DATABASE_URL,
    ssl: process.env.DATABASE_SSL === 'true' ? { rejectUnauthorized: false } : false,
  });

  const passwordHash = await argon2.hash(password, { type: argon2.argon2id });
  await pool.query(
    `INSERT INTO wallet_operators (username, display_name, password_hash, must_change_password)
     VALUES ($1, $2, $3, TRUE)
     ON CONFLICT (username) DO NOTHING`,
    [username, displayName, passwordHash]
  );
  console.log('[OK] Wallet operator account provisioned (password change required on first login).');
  await pool.end();
}

main().catch((err) => {
  console.error('[ERROR]', err.message);
  process.exit(1);
});
