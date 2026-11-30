import crypto from "node:crypto";

const BLOCKED_HOSTS = new Set([
  "localhost",
  "127.0.0.1",
  "::1",
  "0.0.0.0",
  "169.254.169.254",
]);

export function validatePublicHttpsUrl(rawUrl) {
  if (!rawUrl || typeof rawUrl !== "string") return null;
  let parsed;
  try {
    parsed = new URL(rawUrl.trim());
  } catch {
    return null;
  }
  if (parsed.protocol !== "https:") return null;
  const host = parsed.hostname.toLowerCase().replace(/^\[|\]$/g, "");
  if (!host || BLOCKED_HOSTS.has(host)) return null;
  if (host.endsWith(".local") || host.endsWith(".internal")) return null;
  if (host.startsWith("fe80:") || host.startsWith("fc") || host.startsWith("fd")) return null;

  const ipv4 = host.match(/^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$/);
  if (ipv4) {
    const a = Number(ipv4[1]);
    const b = Number(ipv4[2]);
    if (a === 10 || a === 127 || a === 0) return null;
    if (a === 169 && b === 254) return null;
    if (a === 172 && b >= 16 && b <= 31) return null;
    if (a === 192 && b === 168) return null;
  }
  return parsed.toString();
}

export function sanitizeImageUrl(rawImage, origin) {
  if (!rawImage || typeof rawImage !== "string") return "";
  const trimmed = rawImage.trim();
  if (!trimmed) return "";
  let candidate = trimmed;
  if (trimmed.startsWith("//")) {
    candidate = `https:${trimmed}`;
  } else if (trimmed.startsWith("/") && origin) {
    candidate = `${origin.replace(/\/+$/, "")}${trimmed}`;
  } else if (!trimmed.includes(":") && origin) {
    candidate = `${origin.replace(/\/+$/, "")}/${trimmed}`;
  }
  return validatePublicHttpsUrl(candidate) || "";
}

export function normalizePrice(rawPrice, currencySymbol = "₹") {
  if (rawPrice === null || rawPrice === undefined) return "";
  if (typeof rawPrice === "number") {
    if (!Number.isFinite(rawPrice) || rawPrice <= 0) return "";
    const prefix = currencySymbol.toUpperCase() === "INR" ? "₹" : currencySymbol;
    return `${prefix}${Number.isInteger(rawPrice) ? rawPrice : rawPrice.toFixed(2)}`;
  }
  const str = String(rawPrice).trim();
  if (!str) return "";
  return /^\d+(\.\d+)?$/.test(str) ? `₹${str}` : str;
}

