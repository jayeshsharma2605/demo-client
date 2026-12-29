# demo-client

A small web app that logs in through **auth-server** (OpenID Connect, authorization code + PKCE) and calls the
**student API** with the user's access token. It exists to prove single sign-on, refresh-token rotation and
single logout across two apps.

| | |
|---|---|
| URL | http://127.0.0.1:8081 (use 127.0.0.1, not localhost) |
| Client | `demo-client`, confidential (secret in `src/main/resources/local.properties` as `DEMO_CLIENT_SECRET`) |
| Needs | auth-server on http://auth-server:9000 (started first), student API on http://localhost:8080 |

Pages: `/` who am I · `/tokens` access/refresh tokens (watch them rotate) · `/students` call the API · Log out button.
