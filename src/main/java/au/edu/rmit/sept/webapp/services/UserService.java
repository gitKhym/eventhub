package au.edu.rmit.sept.webapp.services;

import java.util.List;

import au.edu.rmit.sept.webapp.models.Role;
import au.edu.rmit.sept.webapp.models.User;

public interface UserService {
    User findByUsername(String username);

    User findByEmail(String email);

    User save(User user);

    public List<User> findByRole(Role role);

    public User createAdmin(String username, String email, String password);

    public List<User> getAllUsers();
    
    public List<User> getRegularUsers();

    public void banUser(String username, String adminUsername, String reason);

    public void unbanUser(String username, String adminUsername);

    public List<User> findBannedUsers();
    
    void deleteAdminByUsername(String username);
}