export function normalizeMenuPayload(payload, origin = "") {
  const defaultCurrency = String(
    payload?.settings?.currency || payload?.settings?.currencySymbol || "₹"
  ).trim() || "₹";

  const categoryNameById = new Map();
  if (Array.isArray(payload?.categories)) {
    for (const cat of payload.categories) {
      if (!cat || typeof cat !== "object") continue;
      const cid = String(cat.id ?? cat._id ?? cat.categoryId ?? "").trim();
      const cname = String(cat.name || cat.title || cat.category || "").trim();
      if (cid && cname) {
        categoryNameById.set(cid, cname);
      }
    }
  }

  const rawList = Array.isArray(payload)
    ? payload
    : payload?.items || payload?.menu || payload?.menuItems || payload?.products || payload?.data || [];

  const items = [];
  if (Array.isArray(rawList)) {
    for (const entry of rawList) {
      if (!entry || typeof entry !== "object") continue;
      const name = String(entry.name || entry.title || entry.itemName || entry.productName || "").trim();
      const price = normalizePrice(
        entry.price ?? entry.amount ?? entry.cost ?? entry.rate,
        entry.currencySymbol || entry.currency || defaultCurrency
      );
      if (!name || !price) continue;

      const catId = String(entry.categoryId ?? entry.category_id ?? "").trim();
      const category = String(
        entry.category ||
          entry.categoryName ||
          entry.type ||
          entry.group ||
          (catId && categoryNameById.get(catId)) ||
          "Menu"
      ).trim();
      const description = String(entry.description || entry.desc || entry.details || entry.subtitle || "").trim();
      const id = String(entry.id ?? entry._id ?? entry.slug ?? `${category}_${name}`)
        .trim()
        .toLowerCase()
        .replace(/[^a-z0-9_-]+/g, "_");
      const rawImage = entry.imageUrl || entry.image_url || entry.image || entry.photoUrl || entry.photo || entry.thumbnail || "";
      const imageUrl = sanitizeImageUrl(rawImage, origin);
      const isAvailable =
        entry.isAvailable ?? entry.available ?? entry.inStock ?? true;

      items.push({
        id,
        name,
        category,
        description,
        price,
        imageUrl,
        isAvailable: Boolean(isAvailable),
      });
    }
  }

  const categorySources = Array.isArray(payload?.categories)
    ? payload.categories
    : items.length === 0 && Array.isArray(payload)
      ? payload
      : null;

  if (items.length === 0 && Array.isArray(categorySources)) {
    for (const cat of categorySources) {
      if (!cat || typeof cat !== "object") continue;
      if (Array.isArray(cat.categories)) {
        const nested = normalizeMenuPayload({ categories: cat.categories }, origin);
        items.push(...nested);
        continue;
      }
      const catName = String(cat.name || cat.title || cat.category || "Menu").trim();
      const subItems = cat.items || cat.products || cat.menuItems || [];
      if (!Array.isArray(subItems)) continue;
      for (const entry of subItems) {
        if (!entry || typeof entry !== "object") continue;
        const name = String(entry.name || entry.title || entry.itemName || "").trim();
        const price = normalizePrice(entry.price ?? entry.amount ?? entry.cost, entry.currencySymbol || "₹");
        if (!name || !price) continue;
        const rawImage = entry.imageUrl || entry.image_url || entry.image || entry.photoUrl || entry.photo || "";
        items.push({
          id: String(entry.id ?? entry._id ?? `${catName}_${name}`)
            .trim()
            .toLowerCase()
            .replace(/[^a-z0-9_-]+/g, "_"),
          name,
          category: String(entry.category || catName).trim(),
          description: String(entry.description || entry.desc || "").trim(),
          price,
          imageUrl: sanitizeImageUrl(rawImage, origin),
          isAvailable: Boolean(entry.isAvailable ?? entry.available ?? true),
        });
      }
    }
  }

  return items;
}

function base64Url(input) {
  return Buffer.from(input)
    .toString("base64")
    .replace(/=/g, "")
    .replace(/\+/g, "-")
    .replace(/\//g, "_");
}

async function getGoogleServiceAccountToken(clientEmail, privateKeyPem, fetchImpl) {
  const now = Math.floor(Date.now() / 1000);
  const header = base64Url(JSON.stringify({ alg: "RS256", typ: "JWT" }));
  const claim = base64Url(
    JSON.stringify({
      iss: clientEmail,
      scope: "https://www.googleapis.com/auth/datastore.readonly",
      aud: "https://oauth2.googleapis.com/token",
      exp: now + 3600,
      iat: now,
    })
  );
  const signingInput = `${header}.${claim}`;
  const signer = crypto.createSign("RSA-SHA256");
  signer.update(signingInput);
  const signature = signer
    .sign(privateKeyPem.replace(/\\n/g, "\n"), "base64")
    .replace(/=/g, "")
    .replace(/\+/g, "-")
    .replace(/\//g, "_");

  const tokenResp = await fetchImpl("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion: `${signingInput}.${signature}`,
    }),
  });
  if (!tokenResp.ok) {
    throw new Error(`Google OAuth token exchange failed (${tokenResp.status})`);
  }
  const tokenJson = await tokenResp.json();
  return tokenJson.access_token;
}

function decodeFirestoreValue(val) {
  if (!val || typeof val !== "object") return undefined;
  if ("stringValue" in val) return val.stringValue;
  if ("integerValue" in val) return Number(val.integerValue);
  if ("doubleValue" in val) return Number(val.doubleValue);
  if ("booleanValue" in val) return Boolean(val.booleanValue);
  if ("nullValue" in val) return null;
  if ("mapValue" in val) {
    const out = {};
    for (const [k, v] of Object.entries(val.mapValue.fields || {})) {
      out[k] = decodeFirestoreValue(v);
    }
    return out;
  }
  if ("arrayValue" in val) {
    return (val.arrayValue.values || []).map(decodeFirestoreValue);
  }
  return undefined;
}

