package au.edu.rmit.sept.webapp.controllers;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc  // Changed from @AutoConfigureWebMvc
@Transactional
public class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    public void shouldLaunchHomePageAndNavigateToRegister() throws Exception {
        // Launch home page
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("welcome/welcome"));
    }

    @Test
    public void shouldShowRegisterPage() throws Exception {
        // Navigate to register page
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("register/register"));
    }

    @Test
    public void shouldRegisterUserAccountSuccessfully() throws Exception {
        // Register a new user account
        mockMvc.perform(post("/register")
                .param("username", "testuser123")
                .param("email", "testuser123@test.com")
                .param("password", "TestPass123!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    @Test
    public void shouldShowErrorForDuplicateEmail() throws Exception {
        // Try to register with existing email
        mockMvc.perform(post("/register")
                .param("username", "newuser")
                .param("email", "testuser@test.com") // This email exists in test data
                .param("password", "TestPass123!"))
                .andExpect(status().isOk())
                .andExpect(view().name("register/register"))
                .andExpect(model().attributeExists("registrationError"))
                .andExpect(model().attribute("registrationError", "Email already in use"));
    }

    @Test
    public void shouldShowErrorForDuplicateUsername() throws Exception {
        // Try to register with existing username
        mockMvc.perform(post("/register")
                .param("username", "testuser") // This username exists in test data
                .param("email", "newemail@test.com")
                .param("password", "TestPass123!"))
                .andExpect(status().isOk())
                .andExpect(view().name("register/register"))
                .andExpect(model().attributeExists("registrationError"))
                .andExpect(model().attribute("registrationError", "Username already in use"));
    }
}
