package au.edu.rmit.sept.webapp.controllers;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import au.edu.rmit.sept.webapp.models.Register;

@Controller
public class AuthController {

    @GetMapping("/register")
    public String showRegisterPage() {
        return "register/register"; // This will look for templates/register.html
    }

    @PostMapping("/register")
    public String handleRegister(
            @RequestParam String username,
            @RequestParam String email,
            @RequestParam String password,
            Model model) {
        try {
            Register.register(username, email, password);
            model.addAttribute("registrationSuccess", "Registration successful!");
        } catch (Exception e) {
            model.addAttribute("registrationError", "Registration failed: " + e.getMessage());
        }
        return "register/register";
    }

    @GetMapping("/login")
    public String showLoginPage() {
        return "login/login"; // This will look for templates/login.html
    }

    @PostMapping("/login")
    public String handleLogin(
            @RequestParam String username,
            @RequestParam String password,
            Model model) {
        // TODO: Replace with your actual login logic
        boolean success = false;
        try {
            // Example: Call your Login.login() method
            success = au.edu.rmit.sept.webapp.models.Login.login(username, password);
        } catch (Exception e) {
            model.addAttribute("loginError", "Login failed: " + e.getMessage());
            return "login/login";
        }
        if (success) {
            model.addAttribute("loginSuccess", "Login successful!");
            // Redirect or forward as needed
            return "redirect:/"; // or your main page
        } else {
            model.addAttribute("loginError", "Invalid username or password.");
            return "login/login";
        }
    }
}
