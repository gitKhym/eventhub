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
        return "register/register"; // This will look for templates/register.html
    }

    // Handle registration logic (only insert user into database)
    @PostMapping("/register")
    public String handleRegister(
            @RequestParam String username,
            @RequestParam String email,
            @RequestParam String password,
            Model model) {
        try (Connection conn = DriverManager.getConnection(JDBC_URL, JDBC_USER, JDBC_PASS)) {
            // Insert the new user into the 'users' table
            String insertSQL = "INSERT INTO users (username, email, password) VALUES (?, ?, ?)";
            try (PreparedStatement pstmt = conn.prepareStatement(insertSQL)) {
                pstmt.setString(1, username);
                pstmt.setString(2, email);
                pstmt.setString(3, password);
                pstmt.executeUpdate();
            }

            // Success message
            model.addAttribute("registrationSuccess", "Registration successful!");
        } catch (SQLException e) {
            model.addAttribute("registrationError", "Registration failed: " + e.getMessage());
        }
        return "register/register"; // Return to the registration page
    }

    // Show login page
    @GetMapping("/login")
    public String showLoginPage() {
        return "login/login"; // This will look for templates/login.html
    }

    // Handle login logic (authenticate user based on credentials)
    @PostMapping("/login")
    public String handleLogin(
            @RequestParam String username,
            @RequestParam String password,
            Model model) {
        boolean success = false;
        try (Connection conn = DriverManager.getConnection(JDBC_URL, JDBC_USER, JDBC_PASS)) {
            // Query the 'users' table to check if the username and password match
            String sql = "SELECT * FROM users WHERE username = ? AND password = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, username);
                pstmt.setString(2, password);
                try (ResultSet rs = pstmt.executeQuery()) {
                    success = rs.next(); // If any result is found, login is successful
                }
            }

        } catch (SQLException e) {
            model.addAttribute("loginError", "Login failed: " + e.getMessage());
            return "login/login"; // Return to the login page with error message
        }

        if (success) {
            model.addAttribute("loginSuccess", "Login successful!");
            // Redirect to the home page or main application page
            return "redirect:/"; // Or your main page
        } else {
            model.addAttribute("loginError", "Invalid username or password.");
            return "login/login"; // Return to the login page with error message
        }
    }
}
