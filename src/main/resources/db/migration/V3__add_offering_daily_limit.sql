-- NULL means unlimited.
ALTER TABLE offering ADD COLUMN daily_limit INT CHECK (daily_limit > 0);

-- Booked quantity per offering and booking date is summed on every order for a limited offering.
CREATE INDEX idx_order_line_offering ON order_line (offering_id, order_id);
