-- Manual, one-time PostgreSQL migration. Review on a disposable database first.
-- No rows are deleted or merged. Existing duplicates abort the transaction.
BEGIN;
LOCK TABLE phong_chat IN SHARE ROW EXCLUSIVE MODE;
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM phong_chat WHERE san_pham_id IS NULL
        OR nguoi_mua_id IS NULL OR nguoi_ban_id IS NULL) THEN
        RAISE EXCEPTION 'Null room keys exist; reconcile data before migration';
    END IF;
    IF EXISTS (SELECT 1 FROM phong_chat GROUP BY san_pham_id, nguoi_mua_id, nguoi_ban_id
        HAVING count(*) > 1) THEN
        RAISE EXCEPTION 'Duplicate rooms exist; preserve and reconcile messages before migration';
    END IF;
END $$;
ALTER TABLE phong_chat ALTER COLUMN san_pham_id SET NOT NULL,
    ALTER COLUMN nguoi_mua_id SET NOT NULL, ALTER COLUMN nguoi_ban_id SET NOT NULL;
ALTER TABLE phong_chat ADD CONSTRAINT uq_phong_chat_product_buyer_seller
    UNIQUE (san_pham_id, nguoi_mua_id, nguoi_ban_id);
COMMIT;
