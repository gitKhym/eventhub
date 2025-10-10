package au.edu.rmit.sept.webapp.controllers;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.containsString;

import java.time.LocalDateTime;
import java.util.List;

import au.edu.rmit.sept.webapp.models.User;
import au.edu.rmit.sept.webapp.models.Role;
import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.services.EventService;
import au.edu.rmit.sept.webapp.services.UserService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class AdminControllerTest {

    private static final String ADMIN_ROLE = "ADMIN";
    private static final String SUPERADMIN_ROLE = "SUPERADMIN";
    private static final String USER_ROLE = "USER";

    @Autowired
    private MockMvc mvc;

    @MockBean
    private EventService eventService;

    @MockBean
    private UserService userService;

    private static User user(String username, String email, Role role) {
        return new User(username, email, "pw", role);
    }

    // ---- DASHBOARD ----
    @Test
    void dashboard_asAdmin_rendersDashboard() throws Exception {
        when(eventService.getAllEvents()).thenReturn(List.of());

        mvc.perform(get("/admin/dashboard").sessionAttr("role", ADMIN_ROLE))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/dashboard"))
                .andExpect(model().attributeExists("events"));

        verify(eventService).getAllEvents();
        verifyNoMoreInteractions(eventService, userService);
    }

    @Test
    void dashboard_asNonAdmin_redirectsToAccessDenied() throws Exception {
        mvc.perform(get("/admin/dashboard").sessionAttr("role", USER_ROLE))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/access-denied"));
        verifyNoInteractions(eventService, userService);
    }

    // ---- MANAGE USERS ----
    @Test
    void manageUsers_asAdmin_rendersUserManagement() throws Exception {
        User u1 = user("u1", "u1@example.com", Role.USER);
        User u2 = user("u2", "u2@example.com", Role.USER);
        when(userService.getRegularUsers()).thenReturn(List.of(u1, u2));

        mvc.perform(get("/admin/manage-users").sessionAttr("role", ADMIN_ROLE))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/manage-users"))
                .andExpect(model().attributeExists("users"));

        verify(userService).getRegularUsers();
    }

    @Test
    void manageUsers_asNonAdmin_redirects() throws Exception {
        mvc.perform(get("/admin/manage-users").sessionAttr("role", USER_ROLE))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/access-denied"));
        verifyNoInteractions(userService);
    }

    // ---- MANAGE EVENTS ----
    @Test
    void manageEvents_asAdmin_rendersEventManagement() throws Exception {
        when(eventService.getAllEventsIncludingAdminDeleted()).thenReturn(List.of());

        mvc.perform(get("/admin/manage-events").sessionAttr("role", ADMIN_ROLE))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/manage-events"))
                .andExpect(model().attributeExists("events"));

        verify(eventService).getAllEventsIncludingAdminDeleted();
    }

    @Test
    void manageEvents_asNonAdmin_redirects() throws Exception {
        mvc.perform(get("/admin/manage-events").sessionAttr("role", USER_ROLE))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/access-denied"));
        verifyNoInteractions(eventService);
    }

    // ---- DELETE EVENT ----
    @Test
    void deleteEvent_asAdmin_callsServiceAndRedirects() throws Exception {
        mvc.perform(post("/admin/delete")
                .param("eventId", "1")
                .param("reason", "test reason")
                .sessionAttr("role", ADMIN_ROLE)
                .sessionAttr("username", "adminuser"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/manage-events"));

        verify(eventService).deleteEventAsAdmin(1L, "adminuser", "test reason");
    }

    @Test
    void deleteEvent_asAdmin_success_setsFlashAndRedirects() throws Exception {
        mvc.perform(post("/admin/delete")
                .param("eventId", "1")
                .param("reason", "Test reason")
                .sessionAttr("role", ADMIN_ROLE)
                .sessionAttr("username", "adminuser"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/manage-events"))
                .andExpect(flash().attribute("success", containsString("Event deleted successfully")));

        verify(eventService).deleteEventAsAdmin(1L, "adminuser", "Test reason");
    }

    @Test
    void deleteEvent_asAdmin_serviceThrows_setsErrorFlash() throws Exception {
        doThrow(new RuntimeException("failure")).when(eventService).deleteEventAsAdmin(anyLong(), anyString(),
                anyString());

        mvc.perform(post("/admin/delete")
                .param("eventId", "1")
                .param("reason", "Test reason")
                .sessionAttr("role", ADMIN_ROLE)
                .sessionAttr("username", "adminuser"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/manage-events"))
                .andExpect(flash().attribute("error", containsString("Failed to delete event: failure")));

        verify(eventService).deleteEventAsAdmin(1L, "adminuser", "Test reason");
    }

    @Test
    void deleteEvent_asNonAdmin_redirectsToAccessDenied() throws Exception {
        mvc.perform(post("/admin/delete")
                .param("eventId", "1")
                .sessionAttr("role", USER_ROLE))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/access-denied"));

        verifyNoInteractions(eventService);
    }

    // ---- BAN / UNBAN ----
    @Test
    void banUser_asAdmin_success_setsFlashAndRedirects() throws Exception {
        mvc.perform(post("/admin/ban")
                .param("username", "u1")
                .param("reason", "testing")
                .sessionAttr("role", ADMIN_ROLE)
                .sessionAttr("username", "adminuser"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/manage-users"))
                .andExpect(flash().attribute("success", containsString("User banned: u1")));

        verify(userService).banUser("u1", "adminuser", "testing");
    }

    @Test
    void banUser_asAdmin_serviceThrows_setsErrorFlash() throws Exception {
        doThrow(new RuntimeException("failure")).when(userService).banUser(anyString(), anyString(), anyString());

        mvc.perform(post("/admin/ban")
                .param("username", "u1")
                .param("reason", "testing")
                .sessionAttr("role", ADMIN_ROLE)
                .sessionAttr("username", "adminuser"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/manage-users"))
                .andExpect(flash().attribute("error", containsString("Failed to ban user: failure")));

        verify(userService).banUser("u1", "adminuser", "testing");
    }

    @Test
    void banUser_asNonAdmin_redirectsToAccessDenied() throws Exception {
        mvc.perform(post("/admin/ban")
                .param("username", "u1")
                .sessionAttr("role", USER_ROLE))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/access-denied"));

        verifyNoInteractions(userService);
    }

    @Test
    void unbanUser_asAdmin_success_setsFlashAndRedirects() throws Exception {
        mvc.perform(post("/admin/unban")
                .param("username", "u1")
                .sessionAttr("role", ADMIN_ROLE)
                .sessionAttr("username", "adminuser"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/manage-users"))
                .andExpect(flash().attribute("success", containsString("User unbanned: u1")));

        verify(userService).unbanUser("u1", "adminuser");
    }

    @Test
    void unbanUser_asAdmin_serviceThrows_setsErrorFlash() throws Exception {
        doThrow(new RuntimeException("failure")).when(userService).unbanUser(anyString(), anyString());

        mvc.perform(post("/admin/unban")
                .param("username", "u1")
                .sessionAttr("role", ADMIN_ROLE)
                .sessionAttr("username", "adminuser"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/manage-users"))
                .andExpect(flash().attribute("error", containsString("Failed to unban user: failure")));

        verify(userService).unbanUser("u1", "adminuser");
    }

    @Test
    void unbanUser_asNonAdmin_redirectsToAccessDenied() throws Exception {
        mvc.perform(post("/admin/unban")
                .param("username", "u1")
                .sessionAttr("role", USER_ROLE))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/access-denied"));

        verifyNoInteractions(userService);
    }

    // ---- UI ELEMENTS (Thymeleaf) ----
    @Test
    void manageUsersPage_displaysBanUnbanButtons() throws Exception {
        User activeUser = user("u1", "u1@example.com", Role.USER);
        User bannedUser = user("u2", "u2@example.com", Role.USER);
        bannedUser.setBanned(true);

        when(userService.getRegularUsers()).thenReturn(List.of(activeUser, bannedUser));

        mvc.perform(get("/admin/manage-users").sessionAttr("role", ADMIN_ROLE))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ban User")))
                .andExpect(content().string(containsString("Unban User")));
    }

    @Test
    void manageEventsPage_displaysDeleteButtons() throws Exception {
        Event event = mock(Event.class);
        when(event.getId()).thenReturn(1L);
        when(event.getTitle()).thenReturn("Test Event");
        when(event.getDate()).thenReturn(LocalDateTime.now());
        when(event.getLocation()).thenReturn("Melbourne");
        when(event.getCreatedBy()).thenReturn("organiser1");
        when(event.getDeleted()).thenReturn(false);

        when(eventService.getAllEventsIncludingAdminDeleted()).thenReturn(List.of(event));

        mvc.perform(get("/admin/manage-events").sessionAttr("role", ADMIN_ROLE))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Delete")));
    }

    // ---- USER MODAL VERIFICATION ----
    @Test
    void manageUsersPage_modalsArePresentForEachUser() throws Exception {
        User activeUser = user("u1", "u1@example.com", Role.USER);
        User bannedUser = user("u2", "u2@example.com", Role.USER);
        bannedUser.setBanned(true);

        when(userService.getRegularUsers()).thenReturn(List.of(activeUser, bannedUser));

        mvc.perform(get("/admin/manage-users").sessionAttr("role", ADMIN_ROLE))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("banModal0")))
                .andExpect(content().string(containsString("unbanModal1")));
    }

    // ---- EVENT MODAL VERIFICATION ----
    @Test
    void manageEventsPage_modalsArePresentForEachEvent() throws Exception {
        Event event1 = mock(Event.class);
        when(event1.getId()).thenReturn(1L);
        when(event1.getTitle()).thenReturn("Event One");
        when(event1.getDate()).thenReturn(LocalDateTime.now());
        when(event1.getLocation()).thenReturn("Melbourne");
        when(event1.getCreatedBy()).thenReturn("organiser1");
        when(event1.getDeleted()).thenReturn(false);

        Event event2 = mock(Event.class);
        when(event2.getId()).thenReturn(2L);
        when(event2.getTitle()).thenReturn("Event Two");
        when(event2.getDate()).thenReturn(LocalDateTime.now());
        when(event2.getLocation()).thenReturn("Sydney");
        when(event2.getCreatedBy()).thenReturn("organiser2");
        when(event2.getDeleted()).thenReturn(false);

        when(eventService.getAllEventsIncludingAdminDeleted()).thenReturn(List.of(event1, event2));

        mvc.perform(get("/admin/manage-events").sessionAttr("role", ADMIN_ROLE))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("deleteModal0")))
                .andExpect(content().string(containsString("deleteModal1")));
    }

    // ---- FLASH MESSAGE VERIFICATION ----
    @Test
    void manageUsersPage_displaysFlashMessages() throws Exception {
        User u1 = user("u1", "u1@example.com", Role.USER);
        when(userService.getRegularUsers()).thenReturn(List.of(u1));

        mvc.perform(get("/admin/manage-users")
                .sessionAttr("role", ADMIN_ROLE)
                .flashAttr("success", "Success message")
                .flashAttr("error", "Error message"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Success message")))
                .andExpect(content().string(containsString("Error message")));
    }

    @Test
    void manageEventsPage_displaysFlashMessages() throws Exception {
        Event event = mock(Event.class);
        when(event.getId()).thenReturn(1L);
        when(event.getTitle()).thenReturn("Event One");
        when(event.getDate()).thenReturn(LocalDateTime.now());
        when(event.getLocation()).thenReturn("Melbourne");
        when(event.getCreatedBy()).thenReturn("organiser1");
        when(event.getDeleted()).thenReturn(false);

        when(eventService.getAllEventsIncludingAdminDeleted()).thenReturn(List.of(event));

        mvc.perform(get("/admin/manage-events")
                .sessionAttr("role", ADMIN_ROLE)
                .flashAttr("success", "Event deleted")
                .flashAttr("error", "Failed to delete"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Event deleted")))
                .andExpect(content().string(containsString("Failed to delete")));
    }
}
