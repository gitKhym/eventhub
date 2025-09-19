package au.edu.rmit.sept.webapp.controllers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {

    private static final String JDBC_URL = "jdbc:h2:file:/tmp/demodb";
    private static final String JDBC_USER = "sa";
    private static final String JDBC_PASS = "password";

    // Show registration page
    @GetMapping("/register")
    public String showRegisterPage() {
        return "register/register"; 
    }

    // Handle registration logic (insert user and auto-login)
    @PostMapping("/register")
    public String handleRegister(
            @RequestParam String username,
            @RequestParam String email,
            @RequestParam String password,
            Model model,
            jakarta.servlet.http.HttpSession session) {

        // Password validation
        if (!isValidPassword(password)) {
            model.addAttribute("registrationError",
                "Password must be at least 8 characters, contain a number, both lower and uppercase letters, and a special character.");
            return "register/register";
        }

        try (Connection conn = DriverManager.getConnection(JDBC_URL, JDBC_USER, JDBC_PASS)) {
            // Check if email already exists
            String checkEmailSQL = "SELECT COUNT(*) FROM users WHERE email = ?";
            try (PreparedStatement checkStmt = conn.prepareStatement(checkEmailSQL)) {
                checkStmt.setString(1, email);
                try (ResultSet rs = checkStmt.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        model.addAttribute("registrationError", "Email already in use");
                        return "register/register";
                    }
                }
            }
            
            // Check if username already exists
            String checkUsernameSQL = "SELECT COUNT(*) FROM users WHERE username = ?";
            try (PreparedStatement checkStmt = conn.prepareStatement(checkUsernameSQL)) {
                checkStmt.setString(1, username);
                try (ResultSet rs = checkStmt.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        model.addAttribute("registrationError", "Username already in use");
                        return "register/register";
                    }
                }
            }
            
            // Insert new user
            String insertSQL = "INSERT INTO users (username, email, password, role) VALUES (?, ?, ?, ?)";
            try (PreparedStatement pstmt = conn.prepareStatement(insertSQL)) {
                pstmt.setString(1, username);
                pstmt.setString(2, email);
                pstmt.setString(3, password);
                pstmt.setString(4, "USER");
                pstmt.executeUpdate();
            }
            
            // Auto-login after successful registration
            session.setAttribute("username", username);
            session.setAttribute("email", email);
            session.setAttribute("role", "USER");
            
            // Redirect to home page (logged in)
            return "redirect:/";
            
        } catch (SQLException e) {
            // Handle constraint violations with user-friendly messages
            if (e.getMessage().contains("email")) {
                model.addAttribute("registrationError", "Email already in use");
            } else if (e.getMessage().contains("username")) {
                model.addAttribute("registrationError", "Username already in use");
            } else {
                model.addAttribute("registrationError", "Registration failed. Please try again.");
            }
            return "register/register";
        }
    }

    // Password validation helper
    private boolean isValidPassword(String password) {
        if (password == null) return false;
        // At least 8 chars, one digit, one lower, one upper, one special char
        return password.matches("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^\\w\\s]).{8,}$");
    }

    // Show login page
    @GetMapping("/login")
    public String showLoginPage() {
        return "login/login"; 
    }

    // Handle login logic (authenticate user based on email and password)
    @PostMapping("/login")
    public String handleLogin(
            @RequestParam String email,
            @RequestParam String password,
            Model model,
            jakarta.servlet.http.HttpSession session) {

        String sql = "SELECT * FROM users WHERE email = ? AND password = ?";
        try (Connection conn = DriverManager.getConnection(JDBC_URL, JDBC_USER, JDBC_PASS);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, email);
            pstmt.setString(2, password);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    String roleStr = rs.getString("role");
                    String username = rs.getString("username");
                    session.setAttribute("username", username);
                    session.setAttribute("email", email);
                    session.setAttribute("role", roleStr);

                    // Redirect based on role
                    if ("SUPERADMIN".equalsIgnoreCase(roleStr)) {
                        return "redirect:/superadmin/dashboard";
                    } else if ("ADMIN".equalsIgnoreCase(roleStr)) {
                        return "redirect:/admin/dashboard";
                    } else {
                        return "redirect:/";
                    }
                } else {
                    model.addAttribute("loginError", "Invalid email or password.");
                    return "login/login";
                }
            }
        } catch (SQLException e) {
            model.addAttribute("loginError", "Login failed: " + e.getMessage());
            return "login/login";
        }
    }

    // Handle logout logic
    @GetMapping("/logout")
    public String logout(jakarta.servlet.http.HttpSession session) {
        session.invalidate();
        return "redirect:/login?logout";
    }
}
