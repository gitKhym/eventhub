DROP TABLE IF EXISTS users;
CREATE TABLE users (
    username VARCHAR(255) NOT NULL UNIQUE,  
    email VARCHAR(255) PRIMARY KEY,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL DEFAULT 'USER'
);

-- Superadmin account (strong password for testing)
INSERT INTO users (username, email, password, role)
VALUES ('superadmin', 'superadmin@test.com', 'Admin1234!', 'SUPERADMIN');

-- Initial user account (strong password for testing)
INSERT INTO users (username, email, password, role)
VALUES ('testuser', 'testuser@test.com', 'User1234!', 'USER');