const CORS_HEADERS: Record<string, string> = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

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

    const authorization = request.headers.get("Authorization");
    if (!authorization || !authorization.toLowerCase().startsWith("bearer ")) {
      return jsonResponse({ error: "not_authenticated" }, 401);
    }

    const userResponse = await fetch(`${supabaseUrl}/auth/v1/user`, {
      headers: {
        apikey: anonKey,
        Authorization: authorization,
      },
    });
    if (!userResponse.ok) {
      return jsonResponse({ error: "not_authenticated" }, 401);
    }
    const user = await userResponse.json();
    const userId = typeof user?.id === "string" ? user.id : null;
    if (!userId) {
      return jsonResponse({ error: "not_authenticated" }, 401);
    }

    const deleteResponse = await fetch(
      `${supabaseUrl}/auth/v1/admin/users/${userId}`,
      {
        method: "DELETE",
        headers: {
          apikey: serviceKey,
          Authorization: `Bearer ${serviceKey}`,
        },
      },
    );
    if (!deleteResponse.ok) {
      console.error(
        "delete-account failed",
        deleteResponse.status,
        await deleteResponse.text(),
      );
      return jsonResponse({ error: "delete_failed" }, 500);
    }

    return jsonResponse({ deleted: true });
  } catch (error) {
    console.error("delete-account error", error);
    return jsonResponse({ error: "internal_error" }, 500);
  }
});