async function fetchFromFirestore(env, fetchImpl, origin) {
  const projectId = env.FIREBASE_PROJECT_ID;
  const clientEmail = env.FIREBASE_CLIENT_EMAIL;
  const privateKey = env.FIREBASE_PRIVATE_KEY;
  const collection = (env.FIREBASE_MENU_COLLECTION || "menu").replace(/[^a-zA-Z0-9_-]/g, "");

  const accessToken = await getGoogleServiceAccountToken(clientEmail, privateKey, fetchImpl);
  const url = `https://firestore.googleapis.com/v1/projects/${encodeURIComponent(projectId)}/databases/(default)/documents/${encodeURIComponent(collection)}?pageSize=200`;

  const timeoutSignal = typeof AbortSignal !== "undefined" && AbortSignal.timeout ? AbortSignal.timeout(10_000) : undefined;
  const resp = await fetchImpl(url, {
    method: "GET",
    headers: {
      Authorization: `Bearer ${accessToken}`,
      Accept: "application/json",
    },
    ...(timeoutSignal ? { signal: timeoutSignal } : {}),
  });
  if (!resp.ok) {
    throw new Error(`Firestore read failed with HTTP ${resp.status}`);
  }
  const data = await resp.json();
  const docs = (data.documents || []).map((doc) => {
    const mapped = { id: doc.name?.split("/").pop() || "" };
    for (const [k, v] of Object.entries(doc.fields || {})) {
      mapped[k] = decodeFirestoreValue(v);
    }
    return mapped;
  });

  return {
    source: "firestore",
    items: normalizeMenuPayload(docs, origin),
  };
}

async function fetchFromSupabase(env, fetchImpl, origin) {
  const baseUrl = validatePublicHttpsUrl(env.SUPABASE_URL);
  if (!baseUrl) {
    throw new Error("Invalid SUPABASE_URL: must be a public HTTPS URL.");
  }
  const table = (env.SUPABASE_MENU_TABLE || "menu_items").replace(/[^a-zA-Z0-9_]/g, "");
  const endpoint = `${baseUrl.replace(/\/+$/, "")}/rest/v1/${table}?select=*`;
  const timeoutSignal = typeof AbortSignal !== "undefined" && AbortSignal.timeout ? AbortSignal.timeout(10_000) : undefined;

  const resp = await fetchImpl(endpoint, {
    method: "GET",
    headers: {
      apikey: env.SUPABASE_SERVICE_ROLE_KEY,
      Authorization: `Bearer ${env.SUPABASE_SERVICE_ROLE_KEY}`,
      Accept: "application/json",
    },
    ...(timeoutSignal ? { signal: timeoutSignal } : {}),
  });
  if (!resp.ok) {
    throw new Error(`Supabase read failed with HTTP ${resp.status}`);
  }
  const rows = await resp.json();
  return {
    source: "supabase",
    items: normalizeMenuPayload(rows, origin),
  };
}

async function fetchFromUpstreamAdminApi(env, fetchImpl, origin) {
  const upstreamUrl = validatePublicHttpsUrl(env.MAGICBREW_UPSTREAM_MENU_URL);
  if (!upstreamUrl) {
    throw new Error("Invalid MAGICBREW_UPSTREAM_MENU_URL: must be a public HTTPS URL.");
  }

  const headers = {
    Accept: "application/json",
  };
  if (env.MAGICBREW_ADMIN_ACCESS_KEY) {
    const headerName = (env.MAGICBREW_ADMIN_KEY_HEADER || "x-admin-key").trim();
    if (headerName.toLowerCase() === "authorization") {
      headers.Authorization = `Bearer ${env.MAGICBREW_ADMIN_ACCESS_KEY}`;
    } else {
      headers[headerName] = env.MAGICBREW_ADMIN_ACCESS_KEY;
    }
  }

  const timeoutSignal = typeof AbortSignal !== "undefined" && AbortSignal.timeout ? AbortSignal.timeout(10_000) : undefined;
  const resp = await fetchImpl(upstreamUrl, {
    method: "GET",
    headers,
    ...(timeoutSignal ? { signal: timeoutSignal } : {}),
  });
  if (!resp.ok) {
    throw new Error(`Upstream admin endpoint returned HTTP ${resp.status}`);
  }
  const payload = await resp.json();
  return {
    source: "upstream_admin_api",
    items: normalizeMenuPayload(payload, origin || new URL(upstreamUrl).origin),
  };
}

