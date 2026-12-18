-- Counter staff filter a temple's orders by booking date and status, or look up a devotee by phone.
-- Each index ends with id so the keyset ORDER BY id DESC / id < cursor is served from the index too.
CREATE INDEX idx_orders_temple_date_status ON orders (temple_id, booking_date, status, id);
CREATE INDEX idx_orders_temple_phone ON orders (temple_id, devotee_phone, id);
