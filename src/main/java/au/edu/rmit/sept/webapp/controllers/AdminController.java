package au.edu.rmit.sept.webapp.controllers;

import au.edu.rmit.sept.webapp.services.EventService;
import au.edu.rmit.sept.webapp.services.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final EventService eventService;
    private final UserService userService;

    public AdminController(EventService eventService, UserService userService) {
        this.eventService = eventService;
        this.userService = userService;
    }

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        String role = (String) session.getAttribute("role");
        if (!"ADMIN".equals(role) && !"SUPERADMIN".equals(role)) {
            return "redirect:/access-denied";
        }

    model.addAttribute("events", eventService.getAllEvents());
    model.addAttribute("users", userService.getRegularUsers());
        
        return "admin/dashboard";
    }

    @PostMapping("/ban")
    public String banUser(@RequestParam String username, @RequestParam(required = false) String reason,
                          HttpSession session, Model model) {
        String role = (String) session.getAttribute("role");
        if (!"ADMIN".equals(role) && !"SUPERADMIN".equals(role)) {
            return "redirect:/access-denied";
        }
        String adminUsername = (String) session.getAttribute("username");
        try {
            userService.banUser(username, adminUsername, reason);
            model.addAttribute("success", "User banned: " + username);
        } catch (Exception e) {
            model.addAttribute("error", "Failed to ban user: " + e.getMessage());
        }
        return "redirect:/admin/dashboard";
    }

    @PostMapping("/unban")
    public String unbanUser(@RequestParam String username, HttpSession session, Model model) {
        String role = (String) session.getAttribute("role");
        if (!"ADMIN".equals(role) && !"SUPERADMIN".equals(role)) {
            return "redirect:/access-denied";
        }
        String adminUsername = (String) session.getAttribute("username");
        try {
            userService.unbanUser(username, adminUsername);
            model.addAttribute("success", "User unbanned: " + username);
        } catch (Exception e) {
            model.addAttribute("error", "Failed to unban user: " + e.getMessage());
        }
        return "redirect:/admin/dashboard";
    }
}