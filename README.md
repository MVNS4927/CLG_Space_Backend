# CLG Space
Your Campus. Your Marketplace. Reuse, Rent & Resell.

**Status: partial build, never compiled against its libraries or run. Read PROGRESS.md first.**

## Layout (two folders, unzip side by side)
- `clgspace-backend/` Spring Boot 4.2, Java 21, MySQL, Flyway
- `clgspace-frontend/` React, Vite, Tailwind

## Run locally
Needs Java 21, Maven, Node 22+, Docker.

    cp .env.example .env          # fill in the passwords and JWT_SECRET (openssl rand -hex 32)
    docker compose up -d
    set -a; source .env; set +a
    mvn spring-boot:run

In a second terminal, from this folder:

    cd ../clgspace-frontend && npm install && npm run dev

Open http://localhost:5173.

## First admin
The superadmin is created at startup from `ADMIN_EMAIL` and `ADMIN_PASSWORD` (12+ characters).
Then in Admin > Settings set the college name, allowed email domains and UPI QR code.
With `SMTP_HOST` empty and `LOG_OTP=true`, one-time codes appear in the backend log.

## Test
    mvn test
    cd ../clgspace-frontend && npm run build

## Deployment notes
Use HTTPS with `COOKIE_SECURE=true`, `LOG_OTP=false` and real SMTP. Serve the frontend build and proxy
`/api` from the same origin. Keep `STORAGE_DIR` outside the web root and back it up.
