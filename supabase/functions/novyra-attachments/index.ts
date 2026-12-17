import { createClient } from "npm:@supabase/supabase-js@2";
import { createRemoteJWKSet, jwtVerify } from "npm:jose@5.9.6";

const PROJECT_ID = Deno.env.get("FIREBASE_PROJECT_ID") ?? "novyra-48510";
const BUCKET = "novyra-attachments";
const SUPABASE_URL = Deno.env.get("SUPABASE_URL");
const SERVICE_ROLE_KEY = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");

const firebaseKeys = createRemoteJWKSet(
  new URL("https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com"),
);

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

function reply(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}

async function verifyFirebaseUser(token: string) {
  const { payload } = await jwtVerify(token, firebaseKeys, {
    issuer: `https://securetoken.google.com/${PROJECT_ID}`,
    audience: PROJECT_ID,
  });
  if (typeof payload.sub !== "string" || payload.sub.length === 0) {
    throw new Error("Firebase token has no user ID.");
  }
  return payload.sub;
}

async function assertChatMember(token: string, collection: "chats" | "groups", chatId: string) {
  const url =
    `https://firestore.googleapis.com/v1/projects/${PROJECT_ID}/databases/(default)/documents/${collection}/${encodeURIComponent(chatId)}`;
  const response = await fetch(url, {
    headers: { Authorization: `Bearer ${token}` },
  });
  if (!response.ok) {
    // Firestore Security Rules reject this request when the caller is not a member.
    throw new Error("Нет доступа к этому чату или группе.");
  }
}

function safeFileName(value: unknown) {
  const raw = typeof value === "string" ? value : "attachment";
  return raw.replace(/[^A-Za-z0-9._-]/g, "_").slice(0, 90) || "attachment";
}

function parseAttachmentPath(value: unknown) {
  if (typeof value !== "string") throw new Error("Некорректный путь файла.");
  const parts = value.split("/");
  if (parts.length !== 4 || !["chatAttachments", "groupAttachments"].includes(parts[0])) {
    throw new Error("Некорректный путь файла.");
  }
  if (parts.some((part) => !part || part === "." || part === "..")) {
    throw new Error("Некорректный путь файла.");
  }
  return {
    path: value,
    collection: parts[0] === "chatAttachments" ? "chats" as const : "groups" as const,
    chatId: parts[1],
  };
}

Deno.serve(async (request) => {
  if (request.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (request.method !== "POST") return reply({ error: "Method not allowed." }, 405);
  if (!SUPABASE_URL || !SERVICE_ROLE_KEY) {
    return reply({ error: "Storage function is not configured." }, 500);
  }

  try {
    const authorization = request.headers.get("Authorization") ?? "";
    const match = authorization.match(/^Bearer\s+(.+)$/i);
    if (!match) return reply({ error: "Требуется вход в NOVYRA." }, 401);
    const firebaseToken = match[1];
    const uid = await verifyFirebaseUser(firebaseToken);

    const body = await request.json();
    const admin = createClient(SUPABASE_URL, SERVICE_ROLE_KEY, {
      auth: { persistSession: false, autoRefreshToken: false },
    });

    if (body.action === "create-upload") {
      const kind = body.kind === "group" ? "group" : body.kind === "personal" ? "personal" : null;
      const chatId = typeof body.chatId === "string" ? body.chatId.trim() : "";
      if (!kind || !chatId || chatId.length > 200) {
        return reply({ error: "Не удалось определить чат." }, 400);
      }
      const collection = kind === "group" ? "groups" : "chats";
      await assertChatMember(firebaseToken, collection, chatId);

      const fileName = safeFileName(body.fileName);
      const folder = kind === "group" ? "groupAttachments" : "chatAttachments";
      const path = `${folder}/${chatId}/${uid}/${crypto.randomUUID()}_${fileName}`;
      const { data, error } = await admin.storage.from(BUCKET).createSignedUploadUrl(path);
      if (error || !data?.token) throw error ?? new Error("Не удалось создать ссылку загрузки.");
      return reply({ path, token: data.token, bucket: BUCKET });
    }

    if (body.action === "create-download") {
      const parsed = parseAttachmentPath(body.path);
      await assertChatMember(firebaseToken, parsed.collection, parsed.chatId);
      const { data, error } = await admin.storage.from(BUCKET).createSignedUrl(parsed.path, 300);
      if (error || !data?.signedUrl) throw error ?? new Error("Не удалось создать ссылку просмотра.");
      return reply({ signedUrl: data.signedUrl });
    }

    return reply({ error: "Неизвестная операция." }, 400);
  } catch (error) {
    const message = error instanceof Error ? error.message : "Ошибка обработки запроса.";
    const status = message.includes("Нет доступа") ? 403 : 401;
    return reply({ error: message }, status);
  }
});
