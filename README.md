# demo-client

A small web app that logs in through **[auth-server](https://github.com/jayeshsharma2605/auth-server)** (OpenID Connect, authorization code + PKCE) and calls the
**[student API](https://github.com/jayeshsharma2605/spring-security-project)** with the user's access token. It exists to prove single sign-on, refresh-token rotation and
single logout across two apps.

| | |
|---|---|
| URL | http://127.0.0.1:8081 (use 127.0.0.1, not localhost) |
| Client | `demo-client`, confidential (secret in `src/main/resources/local.properties` as `DEMO_CLIENT_SECRET`) |
| Needs | auth-server on http://auth-server:9000 (started first), student API on http://localhost:8080 |

Pages: `/` who am I · `/tokens` access/refresh tokens (watch them rotate) · `/students` call the API · Log out button.

## Run it

1. Start auth-server with its `dev` profile and `app.dev.demo-client-secret` set (see its README).
2. Start the student API.
3. Create `src/main/resources/local.properties` with the same secret: `DEMO_CLIENT_SECRET=...`
4. `./mvnw spring-boot:run` (JDK 25), then open http://127.0.0.1:8081 and log in as `student1`.

Access tokens for this client last 2 minutes on purpose, so you can reload `/tokens` and see both tokens change.
