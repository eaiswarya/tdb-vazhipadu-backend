ALTER TABLE orders ADD COLUMN cancelled_at TIMESTAMP WITH TIME ZONE;

-- The daily collection report selects a temple's orders placed within one IST day (a UTC instant range).
CREATE INDEX idx_orders_temple_placed_at ON orders (temple_id, placed_at);
