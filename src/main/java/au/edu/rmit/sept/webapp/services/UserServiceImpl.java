package au.edu.rmit.sept.webapp.services;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import au.edu.rmit.sept.webapp.models.Role;
import au.edu.rmit.sept.webapp.models.User;
import au.edu.rmit.sept.webapp.repositories.UserRepository;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository users;

    @Autowired
    public UserServiceImpl(UserRepository users) {
        this.users = users;
    }

    @Override
    public User findByUsername(String username) {
        return users.findByUsername(username);
    }

    @Override
    public User findByEmail(String email) {
        return users.findByEmail(email);
    }

    @Override
    public User save(User user) {
        return users.save(user);
    }

    @Override
    public List<User> findByRole(Role role) {
        return users.findByRole(role);
    }

    @Override
    public List<User> getAllUsers() {
        return users.findAll();
    }

    @Override
    public List<User> getRegularUsers() {
        List<User> all = users.findAll();
        List<User> regular = new java.util.ArrayList<>();
        for (User u : all) {
            if (u.getRole() != au.edu.rmit.sept.webapp.models.Role.ADMIN
                    && u.getRole() != au.edu.rmit.sept.webapp.models.Role.SUPERADMIN) {
                regular.add(u);
            }
        }
        return regular;
    }

    public User createAdmin(String username, String email, String password) {
        User admin = new User(username, email, password, Role.ADMIN);
        return users.save(admin);
    }

    @Override
    public void banUser(String username, String adminUsername, String reason) {
        User u = users.findByUsername(username);
        if (u == null)
            throw new IllegalArgumentException("User not found");
        if (Boolean.TRUE.equals(u.getBanned()))
            return;
        u.setBanned(true);
        u.setBannedAt(java.time.LocalDateTime.now());
        u.setBannedBy(adminUsername);
        u.setBannedReason(reason);
        users.updateUserStatus(u);
    }

    @Override
    public void unbanUser(String username, String adminUsername) {
        User u = users.findByUsername(username);
        if (u == null)
            throw new IllegalArgumentException("User not found");
        if (!Boolean.TRUE.equals(u.getBanned()))
            return;
        u.setBanned(false);
        u.setBannedAt(null);
        u.setBannedBy(adminUsername);
        u.setBannedReason(null);
        users.updateUserStatus(u);
    }

    @Override
    public List<User> findBannedUsers() {
        return users.findBannedUsers();
    }

    @Override
    public void deleteAdminByUsername(String username) {
        users.deleteByUsername(username);
    }

}
