package au.edu.rmit.sept.webapp.controllers;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.hamcrest.Matchers.*;

@SpringBootTest
@AutoConfigureMockMvc  
public class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthController authController;

    @Value("${spring.datasource.url}")
    private String jdbcUrl;

    @Value("${spring.datasource.username:}")
    private String jdbcUser;

    @Value("${spring.datasource.password:}")
    private String jdbcPass;


    private static String uniq() {
        return String.valueOf(System.nanoTime());
    }

    @Test
    public void shouldLaunchHomePageAndNavigateToRegister() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("welcome/welcome"));
    }

    @Test
    public void shouldShowRegisterPage() throws Exception {
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("register/register"));
    }

    @Test
    public void shouldRegisterUserAccountSuccessfully() throws Exception {
        String u = uniq();
        mockMvc.perform(post("/register")
                .param("username", "testuser_" + u)
                .param("email", "testuser_" + u + "@test.com")
                .param("password", "TestPass123!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    @Test
    public void shouldShowErrorForDuplicateEmail() throws Exception {
        mockMvc.perform(post("/register")
                .param("username", "newuser")
                .param("email", "testuser@test.com") 
                .param("password", "TestPass123!"))
                .andExpect(status().isOk())
                .andExpect(view().name("register/register"))
                .andExpect(model().attributeExists("registrationError"))
                .andExpect(model().attribute("registrationError", "Email already in use"));
    }

    @Test
    public void shouldShowErrorForDuplicateUsername() throws Exception {
        mockMvc.perform(post("/register")
                .param("username", "testuser") 
                .param("email", "newemail@test.com")
                .param("password", "TestPass123!"))
                .andExpect(status().isOk())
                .andExpect(view().name("register/register"))
                .andExpect(model().attributeExists("registrationError"))
                .andExpect(model().attribute("registrationError", "Username already in use"));
    }

    @Test
    public void shouldShowLoginPage() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login/login"));
    }

    @Test
    public void shouldRejectLoginWithInvalidCredentials() throws Exception {
        mockMvc.perform(post("/login")
                .param("email", "nonexistent@test.com")
                .param("password", "wrongpass"))
                .andExpect(status().isOk())
                .andExpect(view().name("login/login"))
                .andExpect(model().attributeExists("loginError"))
                .andExpect(model().attribute("loginError", "Invalid email or password."));
    }

    @Test
    public void shouldRedirectUserLoginToHome() throws Exception {
        String u = uniq();
        String email = "loginuser_" + u + "@test.com";
        String pass = "ValidPass1!";

        mockMvc.perform(post("/register")
                .param("username", "loginuser_" + u)
                .param("email", email)
                .param("password", pass))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/login")
                .param("email", email)
                .param("password", pass))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    @Test
    public void shouldLogoutAndRedirectToLogin() throws Exception {
        mockMvc.perform(get("/logout"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout"));
    }

    @Test
    public void shouldRejectWeakPassword() throws Exception {
        mockMvc.perform(post("/register")
                .param("username", "weakuser")
                .param("email", "weakuser@test.com")
                .param("password", "short"))
                .andExpect(status().isOk())
                .andExpect(view().name("register/register"))
                .andExpect(model().attributeExists("registrationError"))
                .andExpect(model().attribute("registrationError",
                        "Password must be at least 8 characters, contain a number, both lower and uppercase letters, and a special character."));
    }

    @Test
    public void shouldRedirectAdminToAdminDashboard() throws Exception {
        String u = uniq();
        String email = "admin1_" + u + "@test.com";
        String pass = "AdminGood1!";

        mockMvc.perform(post("/register")
                .param("username", "admin1_" + u)
                .param("email", email)
                .param("password", pass))
                .andExpect(status().is3xxRedirection());

        forceRoleOutsideTx(email, "ADMIN");

        mockMvc.perform(post("/login")
                .param("email", email)
                .param("password", pass))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard"));
    }

    private void forceRoleOutsideTx(String email, String role) throws Exception {
    try (Connection c = DriverManager.getConnection(jdbcUrl, jdbcUser, jdbcPass)) {
        c.setAutoCommit(true); 
        try (PreparedStatement ps = c.prepareStatement("UPDATE users SET role = ? WHERE email = ?")) {
            ps.setString(1, role);
            ps.setString(2, email);
            ps.executeUpdate();
        }
    }
}


    @Test
    public void shouldRedirectSuperadminToSuperadminDashboard() throws Exception {
        String u = uniq();
        String email = "sadmin_" + u + "@test.com";
        String pass = "RootGood1!";

        mockMvc.perform(post("/register")
                .param("username", "sadmin_" + u)
                .param("email", email)
                .param("password", pass))
                .andExpect(status().is3xxRedirection());

        forceRoleOutsideTx(email, "SUPERADMIN");

        mockMvc.perform(post("/login")
                .param("email", email)
                .param("password", pass))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/superadmin/dashboard"));
    }


    @Test
    public void shouldRejectLoginWhenPasswordLengthDiffers() throws Exception {
        String u = uniq();
        String email = "lenuser_" + u + "@test.com";

        mockMvc.perform(post("/register")
                .param("username", "lenuser_" + u)
                .param("email", email)
                .param("password", "LengthOK1!"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/login")
                .param("email", email)
                .param("password", "Nope1!"))
                .andExpect(status().isOk())
                .andExpect(view().name("login/login"))
                .andExpect(model().attributeExists("loginError"));
    }

    @Test
    public void shouldRejectLoginWhenPasswordSameLengthButWrongChars() throws Exception {
        String u = uniq();
        String email = "sameuser_" + u + "@test.com";
        String real = "Abcd1234!?"; 

        mockMvc.perform(post("/register")
                .param("username", "sameuser_" + u)
                .param("email", email)
                .param("password", real))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/login")
                .param("email", email)
                .param("password", "Zbcd1234??")) 
                .andExpect(status().isOk())
                .andExpect(view().name("login/login"))
                .andExpect(model().attributeExists("loginError"));
    }


    @Test
    public void shouldRejectPasswordWithoutDigit() throws Exception {
        mockMvc.perform(post("/register")
                .param("username", "nodigit")
                .param("email", "nodigit@test.com")
                .param("password", "NoDigits!")) 
                .andExpect(status().isOk())
                .andExpect(view().name("register/register"))
                .andExpect(model().attributeExists("registrationError"));
    }

    @Test
    public void shouldRejectPasswordWithoutUppercase() throws Exception {
        mockMvc.perform(post("/register")
                .param("username", "noupper")
                .param("email", "noupper@test.com")
                .param("password", "lowercase1!")) 
                .andExpect(status().isOk())
                .andExpect(view().name("register/register"))
                .andExpect(model().attributeExists("registrationError"));
    }

    @Test
    public void shouldRejectPasswordWithoutLowercase() throws Exception {
        mockMvc.perform(post("/register")
                .param("username", "nolower")
                .param("email", "nolower@test.com")
                .param("password", "ALLUPPER1!")) 
                .andExpect(status().isOk())
                .andExpect(view().name("register/register"))
                .andExpect(model().attributeExists("registrationError"));
    }

    @Test
    public void shouldRejectPasswordWithoutSpecialChar() throws Exception {
        mockMvc.perform(post("/register")
                .param("username", "nospecial")
                .param("email", "nospecial@test.com")
                .param("password", "Abcdefg1")) // no special char
                .andExpect(status().isOk())
                .andExpect(view().name("register/register"))
                .andExpect(model().attributeExists("registrationError"));
    }

    @Test
    public void shouldAcceptBoundaryEightCharStrongPassword() throws Exception {
        String u = uniq();
        mockMvc.perform(post("/register")
                .param("username", "edgeok_" + u)
                .param("email", "edgeok_" + u + "@test.com")
                .param("password", "Aa1!aaaa")) 
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

@Test
public void shouldShowRegisterErrorWhenSaveThrowsDueToColumnOverflow() throws Exception {
    String u = uniq();
    String longUsername = "u".repeat(300);

    mockMvc.perform(post("/register")
            .param("username", longUsername)
            .param("email", "boom_" + u + "@test.com")
            .param("password", "Aa1!aaaa"))
        .andExpect(status().isOk())
        .andExpect(view().name("register/register"))
        .andExpect(model().attributeExists("registrationError"))
        .andExpect(model().attribute("registrationError", "Registration failed. Please try again."));
}

@Test
public void helpers_shouldCoverNullAndEqualPaths() {
    Boolean pwdNull = ReflectionTestUtils.invokeMethod(authController, "isValidPassword", new Object[]{null});
    org.junit.jupiter.api.Assertions.assertNotNull(pwdNull);
    org.junit.jupiter.api.Assertions.assertFalse(pwdNull);

    Boolean se1 = ReflectionTestUtils.invokeMethod(authController, "safeEquals", new Object[]{null, "x"});
    Boolean se2 = ReflectionTestUtils.invokeMethod(authController, "safeEquals", new Object[]{"x", null});
    Boolean se3 = ReflectionTestUtils.invokeMethod(authController, "safeEquals", new Object[]{"", ""});
    Boolean se4 = ReflectionTestUtils.invokeMethod(authController, "safeEquals", new Object[]{"Abc123!@", "Abc123!@"});

    org.junit.jupiter.api.Assertions.assertFalse(se1);
    org.junit.jupiter.api.Assertions.assertFalse(se2);
    org.junit.jupiter.api.Assertions.assertTrue(se3);
    org.junit.jupiter.api.Assertions.assertTrue(se4);
}

    @Test
    public void register_shouldSetSessionAttributes() throws Exception {
        String u = uniq();
        String username = "sessuser_" + u;
        String email = username + "@test.com";
        String pass = "SessPass1!";

        mockMvc.perform(post("/register")
                .param("username", username)
                .param("email", email)
                .param("password", pass))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andExpect(request().sessionAttribute("username", is(username)))
                .andExpect(request().sessionAttribute("email", is(email)))
                .andExpect(request().sessionAttribute("role", is("USER")));
    }

    @Test
    public void login_shouldSetSessionAttributes() throws Exception {
        String u = uniq();
        String username = "login_sess_" + u;
        String email = username + "@test.com";
        String pass = "LoginPass1!";

        // register first
        mockMvc.perform(post("/register")
                .param("username", username)
                .param("email", email)
                .param("password", pass))
                .andExpect(status().is3xxRedirection());

        // login
        mockMvc.perform(post("/login")
                .param("email", email)
                .param("password", pass))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andExpect(request().sessionAttribute("username", is(username)))
                .andExpect(request().sessionAttribute("email", is(email)))
                .andExpect(request().sessionAttribute("role", is("USER")));
    }

}
