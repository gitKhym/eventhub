package au.edu.rmit.sept.webapp.controllers;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;

import au.edu.rmit.sept.webapp.models.User;
import au.edu.rmit.sept.webapp.models.Role;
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

    @Test
    void dashboard_asAdmin_rendersDashboard() throws Exception {
        when(eventService.getAllEvents()).thenReturn(List.of());
        when(userService.getRegularUsers()).thenReturn(List.of(user("u1", "u1@test.com", Role.USER)));

        mvc.perform(get("/admin/dashboard").sessionAttr("role", ADMIN_ROLE))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/dashboard"))
                .andExpect(model().attributeExists("events"))
                .andExpect(model().attributeExists("users"));

        verify(eventService).getAllEvents();
        verify(userService).getRegularUsers();
        verifyNoMoreInteractions(eventService, userService);
    }

    @Test
    void dashboard_asNonAdmin_redirectsToAccessDenied() throws Exception {
        mvc.perform(get("/admin/dashboard").sessionAttr("role", USER_ROLE))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/access-denied"));
        verifyNoInteractions(eventService, userService);
    }

    @Test
    void ban_asAdmin_callsServiceAndRedirects() throws Exception {
        mvc.perform(post("/admin/ban")
                .param("username", "u1")
                .param("reason", "test")
                .sessionAttr("role", ADMIN_ROLE)
                .sessionAttr("username", "adminuser"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard"));

        verify(userService).banUser("u1", "adminuser", "test");
        verifyNoMoreInteractions(userService);
    }

    @Test
    void ban_asNonAdmin_redirectsToAccessDenied() throws Exception {
        mvc.perform(post("/admin/ban").param("username", "u1").sessionAttr("role", USER_ROLE))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/access-denied"));
        verifyNoInteractions(userService);
    }

    @Test
    void unban_asAdmin_callsServiceAndRedirects() throws Exception {
        mvc.perform(post("/admin/unban").param("username", "u1").sessionAttr("role", ADMIN_ROLE)
                .sessionAttr("username", "adminuser"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/admin/dashboard"));

        verify(userService).unbanUser("u1", "adminuser");
        verifyNoMoreInteractions(userService);
    }

    @Test
    void unban_asNonAdmin_redirectsToAccessDenied() throws Exception {
        mvc.perform(post("/admin/unban").param("username", "u1").sessionAttr("role", USER_ROLE))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/access-denied"));
        verifyNoInteractions(userService);
    }

    @Test
    void ban_whenServiceThrows_redirectsAndDoesNotCrash() throws Exception {
        doThrow(new RuntimeException("fail")).when(userService).banUser(anyString(), anyString(), anyString());

        mvc.perform(post("/admin/ban").param("username", "u1").param("reason", "r").sessionAttr("role", ADMIN_ROLE)
                .sessionAttr("username", "adminuser"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/admin/dashboard"));

        verify(userService).banUser("u1", "adminuser", "r");
    }

}
