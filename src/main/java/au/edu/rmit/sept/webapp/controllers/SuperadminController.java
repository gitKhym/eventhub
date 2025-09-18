package au.edu.rmit.sept.webapp.controllers;

import java.sql.Connection;
import java.sql.PreparedStatement;

import javax.sql.DataSource;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/superadmin")
public class SuperadminController {

    private final DataSource dataSource;

    public SuperadminController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        String role = (String) session.getAttribute("role");
        if (!"SUPERADMIN".equals(role)) {
            return "redirect:/access-denied";
        }
        return "superadmin/dashboard";
    }

    @PostMapping("/create-admin")
    public String createAdmin(@RequestParam String username,
                              @RequestParam String email,
                              @RequestParam String password,
                              org.springframework.web.context.request.WebRequest request,
                              Model model) {
        String role = (String) request.getAttribute("role", org.springframework.web.context.request.WebRequest.SCOPE_SESSION);
        if (!"SUPERADMIN".equals(role)) {
            return "redirect:/access-denied";
        }
        try (Connection conn = dataSource.getConnection()) {
            String sql = "INSERT INTO users (username, email, password, role) VALUES (?, ?, ?, 'ADMIN')";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, username);
                stmt.setString(2, email);
                stmt.setString(3, password);
                stmt.executeUpdate();
                model.addAttribute("success", "Admin account created!");
            }
        } catch (Exception e) {
            model.addAttribute("error", "Failed to create admin: " + e.getMessage());
        }
        return "superadmin/dashboard";
    }
}
