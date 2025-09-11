DROP TABLE IF EXISTS users;
CREATE TABLE users (
    username VARCHAR(255) PRIMARY KEY,
    email VARCHAR(255) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL DEFAULT 'USER'
);

INSERT INTO users (username, email, password, role)
VALUES ('superadmin', 'superadmin@example.com', 'adminpass', 'SUPERADMIN');