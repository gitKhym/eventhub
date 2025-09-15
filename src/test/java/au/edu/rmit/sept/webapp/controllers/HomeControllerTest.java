package au.edu.rmit.sept.webapp.controllers;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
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
                .sessionAttr("username", "alice"))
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
                .sessionAttr("username", "bob"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("unpublishedEvents"))
                .andExpect(model().attribute("unpublishedEvents",
                        unpublished.subList(0, 3))) // only first 3
                .andExpect(view().name("welcome/welcome"));
    }
}