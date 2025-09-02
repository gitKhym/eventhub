DROP TABLE IF EXISTS events;
CREATE TABLE events(
    event_id INT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(255) NOT NULL,
    description VARCHAR(500) not null,
    club VARCHAR(255) not null,
    location VARCHAR(255) not null,
    event_date TIMESTAMP not null,
    published BOOLEAN not null
 );