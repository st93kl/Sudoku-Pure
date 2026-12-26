const GITHUB_RELEASES_URL = "https://api.github.com/repos/st93kl/Sudoku-Pure/releases?per_page=30";
const KV_LATEST_KEY = "latest_release";
const KV_HISTORY_KEY = "daily_history";
const JWKS_CACHE_TTL_MS = 5 * 60 * 1000;

let jwksCache = { keys: null, fetchedAt: 0, url: "" };

function base64UrlDecode(str) {
  const padded = str.replace(/-/g, "+").replace(/_/g, "/") + "=".repeat((4 - (str.length % 4)) % 4);
  const binary = atob(padded);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes;
}

async function getAccessPublicKeys(certsUrl, forceRefresh = false) {
  const now = Date.now();
  if (
    !forceRefresh &&
    jwksCache.keys &&
    jwksCache.url === certsUrl &&
    now - jwksCache.fetchedAt < JWKS_CACHE_TTL_MS
  ) {
    return jwksCache.keys;
  }

  const res = await fetch(certsUrl, {
    headers: { Accept: "application/json" }
  });
  if (!res.ok) {
    throw new Error(`Failed to fetch Access certs: ${res.status}`);
  }
  const data = await res.json();
  const keys = Array.isArray(data?.keys) ? data.keys : [];
  jwksCache = { keys, fetchedAt: now, url: certsUrl };
  return keys;
}

async function verifyAccessJwt(request, env) {
  const teamDomain = (env.TEAM_DOMAIN || "").replace(/\/+$/, "");
  const policyAud = env.POLICY_AUD || "";

  if (!teamDomain || !policyAud) {
    return { ok: false, status: 500, reason: "Access configuration missing (TEAM_DOMAIN / POLICY_AUD)" };
  }

  const token = request.headers.get("Cf-Access-Jwt-Assertion");
  if (!token) {
    return { ok: false, status: 403, reason: "Forbidden: missing Cloudflare Access token" };
  }

  const parts = token.split(".");
  if (parts.length !== 3) {
    return { ok: false, status: 403, reason: "Forbidden: malformed token" };
  }

  const [encodedHeader, encodedPayload, encodedSignature] = parts;
  let header;
  let payload;
  try {
    const decoder = new TextDecoder();
    header = JSON.parse(decoder.decode(base64UrlDecode(encodedHeader)));
    payload = JSON.parse(decoder.decode(base64UrlDecode(encodedPayload)));
  } catch {
    return { ok: false, status: 403, reason: "Forbidden: invalid token encoding" };
  }

  if (header.alg !== "RS256" || !header.kid) {
    return { ok: false, status: 403, reason: "Forbidden: unsupported token algorithm" };
  }

  const nowSec = Math.floor(Date.now() / 1000);
  if (typeof payload.exp !== "number" || payload.exp <= nowSec) {
    return { ok: false, status: 403, reason: "Forbidden: token expired" };
  }
  if (payload.nbf !== undefined && (typeof payload.nbf !== "number" || payload.nbf > nowSec)) {
    return { ok: false, status: 403, reason: "Forbidden: token not yet valid" };
  }
  if (payload.iss !== teamDomain) {
    return { ok: false, status: 403, reason: "Forbidden: invalid token issuer" };
  }
  const audValid = Array.isArray(payload.aud)
    ? payload.aud.includes(policyAud)
    : payload.aud === policyAud;
  if (!audValid) {
    return { ok: false, status: 403, reason: "Forbidden: invalid token audience" };
  }

  const certsUrl = `${teamDomain}/cdn-cgi/access/certs`;
  let keys = await getAccessPublicKeys(certsUrl, false);
  let jwk = keys.find((k) => k.kid === header.kid);
  if (!jwk) {
    keys = await getAccessPublicKeys(certsUrl, true);
    jwk = keys.find((k) => k.kid === header.kid);
  }
  if (!jwk) {
    return { ok: false, status: 403, reason: "Forbidden: signing key not found" };
  }

  const cryptoKey = await crypto.subtle.importKey(
    "jwk",
    jwk,
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["verify"]
  );
  const dataBytes = new TextEncoder().encode(`${encodedHeader}.${encodedPayload}`);
  const sigBytes = base64UrlDecode(encodedSignature);
  const validSig = await crypto.subtle.verify("RSASSA-PKCS1-v1_5", cryptoKey, sigBytes, dataBytes);

  if (!validSig) {
    return { ok: false, status: 403, reason: "Forbidden: invalid token signature" };
  }

  return { ok: true, identity: payload.email || payload.sub || "authenticated" };
}

