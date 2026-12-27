# LUXORA NEXUS ADMIN (`com.luxoranexus.admin`)

Separate Android administrator application connecting to the centralized backend at `/api/v1/admin/*`.

## Isolation Rules
- Separate `applicationId`: `com.luxoranexus.admin`
- Separate APK output: `LUXORA_NEXUS_ADMIN.apk`
- Login: **Administrator Username + Password + Show/Hide Toggle ONLY** (no public registration, no OTP).
- Backend enforces `SUPER_ADMIN` role via JWT + session table.
- First-time account created strictly through owner-controlled `backend/src/scripts/bootstrapAdmin.ts`.

## Control Center Capabilities
- User search (UID / email), suspend & reactivate accounts
- Wallet operator lifecycle management
- Sandbox payment rail configuration & maintenance mode toggle
- Audit log viewer & `/health` monitoring
