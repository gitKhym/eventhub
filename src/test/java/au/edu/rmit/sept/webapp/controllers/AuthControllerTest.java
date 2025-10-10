package au.edu.rmit.sept.webapp.controllers;

import au.edu.rmit.sept.webapp.models.Role;
import au.edu.rmit.sept.webapp.models.User;
import au.edu.rmit.sept.webapp.services.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.ui.Model;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class AuthControllerTest {

    @Autowired
    private AuthController authController;

    @Autowired
    private MockMvc mvc;

    @MockBean
    private UserService userService;

    private static String uniq() {
        return String.valueOf(System.nanoTime());
    }

    // --- Registration Tests ---

    @Test
    public void shouldShowRegisterPage() throws Exception {
        mvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("register/register"));
    }

    @Test
    public void shouldRegisterUserSuccessfully() throws Exception {
        String u = uniq();
        String username = "user_" + u;
        String email = "user_" + u + "@test.com";

        // Mock uniqueness checks
        when(userService.findByEmail(email)).thenReturn(null);
        when(userService.findByUsername(username)).thenReturn(null);

        mvc.perform(post("/register")
                .param("username", username)
                .param("email", email)
                .param("password", "StrongPass1!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andExpect(request().sessionAttribute("username", is(username)))
                .andExpect(request().sessionAttribute("email", is(email)))
                .andExpect(request().sessionAttribute("role", is("USER")));
    }

    @Test
    public void shouldShowErrorForDuplicateEmail() throws Exception {
        String email = "existing@test.com";
        when(userService.findByEmail(email)).thenReturn(new User("other", email, "pw", Role.USER));

        mvc.perform(post("/register")
                .param("username", "newuser")
                .param("email", email)
                .param("password", "StrongPass1!"))
                .andExpect(status().isOk())
                .andExpect(view().name("register/register"))
                .andExpect(model().attribute("registrationError", "Email already in use"));
    }

    @Test
    public void shouldShowErrorForDuplicateUsername() throws Exception {
        String username = "existinguser";
        when(userService.findByUsername(username)).thenReturn(new User(username, "other@test.com", "pw", Role.USER));

        mvc.perform(post("/register")
                .param("username", username)
                .param("email", "new@test.com")
                .param("password", "StrongPass1!"))
                .andExpect(status().isOk())
                .andExpect(view().name("register/register"))
                .andExpect(model().attribute("registrationError", "Username already in use"));
    }

    @Test
    public void shouldRejectWeakPassword() throws Exception {
        mvc.perform(post("/register")
                .param("username", "weakuser")
                .param("email", "weak@test.com")
                .param("password", "short"))
                .andExpect(status().isOk())
                .andExpect(view().name("register/register"))
                .andExpect(model().attributeExists("registrationError"));
    }

    // --- Login Tests ---

    @Test
    public void shouldShowLoginPage() throws Exception {
        mvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login/login"));
    }

    @Test
    public void shouldRejectLoginWithInvalidCredentials() throws Exception {
        when(userService.findByEmail("notfound@test.com")).thenReturn(null);

        mvc.perform(post("/login")
                .param("email", "notfound@test.com")
                .param("password", "pw"))
                .andExpect(status().isOk())
                .andExpect(view().name("login/login"))
                .andExpect(model().attribute("loginError", containsString("Invalid email or password.")));
    }

    @Test
    public void login_bannedUser_showsLoginError() throws Exception {
        User bannedUser = new User("banned", "banned@test.com", "pw", Role.USER);
        bannedUser.setBanned(true);

        when(userService.findByEmail("banned@test.com")).thenReturn(bannedUser);

        mvc.perform(post("/login")
                .param("email", "banned@test.com")
                .param("password", "pw"))
                .andExpect(status().isOk())
                .andExpect(view().name("login/login"))
                .andExpect(model().attribute("loginError", containsString(
                        "Your account has been banned. Contact support for more information.")));
    }

    @Test
    public void login_regularUser_redirectsHome() throws Exception {
        User user = new User("user", "user@test.com", "pw", Role.USER);
        when(userService.findByEmail("user@test.com")).thenReturn(user);

        mvc.perform(post("/login")
                .param("email", "user@test.com")
                .param("password", "pw"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andExpect(request().sessionAttribute("username", is("user")))
                .andExpect(request().sessionAttribute("email", is("user@test.com")))
                .andExpect(request().sessionAttribute("role", is("USER")));
    }

    @Test
    public void login_admin_redirectsAdminDashboard() throws Exception {
        User admin = new User("admin", "admin@test.com", "pw", Role.ADMIN);
        when(userService.findByEmail("admin@test.com")).thenReturn(admin);

        mvc.perform(post("/login")
                .param("email", "admin@test.com")
                .param("password", "pw"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard"))
                .andExpect(request().sessionAttribute("role", is("ADMIN")));
    }

    @Test
    public void login_superadmin_redirectsSuperadminDashboard() throws Exception {
        User sa = new User("superadmin", "sa@test.com", "pw", Role.SUPERADMIN);
        when(userService.findByEmail("sa@test.com")).thenReturn(sa);

        mvc.perform(post("/login")
                .param("email", "sa@test.com")
                .param("password", "pw"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/superadmin/dashboard"))
                .andExpect(request().sessionAttribute("role", is("SUPERADMIN")));
    }

    // --- Logout ---

    @Test
    public void shouldLogoutAndRedirectToLogin() throws Exception {
        mvc.perform(get("/logout"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout"));
    }

    // --- isValidPassword false branches ---
    @Test
    void isValidPassword_shouldReturnFalseForNull() {
        boolean result = ReflectionTestUtils.invokeMethod(authController, "isValidPassword", (Object) null);
        assertFalse(result);
    }

    @Test
    void isValidPassword_shouldReturnFalseForTooShort() {
        boolean result = ReflectionTestUtils.invokeMethod(authController, "isValidPassword", "Ab1!");
        assertFalse(result);
    }

    @Test
    void isValidPassword_shouldReturnFalseMissingDigit() {
        boolean result = ReflectionTestUtils.invokeMethod(authController, "isValidPassword", "Abcdefg!");
        assertFalse(result);
    }

    @Test
    void isValidPassword_shouldReturnFalseMissingUppercase() {
        boolean result = ReflectionTestUtils.invokeMethod(authController, "isValidPassword", "abcdefg1!");
        assertFalse(result);
    }

    @Test
    void isValidPassword_shouldReturnFalseMissingLowercase() {
        boolean result = ReflectionTestUtils.invokeMethod(authController, "isValidPassword", "ABCDEFG1!");
        assertFalse(result);
    }

    @Test
    void isValidPassword_shouldReturnFalseMissingSpecialChar() {
        boolean result = ReflectionTestUtils.invokeMethod(authController, "isValidPassword", "Abcdefg1");
        assertFalse(result);
    }

    // --- safeEquals false branches ---
    @Test
    void safeEquals_shouldReturnFalseForNullA() {
        boolean result = ReflectionTestUtils.invokeMethod(authController, "safeEquals", (Object) null, "x");
        assertFalse(result);
    }

    @Test
    void safeEquals_shouldReturnFalseForNullB() {
        boolean result = ReflectionTestUtils.invokeMethod(authController, "safeEquals", "x", null);
        assertFalse(result);
    }

    @Test
    void safeEquals_shouldReturnFalseForDifferentLength() {
        boolean result = ReflectionTestUtils.invokeMethod(authController, "safeEquals", "abc", "abcd");
        assertFalse(result);
    }

    @Test
    void safeEquals_shouldReturnFalseForSameLengthDifferentChars() {
        boolean result = ReflectionTestUtils.invokeMethod(authController, "safeEquals", "abc", "abd");
        assertFalse(result);
    }

    // --- handleRegister exception branch ---
    @Test
    void handleRegister_shouldReturnRegisterPageWhenSaveThrows() {
        String username = "testuser";
        String email = "testuser@test.com";
        String password = "Abcdef1!";

        // Mock model and session
        Model model = mock(Model.class);
        MockHttpSession session = new MockHttpSession();

        // mock uniqueness checks
        when(userService.findByEmail(email)).thenReturn(null);
        when(userService.findByUsername(username)).thenReturn(null);

        // mock save to throw exception
        doThrow(new RuntimeException("DB error")).when(userService).save(any());

        String viewName = authController.handleRegister(username, email, password, model, session);

        verify(model).addAttribute("registrationError", "Registration failed. Please try again.");
        assertTrue(viewName.equals("register/register"));
    }
}
