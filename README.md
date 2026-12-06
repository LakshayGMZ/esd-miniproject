# Academic ERP

## Local development

Run the backend from `backend/` with `./mvnw spring-boot:run`. This uses the development profile, loads `backend/.env`, applies `schema.sql`, and runs the sample data in `data.sql`.

**Point `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` in `backend/.env` at a development database before starting the app.** The development profile writes seed records at startup; do not point it at a production database.

## Development demo accounts

| Role | Email | Password |
| --- | --- | --- |
| Faculty | `faculty@esd.com` | `FacultyDemo2026!` |

The demo faculty is assigned CS101, CS201, and CS301. The seed also enrolls the sample students in those courses. These credentials and users are for local development only; production runs with the `prod` profile and does not load `data.sql`.

## Production configuration

Provide `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and a Base64 `JWT_SECRET` that decodes to at least 32 bytes. Set `FRONTEND_URL`, `CORS_ALLOWED_ORIGINS`, and `GOOGLE_CLIENT_ID` for the deployed frontend and Google OAuth client. Apply `backend/src/main/resources/schema.sql` to the production database before starting the backend; production validates the schema and does not create or seed it automatically.
