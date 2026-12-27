# Luxora Nexus — Ecosystem Architecture & Deployment Guide

## Components
1. **Primary Android App (`:app` — `com.luxoranexus.publicapp`)**
   - Jetpack Compose + Material 3 Water Glass UI (`Poppins` + `Inter`)
   - Zero-OTP authentication (PBKDF2WithHmacSHA256 salted hashing locally; Argon2id on backend)
   - Local Room Double-Entry Sandbox Ledger with atomic transactions, unique idempotency keys, and balance reconciliation
   - Full English (`en`), Hindi (`hi`), and Bengali (`bn`) localization
   - Live Retrofit HTTPS client + `/health` monitor for the centralized Render backend
2. **Centralized Backend (`/backend`)**
   - Node.js + Express + TypeScript + PostgreSQL
   - Listens on `0.0.0.0:${PORT}` with `GET /health`
   - RBAC (`PUBLIC_USER`, `WALLET_OPERATOR`, `SUPER_ADMIN`) backed by `sessions` table & Argon2id
3. **Database Schema (`/database/migrations/001_initial_schema.sql`)**
   - Normalized double-entry schema (`users`, `user_profiles`, `wallet_operators`, `admin_accounts`, `roles`, `permissions`, `sessions`, `transactions`, `ledger_entries`, `referrals`, `notifications`, `payment_configurations`, `application_settings`, `audit_logs`)
4. **Render Blueprint (`/render.yaml`)**
   - Native Node.js service with `rootDir: backend`, `buildCommand: npm install && npm run build`, `startCommand: npm start`, `healthCheckPath: /health`

## External Setup Required for Live Production
- Deploy `/backend` + PostgreSQL on Render and run `001_initial_schema.sql`.
- Set `JWT_ACCESS_SECRET` and `DATABASE_URL` in Render environment variables.
- Run `npm run bootstrap-admin` once with owner-supplied environment variables to provision the first `SUPER_ADMIN`.
- Configure `GOOGLE_OAUTH_CLIENT_ID` for live Google Credential Manager OAuth 2.0 sign-in.
- Keep `SANDBOX_MODE=true` and `REAL_MONEY_ENABLED=false` until regulatory & payment-provider approval is complete.
- Build separate APKs for `com.luxoranexus.wallet` and `com.luxoranexus.admin` independently in Android Studio/CI (AI Studio hosts one live `:app` preview APK per workspace).
