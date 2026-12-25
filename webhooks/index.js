import { createServer } from "node:http";
import { pathToFileURL } from "node:url";
import { Svix } from "svix";
import { EVENT_TYPES, EVENTS } from "./events.js";

const DEFAULT_APP_NAME = "VibeComics";
const DEFAULT_APP_UID = "vibecomics";
const MAX_BODY_BYTES = 1024 * 1024;

/** Creates a Svix client from SVIX_API_KEY (the key is never logged). */
export function createSvixClient(apiKey = process.env.SVIX_API_KEY) {
  const key = (apiKey ?? "").trim();
  if (!key) {
    throw new Error(
      "SVIX_API_KEY is not set. Copy .env.example to .env and add your Svix API key, or export SVIX_API_KEY."
    );
  }
  return new Svix(key);
}

async function resolveAppId(client, customerId) {
  const explicit = (customerId ?? process.env.SVIX_APP_ID ?? "").trim();
  if (explicit) return explicit;
  const app = await client.application.getOrCreate({
    name: DEFAULT_APP_NAME,
    uid: DEFAULT_APP_UID,
  });
  return app.id;
}

/**
 * Sends one key VibeComics event through Svix message.create.
 * Svix signs each delivery to the Standard Webhooks spec (svix-id, svix-timestamp,
 * svix-signature), retries failed deliveries and keeps the delivery log.
 */
export async function sendWebhookEvent({ eventType, payload = {}, eventId, customerId } = {}) {
  if (!eventType || typeof eventType !== "string") {
    throw new Error("eventType is required");
  }
  if (payload === null || typeof payload !== "object" || Array.isArray(payload)) {
    throw new Error("payload must be a JSON object");
  }

  const client = createSvixClient();
  const appId = await resolveAppId(client, customerId);
  const message = {
    eventType,
    payload: {
      type: eventType,
      ...payload,
      occurredAt: payload.occurredAt ?? new Date().toISOString(),
      source: "vibecomics",
    },
  };
  if (eventId) message.eventId = eventId;

  const sent = await client.message.create(appId, message);
  return { appId, messageId: sent.id, eventType };
}

function readJsonBody(req) {
  return new Promise((resolve, reject) => {
    let size = 0;
    const chunks = [];
    req.on("data", (chunk) => {
      size += chunk.length;
      if (size > MAX_BODY_BYTES) {
        reject(new Error("Request body is too large"));
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on("end", () => {
      if (chunks.length === 0) {
        resolve({});
        return;
      }
      try {
        resolve(JSON.parse(Buffer.concat(chunks).toString("utf8")));
      } catch {
        reject(new Error("Request body must be valid JSON"));
      }
    });
    req.on("error", reject);
  });
}

function sendJson(res, status, body) {
  const data = JSON.stringify(body);
  res.writeHead(status, {
    "content-type": "application/json; charset=utf-8",
    "content-length": Buffer.byteLength(data),
  });
  res.end(data);
}

/** Small local gateway: the app posts key events here, Svix handles delivery. */
export function startServer(port = Number(process.env.WEBHOOK_PORT || 8787)) {
  const server = createServer(async (req, res) => {
    const url = new URL(req.url ?? "/", `http://${req.headers.host ?? "localhost"}`);

    if (req.method === "GET" && url.pathname === "/health") {
      sendJson(res, 200, { ok: true, events: EVENT_TYPES });
      return;
    }

    if (req.method === "POST" && url.pathname === "/events") {
      try {
        const body = await readJsonBody(req);
        const result = await sendWebhookEvent(body);
        sendJson(res, 202, { ok: true, ...result });
      } catch (error) {
        const status = error?.statusCode === 400 ? 400 : 500;
        sendJson(res, status, { ok: false, error: error?.message ?? "Webhook send failed" });
      }
      return;
    }

    sendJson(res, 404, { ok: false, error: "Not found" });
  });

  server.listen(port, () => {
    console.log(`VibeComics webhook gateway listening on http://localhost:${port}`);
  });
  return server;
}

async function main() {
  const [command, eventType, rawPayload, ...rest] = process.argv.slice(2);

  if (command === "send") {
    if (!eventType) {
      console.error("Usage: node index.js send <eventType> ['<json payload>'] [eventId]");
      console.error(`Events: ${EVENT_TYPES.join(", ")}`);
      process.exit(1);
    }
    let payload = {};
    if (rawPayload) {
      try {
        payload = JSON.parse(rawPayload);
      } catch {
        console.error("The payload must be valid JSON.");
        process.exit(1);
      }
    }
    const eventId = rest[0];
    try {
      const result = await sendWebhookEvent({ eventType, payload, eventId });
      console.log(`Svix answered: message ${result.messageId} sent for ${result.eventType} (app ${result.appId})`);
    } catch (error) {
      console.error(`Svix send failed: ${error?.message ?? error}`);
      process.exit(1);
    }
    return;
  }

  if (command === "serve" || command === undefined) {
    startServer();
    return;
  }

  console.error("Usage: node index.js serve | send <eventType> ['<json payload>'] [eventId]");
  console.error(`Events: ${EVENT_TYPES.join(", ")}`);
  process.exit(1);
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  main();
}

export { EVENTS };
