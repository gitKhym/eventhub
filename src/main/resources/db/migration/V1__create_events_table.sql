DROP TABLE IF EXISTS events;
CREATE TABLE events(
    event_id INT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(255) NOT NULL,
    event_description VARCHAR(500) not null,
    club VARCHAR(255) not null,
    category VARCHAR(255) not null,
    event_location VARCHAR(255) not null,
    event_date TIMESTAMP not null,
    published BOOLEAN not null
 );