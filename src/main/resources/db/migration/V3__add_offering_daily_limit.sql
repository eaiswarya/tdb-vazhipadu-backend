-- Optional cap on how many of an offering can be performed per booking date. NULL = unlimited.
ALTER TABLE offering ADD COLUMN daily_limit INT CHECK (daily_limit > 0);
