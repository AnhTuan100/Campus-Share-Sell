-- Read-only checks. Review every duplicate before the one-time unique migration.
SELECT san_pham_id, nguoi_mua_id, nguoi_ban_id, count(*) AS room_count,
       array_agg(id ORDER BY id) AS room_ids
FROM phong_chat
GROUP BY san_pham_id, nguoi_mua_id, nguoi_ban_id
HAVING count(*) > 1;
SELECT id FROM phong_chat
WHERE san_pham_id IS NULL OR nguoi_mua_id IS NULL OR nguoi_ban_id IS NULL;
