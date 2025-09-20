package au.edu.rmit.sept.webapp.services;

import au.edu.rmit.sept.webapp.models.User;

public interface UserService {
    User findByUsername(String username);

    User findByEmail(String email);

    User save(User user);
}