async function syncReleases(env) {
  const headers = {
    "User-Agent": "sudoku-pure-installs-worker",
    "Accept": "application/vnd.github+json"
  };
  if (env.GITHUB_TOKEN) {
    headers["Authorization"] = `Bearer ${env.GITHUB_TOKEN}`;
  }

  const res = await fetch(GITHUB_RELEASES_URL, { headers });
  if (!res.ok) {
    let detail = "";
    try {
      const errBody = await res.json();
      if (errBody?.message) detail = ` (${errBody.message})`;
    } catch {
      // ignore non-JSON error bodies
    }
    throw new Error(`GitHub API error: ${res.status}${detail}`);
  }
  const rawReleases = await res.json();
  const releases = (rawReleases || [])
    .filter((r) => !r.draft)
    .map((r) => {
      const apks = (r.assets || []).filter(
        (a) => typeof a.name === "string" && a.name.endsWith(".apk")
      );
      const downloads = apks.reduce((sum, a) => sum + (a.download_count || 0), 0);
      return {
        tag: r.tag_name || "unknown",
        assetName: apks.map((a) => a.name).join(", ") || "none",
        downloads,
        publishedAt: r.published_at || null
      };
    });

  const latest = releases[0] || { tag: "none", assetName: "none", downloads: 0, publishedAt: null };
  const totalDownloads = releases.reduce((sum, r) => sum + r.downloads, 0);
  const nowIso = new Date().toISOString();
  const today = nowIso.slice(0, 10);

  const snapshot = {
    ...latest,
    totalDownloads,
    releaseCount: releases.length,
    releases,
    updatedAt: nowIso
  };

  let history = (await env.INSTALLS.get(KV_HISTORY_KEY, "json")) || [];
  const entry = {
    date: today,
    latestTag: latest.tag,
    latestDownloads: latest.downloads,
    totalDownloads
  };
  const existingIdx = history.findIndex((h) => h.date === today);
  if (existingIdx >= 0) {
    history[existingIdx] = entry;
  } else {
    history.push(entry);
  }
  history = history.slice(-90);

  await Promise.all([
    env.INSTALLS.put(KV_LATEST_KEY, JSON.stringify(snapshot)),
    env.INSTALLS.put(KV_HISTORY_KEY, JSON.stringify(history))
  ]);

  return { snapshot, history };
}

function buildBarChartSvg(releases) {
  const items = [...releases].slice(0, 10).reverse();
  if (items.length === 0) return "<p class='muted'>No release data yet.</p>";
  const w = 560;
  const h = 190;
  const padL = 28;
  const padR = 16;
  const padT = 22;
  const padB = 34;
  const chartW = w - padL - padR;
  const chartH = h - padT - padB;
  const maxVal = Math.max(1, ...items.map((r) => r.downloads));
  const step = chartW / items.length;
  const barW = Math.min(34, step * 0.58);

  const bars = items
    .map((r, i) => {
      const barH = Math.max(4, (r.downloads / maxVal) * chartH);
      const x = padL + i * step + (step - barW) / 2;
      const y = padT + chartH - barH;
      const isLatest = i === items.length - 1;
      const fill = isLatest ? "#38bdf8" : "#60a5fa";
      return `
        <rect x="${x.toFixed(1)}" y="${y.toFixed(1)}" width="${barW.toFixed(1)}" height="${barH.toFixed(1)}" rx="5" fill="${fill}" opacity="${isLatest ? 1 : 0.72}" />
        <text x="${(x + barW / 2).toFixed(1)}" y="${(y - 6).toFixed(1)}" text-anchor="middle" fill="#cbd5e1" font-size="11" font-weight="600">${r.downloads}</text>
        <text x="${(x + barW / 2).toFixed(1)}" y="${(h - 12).toFixed(1)}" text-anchor="middle" fill="#94a3b8" font-size="11">${r.tag}</text>
      `;
    })
    .join("");

  return `
    <svg viewBox="0 0 ${w} ${h}" class="chart-svg" role="img" aria-label="Downloads by Release">
      <line x1="${padL}" y1="${padT + chartH}" x2="${w - padR}" y2="${padT + chartH}" stroke="#334155" stroke-width="1" />
      ${bars}
    </svg>
  `;
}

