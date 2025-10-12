package au.edu.rmit.sept.webapp.controllers;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.springframework.test.web.servlet.MvcResult;
import java.nio.charset.StandardCharsets;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import au.edu.rmit.sept.webapp.models.AttendeeRow;
import au.edu.rmit.sept.webapp.models.Feedback;
import au.edu.rmit.sept.webapp.models.Rsvp;
import au.edu.rmit.sept.webapp.services.EventService;
import au.edu.rmit.sept.webapp.services.FeedbackService;
import au.edu.rmit.sept.webapp.services.RsvpService;
import au.edu.rmit.sept.webapp.services.TicketServiceImpl;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import org.springframework.http.MediaType;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.services.EventService;
import au.edu.rmit.sept.webapp.services.TicketServiceImpl;
// inner row type returned by service:
import au.edu.rmit.sept.webapp.models.AttendeeRow;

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
        private EventService eventService;

        @MockBean
        private TicketServiceImpl ticketService;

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

        // ---------- /organiser/events-for-rsvps ----------
        @Test
        void eventsForRsvps_authenticated_listsEvents() throws Exception {
                when(eventService.getEventsByCreator("org1"))
                                .thenReturn(List.of(new Event(), new Event()));

                mvc.perform(get("/organiser/events-for-rsvps").sessionAttr("username", ORG))
                                .andExpect(status().isOk())
                                .andExpect(view().name("organiser/event-list"))
                                .andExpect(model().attributeExists("events"))
                                .andExpect(model().attribute("events", hasSize(2)));

                verify(eventService).getEventsByCreator("org1");
        }

        @Test
        void eventsForRsvps_unauthenticated_redirects() throws Exception {
                mvc.perform(get("/organiser/events-for-rsvps"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/login"));

                verifyNoInteractions(eventService);
        }

        // ---------- /organiser/events/{id}/scanner ----------
        @Test
        void scannerPage_authenticated_rendersWithEventId() throws Exception {
                mvc.perform(get("/organiser/events/{id}/scanner", 42L)
                                .sessionAttr("username", ORG))
                                .andExpect(status().isOk())
                                .andExpect(view().name("organiser/qr-scanner"))
                                .andExpect(model().attribute("eventId", 42L));
        }

        @Test
        void scannerPage_unauthenticated_redirects() throws Exception {
                mvc.perform(get("/organiser/events/{id}/scanner", 42L))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/login"));
        }

        // ---------- POST /organiser/events/{id}/scanner/verify (JSON) ----------
        @Test
        void verifyScan_unauthenticated_returns401Json() throws Exception {
                mvc.perform(post("/organiser/events/{id}/scanner/verify", 9L)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"payload\":\"anything\"}"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.ok").value(false))
                                .andExpect(jsonPath("$.message").value("Not authenticated."));
        }

        @Test
        void verifyScan_rsvpPayload_callsRsvpService_andReturnsOk() throws Exception {
                when(rsvpService.validateAndCheckIn(9L, "RSVP:123")).thenReturn(true);

                mvc.perform(post("/organiser/events/{id}/scanner/verify", 9L)
                                .sessionAttr("username", ORG)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"payload\":\"RSVP:123\"}"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.ok").value(true))
                                .andExpect(jsonPath("$.message").value("Check-in successful."));

                verify(rsvpService).validateAndCheckIn(9L, "RSVP:123");
                verifyNoInteractions(ticketService);
        }

        @Test
        void verifyScan_ticketPayload_callsTicketService_andReturnsFail() throws Exception {
                when(ticketService.validateAndCheckIn(9L, "TKT:ABC")).thenReturn(false);

                mvc.perform(post("/organiser/events/{id}/scanner/verify", 9L)
                                .sessionAttr("username", ORG)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"payload\":\"TKT:ABC\"}"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.ok").value(false))
                                .andExpect(jsonPath("$.message").value("Invalid QR or wrong event."));

                verify(ticketService).validateAndCheckIn(9L, "TKT:ABC");
                verifyNoMoreInteractions(ticketService);
        }

        // ---------- /organiser/events/{id}/attendees (page) ----------
        @Test
        void attendeesPage_authenticated_usesOnlyCheckedInTrue_andComputesCounts() throws Exception {
                // rows for the table (onlyCheckedIn is always true now)
                AttendeeRow r1 = mock(AttendeeRow.class);
                when(r1.isAttended()).thenReturn(true);
                when(r1.getTicketsCheckedIn()).thenReturn(0);
                when(r1.getAttendeeName()).thenReturn("Alice");
                when(r1.getAttendeeEmail()).thenReturn("a@x.com");
                when(r1.getRsvpStatus()).thenReturn("GOING");

                AttendeeRow r2 = mock(AttendeeRow.class);
                when(r2.isAttended()).thenReturn(false);
                when(r2.getTicketsCheckedIn()).thenReturn(2);
                when(r2.getAttendeeName()).thenReturn("Bob");
                when(r2.getAttendeeEmail()).thenReturn("b@x.com");
                when(r2.getRsvpStatus()).thenReturn("INTERESTED");

                when(rsvpService.getAttendeeRowsForEvent(eq(ORG), eq(55L), eq("q1"), eq("GOING"), eq(true)))
                                .thenReturn(List.of(r1, r2));

                // NEW: stub the RSVP list used for totals
                Rsvp rv1 = new Rsvp();
                rv1.setAttended(true);
                Rsvp rv2 = new Rsvp();
                rv2.setAttended(false);
                when(rsvpService.getByOrganiserAndEventIdAndFilters(eq(ORG), eq(55L), eq("q1"), eq("GOING")))
                                .thenReturn(List.of(rv1, rv2));

                mvc.perform(get("/organiser/events/{id}/attendees", 55L)
                                .sessionAttr("username", ORG)
                                .param("q", "q1")
                                .param("status", "GOING")
                                .param("onlyCheckedIn", "true"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("organiser/attendees"))
                                .andExpect(model().attribute("eventId", 55L))
                                .andExpect(model().attribute("onlyCheckedIn", true))
                                .andExpect(model().attribute("totalRsvps", 2)) // size of RSVP list
                                .andExpect(model().attribute("attendedCount", 1)); // only RSVPs with attended=true

                verify(rsvpService).getAttendeeRowsForEvent(ORG, 55L, "q1", "GOING", true);
                verify(rsvpService).getByOrganiserAndEventIdAndFilters(ORG, 55L, "q1", "GOING");
        }

        @Test
        void attendeesPage_unauthenticated_redirects() throws Exception {
                mvc.perform(get("/organiser/events/{id}/attendees", 55L))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/login"));

                verifyNoMoreInteractions(rsvpService);
        }

        // ---------- /organiser/events/{id}/attendees.csv ----------
        @Test
        void attendeesCsv_unauthenticated_returns401() throws Exception {
                mvc.perform(get("/organiser/events/{id}/attendees.csv", 77L))
                                .andExpect(status().isUnauthorized());

                verifyNoInteractions(rsvpService);
        }

        @Test
        void attendeesCsv_authenticated_writesCsv_withEscaping() throws Exception {
                AttendeeRow a = mock(AttendeeRow.class);
                when(a.getAttendeeName()).thenReturn("Alice \"A\", Jr.");
                when(a.getAttendeeEmail()).thenReturn("alice@x.com");
                when(a.getRsvpStatus()).thenReturn("GOING");
                when(a.getRsvpAt()).thenReturn(LocalDateTime.of(2030, 1, 1, 12, 0));
                when(a.getTicketsTotal()).thenReturn(3);
                when(a.getTicketsCheckedIn()).thenReturn(1);
                when(a.isAttended()).thenReturn(true);

                AttendeeRow b = mock(AttendeeRow.class);
                when(b.getAttendeeName()).thenReturn("Bob");
                when(b.getAttendeeEmail()).thenReturn("bob@x.com");
                when(b.getRsvpStatus()).thenReturn("INTERESTED");
                when(b.getRsvpAt()).thenReturn(null); // -> empty cell
                when(b.getTicketsTotal()).thenReturn(0);
                when(b.getTicketsCheckedIn()).thenReturn(0);
                when(b.isAttended()).thenReturn(false);

                when(rsvpService.getAttendeeRowsForEvent(eq(ORG), eq(77L), isNull(), isNull(), eq(true)))
                                .thenReturn(List.of(a, b));

                MvcResult res = mvc.perform(get("/organiser/events/{id}/attendees.csv", 77L)
                                .sessionAttr("username", ORG))
                                .andExpect(status().isOk())
                                .andExpect(header().string("Content-Type", containsString("text/csv")))
                                .andReturn();

                String body = res.getResponse().getContentAsString(StandardCharsets.UTF_8);
                if (!body.isEmpty() && body.charAt(0) == '\uFEFF') {
                        body = body.substring(1); // strip BOM for assertions
                }

                // Header (exact, per your controller)
                assertThat(body, containsString(
                                "Full Name,Email,RSVP Status,RSVP Time,Tickets Total,Tickets Checked In,RSVP Attended"));

                // Row 1 – correct CSV escaping for quotes; Yes/No; date format
                assertThat(body, containsString(
                                "\"Alice \"\"A\"\", Jr.\",alice@x.com,GOING,2030-01-01 12:00,3,1,Yes"));

                // Row 2 – empty date cell, zeros, No
                assertThat(body, containsString(
                                "Bob,bob@x.com,INTERESTED,,0,0,No"));

                verify(rsvpService).getAttendeeRowsForEvent(ORG, 77L, null, null, true);
        }

        // ---------- /organiser/my-events (pagination) ----------
        private static Event ev(String title) {
                Event e = new Event();
                e.setTitle(title);
                e.setDeleted(false);
                return e;
        }

        @Test
        void myEvents_paginatesSixPerPage_andSetsFlags() throws Exception {
                // 13 events -> pages=3 (6,6,1)
                var list = List.of(
                                ev("e1"), ev("e2"), ev("e3"), ev("e4"), ev("e5"), ev("e6"),
                                ev("e7"), ev("e8"), ev("e9"), ev("e10"), ev("e11"), ev("e12"), ev("e13"));
                when(eventService.getEventsByCreator(ORG)).thenReturn(list);

                // page 1
                mvc.perform(get("/organiser/my-events").sessionAttr("username", ORG).param("page", "1"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("organiser/my-events"))
                                .andExpect(model().attribute("page", 1))
                                .andExpect(model().attribute("size", 6))
                                .andExpect(model().attribute("total", 13))
                                .andExpect(model().attribute("totalPages", 3))
                                .andExpect(model().attribute("hasPrev", false))
                                .andExpect(model().attribute("hasNext", true));

                // page 3 (last)
                mvc.perform(get("/organiser/my-events").sessionAttr("username", ORG).param("page", "3"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("organiser/my-events"))
                                .andExpect(model().attribute("page", 3))
                                .andExpect(model().attribute("totalPages", 3))
                                .andExpect(model().attribute("hasPrev", true))
                                .andExpect(model().attribute("hasNext", false));

                verify(eventService, atLeastOnce()).getEventsByCreator(ORG);
        }

        @Test
        void myEvents_unauthenticated_redirects() throws Exception {
                mvc.perform(get("/organiser/my-events"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/login"));

                verifyNoInteractions(eventService);
        }

        @Test
        void myEvents_normalizesPageLessThanOne_toOne() throws Exception {
                when(eventService.getEventsByCreator(ORG)).thenReturn(List.of()); // no events
                mvc.perform(get("/organiser/my-events").sessionAttr("username", ORG).param("page", "0"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("organiser/my-events"))
                                .andExpect(model().attribute("page", 1)) // normalized
                                .andExpect(model().attribute("totalPages", 1)) // controller usually shows at least 1
                                .andExpect(model().attribute("hasPrev", false))
                                .andExpect(model().attribute("hasNext", false));
        }

        @Test
        void myEvents_clampsPageGreaterThanTotal_toLast() throws Exception {
                // 7 events -> size=6 => totalPages=2
                var list = List.of(
                                ev("e1"), ev("e2"), ev("e3"), ev("e4"), ev("e5"), ev("e6"), ev("e7"));
                when(eventService.getEventsByCreator(ORG)).thenReturn(list);

                mvc.perform(get("/organiser/my-events").sessionAttr("username", ORG).param("page", "999"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("organiser/my-events"))
                                .andExpect(model().attribute("page", 2)) // clamped
                                .andExpect(model().attribute("totalPages", 2))
                                .andExpect(model().attribute("hasPrev", true))
                                .andExpect(model().attribute("hasNext", false));
        }

        @Test
        void attendeesPage_allParamsAbsent_defaultsAndZeroCounts_whenNoQualifyingRows() throws Exception {
                AttendeeRow r1 = mock(AttendeeRow.class);
                when(r1.isAttended()).thenReturn(false);
                when(r1.getTicketsCheckedIn()).thenReturn(0);
                when(r1.getAttendeeName()).thenReturn("X");
                when(r1.getAttendeeEmail()).thenReturn("x@x.com");
                when(r1.getRsvpStatus()).thenReturn("INTERESTED");

                when(rsvpService.getAttendeeRowsForEvent(eq(ORG), eq(101L), isNull(), isNull(), eq(true)))
                                .thenReturn(List.of(r1));

                // NEW: stub RSVP list used for totals (one RSVP, not attended)
                Rsvp rv = new Rsvp();
                rv.setAttended(false);
                when(rsvpService.getByOrganiserAndEventIdAndFilters(eq(ORG), eq(101L), isNull(), isNull()))
                                .thenReturn(List.of(rv));

                mvc.perform(get("/organiser/events/{id}/attendees", 101L)
                                .sessionAttr("username", ORG))
                                .andExpect(status().isOk())
                                .andExpect(view().name("organiser/attendees"))
                                .andExpect(model().attribute("eventId", 101L))
                                .andExpect(model().attribute("totalRsvps", 1)) // from RSVP list size
                                .andExpect(model().attribute("attendedCount", 0)); // none attended

                verify(rsvpService).getAttendeeRowsForEvent(ORG, 101L, null, null, true);
                verify(rsvpService).getByOrganiserAndEventIdAndFilters(ORG, 101L, null, null);
        }

        @Test
        void attendeesCsv_escapesNewlinesAndNulls() throws Exception {
                AttendeeRow a = mock(AttendeeRow.class);
                when(a.getAttendeeName()).thenReturn("Line1\nLine2"); // newline forces quotes
                when(a.getAttendeeEmail()).thenReturn("n@x.com");
                when(a.getRsvpStatus()).thenReturn("GOING");
                when(a.getRsvpAt()).thenReturn(null);
                when(a.getTicketsTotal()).thenReturn(1);
                when(a.getTicketsCheckedIn()).thenReturn(0);
                when(a.isAttended()).thenReturn(false);

                when(rsvpService.getAttendeeRowsForEvent(eq(ORG), eq(88L), isNull(), isNull(), eq(true)))
                                .thenReturn(List.of(a));

                var res = mvc.perform(get("/organiser/events/{id}/attendees.csv", 88L)
                                .sessionAttr("username", ORG))
                                .andExpect(status().isOk())
                                .andReturn();

                String body = res.getResponse().getContentAsString();
                if (!body.isEmpty() && body.charAt(0) == '\uFEFF')
                        body = body.substring(1);

                // Newline-containing field must be quoted as one cell
                assertThat(body, containsString("\"Line1\nLine2\",n@x.com,GOING,,")); // empty date cell after GOING
        }

        @Test
        void rsvpDashboard_missingEventId_returns400() throws Exception {
                mvc.perform(get("/organiser/rsvps-dashboard")
                                .sessionAttr("username", ORG))
                                .andExpect(status().isBadRequest()); // required param missing -> 400
        }

        @Test
        void rsvpDashboard_nonNumericEventId_returns400() throws Exception {
                mvc.perform(get("/organiser/rsvps-dashboard")
                                .sessionAttr("username", ORG)
                                .param("eventId", "abc")) // type mismatch for Long
                                .andExpect(status().isBadRequest());
        }

        @Test
        void myEvents_showsAdminDeletedMessage() throws Exception {
                // Create a mix of normal and deleted events
                Event normalEvent = new Event();
                normalEvent.setId(1L);
                normalEvent.setTitle("Normal Event");
                normalEvent.setDeleted(false);

                Event deletedEvent = new Event();
                deletedEvent.setId(2L);
                deletedEvent.setTitle("Deleted Event");
                deletedEvent.setDeleted(true);

                List<Event> events = List.of(normalEvent, deletedEvent);
                when(eventService.getEventsByCreator(ORG)).thenReturn(events);

                mvc.perform(get("/organiser/my-events")
                                .sessionAttr("username", ORG))
                                .andExpect(status().isOk())
                                .andExpect(view().name("organiser/my-events"))
                                .andExpect(model().attribute("events", events))
                                // Check that the deleted message appears for deletedEvent
                                .andExpect(content().string(containsString("This event has been deleted by an admin.")))
                                // Check that normal events don't show the message
                                .andExpect(content().string(not(containsString(
                                                "Normal Event\nThis event has been deleted by an admin."))));
        }



        @Test
        void attendeesPage_redirectsToLogin_whenNoSessionUser() throws Exception {
                mvc.perform(get("/organiser/events/{id}/attendees", 55L))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/login"));
        }

        @Test
        void attendeesPage_restrictedEvent_usesTicketCounts() throws Exception {
                AttendeeRow r1 = mock(AttendeeRow.class);
                when(r1.isAttended()).thenReturn(true);
                when(r1.getTicketsCheckedIn()).thenReturn(1);
                when(r1.getAttendeeName()).thenReturn("A");
                when(r1.getAttendeeEmail()).thenReturn("a@x.com");
                when(r1.getRsvpStatus()).thenReturn("GOING");

                List<Rsvp> rsvps = List.of(
                                rsvp(1, 55, "T", "A", "a@x.com", "GOING"),
                                rsvp(2, 55, "T", "B", "b@x.com", "INTERESTED"));

                when(rsvpService.getAttendeeRowsForEvent(eq(ORG), eq(55L), any(), any(), eq(true)))
                                .thenReturn(List.of(r1));
                when(rsvpService.getByOrganiserAndEventIdAndFilters(eq(ORG), eq(55L), any(), any()))
                                .thenReturn(rsvps);

                Event restricted = new Event();
                restricted.setId(55L);
                restricted.setRestricted(true);
                when(eventService.getEventById(55L)).thenReturn(restricted);

                when(ticketService.countByEvent(55L)).thenReturn(10);
                when(ticketService.countAttendedByEvent(55L)).thenReturn(7);

                mvc.perform(get("/organiser/events/{id}/attendees", 55L)
                                .sessionAttr("username", ORG))
                                .andExpect(status().isOk())
                                .andExpect(view().name("organiser/attendees"))
                                .andExpect(model().attribute("totalRsvps", 10))
                                .andExpect(model().attribute("attendedCount", 7));

                verify(ticketService).countByEvent(55L);
                verify(ticketService).countAttendedByEvent(55L);
        }


        @Test
        void rsvpDashboard_redirectsToLogin_whenNoSessionUser() throws Exception {
                mvc.perform(get("/organiser/rsvps-dashboard").param("eventId", "77"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/login"));
        }

        @Test
        void rsvpDashboard_restrictedEvent_countsFromTickets() throws Exception {
                List<Rsvp> rsvps = List.of(
                                rsvp(1, 77, "E", "A", "a@x.com", "GOING"),
                                rsvp(2, 77, "E", "B", "b@x.com", "INTERESTED"));

                when(rsvpService.getByOrganiserAndEventIdAndFilters(eq(ORG), eq(77L), any(), any()))
                                .thenReturn(rsvps);

                Event restricted = new Event();
                restricted.setId(77L);
                restricted.setRestricted(true);
                when(eventService.getEventById(77L)).thenReturn(restricted);

                when(ticketService.countByEvent(77L)).thenReturn(12);
                when(ticketService.countAttendedByEvent(77L)).thenReturn(5);

                mvc.perform(get("/organiser/rsvps-dashboard")
                                .param("eventId", "77")
                                .sessionAttr("username", ORG))
                                .andExpect(status().isOk())
                                .andExpect(view().name("organiser/rsvps-dashboard"))
                                .andExpect(model().attribute("totalRsvps", 12))
                                .andExpect(model().attribute("attendedCount", 5));

                verify(ticketService).countByEvent(77L);
                verify(ticketService).countAttendedByEvent(77L);
        }

        @Test
        void rsvpDashboard_notRestricted_countsFromRsvps() throws Exception {
                Rsvp a = rsvp(1, 88, "E", "A", "a@x.com", "GOING");
                a.setAttended(true);
                Rsvp b = rsvp(2, 88, "E", "B", "b@x.com", "INTERESTED");
                b.setAttended(false);
                List<Rsvp> rsvps = List.of(a, b);

                when(rsvpService.getByOrganiserAndEventIdAndFilters(eq(ORG), eq(88L), any(), any()))
                                .thenReturn(rsvps);

                Event open = new Event();
                open.setId(88L);
                open.setRestricted(false);
                when(eventService.getEventById(88L)).thenReturn(open);

                mvc.perform(get("/organiser/rsvps-dashboard")
                                .param("eventId", "88")
                                .sessionAttr("username", ORG))
                                .andExpect(status().isOk())
                                .andExpect(view().name("organiser/rsvps-dashboard"))
                                .andExpect(model().attribute("totalRsvps", 2))
                                .andExpect(model().attribute("attendedCount", 1));
        }


        @Test
        void myEvents_redirectsToLogin_whenNoSessionUser() throws Exception {
                mvc.perform(get("/organiser/my-events"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/login"));
        }

        @Test
        void myEvents_emptyList_setsSliceEmptyAndNoPrevNext() throws Exception {
                when(eventService.getEventsByCreator(ORG)).thenReturn(List.of());

                mvc.perform(get("/organiser/my-events")
                                .param("page", "1")
                                .sessionAttr("username", ORG))
                                .andExpect(status().isOk())
                                .andExpect(view().name("organiser/my-events"))
                                .andExpect(model().attribute("events", hasSize(0)))
                                .andExpect(model().attribute("total", 0))
                                .andExpect(model().attribute("page", 1))
                                .andExpect(model().attribute("hasPrev", false))
                                .andExpect(model().attribute("hasNext", false));
        }


        @Test
        void csv_null_plain_comma_quote_newline_cases() throws Exception {
                java.lang.reflect.Method m = OrganiserController.class
                                .getDeclaredMethod("csv", String.class);
                m.setAccessible(true);

                String sNull = (String) m.invoke(null, new Object[] { null });
                String sPlain = (String) m.invoke(null, "hello");
                String sComma = (String) m.invoke(null, "a,b");
                String sQuote = (String) m.invoke(null, "a\"b");
                String sNewline = (String) m.invoke(null, "a\nb");

                org.junit.jupiter.api.Assertions.assertEquals("", sNull);
                org.junit.jupiter.api.Assertions.assertEquals("hello", sPlain);
                org.junit.jupiter.api.Assertions.assertEquals("\"a,b\"", sComma);
                org.junit.jupiter.api.Assertions.assertEquals("\"a\"\"b\"", sQuote);
                org.junit.jupiter.api.Assertions.assertEquals("\"a\nb\"", sNewline);
        }

        @Test
        void myEvents_nullFromService_treatedAsEmpty_andClampsPage() throws Exception {
                when(eventService.getEventsByCreator(ORG)).thenReturn(null);

                mvc.perform(get("/organiser/my-events")
                                .sessionAttr("username", ORG)
                                .param("page", "7")) 
                                .andExpect(status().isOk())
                                .andExpect(view().name("organiser/my-events"))
                                .andExpect(model().attribute("events", hasSize(0)))
                                .andExpect(model().attribute("total", 0))
                                .andExpect(model().attribute("totalPages", 1))
                                .andExpect(model().attribute("page", 1))
                                .andExpect(model().attribute("hasPrev", false))
                                .andExpect(model().attribute("hasNext", false));
        }

}
