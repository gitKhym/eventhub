ALTER TABLE rsvps
    ADD CONSTRAINT fk_rsvps_event
    FOREIGN KEY (event_id) REFERENCES events(event_id)
    ON DELETE CASCADE;

