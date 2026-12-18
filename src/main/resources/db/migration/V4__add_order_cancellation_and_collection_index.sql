-- When staff cancelled the order (NULL while confirmed). Kept for audit; orders are never deleted.
ALTER TABLE orders ADD COLUMN cancelled_at TIMESTAMP WITH TIME ZONE;

-- Daily collection report: a temple's orders placed within one IST day (a UTC instant range).
CREATE INDEX idx_orders_temple_placed_at ON orders (temple_id, placed_at);
