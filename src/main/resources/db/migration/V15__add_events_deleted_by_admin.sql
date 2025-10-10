ALTER TABLE events
ADD COLUMN deleted BOOLEAN DEFAULT FALSE;

ALTER TABLE events
ADD COLUMN deleted_by VARCHAR(255);

ALTER TABLE events
ADD COLUMN deletion_reason VARCHAR(255);

ALTER TABLE events
ADD CONSTRAINT fk_events_deleted_by
FOREIGN KEY (deleted_by)
REFERENCES users(username);
