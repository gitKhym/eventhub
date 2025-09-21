package au.edu.rmit.sept.webapp.services;

import au.edu.rmit.sept.webapp.models.Role;
import au.edu.rmit.sept.webapp.models.User;
import au.edu.rmit.sept.webapp.repositories.UserRepository;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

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
        // TODO: hash password here before saving
        return users.save(user);
    }

    @Override
    public List<User> findByRole(Role role) {
        return users.findByRole(role);
    }

    public User createAdmin(String username, String email, String password) {
        User admin = new User(username, email, password, Role.ADMIN);
        return users.save(admin);
    }

}
