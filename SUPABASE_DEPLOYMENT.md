# Supabase & Companion Website Deployment Guide

## 1. Supabase Database & Edge Functions

1. **Create a Supabase Project** at [supabase.com](https://supabase.com).
2. **Apply PostgreSQL Migration:**
   ```bash
   supabase link --project-ref <YOUR_PROJECT_REF>
   supabase db push
   ```
   *(Or paste `supabase/migrations/0001_community_presets.sql` into the Supabase SQL Editor and run it.)*
3. **Deploy Server-Side Validation & Moderation Edge Functions:**
   ```bash
   supabase functions deploy publish-preset
   supabase functions deploy report-preset
   ```
   Supabase automatically injects `SUPABASE_URL`, `SUPABASE_ANON_KEY`, and `SUPABASE_SERVICE_ROLE_KEY` into Edge Functions.

---

## 2. Companion Website (`web/`) Deployment (Vercel / Netlify / Node)

1. Navigate to `web/` and create `.env.local` from `.env.example`:
   ```env
   NEXT_PUBLIC_SUPABASE_URL=https://<YOUR_PROJECT_REF>.supabase.co
   NEXT_PUBLIC_SUPABASE_ANON_KEY=<YOUR_SUPABASE_ANON_KEY>
   NEXT_PUBLIC_APP_LINKS_HOST=attendly.app
   NEXT_PUBLIC_APK_DOWNLOAD_URL=https://github.com/simplyyrosan/Atveyn/releases/latest/download/Atveyn.apk
   ```
2. Install & verify locally:
   ```bash
   cd web
   npm install
   npm test
   npm run build
   ```
3. Deploy `web/` to Vercel (set Root Directory to `web` and add the environment variables above).
4. Verify `https://<your-domain>/.well-known/assetlinks.json` serves `Content-Type: application/json` with HTTP 200 so Android verifies App Links automatically.

---

## 3. Configure Android App (`app/`)

Pass your Supabase and website domain values via `gradle.properties` or CI secrets when building:
```properties
SUPABASE_URL=https://<YOUR_PROJECT_REF>.supabase.co
SUPABASE_ANON_KEY=<YOUR_SUPABASE_ANON_KEY>
PRESETS_WEB_BASE_URL=https://<YOUR_WEB_DOMAIN>
APP_LINKS_HOST=<YOUR_WEB_DOMAIN>
```
Then build the signed APK:
```bash
./gradlew assembleRelease
```
