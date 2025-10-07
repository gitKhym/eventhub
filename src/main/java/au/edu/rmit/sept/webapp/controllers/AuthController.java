package au.edu.rmit.sept.webapp.controllers;

import au.edu.rmit.sept.webapp.models.Role;
import au.edu.rmit.sept.webapp.models.User;
import au.edu.rmit.sept.webapp.services.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {

    private final UserService userService;

    @Autowired
    public AuthController(UserService userService) {
        this.userService = userService;
    }

    // --- Register ---

    @GetMapping("/register")
    public String showRegisterPage() {
        return "register/register";
    }

    @PostMapping("/register")
    public String handleRegister(
            @RequestParam String username,
            @RequestParam String email,
            @RequestParam String password,
            Model model,
            HttpSession session) {

        if (!isValidPassword(password)) {
            model.addAttribute("registrationError",
                    "Password must be at least 8 characters, contain a number, both lower and uppercase letters, and a special character.");
            return "register/register";
        }

        // Uniqueness checks
        if (userService.findByEmail(email) != null) {
            model.addAttribute("registrationError", "Email already in use");
            return "register/register";
        }
        if (userService.findByUsername(username) != null) {
            model.addAttribute("registrationError", "Username already in use");
            return "register/register";
        }

        try {
            User created = new User(username, email, password, Role.USER);
            userService.save(created);

            // auto-login
            session.setAttribute("username", created.getUsername());
            session.setAttribute("email", created.getEmail());
            session.setAttribute("role", created.getRole().name());

            return "redirect:/";
        } catch (RuntimeException e) {
            model.addAttribute("registrationError", "Registration failed. Please try again.");
            return "register/register";
        }
    }

    // --- Login ---

    @GetMapping("/login")
    public String showLoginPage() {
        return "login/login";
    }

    @PostMapping("/login")
    public String handleLogin(
            @RequestParam String email,    // ✅ Uses email (unique)
            @RequestParam String password,
            Model model,
            HttpSession session) {

    User user = userService.findByEmail(email);  // ✅ Finds by email
    if (user == null || !safeEquals(user.getPassword(), password)) {
        model.addAttribute("loginError", "Invalid email or password.");
        return "login/login";
    }

    // Deny login for banned users
    if (Boolean.TRUE.equals(user.getBanned())) {
        model.addAttribute("loginError", "Your account has been banned. Contact support for more information.");
        return "login/login";
    }

    session.setAttribute("username", user.getUsername());
    session.setAttribute("email", user.getEmail());
    session.setAttribute("role", user.getRole().name());

    // ✅ Role-based redirects already implemented
    switch (user.getRole()) {
        case SUPERADMIN:
            return "redirect:/superadmin/dashboard";
        case ADMIN:
            return "redirect:/admin/dashboard";
        default:
            return "redirect:/";
    }
    }

    // --- Logout ---

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login?logout";
    }

    // --- helpers ---

    private boolean isValidPassword(String password) {
        if (password == null)
            return false;
        // At least 8 chars, one digit, one lower, one upper, one special char
        return password.matches("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^\\w\\s]).{8,}$");
    }

    private boolean safeEquals(String a, String b) {
        if (a == null || b == null)
            return false;
        if (a.length() != b.length())
            return false;
        int r = 0;
        for (int i = 0; i < a.length(); i++)
            r |= a.charAt(i) ^ b.charAt(i);
        return r == 0;
    }
}
