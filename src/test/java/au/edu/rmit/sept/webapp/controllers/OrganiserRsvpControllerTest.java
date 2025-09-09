package au.edu.rmit.sept.webapp.controllers;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;
import java.util.List;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.models.Rsvp;
import au.edu.rmit.sept.webapp.services.EventService;
import au.edu.rmit.sept.webapp.services.RsvpService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class OrganiserRsvpControllerTest {

    private static final String URL = "/organiser/rsvps";

    @Autowired
    private MockMvc mvc;

    @MockBean
    private RsvpService rsvpService;

    @MockBean
    private EventService eventService;

    private static Rsvp rsvp(long rsvpId, long eventId, String name, String email, String status) {
        Rsvp r = new Rsvp();
        r.setRsvpId(rsvpId);
        r.setEventId(eventId);
        r.setAttendeeName(name);
        r.setAttendeeEmail(email);
        r.setRsvpStatus(status);
        r.setRsvpAt(LocalDateTime.now());
        return r;
    }

    private static Event event(long id, String title) {
        Event e = new Event();
        e.setId(id);
        e.setTitle(title);
        return e;
    }


    @Test
    void shouldRenderDashboard_andListRsvps_noFilters() throws Exception {
        var list = List.of(
                rsvp(1, 100, "Mickey Mouse", "m@d.com", "GOING"),
                rsvp(2, 200, "Minnie Mouse", "mm@d.com", "INTERESTED"));
        when(rsvpService.getByFilters(null, null)).thenReturn(list);
        when(eventService.getEventById(100L)).thenReturn(event(100, "Disney Parade"));
        when(eventService.getEventById(200L)).thenReturn(event(200, "Castle Tour"));

        mvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(view().name("organiser/rsvps-dashboard"))
                .andExpect(model().attribute("q", ""))
                .andExpect(model().attribute("status", ""))
                .andExpect(model().attribute("rsvps", hasSize(2)))
                .andExpect(model().attribute("eventTitles",
                        allOf(
                                hasEntry(100L, "Disney Parade"),
                                hasEntry(200L, "Castle Tour"))));

        verify(rsvpService, times(1)).getByFilters(null, null);
        verify(eventService, times(1)).getEventById(100L);
        verify(eventService, times(1)).getEventById(200L);
        verifyNoMoreInteractions(eventService);
    }

    @Test
    void shouldFilterByQueryAndStatus_andEchoParams() throws Exception {
        var list = List.of(rsvp(3, 300, "Mike", "mike@ex.com", "GOING"));
        when(rsvpService.getByFilters("mike", "GOING")).thenReturn(list);
        when(eventService.getEventById(300L)).thenReturn(event(300, "Tech Meetup"));

        mvc.perform(get(URL).param("q", "mike").param("status", "GOING"))
                .andExpect(status().isOk())
                .andExpect(view().name("organiser/rsvps-dashboard"))
                .andExpect(model().attribute("q", "mike"))
                .andExpect(model().attribute("status", "GOING"))
                .andExpect(model().attribute("rsvps", hasSize(1)))
                .andExpect(model().attribute("eventTitles", hasEntry(300L, "Tech Meetup")));

        verify(rsvpService).getByFilters("mike", "GOING");
        verify(eventService).getEventById(300L);
    }

    @Test
    void blankStatusParam_shouldPassNullToService_andEchoEmptyInModel() throws Exception {
        var list = List.of(rsvp(4, 400, "Bob", "bob@ex.com", "INTERESTED"));
        when(rsvpService.getByFilters("bo", null)).thenReturn(list);
        when(eventService.getEventById(400L)).thenReturn(event(400, "Board Games"));

        mvc.perform(get(URL).param("q", "bo").param("status", "   ")) // blank
                .andExpect(status().isOk())
                .andExpect(view().name("organiser/rsvps-dashboard"))
                .andExpect(model().attribute("q", "bo"))
                .andExpect(model().attribute("status", "")) 
                .andExpect(model().attribute("rsvps", hasSize(1)));

        verify(rsvpService).getByFilters("bo", null);
        verify(eventService).getEventById(400L);
    }

    @Test
    void missingEvent_shouldFallbackTo_EventHashId_inTitlesMap() throws Exception {
        var list = List.of(rsvp(5, 500, "Alice", "alice@ex.com", "GOING"));
        when(rsvpService.getByFilters(null, null)).thenReturn(list);
        when(eventService.getEventById(500L)).thenReturn(null); 

        mvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(view().name("organiser/rsvps-dashboard"))
                .andExpect(model().attribute("eventTitles",
                        hasEntry(500L, "Event #500")));
        verify(rsvpService).getByFilters(null, null);
        verify(eventService).getEventById(500L);
    }

    @Test
    void shouldCallEventServiceOncePerUniqueEventId() throws Exception {
        var list = List.of(
                rsvp(10, 900, "A", "a@ex.com", "GOING"),
                rsvp(11, 900, "B", "b@ex.com", "INTERESTED"),
                rsvp(12, 901, "C", "c@ex.com", "GOING"));
        when(rsvpService.getByFilters(null, null)).thenReturn(list);
        when(eventService.getEventById(900L)).thenReturn(event(900, "Shared Event"));
        when(eventService.getEventById(901L)).thenReturn(event(901, "Solo Event"));

        mvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(view().name("organiser/rsvps-dashboard"))
                .andExpect(model().attribute("eventTitles",
                        allOf(
                                hasEntry(900L, "Shared Event"),
                                hasEntry(901L, "Solo Event"))));

        verify(rsvpService).getByFilters(null, null);
        verify(eventService, times(1)).getEventById(900L); // only once
        verify(eventService, times(1)).getEventById(901L);
        verifyNoMoreInteractions(eventService);
    }

    @Test
    void emptyList_shouldRenderWithNoTitles_andEchoParams() throws Exception {
        when(rsvpService.getByFilters(eq("x"), any())).thenReturn(List.of());

        mvc.perform(get(URL).param("q", "x").param("status", "whatever"))
                .andExpect(status().isOk())
                .andExpect(view().name("organiser/rsvps-dashboard"))
                .andExpect(model().attribute("rsvps", hasSize(0)))
                .andExpect(model().attribute("eventTitles", anEmptyMap()))
                .andExpect(model().attribute("q", "x"))
                .andExpect(model().attribute("status", "whatever"));

        verify(rsvpService).getByFilters(eq("x"), eq("whatever"));
        verifyNoInteractions(eventService);
    }
}
