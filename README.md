<p align="center">
  <img src="docs/images/hero_animated.svg" alt="Luxora Nexus Animated Hero Banner" width="100%" />
</p>

<h1 align="center">LUXORA NEXUS</h1>
<p align="center">
  <strong>Three-Application Fintech Ecosystem • Double-Entry Sandbox Ledger • Zero-OTP Security</strong><br/>
  English • हिंदी (Hindi) • বাংলা (Bengali)
</p>

<p align="center">
  <a href="https://github.com/nkadam7070-source/LUXORA_NEXUS/raw/main/apks/LUXORA_NEXUS_PUBLIC.apk">
    <img src="https://img.shields.io/badge/Download-PUBLIC%20APK%20(27%20MB)-00E5FF?style=for-the-badge&logo=android&logoColor=050816" alt="Download Public APK" />
  </a>
  <a href="https://luxora-nexus-2.onrender.com/health">
    <img src="https://img.shields.io/badge/Render%20API-%2Fhealth-10B981?style=for-the-badge&logo=render&logoColor=white" alt="Render Health Check" />
  </a>
</p>

> **Sandbox Notice:** All payment and balance workflows currently operate in **Sandbox Mode** using test INR (`₹`) only. No real customer funds are held or transferred until regulatory and payment-provider approvals are completed.

---

## Live Architecture & Animated Flow

<p align="center">
  <img src="docs/images/architecture_animated.svg" alt="Luxora Nexus Architecture Flow" width="100%" />
</p>

| Application | Package ID | Purpose | Auth Policy |
|---|---|---|---|
| **LUXORA NEXUS Public** | `com.luxoranexus.publicapp` | Rewards, sandbox ledger, referrals & **Top 10 Board** | Email + Password / Google OAuth (**Zero OTP**) |
| **LUXORA NEXUS Wallet** | `com.luxoranexus.wallet` | Read-only operator console, UID lookup & **Top 10 Board** | Owner-only Username + Password (**No signup/OTP**) |
| **LUXORA NEXUS Admin** | `com.luxoranexus.admin` | Control center, user status, audit logs & **Top 10 Board** | Owner-only Master Username + Password |

---

## Top 10 Live Leaderboard (1-Hour Auto-Update)

<p align="center">
  <img src="docs/images/leaderboard_animated.svg" alt="Top 10 Live Leaderboard Animated Preview" width="100%" />
</p>

<p align="center">
  <img src="docs/images/hourly_refresh_animated.svg" alt="1-Hour Auto-Refresh Sync Cycle" width="100%" />
</p>

---

## Visual Showcase (Water Glass UI)

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/images/luxora_emblem.jpg" alt="Luxora Nexus Emblem" width="220" /><br/>
      <strong>Hexagonal Nexus Emblem</strong>
    </td>
    <td align="center" width="50%">
      <img src="docs/images/luxora_splash_art.jpg" alt="Splash Wallpaper" width="140" /><br/>
      <strong>Atmospheric Water Glass Splash</strong>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="docs/images/luxora_balance_card.jpg" alt="Balance Card Aura" width="320" /><br/>
      <strong>Liquid Glass Balance Card</strong>
    </td>
    <td align="center" width="50%">
      <img src="docs/images/luxora_rewards_crystal.jpg" alt="Rewards Crystal" width="320" /><br/>
      <strong>Transparent Rewards Spotlight</strong>
    </td>
  </tr>
</table>

---

## How to Install & Use (App Kaise Use Karein)

### 1. Download & Install the Public App
1. Tap **[Download `LUXORA_NEXUS_PUBLIC.apk` (Direct)](https://github.com/nkadam7070-source/LUXORA_NEXUS/raw/main/apks/LUXORA_NEXUS_PUBLIC.apk)** (if browsing manually, open `apks/LUXORA_NEXUS_PUBLIC.apk` and tap **Download raw file**).
2. On your Android phone, allow **Install from Unknown Sources** when prompted and install **Luxora Nexus**.
3. Open the app — you will see the animated Water Glass splash screen.

### 2. Create Account (Zero-OTP)
1. Tap **Create Account**.
2. Enter your **Full Name**, **Email Address**, and a **strong password** (8+ characters with uppercase, number & symbol). *No mobile number or OTP is required.*
3. Optional: enter a friend's referral code (`LXN-...`).
4. A unique **10-digit UID**, referral code, and **₹250.00 sandbox onboarding credit** are recorded automatically via double-entry ledger legs.
5. Use the **Eye / Eye-Off** icon anytime to show/hide your password without clearing the field.

### 3. Explore Dashboard, Top 10 Board, Ledger & Rewards
- **Home:** View animated sandbox INR (`₹`) balance, copy your 10-digit UID, inspect the balance trajectory chart, confirm email status (sandbox), and track the **Top 10 Leaderboard** (auto-refreshes every **1 hour** from `GET /api/v1/leaderboard/top10`).
- **Ledger:** Record test **Deposits** or **Withdrawals** with unique **Idempotency Keys**, filter transactions, tap any row for its **Debit / Credit journal legs**, and press **Verify Ledger** to check reconciliation (`Debits = Credits`).
- **Rewards:** Copy or share your unique referral code/link. Transparent single-tier promotional rules only — no guaranteed returns or deposit doubling.
- **Settings:** Switch language live (**English / हिंदी / বাংলা**), check **Notifications**, submit **Customer Support** tickets, inspect **Audit Logs**, and tap **Test `/health`** to verify the Render backend (`https://luxora-nexus-2.onrender.com`).

---

## Render Backend & Database Setup

The shared Node.js + Express + TypeScript backend lives inside **`backend/`** with a root `package.json` delegator and `render.yaml` Blueprint.

- **Live Base URL:** `https://luxora-nexus-2.onrender.com`
- **Health Endpoint:** `https://luxora-nexus-2.onrender.com/health`
- **Required Render Environment Variables:**
  - `DATABASE_URL` — Render Managed PostgreSQL **Internal Database URL**
  - `JWT_ACCESS_SECRET` — 64-byte random secret string
  - `SANDBOX_MODE=true`
  - `REAL_MONEY_ENABLED=false`
  - `MASTER_ADMIN_USERNAME` / `MASTER_ADMIN_PASSWORD` — optional owner-only Admin login (set privately on Render, never commit)
  - `MASTER_WALLET_USERNAME` / `MASTER_WALLET_PASSWORD` — optional owner-only Wallet login (set privately on Render, never commit)
- **First-Time Operator / Admin Provisioning (optional, run once in Render Shell if enabled):**
  - `npm run bootstrap-admin` (reads `BOOTSTRAP_ADMIN_USERNAME` & `BOOTSTRAP_ADMIN_PASSWORD`)
  - `npm run create-operator` (reads `OPERATOR_USERNAME` & `OPERATOR_PASSWORD`)

See [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) for the full technical architecture and schema notes.
