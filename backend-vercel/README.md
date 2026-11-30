# Magic Brew Read-Only Backend Menu Sync Endpoint

## Current Live Status on `https://magicbrew.vercel.app`
`GET https://magicbrew.vercel.app/api/menu` is **already live (`200 OK`)** and serves your real read-only menu JSON (`settings`, `categories`, and `items` with `id`, `categoryId`, `name`, `price`, `description`, `image`, and `available`).  
Because this public read-only endpoint is already active on your existing website, **Magic Brew AI Boss** syncs directly from `https://magicbrew.vercel.app/api/menu` with **no missing credentials or environment variables required on the Android app**.

---

## Optional: Deploying `backend-vercel/api/menu.js` as a Standalone Proxy
If you want to deploy a separate read-only proxy endpoint or pull directly from a protected admin endpoint, Supabase, or Firebase Firestore:

1. Copy `api/menu.js` and `vercel.json` into your Vercel project root.
2. In **Vercel Dashboard → Settings → Environment Variables**, configure **one** data source:
   - **Existing Magic Brew Website / Protected Admin Feed**:
     - `MAGICBREW_UPSTREAM_MENU_URL` = `https://magicbrew.vercel.app/api/menu` (or your internal protected menu JSON URL)
     - `MAGICBREW_ADMIN_ACCESS_KEY` = *(only needed if your upstream endpoint requires an admin key; keep strictly on Vercel)*
     - `MAGICBREW_ADMIN_KEY_HEADER` = `x-admin-key` *(optional, or `authorization` for Bearer)*
     - `MAGICBREW_PUBLIC_ORIGIN` = `https://magicbrew.vercel.app`
   - **Supabase**:
     - `SUPABASE_URL`
     - `SUPABASE_SERVICE_ROLE_KEY`
     - `SUPABASE_MENU_TABLE` *(optional, default `menu_items`)*
   - **Firebase Firestore**:
     - `FIREBASE_PROJECT_ID`
     - `FIREBASE_CLIENT_EMAIL`
     - `FIREBASE_PRIVATE_KEY`
     - `FIREBASE_MENU_COLLECTION` *(optional, default `menu`)*
3. Optional app read guard:
   - `SYNC_READ_TOKEN` *(if set on Vercel, requires `Authorization: Bearer <token>` on `GET /api/menu`)*
4. Redeploy on Vercel (`vercel --prod`) and test:
   ```bash
   curl -i https://<your-vercel-domain>/api/menu
   ```

## Security Guarantees
- `GET /api/menu` is strictly read-only (`POST`, `PUT`, `PATCH`, and `DELETE` return `405 Method Not Allowed`).
- Never store `MAGICBREW_ADMIN_ACCESS_KEY`, `SUPABASE_SERVICE_ROLE_KEY`, or `FIREBASE_PRIVATE_KEY` in Android source code or `.env`.
