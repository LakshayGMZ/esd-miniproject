-- Migrate existing account data to the email-based account and connection model.
UPDATE accounts AS a
SET email = u.email
FROM users AS u
WHERE a.email IS NULL
  AND NULLIF(to_jsonb(a) ->> 'user_id', '')::bigint = u.id;

UPDATE users AS u
SET role = COALESCE(NULLIF(to_jsonb(a) ->> 'role', ''), u.role, 'STUDENT')
FROM accounts AS a
WHERE a.email = u.email;

UPDATE users
SET role = 'STUDENT'
WHERE role IS NULL;

ALTER TABLE users ALTER COLUMN role SET NOT NULL;
ALTER TABLE accounts ALTER COLUMN email SET NOT NULL;

UPDATE users
SET role = 'STUDENT'
WHERE role = 'USER';

INSERT INTO connections (account_email, type, data)
SELECT email,
       'EMAIL',
       jsonb_build_object('kind', 'EMAIL', 'passwordHash', to_jsonb(accounts) ->> 'password_hash')
FROM accounts
WHERE NULLIF(to_jsonb(accounts) ->> 'password_hash', '') IS NOT NULL
ON CONFLICT (account_email, type) DO NOTHING;

ALTER TABLE accounts DROP COLUMN IF EXISTS username;
ALTER TABLE accounts DROP COLUMN IF EXISTS password_hash;
ALTER TABLE accounts DROP COLUMN IF EXISTS role;
ALTER TABLE accounts DROP COLUMN IF EXISTS user_id;

-- Seed initial data.
INSERT INTO users (first_name, last_name, email, role)
VALUES ('System', 'Administrator', 'admin@esd.local', 'ADMIN')
ON CONFLICT DO NOTHING;

INSERT INTO accounts (email)
SELECT email
FROM users
WHERE email = 'admin@esd.local'
ON CONFLICT DO NOTHING;

-- Replace this placeholder with a securely encoded password hash before enabling authentication.
INSERT INTO connections (account_email, type, data)
VALUES (
    'admin@esd.local',
    'EMAIL',
    '{"kind":"EMAIL","passwordHash":"REPLACE_WITH_BCRYPT_HASH"}'::jsonb
)
ON CONFLICT (account_email, type) DO NOTHING;

INSERT INTO courses (course_code, name)
VALUES
    ('CS101', 'Introduction to Computer Science'),
    ('CS201', 'Data Structures and Algorithms'),
    ('CS301', 'Database Systems')
ON CONFLICT DO NOTHING;
