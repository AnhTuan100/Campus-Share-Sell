-- Review before real DB use. Does not delete/modify existing business rows.
BEGIN;
CREATE TABLE auth_session (
    token_hash varchar(64) PRIMARY KEY,
    nguoi_dung_id bigint NOT NULL REFERENCES nguoi_dung(id) ON DELETE CASCADE,
    expires_at timestamptz NOT NULL
);
CREATE INDEX ix_auth_session_expires ON auth_session(expires_at);
COMMIT;
