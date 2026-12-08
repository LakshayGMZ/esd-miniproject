# Academic ERP

## Local development

### Prerequisites

- Java 27
- Node.js supported by Vite 8 and npm
- PostgreSQL running locally

### Configure the database and environment

Create a local database and user (or use your own names and update `backend/.env` accordingly):

```sql
CREATE USER academic_erp WITH PASSWORD 'change-me';
CREATE DATABASE academic_erp OWNER academic_erp;
```

Copy the environment templates if you do not already have local `.env` files. Do not overwrite existing `.env` files containing local settings:

```sh
cp backend/.env.example backend/.env
cp frontend/.env.example frontend/.env
```

In `backend/.env`, set `DB_URL` to `jdbc:postgresql://localhost:5432/academic_erp`, and set `DB_USERNAME` and `DB_PASSWORD` to the database credentials you created. Generate a JWT secret with `openssl rand -base64 32` and put the output in `JWT_SECRET`.

Google sign-in is optional. To enable it, create a Google OAuth **Web application** client and add `http://localhost:8080/login/oauth2/code/google` as an authorized redirect URI. Set `GOOGLE_OAUTH_ENABLED=true`, `GOOGLE_CLIENT_ID`, and `GOOGLE_CLIENT_SECRET` in `backend/.env`, set `GOOGLE_REDIRECT_URI` to that same callback URI, and set `VITE_GOOGLE_OAUTH_ENABLED=true` in `frontend/.env`. Leave both OAuth-enabled flags false to run without Google sign-in.

### Run the apps

In one terminal, start the backend from `backend/`:

```sh
./mvnw spring-boot:run
```

This uses the development profile, loads `backend/.env`, applies `schema.sql`, and runs the sample data in `data.sql`. **The development profile writes seed records at startup; do not point it at a production database.**

In another terminal, start the frontend:

```sh
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173`.

## Development demo accounts

| Role | Email | Password |
| --- | --- | --- |
| Faculty | `faculty@esd.com` | `FacultyDemo2026!` |
| Student | `student@esd.com` | `StudentDemo2026!` |

The demo faculty is assigned CS101, CS201, and CS301. The seed also enrolls the sample students in those courses. These credentials and users are for local development only; production runs with the `prod` profile and does not load `data.sql`.

## Production configuration

Provide `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and a Base64 `JWT_SECRET` that decodes to at least 32 bytes. For Google sign-in, also set `GOOGLE_OAUTH_ENABLED=true`, `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, and `GOOGLE_REDIRECT_URI` to the exact callback URI registered in Google Cloud. Set `FRONTEND_URL`, `CORS_ALLOWED_ORIGINS`, and `VITE_GOOGLE_OAUTH_ENABLED=true` in the frontend build environment. Apply `backend/src/main/resources/schema.sql` to the production database before starting the backend; production validates the schema and does not create or seed it automatically.
