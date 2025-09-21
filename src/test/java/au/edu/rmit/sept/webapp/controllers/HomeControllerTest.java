package au.edu.rmit.sept.webapp.controllers;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.hasSize;

import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;
import au.edu.rmit.sept.webapp.services.RsvpService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.services.EventService;

@SpringBootTest
@AutoConfigureMockMvc
public class HomeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EventService eventService;

    @MockBean
    private RsvpService rsvpService;

    @BeforeEach
    void setupDefaults() {
        when(rsvpService.getRsvpsForUser(ArgumentMatchers.anyString()))
                .thenReturn(List.of());
    }

    @Test
    void home_shouldIncludeUnpublishedEvents_forLoggedInUser() throws Exception {
        Event e1 = new Event();
        e1.setId(1L);
        e1.setTitle("Unpublished A");
        e1.setCreatedBy("alice");

        Event e2 = new Event();
        e2.setId(2L);
        e2.setTitle("Unpublished B");
        e2.setCreatedBy("alice");

        when(eventService.getAllEvents()).thenReturn(List.of());
        when(eventService.getUnpublishedEvents("alice")).thenReturn(List.of(e1, e2));

        mockMvc.perform(get("/")
                .sessionAttr("email", "alice@example.com"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("unpublishedEvents"))
                .andExpect(model().attribute("unpublishedEvents", List.of(e1, e2)))
                .andExpect(view().name("welcome/welcome"));
    }

    @Test
    void home_shouldNotIncludeUnpublishedEvents_whenNoUserLoggedIn() throws Exception {
        when(eventService.getAllEvents()).thenReturn(List.of());

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(model().attributeDoesNotExist("unpublishedEvents"))
                .andExpect(view().name("welcome/welcome"));
    }

    @Test
    void home_shouldLimitUnpublishedEventsTo3() throws Exception {
        // Create 5 unpublished events
        List<Event> unpublished = IntStream.range(1, 6)
                .mapToObj(i -> {
                    Event e = new Event();
                    e.setId((long) i);
                    e.setTitle("Unpublished " + i);
                    e.setCreatedBy("bob");
                    return e;
                })
                .toList();

        when(eventService.getAllEvents()).thenReturn(List.of());
        when(eventService.getUnpublishedEvents("bob")).thenReturn(unpublished);

        mockMvc.perform(get("/")
                .sessionAttr("email", "bob@example.com"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("unpublishedEvents"))
                .andExpect(model().attribute("unpublishedEvents",
                        unpublished.subList(0, 3)))
                .andExpect(view().name("welcome/welcome"));
    }

    // UI VERIFICATION TESTS

    @Test
    void shouldDisplayWelcomeTitle() throws Exception {
        when(eventService.getAllEvents()).thenReturn(List.of());

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Welcome to Event Hub")))
                .andExpect(content().string(containsString("Discover, join, and create events")));
    }

    @Test
    void shouldDisplayUnpublishedEventsSection() throws Exception {
        Event e1 = new Event();
        e1.setId(1L);
        e1.setTitle("Unpublished A");
        e1.setCreatedBy("alice");

        Event e2 = new Event();
        e2.setId(2L);
        e2.setTitle("Unpublished B");
        e2.setCreatedBy("alice");

        when(eventService.getAllEvents()).thenReturn(List.of());
        when(eventService.getUnpublishedEvents("alice")).thenReturn(List.of(e1, e2));

        mockMvc.perform(get("/")
                .sessionAttr("email", "alice@example.com"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Your Unpublished Events")))
                .andExpect(content().string(containsString("Unpublished A")))
                .andExpect(content().string(containsString("Unpublished B")))
                .andExpect(content().string(containsString("DRAFT")))
                .andExpect(content().string(containsString("Edit &amp; Publish")));
    }

    @Test
    void shouldNotDisplayUnpublishedSectionWhenNotLoggedIn() throws Exception {
        when(eventService.getAllEvents()).thenReturn(List.of());

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Your Unpublished Events"))))
                .andExpect(content().string(not(containsString("DRAFT"))));
    }

    @Test
    void shouldOnlyDisplayFirstThreeUnpublishedEventsInUI() throws Exception {
        // Create 5 unpublished events
        List<Event> unpublished = IntStream.range(1, 6)
                .mapToObj(i -> {
                    Event e = new Event();
                    e.setId((long) i);
                    e.setTitle("Unpublished " + i);
                    e.setCreatedBy("bob");
                    return e;
                })
                .toList();

        when(eventService.getAllEvents()).thenReturn(List.of());
        when(eventService.getUnpublishedEvents("bob")).thenReturn(unpublished);

        mockMvc.perform(get("/")
                .sessionAttr("email", "bob@example.com"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Unpublished 1")))
                .andExpect(content().string(containsString("Unpublished 2")))
                .andExpect(content().string(containsString("Unpublished 3")))
                .andExpect(content().string(not(containsString("Unpublished 4"))))
                .andExpect(content().string(not(containsString("Unpublished 5"))));
    }

    @Test
    void shouldDisplayNoUnpublishedEventsMessage() throws Exception {
        when(eventService.getAllEvents()).thenReturn(List.of());
        when(eventService.getUnpublishedEvents("charlie")).thenReturn(List.of());

        mockMvc.perform(get("/")
                .sessionAttr("email", "charlie@example.com"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("You have no unpublished events")))
                .andExpect(content().string(containsString("Create one now!")));
    }

    @Test
    void shouldDisplayFeatureSections() throws Exception {
        when(eventService.getAllEvents()).thenReturn(List.of());

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Explore Events")))
                .andExpect(content().string(containsString("Join Communities")))
                .andExpect(content().string(containsString("Host Your Own")))
                .andExpect(content().string(containsString("Browse Events")))
                .andExpect(content().string(containsString("Create Event")));
    }

    @Test
    void shouldDisplayPlaceholderCardsWhenFewUnpublishedEvents() throws Exception {
        Event e1 = new Event();
        e1.setId(1L);
        e1.setTitle("Single Event");
        e1.setCreatedBy("alice");

        when(eventService.getAllEvents()).thenReturn(List.of());
        when(eventService.getUnpublishedEvents("alice")).thenReturn(List.of(e1));

        mockMvc.perform(get("/")
                .sessionAttr("email", "alice@example.com"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Single Event")))
                .andExpect(content().string(containsString("Create More Events...")));
    }

    @Test
    void homePage_shouldContainNavigationLinks() throws Exception {
        when(eventService.getAllEvents()).thenReturn(List.of());

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/events")))
                .andExpect(content().string(containsString("/events/create")));
    }

    @Test
    void homeAlias_shouldReturnSameViewAsRoot() throws Exception {
        when(eventService.getAllEvents()).thenReturn(List.of());

        mockMvc.perform(get("/home"))
                .andExpect(status().isOk())
                .andExpect(view().name("welcome/welcome"));
    }

    @Test
    void home_shouldHandleNullUnpublishedEvents() throws Exception {
        String email = "alice@test.com";

        // eventService returns null
        when(eventService.getUnpublishedEvents("alice")).thenReturn(null);
        when(rsvpService.getRsvpsForUser(email)).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/").sessionAttr("email", email))
                .andExpect(status().isOk())
                .andExpect(view().name("welcome/welcome"))
                .andExpect(model().attribute("unpublishedEvents", Collections.emptyList()));
    }

    @Test
    void home_shouldHandleNullRsvpEvents() throws Exception {
        String email = "bob@test.com";

        when(eventService.getUnpublishedEvents("bob")).thenReturn(Collections.emptyList());
        when(rsvpService.getRsvpsForUser(email)).thenReturn(null); // triggers your line

        mockMvc.perform(get("/").sessionAttr("email", email))
                .andExpect(status().isOk())
                .andExpect(view().name("welcome/welcome"))
                .andExpect(model().attribute("rsvpEvents", Collections.emptyList()));
    }

    @Test
    void home_shouldTruncateListsToMaxThree() throws Exception {
        String email = "carol@test.com";

        List<Event> unpublished = List.of(new Event(), new Event(), new Event(), new Event());
        List<Event> rsvps = List.of(new Event(), new Event(), new Event(), new Event(), new Event());

        when(eventService.getUnpublishedEvents("carol")).thenReturn(unpublished);
        when(rsvpService.getRsvpsForUser(email)).thenReturn(rsvps);

        mockMvc.perform(get("/").sessionAttr("email", email))
                .andExpect(status().isOk())
                .andExpect(view().name("welcome/welcome"))
                .andExpect(model().attribute("unpublishedEvents", hasSize(3)))
                .andExpect(model().attribute("rsvpEvents", hasSize(3)));
    }

}