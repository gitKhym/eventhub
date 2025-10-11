package au.edu.rmit.sept.webapp.controllers;

import au.edu.rmit.sept.webapp.services.EventService;
import au.edu.rmit.sept.webapp.services.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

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

        return "admin/dashboard";
    }

    @GetMapping("/manage-users")
    public String userManagement(HttpSession session, Model model) {
        String role = (String) session.getAttribute("role");
        if (!"ADMIN".equals(role) && !"SUPERADMIN".equals(role)) {
            return "redirect:/access-denied";
        }

        model.addAttribute("users", userService.getRegularUsers());

        return "admin/manage-users";
    }

    @PostMapping("/ban")
    public String banUser(@RequestParam String username,
            @RequestParam(required = false) String reason,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        String role = (String) session.getAttribute("role");
        if (!"ADMIN".equals(role) && !"SUPERADMIN".equals(role)) {
            return "redirect:/access-denied";
        }

        String adminUsername = (String) session.getAttribute("username");
        try {
            userService.banUser(username, adminUsername, reason);
            redirectAttributes.addFlashAttribute("success", "User banned: " + username);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to ban user: " + e.getMessage());
        }
        return "redirect:/admin/manage-users";
    }

    @PostMapping("/unban")
    public String unbanUser(@RequestParam String username,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        String role = (String) session.getAttribute("role");
        if (!"ADMIN".equals(role) && !"SUPERADMIN".equals(role)) {
            return "redirect:/access-denied";
        }

        String adminUsername = (String) session.getAttribute("username");
        try {
            userService.unbanUser(username, adminUsername);
            redirectAttributes.addFlashAttribute("success", "User unbanned: " + username);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to unban user: " + e.getMessage());
        }
        return "redirect:/admin/manage-users";
    }

    @GetMapping("/manage-events")
    public String eventManagement(HttpSession session, Model model) {
        String role = (String) session.getAttribute("role");
        if (!"ADMIN".equals(role) && !"SUPERADMIN".equals(role)) {
            return "redirect:/access-denied";
        }

        model.addAttribute("events", eventService.getAllEventsIncludingAdminDeleted());

        return "admin/manage-events";
    }

    @PostMapping("/delete")
    public String deleteEvent(@RequestParam Long eventId,
            @RequestParam(required = false) String reason,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        String role = (String) session.getAttribute("role");
        if (!"ADMIN".equals(role) && !"SUPERADMIN".equals(role)) {
            return "redirect:/access-denied";
        }

        String adminUsername = (String) session.getAttribute("username");

        try {
            eventService.deleteEventAsAdmin(eventId, adminUsername, reason);
            redirectAttributes.addFlashAttribute("success", "Event deleted successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to delete event: " + e.getMessage());
        }

        return "redirect:/admin/manage-events";
    }

}