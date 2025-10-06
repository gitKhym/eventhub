package au.edu.rmit.sept.webapp.controllers;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;
import java.util.List;

import au.edu.rmit.sept.webapp.models.Feedback;
import au.edu.rmit.sept.webapp.models.Rsvp;
import au.edu.rmit.sept.webapp.services.FeedbackService;
import au.edu.rmit.sept.webapp.services.RsvpService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class OrganiserControllerTest {

        private static final String URL = "/organiser/rsvps-dashboard";
        private static final String ORG = "org1";

        @Autowired
        private MockMvc mvc;

        @MockBean
        private RsvpService rsvpService;

        
        @MockBean
        private FeedbackService feedbackService;

        private static Rsvp rsvp(long rsvpId, long eventId, String title, String name, String email, String status) {
                Rsvp r = new Rsvp();
                r.setRsvpId(rsvpId);
                r.setEventId(eventId);
                r.setEventTitle(title);
                r.setAttendeeName(name);
                r.setAttendeeEmail(email);
                r.setRsvpStatus(status);
                r.setRsvpAt(LocalDateTime.now());
                return r;
        }

        @Test
        void organiserHome_unauthenticated_redirectsToLogin() throws Exception {
                mvc.perform(get("/organiser"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/login"));

                verifyNoInteractions(rsvpService, feedbackService);
        }

        @Test
        void organiserHome_authenticated_rendersIndex_withName() throws Exception {
                mvc.perform(get("/organiser").sessionAttr("username", ORG))
                                .andExpect(status().isOk())
                                .andExpect(view().name("organiser/index"))
                                .andExpect(model().attribute("organiser", ORG));

                verifyNoInteractions(rsvpService, feedbackService);
        }

        @Test
        void unauthenticated_shouldRedirectToLogin_andNotCallService() throws Exception {
                mvc.perform(get(URL).param("eventId", "1"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/login"));
                verifyNoInteractions(rsvpService);
        }

        @Test
        void shouldRenderDashboard_andListRsvps_noFilters() throws Exception {
                var list = List.of(
                                rsvp(1, 100, "Disney Parade", "Mickey Mouse", "m@d.com", "GOING"),
                                rsvp(2, 200, "Castle Tour", "Minnie Mouse", "mm@d.com", "INTERESTED"));
                when(rsvpService.getByOrganiserAndEventIdAndFilters(eq(ORG), eq(1L), isNull(), isNull()))
                                .thenReturn(list);

                mvc.perform(get(URL)
                                .sessionAttr("username", ORG)
                                .param("eventId", "1"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("organiser/rsvps-dashboard"))
                                .andExpect(model().attribute("q", ""))
                                .andExpect(model().attribute("status", ""))
                                .andExpect(model().attribute("rsvps", hasSize(2)));

                verify(rsvpService, times(1)).getByOrganiserAndEventIdAndFilters(ORG, 1L, null, null);
                verifyNoMoreInteractions(rsvpService);
        }

        @Test
        void shouldFilterByQueryAndStatus_andEchoParams() throws Exception {
                var list = List.of(rsvp(3, 300, "Tech Meetup", "Mike", "mike@ex.com", "GOING"));
                when(rsvpService.getByOrganiserAndEventIdAndFilters(eq(ORG), eq(1L), eq("mike"), eq("GOING")))
                                .thenReturn(list);

                mvc.perform(get(URL)
                                .sessionAttr("username", ORG)
                                .param("eventId", "1")
                                .param("q", "mike")
                                .param("status", "GOING"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("organiser/rsvps-dashboard"))
                                .andExpect(model().attribute("q", "mike"))
                                .andExpect(model().attribute("status", "GOING"))
                                .andExpect(model().attribute("rsvps", hasSize(1)));

                verify(rsvpService).getByOrganiserAndEventIdAndFilters(ORG, 1L, "mike", "GOING");
                verifyNoMoreInteractions(rsvpService);
        }

        @Test
        void blankStatusParam_shouldPassNullToService_andEchoEmptyInModel() throws Exception {
                var list = List.of(rsvp(4, 400, "Board Games", "Bob", "bob@ex.com", "INTERESTED"));
                when(rsvpService.getByOrganiserAndEventIdAndFilters(eq(ORG), eq(1L), eq("bo"), isNull()))
                                .thenReturn(list);

                mvc.perform(get(URL)
                                .sessionAttr("username", ORG)
                                .param("eventId", "1")
                                .param("q", "bo")
                                .param("status", "   ")) // blank
                                .andExpect(status().isOk())
                                .andExpect(view().name("organiser/rsvps-dashboard"))
                                .andExpect(model().attribute("q", "bo"))
                                .andExpect(model().attribute("status", ""))
                                .andExpect(model().attribute("rsvps", hasSize(1)));

                verify(rsvpService).getByOrganiserAndEventIdAndFilters(ORG, 1L, "bo", null);
                verifyNoMoreInteractions(rsvpService);
        }

        @Test
        void blankQuery_shouldPassNullToService_andEchoEmptyInModel() throws Exception {
                var list = List.of(rsvp(5, 500, "Game Night", "Gus", "gus@ex.com", "GOING"));
                when(rsvpService.getByOrganiserAndEventIdAndFilters(eq(ORG), eq(1L), isNull(), eq("GOING")))
                                .thenReturn(list);

                mvc.perform(get(URL)
                                .sessionAttr("username", ORG)
                                .param("eventId", "1")
                                .param("q", "") 
                                .param("status", "GOING"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("organiser/rsvps-dashboard"))
                                .andExpect(model().attribute("q", ""))
                                .andExpect(model().attribute("status", "GOING"))
                                .andExpect(model().attribute("rsvps", hasSize(1)));

                verify(rsvpService).getByOrganiserAndEventIdAndFilters(ORG, 1L, null, "GOING");
                verifyNoMoreInteractions(rsvpService);
        }

        @Test
        void emptyList_shouldRender_andEchoParams() throws Exception {
                when(rsvpService.getByOrganiserAndFilters(eq(ORG), eq("x"), eq("whatever")))
                                .thenReturn(List.of());

                mvc.perform(get(URL)
                                .sessionAttr("username", ORG)
                                .param("eventId", "1")
                                .param("q", "x")
                                .param("status", "whatever"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("organiser/rsvps-dashboard"))
                                .andExpect(model().attribute("rsvps", hasSize(0)))
                                .andExpect(model().attribute("q", "x"))
                                .andExpect(model().attribute("status", "whatever"));

                verify(rsvpService).getByOrganiserAndEventIdAndFilters(ORG, 1L, "x", "whatever");
        }

        @Test
        void feedback_unauthenticated_redirectsToLogin() throws Exception {
                mvc.perform(get("/organiser/feedback"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

                verifyNoInteractions(feedbackService);
        }

        @Test
        void feedback_noFilters_renders_andEchoesEmpty() throws Exception {
                Feedback f = new Feedback();
                f.setUser("alice@ex.com");
                f.setEventID(100L);
                f.setRating(5);
                f.setComments("Great event!");

                when(feedbackService.findByOrganiserAndFilters(eq(ORG), isNull(), isNull()))
                .thenReturn(List.of(f));

                mvc.perform(get("/organiser/feedback").sessionAttr("username", ORG))
                .andExpect(status().isOk())
                .andExpect(view().name("organiser/feedback-dashboard"))
                .andExpect(model().attribute("q", ""))
                .andExpect(model().attribute("rating", "")) // controller echoes "" when null
                .andExpect(model().attribute("feedbacks", hasSize(1)));

                verify(feedbackService).findByOrganiserAndFilters(ORG, null, null);
                verifyNoMoreInteractions(feedbackService);
        }

        @Test
        void feedback_withFilters_trimsQuery_andPassesRating() throws Exception {
                Feedback f = new Feedback();
                f.setUser("mike@ex.com");
                f.setEventID(200L);
                f.setRating(4);
                f.setComments("Nice");

                when(feedbackService.findByOrganiserAndFilters(eq(ORG), eq("mike"), eq(4)))
                .thenReturn(List.of(f));

                mvc.perform(get("/organiser/feedback")
                        .sessionAttr("username", ORG)
                        .param("q", "mike")
                        .param("rating", "4"))
                .andExpect(status().isOk())
                .andExpect(view().name("organiser/feedback-dashboard"))
                .andExpect(model().attribute("q", "mike"))
                .andExpect(model().attribute("rating", 4))
                .andExpect(model().attribute("feedbacks", hasSize(1)));

                verify(feedbackService).findByOrganiserAndFilters(ORG, "mike", 4);
                verifyNoMoreInteractions(feedbackService);
        }

        @Test
        void feedback_blankQuery_passesNull_q_andEchoesEmpty() throws Exception {
                Feedback f = new Feedback();
                f.setUser("x@ex.com");
                f.setEventID(55L);
                f.setRating(5);
                f.setComments("Loved it");

                when(feedbackService.findByOrganiserAndFilters(eq(ORG), isNull(), eq(5)))
                .thenReturn(List.of(f));

                mvc.perform(get("/organiser/feedback")
                        .sessionAttr("username", ORG)
                        .param("q", "")
                        .param("rating", "5"))
                .andExpect(status().isOk())
                .andExpect(view().name("organiser/feedback-dashboard"))
                .andExpect(model().attribute("q", ""))
                .andExpect(model().attribute("rating", 5))
                .andExpect(model().attribute("feedbacks", hasSize(1)));

                verify(feedbackService).findByOrganiserAndFilters(ORG, null, 5);
                verifyNoMoreInteractions(feedbackService);
        }

        @Test
        void feedback_emptyList_renders() throws Exception {
                when(feedbackService.findByOrganiserAndFilters(eq(ORG), eq("x"), isNull()))
                .thenReturn(List.of());

                mvc.perform(get("/organiser/feedback")
                        .sessionAttr("username", ORG)
                        .param("q", "x"))
                .andExpect(status().isOk())
                .andExpect(view().name("organiser/feedback-dashboard"))
                .andExpect(model().attribute("q", "x"))
                .andExpect(model().attribute("rating", ""))
                .andExpect(model().attribute("feedbacks", hasSize(0)));

                verify(feedbackService).findByOrganiserAndFilters(ORG, "x", null);
                verifyNoMoreInteractions(feedbackService);
        }

        @Test
        void organiserHome_blankUsername_redirectsToLogin() throws Exception {
        mvc.perform(get("/organiser").sessionAttr("username", "   ")) // blank spaces
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(rsvpService, feedbackService);
        }

        @Test
        void rsvpsDashboard_blankUsername_redirectsToLogin() throws Exception {
        mvc.perform(get("/organiser/rsvps-dashboard").sessionAttr("username", "").param("eventId", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(rsvpService);
        }

        @Test
        void feedbackDashboard_blankUsername_redirectsToLogin() throws Exception {
        mvc.perform(get("/organiser/feedback").sessionAttr("username", "   "))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(feedbackService);
        }
}
