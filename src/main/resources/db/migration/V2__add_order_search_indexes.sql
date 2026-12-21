-- Counter searches always filter by temple, then by booking date (+ status) or by phone,
-- and page newest-first by id. Each index matches one search: equality columns first, then id for the sort
-- and the keyset cursor, so a page is an index range scan instead of a full table scan.
CREATE INDEX idx_orders_temple_date_status ON orders (temple_id, booking_date, status, id);
CREATE INDEX idx_orders_temple_phone ON orders (temple_id, devotee_phone, id);
