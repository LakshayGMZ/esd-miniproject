-- Seed initial data.
INSERT INTO users (first_name, last_name, email, role)
VALUES
    ('System', 'Administrator', 'admin@esd.local', 'ADMIN'),
    ('Demo', 'Faculty', 'faculty@esd.local', 'FACULTY')
ON CONFLICT (email) DO UPDATE SET role = EXCLUDED.role;

INSERT INTO accounts (email)
VALUES
    ('admin@esd.local'),
    ('faculty@esd.local')
ON CONFLICT (email) DO NOTHING;

INSERT INTO connections (account_email, type, data)
VALUES
    ('admin@esd.local', 'EMAIL', '{"kind":"EMAIL","passwordHash":"$2y$12$ozK50YI4vww1t2UwTPIxQerxqXKnqiegX5tkfImwt877EliHKoYDu"}'::jsonb),
    ('faculty@esd.local', 'EMAIL', '{"kind":"EMAIL","passwordHash":"$2y$12$TXczf/QDJ3WUeIOpUZyeAelZfsm5Ed0P.0CrRm7F5yNcQYO9QxMOO"}'::jsonb)
ON CONFLICT (account_email, type) DO UPDATE SET data = EXCLUDED.data;

INSERT INTO courses (course_code, name)
VALUES
    ('CS101', 'Introduction to Computer Science'),
    ('CS201', 'Data Structures and Algorithms'),
    ('CS301', 'Database Systems')
ON CONFLICT DO NOTHING;

INSERT INTO users (first_name, last_name, email, role)
VALUES
    ('Aarav', 'Sharma', 'aarav.sharma@example.test', 'STUDENT'),
    ('Ananya', 'Iyer', 'ananya.iyer@example.test', 'STUDENT'),
    ('Vihaan', 'Patel', 'vihaan.patel@example.test', 'STUDENT'),
    ('Diya', 'Reddy', 'diya.reddy@example.test', 'STUDENT'),
    ('Arjun', 'Nair', 'arjun.nair@example.test', 'STUDENT'),
    ('Ishita', 'Gupta', 'ishita.gupta@example.test', 'STUDENT'),
    ('Kabir', 'Mehta', 'kabir.mehta@example.test', 'STUDENT'),
    ('Saanvi', 'Rao', 'saanvi.rao@example.test', 'STUDENT'),
    ('Reyansh', 'Kulkarni', 'reyansh.kulkarni@example.test', 'STUDENT'),
    ('Aditi', 'Banerjee', 'aditi.banerjee@example.test', 'STUDENT')
ON CONFLICT (email) DO NOTHING;

INSERT INTO enrollments (course_id, student_id)
SELECT course.id, student.id
FROM (VALUES
    ('CS101', 'aarav.sharma@example.test'),
    ('CS101', 'ananya.iyer@example.test'),
    ('CS101', 'vihaan.patel@example.test'),
    ('CS101', 'diya.reddy@example.test'),
    ('CS101', 'arjun.nair@example.test'),
    ('CS101', 'ishita.gupta@example.test'),
    ('CS101', 'kabir.mehta@example.test'),
    ('CS101', 'saanvi.rao@example.test'),
    ('CS101', 'reyansh.kulkarni@example.test'),
    ('CS101', 'aditi.banerjee@example.test'),
    ('CS201', 'aarav.sharma@example.test'),
    ('CS201', 'ananya.iyer@example.test'),
    ('CS201', 'vihaan.patel@example.test'),
    ('CS201', 'diya.reddy@example.test'),
    ('CS201', 'ishita.gupta@example.test'),
    ('CS201', 'kabir.mehta@example.test'),
    ('CS201', 'saanvi.rao@example.test'),
    ('CS301', 'ananya.iyer@example.test'),
    ('CS301', 'vihaan.patel@example.test'),
    ('CS301', 'arjun.nair@example.test'),
    ('CS301', 'ishita.gupta@example.test'),
    ('CS301', 'saanvi.rao@example.test'),
    ('CS301', 'reyansh.kulkarni@example.test'),
    ('CS301', 'aditi.banerjee@example.test')
) AS seed(course_code, student_email)
JOIN courses AS course ON course.course_code = seed.course_code
JOIN users AS student ON student.email = seed.student_email AND student.role = 'STUDENT'
ON CONFLICT (course_id, student_id) DO NOTHING;

INSERT INTO teaches (course_id, faculty_id)
SELECT course.id, faculty.id
FROM courses AS course
JOIN users AS faculty ON faculty.email = 'faculty@esd.local'
WHERE faculty.role = 'FACULTY'
  AND course.course_code IN ('CS101', 'CS201', 'CS301')
ON CONFLICT (course_id, faculty_id) DO NOTHING;
