package au.edu.rmit.sept.webapp.controllers;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import au.edu.rmit.sept.webapp.models.User;
import au.edu.rmit.sept.webapp.models.Role;
import au.edu.rmit.sept.webapp.services.UserService;
import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/superadmin")
public class SuperadminController {

    private final UserService userService;

    @Autowired
    public SuperadminController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        String role = (String) session.getAttribute("role");
        if (!"SUPERADMIN".equals(role)) {
            return "redirect:/superadmin/access-denied";
        }

        List<User> admins = userService.findByRole(Role.ADMIN);
        model.addAttribute("admins", admins);

        return "superadmin/dashboard";
    }

    @PostMapping("/create-admin")
    public String createAdmin(@RequestParam String username,
            @RequestParam String email,
            @RequestParam String password,
            HttpSession session,
            Model model) {

        String role = (String) session.getAttribute("role");
        if (!"SUPERADMIN".equals(role)) {
            return "redirect:/superadmin/access-denied";
        }

        try {
            userService.createAdmin(username, email, password);
            model.addAttribute("success", "Admin account created!");
        } catch (Exception e) {
            model.addAttribute("error", "Failed to create admin: " + e.getMessage());
        }

        return "redirect:/superadmin/dashboard";
    }

    @GetMapping("/access-denied")
    public String accessDenied() {
        return "superadmin/access-denied";
    }

    @GetMapping("/create-admin")
    public String showCreateAdminForm(HttpSession session, Model model) {
        String role = (String) session.getAttribute("role");
        if (!"SUPERADMIN".equals(role)) {
            return "redirect:/superadmin/access-denied";
        }
        return "superadmin/create-admin";
    }    

    @GetMapping("/manage-admins")
    public String showManageAdmins(Model model) {
        List<User> admins = userService.findByRole(Role.ADMIN);
        model.addAttribute("admins", admins);
        return "superadmin/manage-admins";
    }


}
