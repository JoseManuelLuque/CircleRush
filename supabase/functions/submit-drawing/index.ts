import { analyzeDrawing, type DrawingPoint } from "./analyzer.ts";

const CORS_HEADERS: Record<string, string> = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

const MAX_BODY_BYTES = 300_000;
const MAX_POINTS = 10_000;

function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "Content-Type": "application/json",
      ...CORS_HEADERS,
    },
  });
}

function getEnv(...names: string[]): string {
  for (const name of names) {
    const value = Deno.env.get(name);
    if (value) return value;
  }
  throw new Error(`Missing environment variable: ${names.join(" / ")}`);
}

async function getAuthenticatedUserId(
  request: Request,
  supabaseUrl: string,
  anonKey: string,
): Promise<string | null> {
  const authorization = request.headers.get("Authorization");
  if (!authorization || !authorization.toLowerCase().startsWith("bearer ")) {
    return null;
  }

  const response = await fetch(`${supabaseUrl}/auth/v1/user`, {
    headers: {
      apikey: anonKey,
      Authorization: authorization,
    },
  });
  if (!response.ok) return null;

  const user = await response.json();
  return typeof user?.id === "string" ? user.id : null;
}

Deno.serve(async (request: Request): Promise<Response> => {
  if (request.method === "OPTIONS") {
    return new Response("ok", { headers: CORS_HEADERS });
  }
  if (request.method !== "POST") {
    return jsonResponse({ error: "method_not_allowed" }, 405);
  }

  try {
    const supabaseUrl = getEnv("SUPABASE_URL");
    const anonKey = getEnv("SUPABASE_ANON_KEY", "SUPABASE_PUBLISHABLE_KEY");
    const serviceKey = getEnv(
      "SUPABASE_SERVICE_ROLE_KEY",
      "SUPABASE_SECRET_KEY",
    );

    const userId = await getAuthenticatedUserId(request, supabaseUrl, anonKey);
    if (userId === null) {
      return jsonResponse({ error: "not_authenticated" }, 401);
    }

    const rawBody = await request.text();
    if (rawBody.length > MAX_BODY_BYTES) {
      return jsonResponse({ error: "payload_too_large" }, 413);
    }

    let body: { points?: unknown; client_id?: unknown; mode?: unknown };
    try {
      body = JSON.parse(rawBody);
    } catch {
      return jsonResponse({ error: "invalid_json" }, 400);
    }

    const clientId = typeof body.client_id === "string" &&
        /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(
          body.client_id,
        )
      ? body.client_id
      : crypto.randomUUID();
    const mode = typeof body.mode === "string" &&
        ["normal", "no_guide", "speed"].includes(body.mode)
      ? body.mode
      : "normal";

    if (!Array.isArray(body.points)) {
      return jsonResponse({ valid: false, error: "INVALID_POINTS", score: 0 });
    }
    if (body.points.length > MAX_POINTS) {
      return jsonResponse({ valid: false, error: "TOO_MANY_POINTS", score: 0 });
    }

    const points: DrawingPoint[] = body.points.map((point: unknown) => {
      if (
        typeof point !== "object" || point === null ||
        typeof (point as { x?: unknown }).x !== "number" ||
        typeof (point as { y?: unknown }).y !== "number"
      ) {
        return { x: Number.NaN, y: Number.NaN };
      }
      return {
        x: (point as { x: number }).x,
        y: (point as { y: number }).y,
      };
    });

    const analysis = analyzeDrawing(points);
    if (!analysis.isValid) {
      return jsonResponse({
        valid: false,
        score: 0,
        error: analysis.error,
      });
    }

    const score = Math.round(analysis.score * 100.0) / 100.0;
    const recordResponse = await fetch(
      `${supabaseUrl}/rest/v1/rpc/record_validated_score`,
      {
        method: "POST",
        headers: {
          apikey: serviceKey,
          Authorization: `Bearer ${serviceKey}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          p_user_id: userId,
          p_score: score,
          p_client_id: clientId,
          p_mode: mode,
        }),
      },
    );

    if (!recordResponse.ok) {
      const errorText = await recordResponse.text();
      console.error("record_validated_score failed", recordResponse.status, errorText);
      return jsonResponse({ error: "score_save_failed" }, 500);
    }

    const recordRaw = await recordResponse.json();
    const record = Array.isArray(recordRaw) ? recordRaw[0] : recordRaw;

    return jsonResponse({
      valid: true,
      score,
      error: null,
      best_score: Number(record?.best_score ?? score),
      games_played: Number(record?.games_played ?? 0),
      is_new_best: Boolean(record?.is_new_best),
      global_rank: record?.global_rank == null ? null : Number(record.global_rank),
      metrics: analysis.metrics,
    });
  } catch (error) {
    console.error("submit-drawing error", error);
    return jsonResponse({ error: "internal_error" }, 500);
  }
});
