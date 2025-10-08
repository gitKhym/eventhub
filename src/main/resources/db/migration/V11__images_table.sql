CREATE TABLE IF NOT EXISTS event_images (
  image_id    INT NOT NULL AUTO_INCREMENT,
  event_id    INT NOT NULL,
  file_name   VARCHAR(255) NOT NULL,
  file_path   VARCHAR(512) NOT NULL,
  uploaded_by VARCHAR(255) NOT NULL,
  uploaded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (image_id),
  INDEX idx_event_images_event (event_id),
  CONSTRAINT fk_event_images_event
    FOREIGN KEY (event_id) REFERENCES events(event_id)
    ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
