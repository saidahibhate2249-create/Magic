import test from "node:test";
import assert from "node:assert/strict";
import {
  handleMenuSyncRequest,
  normalizeMenuPayload,
  validatePublicHttpsUrl,
} from "../api/menu.js";

function createMockRes() {
  const res = {
    statusCode: 200,
    headers: {},
    body: null,
    setHeader(k, v) {
      this.headers[k] = v;
    },
    status(code) {
      this.statusCode = code;
      return this;
    },
    json(payload) {
      this.body = payload;
      return this;
    },
    end() {
      return this;
    },
  };
  return res;
}

test("rejects non-GET requests to keep admin data strictly read-only", async () => {
  for (const method of ["POST", "PUT", "PATCH", "DELETE"]) {
    const res = createMockRes();
    await handleMenuSyncRequest({ method, headers: {} }, res, { env: {} });
    assert.equal(res.statusCode, 405);
    assert.equal(res.body.error, "METHOD_NOT_ALLOWED");
  }
});

test("returns 503 with missing env vars instead of fake/sample menu data", async () => {
  const res = createMockRes();
  await handleMenuSyncRequest({ method: "GET", headers: {} }, res, { env: {} });
  assert.equal(res.statusCode, 503);
  assert.equal(res.body.error, "MISSING_BACKEND_CONFIGURATION");
  assert.ok(Array.isArray(res.body.missingEnvVars) && res.body.missingEnvVars.length > 0);
  assert.equal(res.body.items, undefined);
});

test("blocks insecure HTTP and SSRF URLs", () => {
  assert.equal(validatePublicHttpsUrl("http://magicbrew.vercel.app/api"), null);
  assert.equal(validatePublicHttpsUrl("https://localhost:3000/menu"), null);
  assert.equal(validatePublicHttpsUrl("https://[::1]/menu"), null);
  assert.equal(validatePublicHttpsUrl("https://[fe80::1]/menu"), null);
  assert.equal(validatePublicHttpsUrl("https://169.254.169.254/latest"), null);
  assert.equal(
    validatePublicHttpsUrl("https://magicbrew.vercel.app/api/internal-menu"),
    "https://magicbrew.vercel.app/api/internal-menu"
  );
});

test("fetches real items from upstream admin API with server-side key without leaking key", async () => {
  let capturedHeaders = null;
  const mockFetch = async (_url, opts) => {
    capturedHeaders = opts.headers;
    return {
      ok: true,
      status: 200,
      async json() {
        return {
          items: [
            {
              id: "mb-1",
              name: "Signature Brew",
              category: "Espresso",
              description: "Dark roast pour",
              price: 175,
              imageUrl: "/images/sig.jpg",
              isAvailable: true,
            },
          ],
        };
      },
    };
  };

  const res = createMockRes();
  await handleMenuSyncRequest(
    { method: "GET", headers: {} },
    res,
    {
      env: {
        MAGICBREW_UPSTREAM_MENU_URL: "https://internal.magicbrew.example/menu",
        MAGICBREW_ADMIN_ACCESS_KEY: "super_secret_admin_key",
        MAGICBREW_PUBLIC_ORIGIN: "https://magicbrew.vercel.app",
      },
      fetchImpl: mockFetch,
    }
  );

  assert.equal(res.statusCode, 200);
  assert.equal(capturedHeaders["x-admin-key"], "super_secret_admin_key");
  assert.equal(res.body.readOnly, true);
  assert.equal(res.body.count, 1);
  assert.deepEqual(res.body.items[0], {
    id: "mb-1",
    name: "Signature Brew",
    category: "Espresso",
    description: "Dark roast pour",
    price: "₹175",
    imageUrl: "https://magicbrew.vercel.app/images/sig.jpg",
    isAvailable: true,
  });
  assert.equal(JSON.stringify(res.body).includes("super_secret_admin_key"), false);
});

test("normalizes category-grouped menu payloads cleanly", () => {
  const items = normalizeMenuPayload(
    {
      categories: [
        {
          name: "Cold Brews",
          items: [{ id: "c1", name: "Vanilla Brew", price: "₹190", image: "/img/vb.png" }],
        },
      ],
    },
    "https://magicbrew.vercel.app"
  );
  assert.equal(items.length, 1);
  assert.equal(items[0].category, "Cold Brews");
  assert.equal(items[0].imageUrl, "https://magicbrew.vercel.app/img/vb.png");
});

test("resolves categoryId via top-level categories lookup array", () => {
  const items = normalizeMenuPayload(
    {
      settings: { currency: "₹" },
      categories: [{ id: "c-rolls", name: "Rolls", order: 7 }],
      items: [
        {
          id: "roll-paneer",
          categoryId: "c-rolls",
          name: "Paneer Roll",
          price: 150,
          image: "/img/menu/roll-paneer.webp",
          available: true,
        },
      ],
    },
    "https://magicbrew.vercel.app"
  );
  assert.equal(items.length, 1);
  assert.equal(items[0].category, "Rolls");
  assert.equal(items[0].price, "₹150");
  assert.equal(items[0].imageUrl, "https://magicbrew.vercel.app/img/menu/roll-paneer.webp");
});
