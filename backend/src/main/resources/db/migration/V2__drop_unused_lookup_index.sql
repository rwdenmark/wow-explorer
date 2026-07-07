-- Both hot queries (recent-distinct and pruning) filter and order by id, so the
-- looked_up_at index from V1 is never used. V1 is already applied in production,
-- so it stays untouched and the index is dropped here instead.
DROP INDEX IF EXISTS idx_character_lookup_recent;
