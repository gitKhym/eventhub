ALTER TABLE rsvps
ADD CONSTRAINT fk_rsvps_attendee_email
FOREIGN KEY (attendee_email)
REFERENCES users(email);