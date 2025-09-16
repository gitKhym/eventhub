ALTER TABLE rsvps
ADD CONSTRAINT fk_rsvps_attendee_name
FOREIGN KEY (attendee_name)
REFERENCES users(username);