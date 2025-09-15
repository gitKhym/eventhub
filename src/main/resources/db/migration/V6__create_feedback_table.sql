DROP TABLE IF EXISTS feedback;
CREATE TABLE feedback (
    event_id INT NOT NULL,
    user VARCHAR(255) NOT NULL,
    comments VARCHAR(255) NOT NULL,
    rating INT NOT NULL,
    PRIMARY KEY (event_id, user),
    FOREIGN KEY (event_id) REFERENCES events(event_id),
    FOREIGN KEY (user) REFERENCES users(email)
);