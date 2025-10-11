package au.edu.rmit.sept.webapp.controllers;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.models.User;
import au.edu.rmit.sept.webapp.repositories.RsvpRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import jakarta.servlet.http.HttpSession;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

@Controller
public class UserProfileController {

    @Autowired
    private RsvpRepository rsvpRepository;

    @GetMapping("/profile")
    public String showProfile(
            Model model,
            HttpSession session,
            @RequestParam(value = "month", required = false) Integer month,
            @RequestParam(value = "year", required = false) Integer year) {

        String username = (String) session.getAttribute("username");
        String email = (String) session.getAttribute("email");

        if (email == null || email.isEmpty()) {
            return "redirect:/login";
        }

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);

        // Default to current month/year if not provided
        LocalDate today = LocalDate.now();
        int currentMonth = month != null ? month : today.getMonthValue();
        int currentYear = year != null ? year : today.getYear();
        YearMonth ym = YearMonth.of(currentYear, currentMonth);

        // Fetch RSVP events for this user
        List<Event> rsvpEvents = rsvpRepository.findByUserEmail(email);

        // Count total RSVPs to this user's organised events
        int totalRsvps = rsvpRepository.countTotalRsvpsByOrganiser(username);

        // Prepare list of badges earned
        List<String> badges = new ArrayList<>();

        if (totalRsvps >= 1) {
            badges.add("🥉 Bronze");
        }
        if (totalRsvps >= 3) {
            badges.add("🥈 Silver");
        }
        if (totalRsvps >= 5) {
            badges.add("🥇 Gold");
        }

        // Add to model
        model.addAttribute("badges", badges);
        model.addAttribute("totalRsvps", totalRsvps);

        model.addAttribute("user", user);
        model.addAttribute("rsvpEvents", rsvpEvents);
        model.addAttribute("currentMonth", currentMonth);
        model.addAttribute("currentYear", currentYear);
        model.addAttribute("yearMonth", ym);

        return "profile/profile";
    }
}
