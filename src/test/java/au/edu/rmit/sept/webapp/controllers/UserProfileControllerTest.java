package au.edu.rmit.sept.webapp.controllers;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.repositories.RsvpRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Collections;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class UserProfileControllerTest {

        private MockMvc mockMvc;

        @Mock
        private RsvpRepository rsvpRepository;

        @InjectMocks
        private UserProfileController userProfileController;

        private MockHttpSession session;

        @BeforeEach
        void setup() {
                MockitoAnnotations.openMocks(this);
                mockMvc = MockMvcBuilders.standaloneSetup(userProfileController).build();

                // mock a valid logged-in session
                session = new MockHttpSession();
                session.setAttribute("username", "Moey");
                session.setAttribute("email", "1@email.com");
        }

        @Test
        void shouldReturnProfileViewAndModelAttributes() throws Exception {
                // mock repo behaviour
                when(rsvpRepository.findByUserEmail("1@email.com"))
                        .thenReturn(Collections.singletonList(new Event()));
                when(rsvpRepository.countTotalRsvpsByOrganiser("Moey"))
                        .thenReturn(3);

                mockMvc.perform(get("/profile").session(session))
                        .andExpect(status().isOk())
                        .andExpect(view().name("profile/profile"))
                        .andExpect(model().attributeExists(
                                "user", "rsvpEvents", "badges", "totalRsvps",
                                "currentMonth", "currentYear", "yearMonth"))
                        .andExpect(model().attribute("totalRsvps", 3))
                        .andExpect(model().attributeExists("badges"))
                        .andExpect(model().attribute("badges", List.of("🥉 Bronze", "🥈 Silver")));

                verify(rsvpRepository).findByUserEmail("1@email.com");
                verify(rsvpRepository).countTotalRsvpsByOrganiser("Moey");
        }

        @Test
        void shouldRedirectToLoginIfNoEmail() throws Exception {
                MockHttpSession emptySession = new MockHttpSession();

                mockMvc.perform(get("/profile").session(emptySession))
                        .andExpect(status().is3xxRedirection())
                        .andExpect(redirectedUrl("/login"));
        }

        @Test
        void shouldShowBronzeBadgeForOneRsvp() throws Exception {
                when(rsvpRepository.findByUserEmail("1@email.com"))
                        .thenReturn(Collections.emptyList());
                when(rsvpRepository.countTotalRsvpsByOrganiser("Moey"))
                        .thenReturn(1);

                mockMvc.perform(get("/profile").session(session))
                        .andExpect(status().isOk())
                        .andExpect(model().attribute("badges", List.of("🥉 Bronze")));
        }

        @Test
        void shouldShowAllBadgesForFiveRsvps() throws Exception {
                when(rsvpRepository.findByUserEmail("1@email.com"))
                        .thenReturn(Collections.emptyList());
                when(rsvpRepository.countTotalRsvpsByOrganiser("Moey"))
                        .thenReturn(5);

                mockMvc.perform(get("/profile").session(session))
                        .andExpect(status().isOk())
                        .andExpect(model().attribute("badges", List.of("🥉 Bronze", "🥈 Silver", "🥇 Gold")));
        }

        @Test
        void shouldShowNoBadgesForZeroRsvps() throws Exception {
                when(rsvpRepository.findByUserEmail("1@email.com"))
                        .thenReturn(Collections.emptyList());
                when(rsvpRepository.countTotalRsvpsByOrganiser("Moey"))
                        .thenReturn(0);

                mockMvc.perform(get("/profile").session(session))
                        .andExpect(status().isOk())
                        .andExpect(model().attribute("badges", List.of()));
        }

        @Test
        void shouldRedirectToLoginIfEmailEmpty() throws Exception {
                MockHttpSession emptyEmailSession = new MockHttpSession();
                emptyEmailSession.setAttribute("username", "Moey");
                emptyEmailSession.setAttribute("email", ""); // empty string triggers second branch

                mockMvc.perform(get("/profile").session(emptyEmailSession))
                        .andExpect(status().is3xxRedirection())
                        .andExpect(redirectedUrl("/login"));
        }

        @Test
        void shouldHandleMonthAndYearParams() throws Exception {
        when(rsvpRepository.findByUserEmail("1@email.com"))
                .thenReturn(Collections.emptyList());
        when(rsvpRepository.countTotalRsvpsByOrganiser("Moey"))
                .thenReturn(2);

        mockMvc.perform(get("/profile")
                .param("month", "10")
                .param("year", "2025")
                .session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("profile/profile"))
                .andExpect(model().attribute("totalRsvps", 2));
        }
}
