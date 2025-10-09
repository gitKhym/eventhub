ALTER TABLE users
ADD COLUMN banned BOOLEAN DEFAULT FALSE;

ALTER TABLE users
ADD COLUMN banned_at TIMESTAMP;

ALTER TABLE users
ADD COLUMN banned_by TEXT;

ALTER TABLE users
ADD COLUMN banned_reason TEXT;

ALTER TABLE users
ADD CONSTRAINT fk_users_banned_by
FOREIGN KEY (banned_by)
REFERENCES users(username);