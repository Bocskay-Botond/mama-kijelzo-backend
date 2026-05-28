# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

**Mama Kijelző** is a small IoT backend that enables sending "I love you" messages to a mother's display device. A web UI button or an ESP8266 hardware button sends a message; an ESP8266 NodeMCU polls `/status` every 30 seconds and shows the message on a physical display. When the mother presses her reply button, the ESP8266 calls `/reply`, which triggers a push notification via [ntfy.sh](https://ntfy.sh).

## Commands

```bash
npm install   # install dependencies
npm start     # run the server (production / local)
```

No test runner or linter is configured. Verify manually at `http://localhost:3000` after starting.

## Architecture

The entire backend is a single file: `server.js`. State is held **in memory** in the `allapot` object — it resets on every server restart. There is no database and no authentication.

### Endpoints

| Method | Path | Caller | Purpose |
|--------|------|--------|---------|
| `GET` | `/` | Browser | Serves the inline HTML/CSS/JS web UI |
| `POST` | `/send-love` | Web UI or ESP8266 button 1 | Sets `ujUzenet=true`, records sender & timestamp |
| `POST` | `/reply` | ESP8266 button 2 | Records mother's reply, fires ntfy.sh push notification |
| `GET` | `/status` | ESP8266 (every 30 s) | Returns full `allapot`; clears `ujUzenet` flag on read |
| `GET` | `/health` | Railway/Render | Returns `{ ok: true, uptime }` |

### State machine (`allapot`)

```
send-love ──► ujUzenet=true, anyukaValasz=false (clears prior reply)
status GET ──► ujUzenet=false (marked as read by ESP8266)
reply POST ──► anyukaValasz=true, ujUzenet=false + push to ntfy.sh
```

### Push notifications

`/reply` calls `https://ntfy.sh/${NTFY_TOPIC}` with HTTP headers. Because ntfy.sh headers must be ASCII, Hungarian diacritics and special characters are stripped before sending. Push failures are logged but do **not** block the HTTP response.

## Environment Variables

Set these on Railway or Render (never hardcoded):

| Variable | Default | Description |
|----------|---------|-------------|
| `PORT` | `3000` | HTTP listen port (set automatically by Railway/Render) |
| `NTFY_TOPIC` | `mama-kijelzo-teszt-123` | Unique ntfy.sh topic name |
| `SAJAT_NEV` | `A fiad` | Sender name shown in the web UI button |

## Deployment

Targets: **Railway** or **Render** (free tier). Push the repo to GitHub, connect it to the platform, and set the three environment variables above. The platform injects `PORT` automatically.
