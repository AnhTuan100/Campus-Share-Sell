-- Review on staging. CONCURRENTLY must run outside an explicit transaction.
-- After an interrupted index build, inspect pg_index.indisvalid before retrying.
CREATE INDEX CONCURRENTLY IF NOT EXISTS ix_tin_nhan_room_id ON tin_nhan (phong_chat_id, id);
