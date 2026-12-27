-- Remap legacy trip stop types to the fixed set: living / moving / food / shopping / other.
-- Data-only; idempotent for already-migrated values. NULL / empty / unknown -> 'other'.
UPDATE trip_stops
SET place_type = CASE LOWER(TRIM(place_type))
    WHEN 'hotel'    THEN 'living'
    WHEN 'flight'   THEN 'moving'
    WHEN 'food'     THEN 'food'
    WHEN 'living'   THEN 'living'
    WHEN 'moving'   THEN 'moving'
    WHEN 'shopping' THEN 'shopping'
    ELSE 'other'
END;
