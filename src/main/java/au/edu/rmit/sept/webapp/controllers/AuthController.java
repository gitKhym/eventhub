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

    // Handle registration logic (only insert user into database)
    @PostMapping("/register")
    public String handleRegister(
            @RequestParam String username,
            @RequestParam String email,
            @RequestParam String password,
            Model model) {
        try (Connection conn = DriverManager.getConnection(JDBC_URL, JDBC_USER, JDBC_PASS)) {
            // Always register as USER by default
            String insertSQL = "INSERT INTO users (username, email, password, role) VALUES (?, ?, ?, ?)";
            try (PreparedStatement pstmt = conn.prepareStatement(insertSQL)) {
                pstmt.setString(1, username);
                pstmt.setString(2, email);
                pstmt.setString(3, password);
                pstmt.setString(4, "USER"); // Or "ADMIN" if you want to register admins
                pstmt.executeUpdate();
            }
            model.addAttribute("registrationSuccess", "Registration successful!");
        } catch (SQLException e) {
            model.addAttribute("registrationError", "Registration failed: " + e.getMessage());
        }
        return "register/register"; 
    }

    // Show login page
    @GetMapping("/login")
    public String showLoginPage() {
        return "login/login"; 
    }

    // Handle login logic (authenticate user based on credentials)
    @PostMapping("/login")
    public String handleLogin(
            @RequestParam String username,
            @RequestParam String password,
            Model model,
            jakarta.servlet.http.HttpSession session) {

        String sql = "SELECT * FROM users WHERE username = ? AND password = ?";
        try (Connection conn = DriverManager.getConnection(JDBC_URL, JDBC_USER, JDBC_PASS);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            pstmt.setString(2, password);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    String roleStr = rs.getString("role");
                    session.setAttribute("username", username);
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
                    model.addAttribute("loginError", "Invalid username or password.");
                    return "login/login";
                }
            }
        } catch (SQLException e) {
            model.addAttribute("loginError", "Login failed: " + e.getMessage());
            return "login/login";
        }
    }
}
