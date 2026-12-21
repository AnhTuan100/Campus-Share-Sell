-- Only for a new, isolated staging cluster after baseline.sql.
\getenv app_password STAGE_DB_PASSWORD
BEGIN;
INSERT INTO public.danh_muc (ten_danh_muc) VALUES ('Books'), ('Electronics'), ('Other');
CREATE ROLE campus_app LOGIN PASSWORD :'app_password' NOSUPERUSER NOCREATEDB NOCREATEROLE;
GRANT USAGE ON SCHEMA public TO campus_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO campus_app;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO campus_app;
COMMIT;
\unset app_password
