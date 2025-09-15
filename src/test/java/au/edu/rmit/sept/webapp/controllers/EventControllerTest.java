package au.edu.rmit.sept.webapp.controllers;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.services.EventService;
import au.edu.rmit.sept.webapp.services.RsvpService;

@SpringBootTest
@AutoConfigureMockMvc
public class EventControllerTest {

        @Autowired
        private MockMvc mockMvc;

        @MockBean
        private EventService eventService;

        @MockBean
        private RsvpService rsvpService;

        private Event testEvent;
        private LocalDateTime testDate;

        @BeforeEach
        void setUp() {
                testDate = LocalDateTime.of(2026, 12, 25, 14, 30);
                testEvent = createTestEvent("Test Event", "Test description",
                                "Test Club", "Academic", "Test Location", testDate, true, "testuser");
                testEvent.setId(1L);
        }

        // Acceptance Criteria 1: Should see a "Create Event" button when logged in
        @Test
        void eventsPage_shouldShowCreateEventButton_whenLoggedIn() throws Exception {
                List<Event> events = Arrays.asList(testEvent);
                when(eventService.searchEvents(null, null, null)).thenReturn(events);

                mockMvc.perform(get("/events")
                                .sessionAttr("username", "testuser"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/events"))
                                .andExpect(model().attributeExists("events"));
        }

        // Acceptance Criteria 2: Should see empty form when clicking "Create Event"
        @Test
        void createEventPage_shouldShowEmptyForm() throws Exception {
                mockMvc.perform(get("/events/create")
                                .sessionAttr("username", "testuser"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/create"))
                                .andExpect(model().attributeExists("event"));
        }

        // Acceptance Criteria 4: Should show confirmation message when event created
        // successfully
        @Test
        void createEvent_shouldRedirectToEventDetails_whenSuccessful() throws Exception {
                when(eventService.createEvent(any(Event.class))).thenReturn(testEvent);

                mockMvc.perform(post("/events/create")
                                .sessionAttr("username", "testuser")
                                .param("title", "Test Event")
                                .param("description", "Test description")
                                .param("club", "Test Club")
                                .param("location", "Test Location")
                                .param("category", "Academic")
                                .param("date", "2025-12-25T14:30"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/events/1"));
        }

        // Acceptance Criteria 3: Should show error when mandatory fields missing
        @Test
        void createEvent_shouldReturnCreateView_whenValidationErrors() throws Exception {
                mockMvc.perform(post("/events/create")
                                .sessionAttr("username", "testuser")
                                // Send empty form to trigger validation errors
                                .param("title", "")
                                .param("description", ""))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/create"));
        }

        @Test
        void eventDetails_shouldReturnEventNotFound_whenEventDoesNotExist() throws Exception {
                when(eventService.getEventById(999L)).thenReturn(null);

                mockMvc.perform(get("/events/999"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("error/event-not-found"))
                                .andExpect(model().attribute("id", 999L));
        }

        @Test
        void eventDetails_shouldShowEvent_whenEventExists() throws Exception {
                when(eventService.getEventById(1L)).thenReturn(testEvent);

                mockMvc.perform(get("/events/1"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/eventDetails/event-details"))
                                .andExpect(model().attribute("event", testEvent));
        }

        // Acceptance Criteria 4: Should show success message when event edited
        @Test
        void eventDetails_shouldShowSuccessMessage_whenEditedParameterIsTrue() throws Exception {
                when(eventService.getEventById(1L)).thenReturn(testEvent);

                mockMvc.perform(get("/events/1")
                                .param("edited", "true"))
                                .andExpect(status().isOk())
                                .andExpect(model().attribute("successMessage", "Event successfully edited"));
        }

        // Acceptance Criteria 1: Should see "Edit" button when viewing own event
        @Test
        void editEventPage_shouldShowEditForm_whenUserIsCreator() throws Exception {
                when(eventService.getEventById(1L)).thenReturn(testEvent);

                mockMvc.perform(get("/events/1/edit")
                                .sessionAttr("username", "testuser"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/editEvent.html"))
                                .andExpect(model().attribute("event", testEvent));
        }

        // Acceptance Criteria 7: Should not allow editing events not created by user
        @Test
        void editEventPage_shouldRedirectToEventDetails_whenUserNotCreator() throws Exception {
                when(eventService.getEventById(1L)).thenReturn(testEvent);

                mockMvc.perform(get("/events/1/edit")
                                .sessionAttr("username", "differentuser"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/events/1?error=unauthorized"));
        }

        // Acceptance Criteria 2: Should see prepopulated form when editing
        @Test
        void editEventPage_shouldShowPrepopulatedForm() throws Exception {
                when(eventService.getEventById(1L)).thenReturn(testEvent);

                mockMvc.perform(get("/events/1/edit")
                                .sessionAttr("username", "testuser"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/editEvent.html"))
                                .andExpect(model().attribute("event", testEvent));
        }

        // Acceptance Criteria 4: Should redirect with success message after editing
        @Test
        void submitEditEvent_shouldRedirectWithSuccessMessage_whenValid() throws Exception {
                Event updatedEvent = createTestEvent("Updated Event", "Updated description",
                                "Updated Club", "Workshop", "Updated Location", testDate, true, "testuser");
                updatedEvent.setId(1L);
                when(eventService.editEvent(any(Event.class))).thenReturn(updatedEvent);

                mockMvc.perform(post("/events/1/edit")
                                .param("title", "Updated Event")
                                .param("description", "Updated description")
                                .param("club", "Updated Club")
                                .param("location", "Updated Location")
                                .param("category", "Workshop")
                                .param("date", "2026-12-25T14:30"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/events/1?edited=true"));
        }

        // Should reject when the event is in the past
        @Test
        void editEvent_shouldRejectPastDate() throws Exception {
                Event existing = new Event(1L, "Old Title", "Old Desc");
                existing.setCreatedBy("testuser");
                when(eventService.getEventById(1L)).thenReturn(existing);

                mockMvc.perform(post("/events/1/edit")
                                .sessionAttr("username", "testuser")
                                .param("title", "Updated Event")
                                .param("description", "Updated description")
                                .param("club", "Test Club")
                                .param("location", "Test Location")
                                .param("category", "Academic")
                                .param("date", "2020-01-01T10:00")) // past
                                .andExpect(model().attributeHasFieldErrors("event", "date"))
                                .andExpect(view().name("events/editEvent"));
        }

        @Test
        void editEvent_shouldReturnNotFoundView_whenEventDoesNotExist() throws Exception {
                when(eventService.getEventById(999L)).thenReturn(null);

                mockMvc.perform(get("/events/999/edit")
                                .sessionAttr("username", "testuser"))
                                .andExpect(status().isOk())
                                .andExpect(model().attribute("id", 999L))
                                .andExpect(view().name("error/event-not-found"));
        }

        // Acceptance Criteria 2: Should show delete confirmation when delete button
        // clicked
        @Test
        void editEventPage_shouldShowDeleteConfirmation_whenDeleteRequested() throws Exception {
                when(eventService.getEventById(1L)).thenReturn(testEvent);

                mockMvc.perform(get("/events/1/edit")
                                .param("showDeleteConfirm", "true")
                                .sessionAttr("username", "testuser"))
                                .andExpect(status().isOk())
                                .andExpect(model().attribute("showDeleteConfirmation", true));
        }

        // Acceptance Criteria 4: Should show success message after deletion
        @Test
        void deleteEvent_shouldRedirectWithSuccessMessage_whenSuccessful() throws Exception {
                when(eventService.getEventById(1L)).thenReturn(testEvent);
                when(eventService.deleteEvent(1L)).thenReturn(true);

                mockMvc.perform(post("/events/1/delete")
                                .sessionAttr("username", "testuser"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/events?deleted=true"));
        }

        // Acceptance Criteria 8: Should not allow deleting events not created by user
        @Test
        void deleteEvent_shouldRedirectToEventDetails_whenUserNotCreator() throws Exception {
                when(eventService.getEventById(1L)).thenReturn(testEvent);

                mockMvc.perform(post("/events/1/delete")
                                .sessionAttr("username", "differentuser"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/events/1?error=unauthorized"));
        }

        @Test
        void deleteEvent_shouldRedirectUnauthorized_whenUserNotCreator() throws Exception {
                Event event = new Event();
                event.setId(200L);
                event.setCreatedBy("creatorUser");

                when(eventService.getEventById(200L)).thenReturn(event);

                mockMvc.perform(post("/events/200/delete")
                                .sessionAttr("username", "differentUser"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/events/200?error=unauthorized"));
        }

        @Test
        void deleteEvent_shouldReturnEventNotFound_whenEventDoesNotExist() throws Exception {
                when(eventService.getEventById(999L)).thenReturn(null);

                mockMvc.perform(post("/events/999/delete")
                                .sessionAttr("username", "testuser"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("error/event-not-found"))
                                .andExpect(model().attribute("id", 999L));
        }

        @Test
        void deleteEvent_shouldReturnEventNotFound_whenExceptionAndEventNotExists() throws Exception {
                // First call returns an event (so we pass the initial null check)
                // Second call (in catch block) returns null
                when(eventService.getEventById(999L))
                                .thenReturn(createTestEvent("Test", "Desc", "Club", "Academic", "Location", testDate,
                                                true, "testuser"))
                                .thenReturn(null); // Second call returns null

                when(eventService.deleteEvent(999L)).thenThrow(new RuntimeException("Database error"));

                mockMvc.perform(post("/events/999/delete")
                                .sessionAttr("username", "testuser"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("error/event-not-found"))
                                .andExpect(model().attribute("id", 999L));
        }

        @Test
        void deleteEvent_shouldShowError_whenDeletionFails() throws Exception {
                when(eventService.getEventById(1L)).thenReturn(testEvent);
                when(eventService.deleteEvent(1L)).thenReturn(false);

                mockMvc.perform(post("/events/1/delete")
                                .sessionAttr("username", "testuser"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/editEvent"))
                                .andExpect(model().attribute("error", "Failed to delete event"));
        }

        // Acceptance Criteria 5: Event should be shown on the UI after creation
        @Test
        void eventsIndex_shouldShowEvents() throws Exception {
                List<Event> events = Arrays.asList(testEvent);
                when(eventService.searchEvents(null, null, null)).thenReturn(events);

                mockMvc.perform(get("/events"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/events"))
                                .andExpect(model().attribute("events", events));
        }

        @Test
        void eventsIndex_shouldShowDeleteSuccessMessage_whenDeletedParamIsTrue()
                        throws Exception {
                when(eventService.searchEvents(null, null,
                                null)).thenReturn(Arrays.asList());

                mockMvc.perform(get("/events")
                                .param("deleted", "true"))
                                .andExpect(status().isOk())
                                .andExpect(model().attribute("deleteSuccess", "Event successfully deleted"));
        }

        // Acceptance Criteria 1: Should see "Unpublished Events" section on homepage
        // Acceptance Criteria 2: Should see unpublished events in the section
        @Test
        void unpublishedEvents_shouldShowUnpublishedEventsPage() throws Exception {
                Event unpublishedEvent = createTestEvent("Unpublished Event", "Draft",
                                "Test Club", "Academic", "Test Location", testDate, false, "testuser");
                List<Event> unpublishedEvents = Arrays.asList(unpublishedEvent);
                when(eventService.getUnpublishedEvents("testuser")).thenReturn(unpublishedEvents);

                mockMvc.perform(get("/unpublishedEvents")
                                .sessionAttr("username", "testuser"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/unpublishedEvents"))
                                .andExpect(model().attribute("allUnpublishedEvents", unpublishedEvents));
        }

        // Acceptance Criteria 3: Should show message when no unpublished events
        @Test
        void unpublishedEvents_shouldShowEmptyMessage_whenNoEvents() throws Exception {
                when(eventService.getUnpublishedEvents("testuser")).thenReturn(Arrays.asList());

                mockMvc.perform(get("/unpublishedEvents")
                                .sessionAttr("username", "testuser"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/unpublishedEvents"))
                                .andExpect(model().attribute("allUnpublishedEvents", Arrays.asList()));
        }

        @Test
        void constructor_shouldInjectDependencies() {
                EventController controller = new EventController(eventService, rsvpService);
                // Controller is created successfully if no exceptions thrown
                assertNotNull(controller);
        }

        @Test
        void deleteEvent_shouldShowError_whenRuntimeExceptionThrown() throws Exception {
                when(eventService.getEventById(1L)).thenReturn(testEvent);
                when(eventService.deleteEvent(1L)).thenThrow(new RuntimeException("Database error"));

                mockMvc.perform(post("/events/1/delete")
                                .sessionAttr("username", "testuser"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/editEvent"))
                                .andExpect(model().attribute("error", "Failed to delete event: Database error"));
        }

        @Test
        void createEvent_shouldRejectPastDate() throws Exception {
                mockMvc.perform(post("/events/create")
                                .sessionAttr("username", "testuser")
                                .param("title", "Test Event")
                                .param("description", "Some description")
                                .param("date", "2020-01-01T10:00")) // clearly in the past
                                .andExpect(model().attributeHasFieldErrors("event", "date"))
                                .andExpect(view().name("events/create"));
        }

        private Event createTestEvent(String title, String description, String club,
                        String category, String location, LocalDateTime date,
                        boolean published, String createdBy) {
                Event event = new Event();
                event.setTitle(title);
                event.setDescription(description);
                event.setClub(club);
                event.setCategory(category);
                event.setLocation(location);
                event.setDate(date);
                event.setPublished(published);
                event.setCreatedBy(createdBy);
                return event;
        }
}