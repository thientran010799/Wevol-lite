CREATE TABLE IF NOT EXISTS trip_checklist_items (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    trip_id     UUID NOT NULL REFERENCES trips(id) ON DELETE CASCADE,
    title       VARCHAR(255) NOT NULL,
    category    VARCHAR(50),
    is_done     BOOLEAN NOT NULL DEFAULT false,
    position    INT NOT NULL DEFAULT 0,
    created_at  TIMESTAMP NOT NULL DEFAULT now(),
    updated_at  TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_trip_checklist_items_trip_id
    ON trip_checklist_items(trip_id, position);
