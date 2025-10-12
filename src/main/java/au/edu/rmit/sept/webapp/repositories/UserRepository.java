package au.edu.rmit.sept.webapp.repositories;

import java.util.List;

import au.edu.rmit.sept.webapp.models.Role;
import au.edu.rmit.sept.webapp.models.User;

public interface UserRepository {
    User findByUsername(String username);

    User findByEmail(String email);

    User save(User user);

    List<User> findAll();

    List<User> findByRole(Role role);

    User updateUserStatus(User user);

    List<User> findBannedUsers();
    
    void deleteByUsername(String username);
}