export function getMissingBackendConfig(env) {
  const hasUpstream = Boolean(env.MAGICBREW_UPSTREAM_MENU_URL);
  const hasSupabase = Boolean(env.SUPABASE_URL && env.SUPABASE_SERVICE_ROLE_KEY);
  const hasFirestore = Boolean(
    env.FIREBASE_PROJECT_ID && env.FIREBASE_CLIENT_EMAIL && env.FIREBASE_PRIVATE_KEY
  );

  if (hasUpstream || hasSupabase || hasFirestore) {
    return [];
  }

  return [
    "Configure ONE backend source in Vercel Environment Variables:",
    "1) Upstream Admin API: MAGICBREW_UPSTREAM_MENU_URL + MAGICBREW_ADMIN_ACCESS_KEY",
    "2) Supabase: SUPABASE_URL + SUPABASE_SERVICE_ROLE_KEY (+ optional SUPABASE_MENU_TABLE)",
    "3) Firebase Firestore: FIREBASE_PROJECT_ID + FIREBASE_CLIENT_EMAIL + FIREBASE_PRIVATE_KEY (+ optional FIREBASE_MENU_COLLECTION)",
  ];
}

export async function handleMenuSyncRequest(req, res, options = {}) {
  const env = options.env || process.env;
  const fetchImpl = options.fetchImpl || globalThis.fetch;

  res.setHeader("Cache-Control", "s-maxage=60, stale-while-revalidate=300");
  res.setHeader("X-Content-Type-Options", "nosniff");

  if (req.method === "OPTIONS") {
    return res.status(204).end();
  }

  // Strictly read-only: never modify or delete existing admin panel data
  if (req.method !== "GET") {
    return res.status(405).json({
      error: "METHOD_NOT_ALLOWED",
      message: "This endpoint is strictly read-only and only supports GET requests.",
    });
  }

  // Optional App Check / read-only token check without exposing ADMIN_ACCESS_KEY
  if (env.SYNC_READ_TOKEN) {
    const authHeader = req.headers?.authorization || "";
    const provided = authHeader.startsWith("Bearer ") ? authHeader.slice(7).trim() : "";
    const expectedBuf = Buffer.from(env.SYNC_READ_TOKEN);
    const providedBuf = Buffer.from(provided);
    const valid =
      expectedBuf.length === providedBuf.length &&
      crypto.timingSafeEqual(expectedBuf, providedBuf);
    if (!valid) {
      return res.status(401).json({
        error: "UNAUTHORIZED",
        message: "Missing or invalid read token.",
      });
    }
  }

  const missingEnvVars = getMissingBackendConfig(env);
  if (missingEnvVars.length > 0) {
    return res.status(503).json({
      error: "MISSING_BACKEND_CONFIGURATION",
      message:
        "No backend menu database or upstream admin URL is configured yet. Set the required credentials in Vercel Environment Variables.",
      missingEnvVars,
    });
  }

  const origin =
    validatePublicHttpsUrl(env.MAGICBREW_PUBLIC_ORIGIN || "")?.replace(/\/+$/, "") ||
    "https://magicbrew.vercel.app";

  try {
    let result;
    if (env.MAGICBREW_UPSTREAM_MENU_URL) {
      result = await fetchFromUpstreamAdminApi(env, fetchImpl, origin);
    } else if (env.SUPABASE_URL && env.SUPABASE_SERVICE_ROLE_KEY) {
      result = await fetchFromSupabase(env, fetchImpl, origin);
    } else {
      result = await fetchFromFirestore(env, fetchImpl, origin);
    }

    return res.status(200).json({
      source: result.source,
      readOnly: true,
      syncedAt: new Date().toISOString(),
      count: result.items.length,
      items: result.items,
    });
  } catch (err) {
    return res.status(502).json({
      error: "MENU_SYNC_FAILED",
      message: err?.message || "Failed to read menu from backend database.",
    });
  }
}

export default async function handler(req, res) {
  return handleMenuSyncRequest(req, res);
}
