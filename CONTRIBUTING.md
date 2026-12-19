# Contributing to The House Sec

Thanks for helping make local-first home security better! 🏠

## Ground rules

- **Local-first is non-negotiable.** No feature may require a cloud account,
  send video off the LAN, or record continuously by default.
- **Privacy:** never log camera passwords or full RTSP URLs (use `RtspUrls.mask`).
- Keep services independently deployable; communicate via REST (sync) or
  RabbitMQ events in `backend/common` (async).

## Development setup

```bash
cp .env.example .env
docker compose up --build        # full stack
# or backend only:
cd backend && mvn test
# frontend module (example):
cd frontend/shell && npm install && npm run dev
```

Requirements: Java 21, Maven 3.9+, Node 20+, Docker + Compose, ffmpeg/ffprobe.

## Pull requests

1. Fork, branch from `main` (`feat/...`, `fix/...`).
2. Add/adjust tests for backend logic; keep `mvn test` green.
3. Describe *what* changed and *how you tested it* (camera model/firmware helps!).
4. One concern per PR. Small and focused beats big and sweeping.

## Reporting camera compatibility

Open an issue with: brand/model, firmware, working RTSP path/port, and whether
discovery validated the stream. That data makes discovery smarter for everyone.

## Code style

- Java: records for DTOs/events, constructor injection, explicit timeouts on
  every network call, clear INFO logs (masked secrets).
- Frontend: functional React components, dark theme tokens in `styles.css`.

By contributing you agree your work is licensed under the MIT License.
