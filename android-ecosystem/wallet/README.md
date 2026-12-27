# LUXORA NEXUS WALLET (`com.luxoranexus.wallet`)

Separate Android operator application connecting to the centralized backend at `/api/v1/wallet/*`.

## Isolation Rules
- Separate `applicationId`: `com.luxoranexus.wallet`
- Separate APK output: `LUXORA_NEXUS_WALLET.apk`
- Login: **Username + Password + Show/Hide Toggle ONLY** (no public registration, no Google login, no mobile, no OTP).
- Backend enforces `WALLET_OPERATOR` role via JWT + session table.
- Read-only financial access: operators cannot mutate user balances directly; all entries go through the atomic backend ledger.

## Build Note
This AI Studio workspace compiles and streams the single primary `:app` APK (`com.luxoranexus.publicapp`). To assemble `LUXORA_NEXUS_WALLET.apk` independently in Android Studio or CI, open this directory as a standalone Gradle project pointing `API_BASE_URL` at your deployed Render HTTPS endpoint.
