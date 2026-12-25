# VibeComics webhooks (Svix)

Outbound webhooks for VibeComics key events. The service sends each event with
the official Svix SDK (`message.create`). Svix signs deliveries to the Standard
Webhooks spec, retries failed deliveries and keeps the delivery log. Customer
endpoints are added to the Svix application, so no endpoint URLs or signing
secrets live in this repo.

## Setup

1. Create a Svix account at https://dashboard.svix.com and copy an API key.
2. Export the key (or copy the root `.env.example` to `.env`):

   ```sh
   export SVIX_API_KEY=...
   # Optional: use an existing Svix application ID/UID instead of the default "vibecomics" app
   export SVIX_APP_ID=
   ```

3. Install dependencies: `npm install` in this folder.
4. Add one or more endpoints to the Svix application in the dashboard.

## Key events

| Event | VibeComics source |
| --- | --- |
| `comic.added_to_library` | `LibraryStore` saves a new comic |
| `comic.reading_started` | Reader opens a comic for the first time |
| `comic.progress_updated` | `LibraryStore.updatePage` saves a new page |
| `comic.completed` | `LibraryStore.updatePage` reaches the last page or `markCompleted` |
| `comic.favorited` | `LibraryStore.setFavorite` / `toggleFavorite` |
| `stats.goal_reached` | Daily reading goal reached in `StatsStore` |

Event names are also exported from `events.js`.

## Send one event

```sh
node index.js send comic.completed '{"comic":"One Piece","chapter":1100}'
node index.js send comic.progress_updated '{"comic":"One Piece","page":12,"totalPages":40}' evt-123
```

## Local gateway

```sh
npm start
```

- `GET /health` returns the supported event types.
- `POST /events` accepts `{ "eventType": "...", "payload": {...}, "eventId": "...", "customerId": "..." }`
  and forwards it to Svix. `customerId` maps to a Svix application ID/UID; when it is
  omitted the sender uses `SVIX_APP_ID` or the default `vibecomics` application.