function buildTrendChartSvg(history) {
  const items = history.slice(-30);
  if (items.length === 0) return "<p class='muted'>No daily history recorded yet.</p>";
  const w = 560;
  const h = 170;
  const padL = 36;
  const padR = 18;
  const padT = 20;
  const padB = 30;
  const chartW = w - padL - padR;
  const chartH = h - padT - padB;
  const maxVal = Math.max(1, ...items.map((d) => d.totalDownloads));

  const points = items.map((d, i) => {
    const x = items.length === 1 ? padL + chartW / 2 : padL + (i / (items.length - 1)) * chartW;
    const y = padT + chartH - (d.totalDownloads / maxVal) * chartH;
    return { x, y, ...d };
  });

  const linePath = points.map((p, i) => `${i === 0 ? "M" : "L"} ${p.x.toFixed(1)} ${p.y.toFixed(1)}`).join(" ");
  const areaPath = points.length > 1
    ? `${linePath} L ${points[points.length - 1].x.toFixed(1)} ${(padT + chartH).toFixed(1)} L ${points[0].x.toFixed(1)} ${(padT + chartH).toFixed(1)} Z`
    : "";

  const dots = points
    .map((p) => `
      <circle cx="${p.x.toFixed(1)}" cy="${p.y.toFixed(1)}" r="4" fill="#38bdf8" stroke="#0f172a" stroke-width="1.5" />
      <text x="${p.x.toFixed(1)}" y="${(p.y - 9).toFixed(1)}" text-anchor="middle" fill="#cbd5e1" font-size="10">${p.totalDownloads}</text>
    `)
    .join("");

  const firstLabel = items[0].date.slice(5);
  const lastLabel = items[items.length - 1].date.slice(5);

  return `
    <svg viewBox="0 0 ${w} ${h}" class="chart-svg" role="img" aria-label="Daily Total Downloads">
      <defs>
        <linearGradient id="trendGrad" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stop-color="#38bdf8" stop-opacity="0.35" />
          <stop offset="100%" stop-color="#38bdf8" stop-opacity="0.02" />
        </linearGradient>
      </defs>
      <line x1="${padL}" y1="${padT + chartH}" x2="${w - padR}" y2="${padT + chartH}" stroke="#334155" stroke-width="1" />
      ${areaPath ? `<path d="${areaPath}" fill="url(#trendGrad)" />` : ""}
      ${points.length > 1 ? `<path d="${linePath}" fill="none" stroke="#38bdf8" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" />` : ""}
      ${dots}
      <text x="${padL}" y="${h - 10}" fill="#94a3b8" font-size="11">${firstLabel}</text>
      ${items.length > 1 ? `<text x="${w - padR}" y="${h - 10}" text-anchor="end" fill="#94a3b8" font-size="11">${lastLabel}</text>` : ""}
    </svg>
  `;
}

function escapeHtml(str) {
  return String(str)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

function renderDashboard(snapshot, history, refreshError = "") {
  const bannerHtml = refreshError
    ? `<div class="banner">Refresh failed: ${escapeHtml(refreshError)}. Showing cached data.</div>`
    : "";
  const rowsHtml = (snapshot.releases || [])
    .map((r, i) => `
      <tr>
        <td><span class="tag ${i === 0 ? "tag-latest" : ""}">${r.tag}</span></td>
        <td class="muted">${r.publishedAt ? r.publishedAt.slice(0, 10) : "—"}</td>
        <td class="muted">${r.assetName}</td>
        <td class="num">${r.downloads}</td>
      </tr>
    `)
    .join("");

  const html = `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>Sudoku Pure · Release Dashboard</title>
  <style>
    * { box-sizing: border-box; }
    body { font-family: system-ui, -apple-system, sans-serif; background: #0b1120; color: #f1f5f9; margin: 0; padding: 28px 16px 48px; }
    .wrap { max-width: 880px; margin: 0 auto; display: flex; flex-direction: column; gap: 18px; }
    .header { display: flex; flex-wrap: wrap; justify-content: space-between; align-items: center; gap: 12px; }
    h1 { margin: 0; font-size: 24px; letter-spacing: -0.02em; }
    .sub { color: #94a3b8; font-size: 13px; margin-top: 2px; }
    .btn { padding: 10px 16px; border: 0; border-radius: 10px; background: #38bdf8; color: #0f172a; font-weight: 700; font-size: 13px; cursor: pointer; }
    .btn:hover { opacity: 0.9; }
    .kpis { display: grid; grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); gap: 12px; }
    .card { background: #131c31; border: 1px solid #24324d; border-radius: 14px; padding: 16px; }
    .kpi-label { color: #94a3b8; font-size: 12px; margin-bottom: 6px; }
    .kpi-val { font-size: 26px; font-weight: 700; color: #60a5fa; font-variant-numeric: tabular-nums; }
    .kpi-val.accent { color: #38bdf8; }
    .grid-2 { display: grid; grid-template-columns: 1fr; gap: 14px; }
    @media (min-width: 720px) { .grid-2 { grid-template-columns: 1fr 1fr; } }
    h2 { margin: 0 0 10px; font-size: 15px; color: #e2e8f0; }
    .chart-svg { width: 100%; height: auto; display: block; }
    table { width: 100%; border-collapse: collapse; font-size: 13px; }
    th, td { text-align: left; padding: 10px 8px; border-top: 1px solid #24324d; }
    th { border-top: 0; color: #94a3b8; font-weight: 600; font-size: 12px; }
    .num { text-align: right; font-weight: 700; font-variant-numeric: tabular-nums; color: #60a5fa; }
    .muted { color: #94a3b8; }
    .tag { display: inline-block; padding: 2px 8px; border-radius: 999px; background: #1e293b; color: #cbd5e1; font-weight: 600; font-size: 12px; }
    .tag-latest { background: rgba(56, 189, 248, 0.18); color: #38bdf8; }
    .banner { background: rgba(245, 158, 11, 0.14); border: 1px solid rgba(245, 158, 11, 0.45); color: #fcd34d; border-radius: 10px; padding: 10px 14px; font-size: 13px; }
  </style>
</head>
<body>
  <div class="wrap">
    ${bannerHtml}
    <div class="header">
      <div>
        <h1>Sudoku Pure · Release Stats</h1>
        <div class="sub">Updated ${snapshot.updatedAt} · Daily cron at 00:00 UTC</div>
      </div>
      <form method="POST" action="/refresh">
        <button class="btn" type="submit">Refresh Now</button>
      </form>
    </div>

    <div class="kpis">
      <div class="card">
        <div class="kpi-label">Latest Version</div>
        <div class="kpi-val accent">${snapshot.tag}</div>
      </div>
      <div class="card">
        <div class="kpi-label">Latest Release Downloads</div>
        <div class="kpi-val">${snapshot.downloads}</div>
      </div>
      <div class="card">
        <div class="kpi-label">Total All-Time Downloads</div>
        <div class="kpi-val">${snapshot.totalDownloads}</div>
      </div>
      <div class="card">
        <div class="kpi-label">Published Releases</div>
        <div class="kpi-val">${snapshot.releaseCount}</div>
      </div>
    </div>

    <div class="grid-2">
      <div class="card">
        <h2>Downloads by Release</h2>
        ${buildBarChartSvg(snapshot.releases || [])}
      </div>
      <div class="card">
        <h2>Daily Total Downloads</h2>
        ${buildTrendChartSvg(history)}
      </div>
    </div>

    <div class="card">
      <h2>Release Breakdown</h2>
      <table>
        <thead>
          <tr>
            <th>Version</th>
            <th>Published</th>
            <th>APK Asset</th>
            <th style="text-align:right">Downloads</th>
          </tr>
        </thead>
        <tbody>${rowsHtml}</tbody>
      </table>
    </div>
  </div>
</body>
</html>`;
  return new Response(html, {
    headers: { "Content-Type": "text/html; charset=utf-8" }
  });
}

export default {
  async scheduled(event, env, ctx) {
    ctx.waitUntil(syncReleases(env));
  },

  async fetch(request, env) {
    try {
      const auth = await verifyAccessJwt(request, env);
      if (!auth.ok) {
        return new Response(auth.reason, { status: auth.status });
      }

      const url = new URL(request.url);

      if (request.method === "POST" && url.pathname === "/refresh") {
        try {
          await syncReleases(env);
          return Response.redirect(`${url.origin}/`, 303);
        } catch (err) {
          const msg = encodeURIComponent(err?.message || String(err));
          return Response.redirect(`${url.origin}/?refresh_error=${msg}`, 303);
        }
      }

      let snapshot = await env.INSTALLS.get(KV_LATEST_KEY, "json");
      let history = (await env.INSTALLS.get(KV_HISTORY_KEY, "json")) || [];

      if (!snapshot || !Array.isArray(snapshot.releases) || history.length === 0 || url.searchParams.get("refresh") === "1") {
        const synced = await syncReleases(env);
        snapshot = synced.snapshot;
        history = synced.history;
      }

      if (url.pathname === "/stats") {
        return Response.json({ ...snapshot, history });
      }

      if (request.method === "GET" && url.pathname === "/") {
        return renderDashboard(snapshot, history, url.searchParams.get("refresh_error") || "");
      }

      return new Response("Not Found", { status: 404 });
    } catch (err) {
      return Response.json({ error: err?.message || String(err) }, { status: 500 });
    }
  }
};
