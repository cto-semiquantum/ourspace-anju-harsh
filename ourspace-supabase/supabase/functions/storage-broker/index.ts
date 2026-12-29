import { serve } from "https://deno.land/std@0.224.0/http/server.ts";
import { createClient } from "https://esm.sh/@supabase/supabase-js@2.45.4";
import { createRemoteJWKSet, jwtVerify } from "https://esm.sh/jose@5.9.2";

const FIREBASE_PROJECT_ID = Deno.env.get("FIREBASE_PROJECT_ID") ?? "anju-harsh-ourspace-2026-7efdd";
const SUPABASE_URL = Deno.env.get("SUPABASE_URL") ?? "";
const SUPABASE_SERVICE_ROLE_KEY = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
const BUCKET = "ourspace-photos";

const JWKS = createRemoteJWKSet(
  new URL("https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com")
);

const ALLOWED_MIME: Record<string, string> = {
  "image/jpeg": "jpg",
  "image/jpg": "jpg",
  "image/png": "png",
  "image/webp": "webp",
  "image/heic": "heic",
  "image/heif": "heif",
  "video/mp4": "mp4",
  "video/quicktime": "mov",
  "video/webm": "webm",
  "audio/mp4": "m4a",
  "audio/m4a": "m4a",
  "audio/aac": "aac",
};

const MAX_BYTES = 45 * 1024 * 1024;

function json(status: number, body: unknown) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json" },
  });
}

async function verifyFirebaseToken(authHeader: string | null) {
  if (!authHeader?.startsWith("Bearer ")) throw new Error("Missing Bearer token");
  const token = authHeader.slice(7).trim();
  const { payload } = await jwtVerify(token, JWKS, {
    issuer: `https://securetoken.google.com/${FIREBASE_PROJECT_ID}`,
    audience: FIREBASE_PROJECT_ID,
  });
  const uid = payload.sub;
  if (!uid) throw new Error("Missing uid in token");
  return { uid, token };
}

async function getPairedCoupleId(uid: string, firebaseToken: string): Promise<string> {
  const base = `https://firestore.googleapis.com/v1/projects/${FIREBASE_PROJECT_ID}/databases/(default)/documents`;
  const userRes = await fetch(`${base}/users/${uid}`, {
    headers: { Authorization: `Bearer ${firebaseToken}` },
  });
  if (!userRes.ok) throw new Error("User profile not found");
  const userDoc = await userRes.json();
  const coupleId = userDoc?.fields?.coupleId?.stringValue;
  if (!coupleId) throw new Error("User is not paired");

  const coupleRes = await fetch(`${base}/couples/${coupleId}`, {
    headers: { Authorization: `Bearer ${firebaseToken}` },
  });
  if (!coupleRes.ok) throw new Error("Couple not found");
  const coupleDoc = await coupleRes.json();
  const members: string[] = (coupleDoc?.fields?.memberUids?.arrayValue?.values ?? [])
    .map((v: { stringValue?: string }) => v.stringValue)
    .filter(Boolean);

  if (members.length !== 2 || !members.includes(uid)) {
    throw new Error("Couple must have exactly 2 members including caller");
  }
  return coupleId;
}

serve(async (req) => {
  if (req.method !== "POST") return json(405, { error: "Method not allowed" });

  try {
    const { uid, token } = await verifyFirebaseToken(req.headers.get("Authorization"));
    const coupleId = await getPairedCoupleId(uid, token);
    const body = await req.json();
    const action = body?.action;

    const supabase = createClient(SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY);

    if (action === "upload-url") {
      const mimeType = String(body?.mimeType ?? "").toLowerCase();
      const sizeBytes = Number(body?.sizeBytes ?? 0);
      const ext = ALLOWED_MIME[mimeType];
      if (!ext) return json(400, { error: "Unsupported image MIME type" });
      if (!Number.isFinite(sizeBytes) || sizeBytes <= 0 || sizeBytes > MAX_BYTES) {
        return json(400, { error: "File size exceeds 15 MB limit" });
      }

      const storagePath = `couples/${coupleId}/photos/${Date.now()}-${crypto.randomUUID()}.${ext}`;
      const { data, error } = await supabase.storage.from(BUCKET).createSignedUploadUrl(storagePath);
      if (error || !data) return json(500, { error: error?.message ?? "Failed to create upload URL" });

      return json(200, { storagePath, signedUrl: data.signedUrl, token: data.token });
    }

    if (action === "download-url") {
      const storagePath = String(body?.storagePath ?? "");
      if (!storagePath.startsWith(`couples/${coupleId}/photos/`)) {
        return json(403, { error: "Access denied to this storage path" });
      }
      const { data, error } = await supabase.storage.from(BUCKET).createSignedUrl(storagePath, 3600);
      if (error || !data) return json(500, { error: error?.message ?? "Failed to create download URL" });

      return json(200, { signedUrl: data.signedUrl });
    }

    if (action === "delete") {
      const storagePath = String(body?.storagePath ?? "");
      if (!storagePath.startsWith(`couples/${coupleId}/photos/`)) {
        return json(403, { error: "Access denied to this storage path" });
      }
      const { error } = await supabase.storage.from(BUCKET).remove([storagePath]);
      if (error) return json(500, { error: error.message });

      return json(200, { deleted: true });
    }

    return json(400, { error: "Unknown action" });
  } catch (err) {
    return json(401, { error: err instanceof Error ? err.message : "Unauthorized" });
  }
});
