# Firebase Cloud Messaging (FCM) Setup Runbook

The Android app (`com.aistudio.smartfleet.vhnklx`) and Supabase Edge Function (`api`) require the following owner-side Firebase configuration to deliver remote system-tray push notifications when the app is backgrounded or killed:

## 1. Android Client (`google-services.json`)
1. Open [Firebase Console](https://console.firebase.google.com/) and create/select your SmartFleet project.
2. Add an Android app with package name: **`com.aistudio.smartfleet.vhnklx`**.
3. Download **`google-services.json`** and place it at:
   `android/app/google-services.json` *(gitignored — never commit to public repos)*.

## 2. Supabase Edge Function Secret (`FCM_SERVICE_ACCOUNT`)
1. In Firebase Console → **Project Settings → Service Accounts**, click **Generate new private key** (JSON).
2. Set the JSON as a Supabase Edge Function secret:
   ```bash
   supabase secrets set FCM_SERVICE_ACCOUNT='{"type":"service_account",...}' --project-ref mmxpbgslpxjojylkppbq
   ```
3. Deploy the Edge Function:
   ```bash
   supabase functions deploy api --project-ref mmxpbgslpxjojylkppbq --yes
   ```

## 3. Verification
1. Install the release/debug APK on two devices (Admin + Driver) and grant `POST_NOTIFICATIONS` on Android 13+.
2. Background/swipe-away the Admin app, register a new driver on the Driver phone, and verify the Admin device receives the system-tray notification and deep-links to the pending driver.
