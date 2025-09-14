-- Add created_by column to events table to track event ownership
ALTER TABLE events 
ADD COLUMN created_by VARCHAR(255) NOT NULL DEFAULT 'superadmin';

-- Add foreign key constraint to reference users table
ALTER TABLE events 
ADD CONSTRAINT fk_events_created_by 
FOREIGN KEY (created_by) REFERENCES users(username);