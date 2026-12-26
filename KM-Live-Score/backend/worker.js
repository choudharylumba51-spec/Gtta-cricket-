const cors = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, POST, PUT, OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type, X-Controller-Token",
  "Cache-Control": "no-store"
};

function reply(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: { ...cors, "Content-Type": "application/json; charset=utf-8" }
  });
}

async function ensureTable(db) {
  await db.prepare(
    "CREATE TABLE IF NOT EXISTS match_rooms (room_code TEXT PRIMARY KEY, controller_token TEXT NOT NULL, state_json TEXT NOT NULL, updated_at TEXT NOT NULL)"
  ).run();
}

function makeCode() {
  const bytes = new Uint32Array(1);
  crypto.getRandomValues(bytes);
  return String(100000 + (bytes[0] % 900000));
}

function validState(state) {
  return state !== null && typeof state === "object" && !Array.isArray(state);
}

export default {
  async fetch(request, env) {
    if (request.method === "OPTIONS") return new Response(null, { status: 204, headers: cors });

    const url = new URL(request.url);
    const parts = url.pathname.split("/").filter(Boolean);

    if (url.pathname === "/health" && request.method === "GET") {
      return reply({ ok: true, service: "km-cricket-sync" });
    }

    if (parts[0] !== "api" || parts[1] !== "rooms") return reply({ error: "Not found" }, 404);

    try {
      await ensureTable(env.DB);

      if (request.method === "POST" && parts.length === 2) {
        const body = await request.json().catch(() => null);
        const initial = body && validState(body.state) ? body.state : {};
        const token = crypto.randomUUID() + crypto.randomUUID();

        for (let attempt = 0; attempt < 8; attempt++) {
          const code = makeCode();
          try {
            await env.DB.prepare(
              "INSERT INTO match_rooms (room_code, controller_token, state_json, updated_at) VALUES (?, ?, ?, ?)"
            ).bind(code, token, JSON.stringify(initial), new Date().toISOString()).run();
            return reply({ code, token, state: initial });
          } catch (error) {
            if (attempt === 7) throw error;
          }
        }
      }

      if (parts.length !== 3 || !/^\d{6}$/.test(parts[2])) return reply({ error: "Invalid room code" }, 400);
      const code = parts[2];

      if (request.method === "GET") {
        const row = await env.DB.prepare(
          "SELECT state_json, updated_at FROM match_rooms WHERE room_code = ?"
        ).bind(code).first();
        if (!row) return reply({ error: "Room not found" }, 404);
        return reply({ state: JSON.parse(row.state_json), updatedAt: row.updated_at });
      }

      if (request.method === "PUT") {
        const token = request.headers.get("X-Controller-Token") || "";
        const body = await request.json().catch(() => null);
        if (!body || !validState(body.state)) return reply({ error: "Invalid state" }, 400);
        if (JSON.stringify(body.state).length > 50000) return reply({ error: "State too large" }, 413);

        const result = await env.DB.prepare(
          "UPDATE match_rooms SET state_json = ?, updated_at = ? WHERE room_code = ? AND controller_token = ?"
        ).bind(JSON.stringify(body.state), new Date().toISOString(), code, token).run();

        if (!result.meta || result.meta.changes !== 1) return reply({ error: "Invalid controller token" }, 403);
        return reply({ ok: true, updatedAt: new Date().toISOString() });
      }

      return reply({ error: "Method not allowed" }, 405);
    } catch (error) {
      return reply({ error: "Server error" }, 500);
    }
  }
};