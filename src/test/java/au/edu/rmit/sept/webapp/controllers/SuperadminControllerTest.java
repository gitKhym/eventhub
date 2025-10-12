package au.edu.rmit.sept.webapp.controllers;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;

import au.edu.rmit.sept.webapp.models.User;
import au.edu.rmit.sept.webapp.models.Role;
import au.edu.rmit.sept.webapp.services.UserService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class SuperadminControllerTest {

    private static final String SUPERADMIN_ROLE = "SUPERADMIN";
    private static final String ADMIN_ROLE = "ADMIN";

    @Autowired
    private MockMvc mvc;

    @MockBean
    private UserService userService;

    private static User user(String username, String email, Role role) {
        return new User(username, email, "password", role); // dummy password
    }

    @Test
    void dashboard_asSuperadmin_rendersDashboard() throws Exception {
        var admins = List.of(
                user("admin1", "a1@test.com", Role.ADMIN),
                user("admin2", "a2@test.com", Role.ADMIN));
        when(userService.findByRole(Role.ADMIN)).thenReturn(admins);

        mvc.perform(get("/superadmin/dashboard").sessionAttr("role", SUPERADMIN_ROLE))
                .andExpect(status().isOk())
                .andExpect(view().name("superadmin/dashboard"))
                .andExpect(model().attribute("admins", hasSize(2)));

        verify(userService, times(1)).findByRole(Role.ADMIN);
        verifyNoMoreInteractions(userService);
    }

    @Test
    void dashboard_asNonSuperadmin_redirectsToAccessDenied() throws Exception {
        mvc.perform(get("/superadmin/dashboard").sessionAttr("role", ADMIN_ROLE))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/superadmin/access-denied"));

        verifyNoInteractions(userService);
    }

    @Test
    void createAdmin_asSuperadmin_success() throws Exception {
        mvc.perform(post("/superadmin/create-admin")
                .param("username", "newadmin")
                .param("email", "new@admin.com")
                .param("password", "secret")
                .sessionAttr("role", SUPERADMIN_ROLE))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/superadmin/dashboard"));

        verify(userService).createAdmin("newadmin", "new@admin.com", "secret");
        verifyNoMoreInteractions(userService);
    }

    @Test
    void createAdmin_asNonSuperadmin_redirectsToAccessDenied() throws Exception {
        mvc.perform(post("/superadmin/create-admin")
                .param("username", "newadmin")
                .param("email", "new@admin.com")
                .param("password", "secret")
                .sessionAttr("role", ADMIN_ROLE))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/superadmin/access-denied"));

        verifyNoInteractions(userService);
    }

    @Test
    void createAdmin_whenServiceThrowsException_addsErrorToModel() throws Exception {
        doThrow(new RuntimeException("Something went wrong"))
                .when(userService).createAdmin(anyString(), anyString(), anyString());

        mvc.perform(post("/superadmin/create-admin")
                .param("username", "newadmin")
                .param("email", "new@admin.com")
                .param("password", "secret")
                .sessionAttr("role", SUPERADMIN_ROLE))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/superadmin/dashboard"));

        verify(userService).createAdmin("newadmin", "new@admin.com", "secret");
        verifyNoMoreInteractions(userService);
    }

    @Test
    void accessDenied_rendersTemplate() throws Exception {
        mvc.perform(get("/superadmin/access-denied"))
                .andExpect(status().isOk())
                .andExpect(view().name("superadmin/access-denied"));
    }

    @Test
    void showManageAdmins_returnsAdminListAndView() throws Exception {
        var admins = List.of(
                new User("admin1", "admin1@example.com", "pass", Role.ADMIN),
                new User("admin2", "admin2@example.com", "pass", Role.ADMIN)
        );

        when(userService.findByRole(Role.ADMIN)).thenReturn(admins);

        mvc.perform(get("/superadmin/manage-admins"))
                .andExpect(status().isOk())
                .andExpect(view().name("superadmin/manage-admins"))
                .andExpect(model().attributeExists("admins"))
                .andExpect(model().attribute("admins", hasSize(2)));

        verify(userService).findByRole(Role.ADMIN);
        verifyNoMoreInteractions(userService);
    }

    // NEW TESTS FOR /create-admin (GET)
    @Test
    void showCreateAdminForm_asSuperadmin_rendersForm() throws Exception {
        mvc.perform(get("/superadmin/create-admin")
                .sessionAttr("role", SUPERADMIN_ROLE))
                .andExpect(status().isOk())
                .andExpect(view().name("superadmin/create-admin"));
    }

    @Test
    void showCreateAdminForm_asNonSuperadmin_redirectsToAccessDenied() throws Exception {
        mvc.perform(get("/superadmin/create-admin")
                .sessionAttr("role", ADMIN_ROLE))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/superadmin/access-denied"));
    }

    // NEW TESTS FOR /remove-admin (POST)
    @Test
    void removeAdmin_asSuperadmin_deletesAdminAndRedirects() throws Exception {
        mvc.perform(post("/superadmin/remove-admin")
                .param("username", "adminToRemove")
                .sessionAttr("role", SUPERADMIN_ROLE))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/superadmin/manage-admins"));

        verify(userService).deleteAdminByUsername("adminToRemove");
        verifyNoMoreInteractions(userService);
    }

    @Test
    void removeAdmin_asNonSuperadmin_redirectsToAccessDenied() throws Exception {
        mvc.perform(post("/superadmin/remove-admin")
                .param("username", "adminToRemove")
                .sessionAttr("role", ADMIN_ROLE))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/superadmin/access-denied"));

        verifyNoInteractions(userService);
    }

    @Test
    void removeAdmin_whenServiceThrowsError_redirectsWithErrorMessage() throws Exception {
        doThrow(new RuntimeException("Delete failed"))
                .when(userService).deleteAdminByUsername("adminToRemove");

        mvc.perform(post("/superadmin/remove-admin")
                .param("username", "adminToRemove")
                .sessionAttr("role", SUPERADMIN_ROLE))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/superadmin/manage-admins"));

        verify(userService).deleteAdminByUsername("adminToRemove");
        verifyNoMoreInteractions(userService);
    }
}
