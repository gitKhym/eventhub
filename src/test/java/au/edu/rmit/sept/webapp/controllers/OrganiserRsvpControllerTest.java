package au.edu.rmit.sept.webapp.controllers;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;
import java.util.List;

import au.edu.rmit.sept.webapp.models.Rsvp;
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
    void shouldRenderDashboard_andListRsvps_noFilters() throws Exception {
        var list = List.of(
                rsvp(1, 100, "Disney Parade", "Mickey Mouse", "m@d.com", "GOING"),
                rsvp(2, 200, "Castle Tour", "Minnie Mouse", "mm@d.com", "INTERESTED"));
        when(rsvpService.getByFilters(null, null)).thenReturn(list);

        mvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(view().name("organiser/rsvps-dashboard"))
                .andExpect(model().attribute("q", ""))
                .andExpect(model().attribute("status", ""))
                .andExpect(model().attribute("rsvps", hasSize(2)));

        verify(rsvpService, times(1)).getByFilters(null, null);
        verifyNoMoreInteractions(rsvpService);
    }

    @Test
    void shouldFilterByQueryAndStatus_andEchoParams() throws Exception {
        var list = List.of(
                rsvp(3, 300, "Tech Meetup", "Mike", "mike@ex.com", "GOING"));
        when(rsvpService.getByFilters("mike", "GOING")).thenReturn(list);

        mvc.perform(get(URL).param("q", "mike").param("status", "GOING"))
                .andExpect(status().isOk())
                .andExpect(view().name("organiser/rsvps-dashboard"))
                .andExpect(model().attribute("q", "mike"))
                .andExpect(model().attribute("status", "GOING"))
                .andExpect(model().attribute("rsvps", hasSize(1)));

        verify(rsvpService).getByFilters("mike", "GOING");
        verifyNoMoreInteractions(rsvpService);
    }

    @Test
    void blankStatusParam_shouldPassNullToService_andEchoEmptyInModel() throws Exception {
        var list = List.of(
                rsvp(4, 400, "Board Games", "Bob", "bob@ex.com", "INTERESTED"));
        when(rsvpService.getByFilters("bo", null)).thenReturn(list);

        mvc.perform(get(URL).param("q", "bo").param("status", "   ")) // blank
                .andExpect(status().isOk())
                .andExpect(view().name("organiser/rsvps-dashboard"))
                .andExpect(model().attribute("q", "bo"))
                .andExpect(model().attribute("status", ""))
                .andExpect(model().attribute("rsvps", hasSize(1)));

        verify(rsvpService).getByFilters("bo", null);
        verifyNoMoreInteractions(rsvpService);
    }

    @Test
    void emptyList_shouldRender_andEchoParams() throws Exception {
        when(rsvpService.getByFilters(any(), any())).thenReturn(List.of());

        mvc.perform(get(URL).param("q", "x").param("status", "whatever"))
                .andExpect(status().isOk())
                .andExpect(view().name("organiser/rsvps-dashboard"))
                .andExpect(model().attribute("rsvps", hasSize(0)))
                .andExpect(model().attribute("q", "x"))
                .andExpect(model().attribute("status", "whatever"));

        verify(rsvpService).getByFilters(eq("x"), eq("whatever"));
        verifyNoMoreInteractions(rsvpService);
    }
}
