# BMRS FlashLight 2.1

## Build
- Android Studio (current version): open this folder, let it sync, Run.
  There is no Gradle wrapper jar included; use Gradle 9.5.0.
- Or without a PC: upload the folder to a GitHub repo. The "Build" action produces
  a debug APK and an unsigned release AAB (sign it before uploading to Play).

## Play Console setup
1. Upload a signed AAB to Internal testing.
2. Subscription: ID `pro_monthly`, one monthly auto-renewing base plan.
3. One-time products: `strobe_1d`, `strobe_7d`, `strobe_30d`, `morse_1d`, `morse_7d`,
   `morse_30d`, `color_1d`, `color_7d`, `color_30d`. Enable multi-quantity on each and activate.
4. Copy the licensing key into `app/src/main/res/values/strings.xml` (play_license_key).
   While it is empty, signatures are NOT checked.
5. Host docs/PRIVACY_POLICY.md online and add the link. Fill in Data safety.
6. Add license testers and test on a real phone.

## Test before release
- Buy each pass, including quantity 2 or more; check the time added.
- Buy the same pass again (proves consume worked).
- Subscribe, restart the app, cancel, and check access ends after expiry.
- Slow test card (pending payment), approve and decline.
- Turn off network right after paying, reopen, and check delivery.

## Versions
Billing 8.0.0 (newest that supports Android 5.0). compileSdk/targetSdk 37.
For a higher security level, verify purchase tokens on your own server.
