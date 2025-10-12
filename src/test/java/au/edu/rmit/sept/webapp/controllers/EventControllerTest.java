package au.edu.rmit.sept.webapp.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Base64;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.is;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.models.EventImage;
import au.edu.rmit.sept.webapp.models.RecommendedEvents;
import au.edu.rmit.sept.webapp.models.Rsvp;
import au.edu.rmit.sept.webapp.models.Ticket;
import au.edu.rmit.sept.webapp.services.EventService;
import au.edu.rmit.sept.webapp.services.FeedbackService;
import au.edu.rmit.sept.webapp.services.RsvpService;
import au.edu.rmit.sept.webapp.services.EventImageService;
import au.edu.rmit.sept.webapp.services.TicketServiceImpl;
import jakarta.servlet.http.HttpSession;

import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

@SpringBootTest
@AutoConfigureMockMvc
public class EventControllerTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private EventController eventController;

        @MockBean
        private EventService eventService;

        @MockBean
        private RsvpService rsvpService;

        @MockBean
        private FeedbackService feedbackService;

        @MockBean
        private EventImageService eventImageService;

        @MockBean
        private TicketServiceImpl ticketService;

        private Event testEvent;
        private LocalDateTime testDate;
        private RecommendedEvents recommendedEvents;

        private MockHttpSession getSessionWithEmail() {
                MockHttpSession session = new MockHttpSession();
                session.setAttribute("email", "test@example.com");
                session.setAttribute("username", "tester");
                return session;
        }

        @BeforeEach
        void setUp() {
                testDate = LocalDateTime.of(2026, 12, 25, 14, 30);
                testEvent = createTestEvent("Test Event", "Test description",
                                "Test Club", "Academic", "Test Location", testDate, true, "testuser");
                testEvent.setId(1L);
                recommendedEvents = new RecommendedEvents(List.of(testEvent), Map.of("Music", 2L));
        }

        // Acceptance Criteria 1: Should see a "Create Event" button when logged in
        @Test
        void eventsPage_shouldShowCreateEventButton_whenLoggedIn() throws Exception {
                List<Event> events = Arrays.asList(testEvent);
                when(eventService.searchEvents(null, null, null)).thenReturn(events);

                mockMvc.perform(get("/events")
                                .sessionAttr("username", "testuser")
                                .sessionAttr("email", "test@example.com"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/events"))
                                .andExpect(model().attributeExists("events"));
        }

        // Acceptance Criteria 2: Should see empty form when clicking "Create Event"
        @Test
        void createEventPage_shouldShowEmptyForm() throws Exception {
                mockMvc.perform(get("/events/create")
                                .sessionAttr("username", "testuser")
                                .sessionAttr("email", "test@example.com"))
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
        void eventsPage_shouldExcludeEventsWithNullDate() throws Exception {
                Event nullDateEvent = createTestEvent("Null Date Event", "desc", "Club",
                                "Academic", "Loc", null, true, "user"); // Date = null
                Event futureEvent = createTestEvent("Future Event", "desc", "Club",
                                "Academic", "Loc", LocalDateTime.now().plusDays(5), true, "user");

                when(eventService.searchEvents(null, null, null))
                                .thenReturn(List.of(nullDateEvent, futureEvent));

                mockMvc.perform(get("/events").sessionAttr("email", "test@example.com"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/events"))
                                .andExpect(content().string(containsString("Future Event")))
                                .andExpect(content().string(not(containsString("Null Date Event"))));
        }

        @Test
        void createEvent_shouldAllowNullDate() throws Exception {
                mockMvc.perform(post("/events/create")
                                .sessionAttr("username", "testuser")
                                .param("title", "No Date Event")
                                .param("description", "This event has no date"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/create"))
                                .andExpect(model().attributeHasNoErrors("event"));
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

        @Test
        void deleteEvent_shouldRedirectUnauthorized_whenUserIsNull() throws Exception {
                Event event = new Event();
                event.setId(300L);
                event.setCreatedBy("owner");
                when(eventService.getEventById(300L)).thenReturn(event);

                mockMvc.perform(post("/events/300/delete")) // no username
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/events/300?error=unauthorized"));
        }

        // Acceptance Criteria 5: Event should be shown on the UI after creation
        @Test
        void eventsIndex_shouldShowEvents() throws Exception {
                List<Event> events = Arrays.asList(testEvent);
                when(eventService.searchEvents(null, null, null)).thenReturn(events);

                mockMvc.perform(get("/events")
                                .sessionAttr("email", "test@example.com"))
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
                                .param("deleted", "true")
                                .sessionAttr("email", "test@example.com"))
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
                EventController controller = new EventController(eventService, rsvpService, feedbackService,
                                eventImageService, ticketService);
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

        // UI VERIFICATION TESTS
        @Test
        void createEventPage_shouldRenderFormFieldsAndButtons() throws Exception {
                mockMvc.perform(get("/events/create").sessionAttr("username", "joy")
                                .sessionAttr("email", "joy@example.com"))
                                .andExpect(status().isOk())
                                .andExpect(content().string(containsString("Create Event")))
                                .andExpect(content().string(containsString("Title")))
                                .andExpect(content().string(containsString("Description")))
                                .andExpect(content().string(containsString("Club")))
                                .andExpect(content().string(containsString("Location")))
                                .andExpect(content().string(containsString("Date")))
                                .andExpect(content().string(containsString("Category")))
                                .andExpect(content().string(containsString("Published")))
                                .andExpect(content().string(containsString("Cancel")))
                                .andExpect(content().string(containsString("* Required fields")));
        }

        @Test
        void createEventPage_shouldRedirectToLogin_whenNotLoggedIn() throws Exception {
                mockMvc.perform(get("/events/create"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/login"));
        }

        @Test
        void createEventPage_shouldShowForm_whenLoggedIn() throws Exception {
                mockMvc.perform(get("/events/create")
                                .sessionAttr("email", "test@example.com")
                                .sessionAttr("username", "tester"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/create"))
                                .andExpect(model().attributeExists("event"));
        }

        @Test
        void editEventPage_shouldRenderPrepopulatedFieldsAndButtons() throws Exception {
                Event event = new Event();
                event.setId(42L);
                event.setTitle("Edit Me");
                event.setDescription("Editable description");
                event.setClub("Science Club");
                event.setLocation("Room 101");
                event.setDate(LocalDateTime.of(2026, 6, 10, 14, 0));
                event.setCategory("Workshop");
                event.setCreatedBy("joy");

                when(eventService.getEventById(42L)).thenReturn(event);

                mockMvc.perform(get("/events/42/edit").sessionAttr("username", "joy"))
                                .andExpect(status().isOk())
                                .andExpect(content().string(containsString("Edit Event")))
                                .andExpect(content().string(containsString("Edit Me")))
                                .andExpect(content().string(containsString("Editable description")))
                                .andExpect(content().string(containsString("Science Club")))
                                .andExpect(content().string(containsString("Room 101")))
                                .andExpect(content().string(containsString("Workshop")))
                                .andExpect(content().string(containsString("Save Changes")))
                                .andExpect(content().string(containsString("Cancel")))
                                .andExpect(content().string(containsString("Delete Event")));
        }

        @Test
        void editEvent_shouldAllowNullDate() throws Exception {
                Event existing = new Event(1L, "Old Title", "Old Desc");
                existing.setCreatedBy("testuser");
                when(eventService.getEventById(1L)).thenReturn(existing);

                Event updated = new Event(1L, "Updated Event", "Updated description");
                updated.setCreatedBy("testuser");
                when(eventService.editEvent(any(Event.class))).thenReturn(updated);

                mockMvc.perform(post("/events/1/edit")
                                .sessionAttr("username", "testuser")
                                .param("title", "Updated Event")
                                .param("description", "Updated description")
                                .param("date", ""))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/events/1?edited=true"));
        }

        @Test
        void editEvent_shouldAcceptFutureDate() throws Exception {
                Event existing = new Event(1L, "Old Title", "Old Desc");
                existing.setCreatedBy("testuser");
                when(eventService.getEventById(1L)).thenReturn(existing);

                Event updated = new Event(1L, "Updated Event", "Updated description");
                updated.setCreatedBy("testuser");
                when(eventService.editEvent(any(Event.class))).thenReturn(updated);

                mockMvc.perform(post("/events/1/edit")
                                .sessionAttr("username", "testuser")
                                .param("title", "Updated Event")
                                .param("description", "Updated description")
                                .param("date", "2030-01-01T10:00"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/events/1?edited=true"));
        }

        @Test
        void editEventPage_shouldShowDeleteConfirmationModalWhenRequested() throws Exception {
                Event event = new Event();
                event.setId(42L);
                event.setTitle("Delete Me");
                event.setCreatedBy("joy");

                when(eventService.getEventById(42L)).thenReturn(event);

                mockMvc.perform(get("/events/42/edit?showDeleteConfirm=true").sessionAttr("username", "joy"))
                                .andExpect(status().isOk())
                                .andExpect(content()
                                                .string(containsString("Are you sure you want to delete event")))
                                .andExpect(content().string(containsString("Confirm Delete")))
                                .andExpect(content().string(containsString("Cancel")));
        }

        @Test
        void eventsPage_shouldRedirectToLogin_whenNotLoggedIn() throws Exception {
                mockMvc.perform(get("/events"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/login"));
        }

        @Test
        void eventsPage_shouldShowEvents_whenLoggedIn() throws Exception {
                when(eventService.searchEvents(null, null, null))
                                .thenReturn(List.of(testEvent));

                mockMvc.perform(get("/events")
                                .sessionAttr("email", "test@example.com")
                                .sessionAttr("username", "tester"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/events"))
                                .andExpect(model().attributeExists("events"));
        }

        @Test
        void eventDetailsPage_shouldRenderEventDetailsAndActions() throws Exception {
                Event event = new Event();
                event.setId(99L);
                event.setTitle("Details Test");
                event.setDescription("Full event details");
                event.setClub("Art Club");
                event.setLocation("Gallery Hall");
                event.setDate(LocalDateTime.of(2026, 7, 15, 19, 30));
                event.setCreatedBy("joy");

                when(eventService.getEventById(99L)).thenReturn(event);

                mockMvc.perform(get("/events/99").sessionAttr("username", "joy"))
                                .andExpect(status().isOk())
                                .andExpect(content().string(containsString("Details Test")))
                                .andExpect(content().string(containsString("Full event details")))
                                .andExpect(content().string(containsString("Art Club")))
                                .andExpect(content().string(containsString("Gallery Hall")))
                                .andExpect(content().string(containsString("July 15, 2026"))) // Date check
                                .andExpect(content().string(containsString("7:30 PM"))) // Time check
                                .andExpect(content().string(containsString("RSVP")))
                                .andExpect(content().string(containsString("Edit")))
                                .andExpect(content().string(containsString("Share Event")));
        }

        @Test
        void eventDetailsPage_shouldShowSuccessMessageWhenEdited() throws Exception {
                Event event = new Event();
                event.setId(100L);
                event.setTitle("Edited Event");
                event.setDate(LocalDateTime.now().plusDays(1));
                event.setCreatedBy("joy");

                when(eventService.getEventById(100L)).thenReturn(event);

                mockMvc.perform(get("/events/100?edited=true").sessionAttr("username",
                                "joy"))
                                .andExpect(status().isOk())
                                .andExpect(content().string(containsString("Event successfully edited")));
        }

        @Test
        void eventDetailsPage_shouldShowUnauthorizedMessageWhenErrorParamPresent()
                        throws Exception {
                Event event = new Event();
                event.setId(100L);
                event.setTitle("Edited Event");
                event.setCreatedBy("joy");
                event.setDate(LocalDateTime.now().plusDays(1));

                when(eventService.getEventById(101L)).thenReturn(event);

                mockMvc.perform(get("/events/101?error=unauthorized").sessionAttr("username",
                                "joy"))
                                .andExpect(status().isOk())
                                .andExpect(content()
                                                .string(containsString("You are not authorized to edit this event")));
        }

        @Test
        void eventDetailsPage_shouldNotShowEditButton_whenUserIsNotCreator() throws Exception {
                Event event = new Event();
                event.setId(777L);
                event.setTitle("Creator Event");
                event.setDescription("Visible to all");
                event.setClub("Test Club");
                event.setLocation("Main Hall");
                event.setDate(LocalDateTime.of(2026, 10, 10, 12, 0));
                event.setCreatedBy("creatorUser");

                when(eventService.getEventById(777L)).thenReturn(event);

                mockMvc.perform(get("/events/777").sessionAttr("username", "differentUser"))
                                .andExpect(status().isOk())
                                .andExpect(content().string(containsString("Creator Event")))
                                .andExpect(content().string(not(containsString("/events/777/edit"))));
        }

        @Test
        void unpublishedEventsPage_shouldRenderCardsAndActions() throws Exception {
                Event e1 = new Event();
                e1.setId(1L);
                e1.setTitle("Draft One");
                e1.setDescription("First draft");
                e1.setClub("Drama Club");
                e1.setLocation("Auditorium");
                e1.setDate(LocalDateTime.of(2026, 8, 5, 17, 0));
                e1.setCreatedBy("joy");

                Event e2 = new Event();
                e2.setId(2L);
                e2.setTitle("Draft Two");
                e2.setDescription("Second draft");
                e2.setClub("Music Club");
                e2.setLocation("Studio");
                e2.setDate(LocalDateTime.of(2026, 8, 6, 18, 0));
                e2.setCreatedBy("joy");

                when(eventService.getUnpublishedEvents("joy")).thenReturn(List.of(e1, e2));

                mockMvc.perform(get("/unpublishedEvents").sessionAttr("username", "joy"))
                                .andExpect(status().isOk())
                                .andExpect(content().string(containsString("My Unpublished Events")))
                                .andExpect(content().string(containsString("Draft One")))
                                .andExpect(content().string(containsString("First draft")))
                                .andExpect(content().string(containsString("Drama Club")))
                                .andExpect(content().string(containsString("Auditorium")))
                                .andExpect(content().string(containsString("DRAFT")))
                                .andExpect(content().string(containsString("View Details")))
                                .andExpect(content().string(containsString("Draft Two")));
        }

        @Test
        void unpublishedEventsPage_shouldShowEmptyStateMessageWhenNoEvents() throws Exception {
                when(eventService.getUnpublishedEvents("joy")).thenReturn(List.of());

                mockMvc.perform(get("/unpublishedEvents").sessionAttr("username", "joy"))
                                .andExpect(status().isOk())
                                .andExpect(content().string(containsString("You do not have any unpublished events.")))
                                .andExpect(content().string(containsString("Create one now!")));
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

        @Test
        void editEvent_shouldRedirectUnauthorized_whenUserIsNull() throws Exception {
                Event event = new Event();
                event.setId(500L);
                event.setCreatedBy("owner");

                when(eventService.getEventById(500L)).thenReturn(event);

                mockMvc.perform(get("/events/500/edit")) // no sessionAttr("username")
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/events/500?error=unauthorized"));
        }

        // ===================== EVENT LISTING =====================

        // Acceptance Criteria: Should show only future events, sorted ascending
        @Test
        void eventsPage_shouldShowOnlyFutureEvents_sortedAscending() throws Exception {
                Event pastEvent = createTestEvent("Past", "desc", "Club", "Academic",
                                "Loc", LocalDateTime.now().minusDays(1), true, "user");
                Event future1 = createTestEvent("Future1", "desc", "Club", "Academic",
                                "Loc", LocalDateTime.now().plusDays(1), true, "user");
                Event future2 = createTestEvent("Future2", "desc", "Club", "Academic",
                                "Loc", LocalDateTime.now().plusDays(2), true, "user");

                when(eventService.searchEvents(null, null, null))
                                .thenReturn(List.of(pastEvent, future2, future1));

                mockMvc.perform(get("/events")
                                .sessionAttr("email", "test@example.com"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/events"))
                                .andExpect(content().string(not(containsString("Past"))))
                                .andExpect(content().string(containsString("Future1")))
                                .andExpect(content().string(containsString("Future2")));
        }

        // ===================== SEARCH =====================

        // Acceptance Criteria: Should return results when keyword matches
        @Test
        void eventsPage_shouldShowResults_whenSearchKeywordMatches() throws Exception {
                Event musicEvent = createTestEvent("Music Fest", "desc", "Club", "Social",
                                "Hall", LocalDateTime.now().plusDays(5), true, "user");

                when(eventService.searchEvents(anyString(), isNull(), isNull()))
                                .thenReturn(List.of(musicEvent));

                mockMvc.perform(get("/events").param("search", "Music")
                                .sessionAttr("email", "test@example.com"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/events"))
                                .andExpect(content().string(containsString("Music Fest")));
        }

        // Acceptance Criteria: Should show "No results found" when keyword does not
        // match
        @Test
        void eventsPage_shouldShowNoResultsMessage_whenKeywordDoesNotMatch() throws Exception {
                when(eventService.searchEvents("unknown", null, null)).thenReturn(List.of());

                mockMvc.perform(get("/events").param("search", "unknown")
                                .sessionAttr("email", "test@example.com"))
                                .andExpect(status().isOk())
                                .andExpect(content().string(containsString("No results found")));
        }

        // ===================== FILTERING =====================

        // Acceptance Criteria: Should filter events by category
        @Test
        void eventsPage_shouldFilterByCategory() throws Exception {
                Event sportsEvent = createTestEvent("Soccer Match", "desc", "Sports Club", "Sports",
                                "Stadium", LocalDateTime.now().plusDays(3), true, "user");

                when(eventService.searchEvents(null, "Sports", null)).thenReturn(List.of(sportsEvent));

                mockMvc.perform(get("/events").param("category", "Sports")
                                .sessionAttr("email", "test@example.com"))
                                .andExpect(status().isOk())
                                .andExpect(content().string(containsString("Soccer Match")));
        }

        // Acceptance Criteria: Should filter events by date
        @Test
        void eventsPage_shouldFilterByDate() throws Exception {
                LocalDateTime targetDate = LocalDateTime.of(2026, 12, 25, 14, 30);
                Event christmas = createTestEvent("Christmas Party", "desc", "Club", "Social",
                                "Hall", targetDate, true, "user");

                when(eventService.searchEvents(null, null, targetDate.toLocalDate())).thenReturn(List.of(christmas));

                mockMvc.perform(get("/events").param("date", "2026-12-25")
                                .sessionAttr("email", "test@example.com"))
                                .andExpect(status().isOk())
                                .andExpect(content().string(containsString("Christmas Party")));
        }

        // Acceptance Criteria: Should filter events by category and date combined
        @Test
        void eventsPage_shouldFilterByCategoryAndDate() throws Exception {
                LocalDateTime date = LocalDateTime.now().plusDays(10);
                Event event = createTestEvent("Tech Workshop", "desc", "Tech Club", "Academic",
                                "Lab", date, true, "user");

                when(eventService.searchEvents(null, "Academic", date.toLocalDate()))
                                .thenReturn(List.of(event));

                mockMvc.perform(get("/events")
                                .param("category", "Academic")
                                .param("date", date.toLocalDate().toString())
                                .sessionAttr("email", "test@example.com"))
                                .andExpect(status().isOk())
                                .andExpect(content().string(containsString("Tech Workshop")));
        }

        // Acceptance Criteria: Should show "No results found" when filter excludes all
        // events
        @Test
        void eventsPage_shouldShowNoResults_whenFilterRemovesAll() throws Exception {
                when(eventService.searchEvents(null, "Nonexistent", null)).thenReturn(List.of());

                mockMvc.perform(get("/events").param("category", "Nonexistent")
                                .sessionAttr("email", "test@example.com"))
                                .andExpect(status().isOk())
                                .andExpect(content().string(containsString("No results found")));
        }

        // ===================== EVENT DETAILS =====================

        // Acceptance Criteria: Should navigate to details page when event exists
        @Test
        void eventsPage_shouldNavigateToEventDetails_whenViewDetailsClicked() throws Exception {
                when(eventService.getEventById(1L)).thenReturn(testEvent);

                mockMvc.perform(get("/events/1"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/eventDetails/event-details"))
                                .andExpect(content().string(containsString("Test Event")))
                                .andExpect(content().string(containsString("Test description")));
        }

        // Acceptance Criteria: Event details page should render back button
        @Test
        void eventDetails_shouldRenderBackButton() throws Exception {
                when(eventService.getEventById(1L)).thenReturn(testEvent);

                mockMvc.perform(get("/events/1"))
                                .andExpect(status().isOk())
                                .andExpect(content().string(containsString("back-button")));
        }

        // Tests for Event Feedback
        @Test
        void submitFeedback_shouldReturnEventNotFound_whenEventDoesNotExist() throws Exception {
                when(eventService.getEventById(999L)).thenReturn(null);

                mockMvc.perform(post("/events/999/feedback")
                                .sessionAttr("email", "test@example.com")
                                .param("rating", "5")
                                .param("comments", "Great event!"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("error/event-not-found"))
                                .andExpect(model().attribute("id", 999L));
        }

        @Test
        void submitFeedback_shouldRedirectUnauthorized_whenUserNotLoggedIn() throws Exception {
                Event event = createTestEvent("Test Event", "Description",
                                "Club", "Academic", "Location", testDate, true, "creator");
                event.setId(1L);
                when(eventService.getEventById(1L)).thenReturn(event);

                mockMvc.perform(post("/events/1/feedback")
                                // No session email attribute
                                .param("rating", "5")
                                .param("comments", "Great event!"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/events/1?error=unauthorized"));
        }

        @Test
        void submitFeedback_shouldRedirectUnauthorized_whenEmailIsBlank() throws Exception {
                Event event = createTestEvent("Test Event", "Description",
                                "Club", "Academic", "Location", testDate, true, "creator");
                event.setId(1L);
                when(eventService.getEventById(1L)).thenReturn(event);

                mockMvc.perform(post("/events/1/feedback")
                                .sessionAttr("email", "  ") // Blank email
                                .param("rating", "5")
                                .param("comments", "Great event!"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/events/1?error=unauthorized"));
        }

        @Test
        void submitFeedback_shouldShowMessage_whenUserAlreadySubmittedFeedback() throws Exception {
                Event event = createTestEvent("Test Event", "Description",
                                "Club", "Academic", "Location", testDate, true, "creator");
                event.setId(1L);
                String userEmail = "test@example.com";

                when(eventService.getEventById(1L)).thenReturn(event);
                when(feedbackService.userHasSubmittedFeedback(1L, userEmail)).thenReturn(true);
                when(rsvpService.hasUserRsvped(1L, userEmail)).thenReturn(false);

                mockMvc.perform(post("/events/1/feedback")
                                .sessionAttr("email", userEmail)
                                .param("rating", "5")
                                .param("comments", "Great event!"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/eventDetails/event-details"))
                                .andExpect(model().attribute("event", event))
                                .andExpect(model().attribute("hasSubmittedFeedback", true))
                                .andExpect(model().attribute("feedbackError",
                                                "You have already submitted feedback for this event."));
        }

        @Test
        void submitFeedback_shouldReturnFormWithErrors_whenCommentsAreEmpty() throws Exception {
                Event event = createTestEvent("Test Event", "Description",
                                "Club", "Academic", "Location", testDate, true, "creator");
                event.setId(1L);
                String userEmail = "test@example.com";

                when(eventService.getEventById(1L)).thenReturn(event);
                when(feedbackService.userHasSubmittedFeedback(1L, userEmail)).thenReturn(false);
                when(rsvpService.hasUserRsvped(1L, userEmail)).thenReturn(false);

                mockMvc.perform(post("/events/1/feedback")
                                .sessionAttr("email", userEmail)
                                .param("rating", "5")
                                .param("comments", "")) // Empty comments
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/eventDetails/event-details"))
                                .andExpect(model().attributeHasFieldErrors("feedback", "comments"))
                                .andExpect(model().attribute("showFeedbackForm", true));
        }

        @Test
        void submitFeedback_shouldReturnFormWithErrors_whenCommentsAreWhitespace() throws Exception {
                Event event = createTestEvent("Test Event", "Description",
                                "Club", "Academic", "Location", testDate, true, "creator");
                event.setId(1L);
                String userEmail = "test@example.com";

                when(eventService.getEventById(1L)).thenReturn(event);
                when(feedbackService.userHasSubmittedFeedback(1L, userEmail)).thenReturn(false);
                when(rsvpService.hasUserRsvped(1L, userEmail)).thenReturn(false);

                mockMvc.perform(post("/events/1/feedback")
                                .sessionAttr("email", userEmail)
                                .param("rating", "5")
                                .param("comments", "   ")) // Whitespace only
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/eventDetails/event-details"))
                                .andExpect(model().attributeHasFieldErrors("feedback", "comments"));
        }

        @Test
        void submitFeedback_shouldReturnFormWithErrors_whenRatingIsZero() throws Exception {
                Event event = createTestEvent("Test Event", "Description",
                                "Club", "Academic", "Location", testDate, true, "creator");
                event.setId(1L);
                String userEmail = "test@example.com";

                when(eventService.getEventById(1L)).thenReturn(event);
                when(feedbackService.userHasSubmittedFeedback(1L, userEmail)).thenReturn(false);
                when(rsvpService.hasUserRsvped(1L, userEmail)).thenReturn(false);

                mockMvc.perform(post("/events/1/feedback")
                                .sessionAttr("email", userEmail)
                                .param("rating", "0") // Invalid rating
                                .param("comments", "Great event!"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/eventDetails/event-details"))
                                .andExpect(model().attributeHasFieldErrors("feedback", "rating"));
        }

        @Test
        void submitFeedback_shouldReturnFormWithErrors_whenBothRatingAndCommentsInvalid() throws Exception {
                Event event = createTestEvent("Test Event", "Description",
                                "Club", "Academic", "Location", testDate, true, "creator");
                event.setId(1L);
                String userEmail = "test@example.com";

                when(eventService.getEventById(1L)).thenReturn(event);
                when(feedbackService.userHasSubmittedFeedback(1L, userEmail)).thenReturn(false);
                when(rsvpService.hasUserRsvped(1L, userEmail)).thenReturn(false);

                mockMvc.perform(post("/events/1/feedback")
                                .sessionAttr("email", userEmail)
                                .param("rating", "0")
                                .param("comments", ""))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/eventDetails/event-details"))
                                .andExpect(model().attributeHasFieldErrors("feedback", "rating"))
                                .andExpect(model().attributeHasFieldErrors("feedback", "comments"));
        }

        @Test
        void submitFeedback_shouldRedirectWithSuccess_whenValidFeedbackSubmitted() throws Exception {
                Event event = createTestEvent("Test Event", "Description",
                                "Club", "Academic", "Location", testDate, true, "creator");
                event.setId(1L);
                String userEmail = "test@example.com";

                when(eventService.getEventById(1L)).thenReturn(event);
                when(feedbackService.userHasSubmittedFeedback(1L, userEmail)).thenReturn(false);

                mockMvc.perform(post("/events/1/feedback")
                                .sessionAttr("email", userEmail)
                                .param("rating", "5")
                                .param("comments", "Excellent event, learned a lot!"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/events/1?feedbackSubmitted=true"));

                // Verify feedback was saved with correct details
                verify(feedbackService).createAndSaveFeedback(argThat(feedback -> feedback.getEventID().equals(1L) &&
                                feedback.getUser().equals(userEmail) &&
                                feedback.getRating() == 5 &&
                                feedback.getComments().equals("Excellent event, learned a lot!")));
        }

        @Test
        void submitFeedback_shouldRejectWhenCommentsNull() throws Exception {
                Event event = createTestEvent("Test Event", "Description",
                                "Club", "Academic", "Location", testDate, true, "creator");
                event.setId(1L);
                String userEmail = "test@example.com";

                when(eventService.getEventById(1L)).thenReturn(event);
                when(feedbackService.userHasSubmittedFeedback(1L, userEmail)).thenReturn(false);
                when(rsvpService.hasUserRsvped(1L, userEmail)).thenReturn(true);

                mockMvc.perform(post("/events/1/feedback")
                                .sessionAttr("email", userEmail)
                                .param("rating", "4"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/eventDetails/event-details"))
                                .andExpect(model().attributeHasFieldErrors("feedback", "comments"));
        }

        @Test
        void eventDetails_shouldShowEventDetails_whenEventExists() throws Exception {
                Event event = createTestEvent("Test Event", "Description",
                                "Club", "Academic", "Location", testDate, true, "creator");
                event.setId(1L);
                String userEmail = "test@example.com";

                when(eventService.getEventById(1L)).thenReturn(event);
                when(rsvpService.hasUserRsvped(1L, userEmail)).thenReturn(false);
                when(feedbackService.userHasSubmittedFeedback(1L, userEmail)).thenReturn(false);

                mockMvc.perform(get("/events/1")
                                .sessionAttr("email", userEmail))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/eventDetails/event-details"))
                                .andExpect(model().attribute("event", event))
                                .andExpect(model().attribute("hasRsvped", false))
                                .andExpect(model().attribute("hasSubmittedFeedback", false));
        }

        @Test
        void eventDetails_shouldShowSuccessMessage_whenEditedParameterIsTrue() throws Exception {
                Event event = createTestEvent("Test Event", "Description",
                                "Club", "Academic", "Location", testDate, true, "creator");
                event.setId(1L);

                when(eventService.getEventById(1L)).thenReturn(event);
                when(rsvpService.hasUserRsvped(anyLong(), any())).thenReturn(false);
                when(feedbackService.userHasSubmittedFeedback(anyLong(), any())).thenReturn(false);

                mockMvc.perform(get("/events/1")
                                .param("edited", "true")
                                .sessionAttr("email", "test@example.com"))
                                .andExpect(status().isOk())
                                .andExpect(model().attribute("successMessage", "Event successfully edited"));
        }

        @Test
        void eventDetails_shouldShowFeedbackSuccessMessage_whenFeedbackSubmittedParameterIsTrue() throws Exception {
                Event event = createTestEvent("Test Event", "Description",
                                "Club", "Academic", "Location", testDate, true, "creator");
                event.setId(1L);

                when(eventService.getEventById(1L)).thenReturn(event);
                when(rsvpService.hasUserRsvped(anyLong(), any())).thenReturn(false);
                when(feedbackService.userHasSubmittedFeedback(anyLong(), any())).thenReturn(false);

                mockMvc.perform(get("/events/1")
                                .param("feedbackSubmitted", "true")
                                .sessionAttr("email", "test@example.com"))
                                .andExpect(status().isOk())
                                .andExpect(model().attribute("feedbackSuccessMessage",
                                                "Your feedback has been successfully submitted!"));
        }

        @Test
        void eventDetails_shouldSetEventPassedFlag_whenEventIsInPast() throws Exception {
                LocalDateTime pastDate = LocalDateTime.of(2020, 1, 1, 10, 0);
                Event event = createTestEvent("Past Event", "Description",
                                "Club", "Academic", "Location", pastDate, true, "creator");
                event.setId(1L);

                when(eventService.getEventById(1L)).thenReturn(event);
                when(rsvpService.hasUserRsvped(anyLong(), any())).thenReturn(false);
                when(feedbackService.userHasSubmittedFeedback(anyLong(), any())).thenReturn(false);

                mockMvc.perform(get("/events/1")
                                .sessionAttr("email", "test@example.com"))
                                .andExpect(status().isOk())
                                .andExpect(model().attribute("eventHasPassed", true));
        }

        @Test
        void eventDetails_shouldSetEventNotPassedFlag_whenEventIsInFuture() throws Exception {
                LocalDateTime futureDate = LocalDateTime.of(2030, 12, 25, 14, 30);
                Event event = createTestEvent("Future Event", "Description",
                                "Club", "Academic", "Location", futureDate, true, "creator");
                event.setId(1L);

                when(eventService.getEventById(1L)).thenReturn(event);
                when(rsvpService.hasUserRsvped(anyLong(), any())).thenReturn(false);
                when(feedbackService.userHasSubmittedFeedback(anyLong(), any())).thenReturn(false);

                mockMvc.perform(get("/events/1")
                                .sessionAttr("email", "test@example.com"))
                                .andExpect(status().isOk())
                                .andExpect(model().attribute("eventHasPassed", false));
        }

        @Test
        void eventDetails_shouldShowUserHasSubmittedFeedback_whenUserHasSubmittedFeedback() throws Exception {
                Event event = createTestEvent("Test Event", "Description",
                                "Club", "Academic", "Location", testDate, true, "creator");
                event.setId(1L);
                String userEmail = "test@example.com";

                when(eventService.getEventById(1L)).thenReturn(event);
                when(rsvpService.hasUserRsvped(1L, userEmail)).thenReturn(false);
                when(feedbackService.userHasSubmittedFeedback(1L, userEmail)).thenReturn(true);

                mockMvc.perform(get("/events/1")
                                .sessionAttr("email", userEmail))
                                .andExpect(status().isOk())
                                .andExpect(model().attribute("hasSubmittedFeedback", true));
        }

        @Test
        void eventDetails_shouldHandleNullEmailInSession() throws Exception {
                Event event = createTestEvent("Test Event", "Description",
                                "Club", "Academic", "Location", testDate, true, "creator");
                event.setId(1L);

                when(eventService.getEventById(1L)).thenReturn(event);
                when(rsvpService.hasUserRsvped(1L, null)).thenReturn(false);

                mockMvc.perform(get("/events/1"))
                                // No email in session
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/eventDetails/event-details"))
                                .andExpect(model().attribute("hasSubmittedFeedback", false));

                verify(feedbackService, never()).userHasSubmittedFeedback(anyLong(), any());
        }

        // UI VERIFICATION TESTS FOR FEEDBACK
        @Test
        void eventDetailsPage_shouldShowFeedbackButton_whenUserHasRsvpedAndEventHasPassed() throws Exception {
                LocalDateTime pastDate = LocalDateTime.of(2025, 1, 1, 10, 0);
                Event event = createTestEvent("Past Event", "Test Description",
                                "Test Club", "Academic", "Test Location", pastDate, true, "creator");
                event.setId(1L);
                String userEmail = "test@example.com";

                when(eventService.getEventById(1L)).thenReturn(event);
                when(rsvpService.hasUserRsvped(1L, userEmail)).thenReturn(true);
                when(feedbackService.userHasSubmittedFeedback(1L, userEmail)).thenReturn(false);

                mockMvc.perform(get("/events/1")
                                .sessionAttr("email", userEmail))
                                .andExpect(status().isOk())
                                .andExpect(content().string(containsString("Give Feedback")));
        }

        @Test
        void eventDetailsPage_shouldNotShowFeedbackButton_whenUserHasNotRsvped() throws Exception {
                Event event = createTestEvent("Test Event", "Test Description",
                                "Test Club", "Academic", "Test Location", testDate, true, "creator");
                event.setId(1L);
                String userEmail = "test@example.com";

                when(eventService.getEventById(1L)).thenReturn(event);
                when(rsvpService.hasUserRsvped(1L, userEmail)).thenReturn(false);
                when(feedbackService.userHasSubmittedFeedback(1L, userEmail)).thenReturn(false);

                mockMvc.perform(get("/events/1")
                                .sessionAttr("email", userEmail))
                                .andExpect(status().isOk())
                                .andExpect(content().string(
                                                not(containsString("data-bs-target=\"#feedbackFormSection\""))));
        }

        @Test
        void eventDetailsPage_shouldNotShowFeedbackButton_whenEventHasNotPassed() throws Exception {
                LocalDateTime futureDate = LocalDateTime.of(2030, 12, 25, 14, 30);
                Event event = createTestEvent("Future Event", "Test Description",
                                "Test Club", "Academic", "Test Location", futureDate, true, "creator");
                event.setId(1L);
                String userEmail = "test@example.com";

                when(eventService.getEventById(1L)).thenReturn(event);
                when(rsvpService.hasUserRsvped(1L, userEmail)).thenReturn(true);
                when(feedbackService.userHasSubmittedFeedback(1L, userEmail)).thenReturn(false);

                mockMvc.perform(get("/events/1")
                                .sessionAttr("email", userEmail))
                                .andExpect(status().isOk())
                                .andExpect(content().string(
                                                not(containsString("data-bs-target=\"#feedbackFormSection\""))));
        }

        @Test
        void eventDetailsPage_shouldShowFeedbackForm_whenShowFeedbackFormFlagIsTrue() throws Exception {
                Event event = createTestEvent("Test Event", "Test Description",
                                "Test Club", "Academic", "Test Location", testDate, true, "creator");
                event.setId(1L);

                when(eventService.getEventById(1L)).thenReturn(event);
                when(rsvpService.hasUserRsvped(anyLong(), any())).thenReturn(false);
                when(feedbackService.userHasSubmittedFeedback(anyLong(), any())).thenReturn(false);

                mockMvc.perform(get("/events/1")
                                .sessionAttr("email", "test@example.com"))
                                .andExpect(status().isOk())
                                .andExpect(content().string(containsString("feedbackFormSection")))
                                .andExpect(content().string(containsString("Give Feedback")))
                                .andExpect(content().string(containsString("Tell us what you thought!")))
                                .andExpect(content().string(containsString("Your feedback...")))
                                .andExpect(content().string(containsString("star-rating")))
                                .andExpect(content().string(containsString("Submit Feedback")));
        }

        @Test
        void eventDetailsPage_shouldShowAlreadySubmittedMessage_whenUserHasSubmittedFeedback() throws Exception {
                Event event = createTestEvent("Test Event", "Test Description",
                                "Test Club", "Academic", "Test Location", testDate, true, "creator");
                event.setId(1L);
                String userEmail = "test@example.com";

                when(eventService.getEventById(1L)).thenReturn(event);
                when(rsvpService.hasUserRsvped(1L, userEmail)).thenReturn(false);
                when(feedbackService.userHasSubmittedFeedback(1L, userEmail)).thenReturn(true);

                mockMvc.perform(get("/events/1")
                                .sessionAttr("email", userEmail))
                                .andExpect(status().isOk())
                                .andExpect(content().string(
                                                containsString("You have already submitted feedback for this event")));
        }

        @Test
        void eventDetailsPage_shouldShowFeedbackSuccessAlert_whenFeedbackSubmittedParamIsTrue() throws Exception {
                Event event = createTestEvent("Test Event", "Test Description",
                                "Test Club", "Academic", "Test Location", testDate, true, "creator");
                event.setId(1L);

                when(eventService.getEventById(1L)).thenReturn(event);
                when(rsvpService.hasUserRsvped(anyLong(), any())).thenReturn(false);
                when(feedbackService.userHasSubmittedFeedback(anyLong(), any())).thenReturn(false);

                mockMvc.perform(get("/events/1")
                                .param("feedbackSubmitted", "true")
                                .sessionAttr("email", "test@example.com"))
                                .andExpect(status().isOk())
                                .andExpect(content().string(containsString("alert alert-success")))
                                .andExpect(content().string(containsString("bi-check-circle")))
                                .andExpect(content().string(
                                                containsString("Your feedback has been successfully submitted!")));
        }

        @Test
        void eventDetailsPage_shouldShowStarRatingInputs_inFeedbackForm() throws Exception {
                Event event = createTestEvent("Test Event", "Test Description",
                                "Test Club", "Academic", "Test Location", testDate, true, "creator");
                event.setId(1L);

                when(eventService.getEventById(1L)).thenReturn(event);
                when(rsvpService.hasUserRsvped(anyLong(), any())).thenReturn(false);
                when(feedbackService.userHasSubmittedFeedback(anyLong(), any())).thenReturn(false);

                mockMvc.perform(get("/events/1")
                                .sessionAttr("email", "test@example.com"))
                                .andExpect(status().isOk())
                                .andExpect(content().string(containsString("id=\"star5\"")))
                                .andExpect(content().string(containsString("id=\"star4\"")))
                                .andExpect(content().string(containsString("id=\"star3\"")))
                                .andExpect(content().string(containsString("id=\"star2\"")))
                                .andExpect(content().string(containsString("id=\"star1\"")))
                                .andExpect(content().string(containsString("title=\"5 stars\"")))
                                .andExpect(content().string(containsString("title=\"1 star\"")));
        }

        @Test
        void submitFeedback_shouldShowFormWithErrorsAndKeepFormOpen_whenValidationFails() throws Exception {
                Event event = createTestEvent("Test Event", "Description",
                                "Club", "Academic", "Location", testDate, true, "creator");
                event.setId(1L);
                String userEmail = "test@example.com";

                when(eventService.getEventById(1L)).thenReturn(event);
                when(feedbackService.userHasSubmittedFeedback(1L, userEmail)).thenReturn(false);
                when(rsvpService.hasUserRsvped(1L, userEmail)).thenReturn(false);

                mockMvc.perform(post("/events/1/feedback")
                                .sessionAttr("email", userEmail)
                                .param("rating", "0")
                                .param("comments", ""))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/eventDetails/event-details"))
                                .andExpect(model().attribute("showFeedbackForm", true))
                                .andExpect(content().string(containsString("show")))
                                .andExpect(content().string(containsString("is-invalid")))
                                .andExpect(content().string(containsString("invalid-feedback")));
        }

        @Test
        void getEventShareLink_shouldReturnCorrectUrl() throws Exception {
                Long eventId = 123L;
                // Controller includes the server port in the URL; MockMvc defaults to port 80
                String expectedUrl = "http://localhost:80/events/" + eventId;
                mockMvc.perform(get("/events/{id}/share-link", eventId))
                                .andExpect(status().isOk())
                                .andExpect(content().string(expectedUrl));

        }

        // ============== exportRsvpsCsv =================

        @Test
        void exportRsvpsCsv_shouldReturnCsv_whenAuthorizedAndEventExists() throws Exception {
                long id = 55L;

                Event e = new Event();
                e.setId(id);
                e.setTitle("CSV Event");
                e.setCreatedBy("owner");
                when(eventService.getEventById(id)).thenReturn(e);

                var dt1 = LocalDateTime.of(2030, 1, 1, 10, 0, 0);
                var dt2 = LocalDateTime.of(2030, 2, 2, 11, 30, 0);

                Rsvp r1 = new Rsvp();
                r1.setAttendeeName("=Alice");
                r1.setAttendeeEmail("alice@example.com");
                r1.setRsvpStatus("Going");
                r1.setRsvpAt(dt1);

                Rsvp r2 = new Rsvp();
                r2.setAttendeeName("Bob, Jr.");
                r2.setAttendeeEmail("bob,smith@example.com");
                r2.setRsvpStatus("He said \"yes\"");
                r2.setRsvpAt(null);

                Rsvp r3 = new Rsvp();
                r3.setAttendeeName("Dana\nDoe");
                r3.setAttendeeEmail("+carol@example.com");
                r3.setRsvpStatus("@Maybe");
                r3.setRsvpAt(dt2);

                when(rsvpService.findByEventId(id)).thenReturn(List.of(r1, r2, r3));

                String expected = "Name,Email,Status,RSVP At\n" +
                                "'=Alice,alice@example.com,Going,2030-01-01T10:00:00\n" +
                                "\"Bob, Jr.\",\"bob,smith@example.com\",\"He said \"\"yes\"\"\",\n" +
                                "\"Dana\nDoe\",'+carol@example.com,'@Maybe,2030-02-02T11:30:00\n";

                mockMvc.perform(get("/events/{id}/rsvps/export", id)
                                .sessionAttr("username", "owner"))
                                .andExpect(status().isOk())
                                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "text/csv; charset=UTF-8"))
                                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                                                "attachment; filename=\"event-55-rsvps.csv\""))
                                .andExpect(content().string(expected));
        }

        @Test
        void exportRsvpsCsv_should404_whenEventNotFound() throws Exception {
                long id = 777L;
                when(eventService.getEventById(id)).thenReturn(null);

                mockMvc.perform(get("/events/{id}/rsvps/export", id)
                                .sessionAttr("username", "whoever"))
                                .andExpect(status().isNotFound())
                                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "text/plain; charset=UTF-8"))
                                .andExpect(content().string("Event " + id + " not found"));
        }

        @Test
        void exportRsvpsCsv_should302Redirect_whenNotOwner() throws Exception {
                long id = 88L;
                Event e = new Event();
                e.setId(id);
                e.setCreatedBy("realOwner");
                when(eventService.getEventById(id)).thenReturn(e);

                mockMvc.perform(get("/events/{id}/rsvps/export", id)
                                .sessionAttr("username", "intruder"))
                                .andExpect(status().isFound())
                                .andExpect(header().string(HttpHeaders.LOCATION,
                                                "/events/" + id + "?error=unauthorized"));
        }

        @Test
        void exportRsvpsCsv_shouldRedirectUnauthorized_whenUserIsNull() throws Exception {
                long id = 123L;
                Event event = new Event();
                event.setId(id);
                event.setCreatedBy("owner");
                when(eventService.getEventById(id)).thenReturn(event);

                mockMvc.perform(get("/events/{id}/rsvps/export", id))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(header().string(HttpHeaders.LOCATION,
                                                "/events/" + id + "?error=unauthorized"));
        }

        // ============== csvSafe (private static) =================

        @Test
        void csvSafe_shouldEscapeAndQuoteCorrectly() throws Exception {
                Method csvSafe = EventController.class.getDeclaredMethod("csvSafe", String.class);
                csvSafe.setAccessible(true);

                assertEquals("", csvSafe.invoke(null, new Object[] { null }));

                assertEquals("plain", csvSafe.invoke(null, "plain"));

                assertEquals("'+risk", csvSafe.invoke(null, "+risk"));
                assertEquals("'-risk", csvSafe.invoke(null, "-risk"));
                assertEquals("'=risk", csvSafe.invoke(null, "=risk"));
                assertEquals("'@risk", csvSafe.invoke(null, "@risk"));

                assertEquals("\"a,b\"", csvSafe.invoke(null, "a,b"));

                assertEquals("\"He said \"\"hi\"\"\"", csvSafe.invoke(null, "He said \"hi\""));

                assertEquals("\"line1\nline2\"", csvSafe.invoke(null, "line1\nline2"));

                assertEquals("\"'start, and \"\"quote\"\"\"",
                                csvSafe.invoke(null, "'start, and \"quote\""));
        }

        // ===================== RSVP PAGE =====================

        @Test
        void rsvpPage_shouldRedirectToLoginWhenEmailMissing() throws Exception {
                mockMvc.perform(get("/events/1/rsvp"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/login"));
        }

        @Test
        void rsvpPage_shouldReturnErrorWhenEventMissing() throws Exception {
                when(eventService.getEventById(1L)).thenReturn(null);

                mockMvc.perform(get("/events/1/rsvp").session(getSessionWithEmail()))
                                .andExpect(status().isOk())
                                .andExpect(view().name("error/event-not-found"))
                                .andExpect(model().attribute("id", 1L));
        }

        @Test
        void rsvpPage_shouldShowFormWhenEventExistsAndNoRsvp() throws Exception {
                Event event = new Event();
                event.setId(1L);

                when(eventService.getEventById(1L)).thenReturn(event);
                when(rsvpService.getRsvpByEventAndEmail(1L, "test@example.com")).thenReturn(null);

                mockMvc.perform(get("/events/1/rsvp").session(getSessionWithEmail()))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/eventRsvp/event-rsvp"))
                                .andExpect(model().attribute("event", event))
                                .andExpect(model().attribute("rsvp", nullValue()))
                                .andExpect(model().attribute("rsvpAction", "/events/1/rsvp/submit"));
        }

        @Test
        void rsvpPage_shouldShowFormWhenEventExistsAndHasRsvp() throws Exception {
                Event event = new Event();
                event.setId(1L);
                Rsvp rsvp = new Rsvp();
                rsvp.setRsvpStatus("Going");

                when(eventService.getEventById(1L)).thenReturn(event);
                when(rsvpService.getRsvpByEventAndEmail(1L, "test@example.com")).thenReturn(rsvp);

                mockMvc.perform(get("/events/1/rsvp").session(getSessionWithEmail()))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/eventRsvp/event-rsvp"))
                                .andExpect(model().attribute("event", event))
                                .andExpect(model().attribute("rsvp", rsvp))
                                .andExpect(model().attribute("rsvpAction", "/events/1/rsvp/update"));
        }

        @Test
        void rsvpPage_shouldRedirectToLogin_whenEmailMissing() throws Exception {
                mockMvc.perform(get("/events/1/rsvp"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/login"));
        }

        // ===================== RSVP SUBMIT =====================

        @Test
        void submitRsvp_shouldRedirectToLoginWhenEmailMissing() throws Exception {
                mockMvc.perform(post("/events/1/rsvp/submit").param("status", "YES"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/login"));
        }

        @Test
        void submitRsvp_shouldReturnErrorPageWhenEventNotFound() throws Exception {
                when(eventService.getEventById(1L)).thenReturn(null);

                mockMvc.perform(post("/events/1/rsvp/submit")
                                .param("status", "YES")
                                .session(getSessionWithEmail()))
                                .andExpect(status().isOk())
                                .andExpect(view().name("error/event-not-found"))
                                .andExpect(model().attribute("id", 1L));
        }

        @Test
        void submitRsvp_shouldSaveRsvpAndReturnConfirmation() throws Exception {
                Event event = new Event();
                when(eventService.getEventById(1L)).thenReturn(event);
                when(rsvpService.saveRsvp(any(Rsvp.class))).thenReturn(new Rsvp());

                mockMvc.perform(post("/events/1/rsvp/submit")
                                .param("status", "YES")
                                .session(getSessionWithEmail()))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/eventRsvp/event-rsvp-confirmation.html"))
                                .andExpect(model().attributeExists("event"));
        }

        // ===================== RSVP CANCEL =====================

        @Test
        void cancelRsvp_shouldRedirectToLoginWhenNoSessionEmail() throws Exception {
                mockMvc.perform(post("/events/1/rsvp/cancel"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/login"));
        }

        @Test
        void cancelRsvp_shouldCallServiceAndRedirectWhenEmailPresent() throws Exception {
                doNothing().when(rsvpService).cancelRsvp(1L, "test@example.com");

                mockMvc.perform(post("/events/1/rsvp/cancel").session(getSessionWithEmail()))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/events/1?rsvpCancelled=true"));

                verify(rsvpService).cancelRsvp(1L, "test@example.com");
        }

        // ===================== RSVP UPDATE =====================

        @Test
        void updateRsvp_shouldRedirectToLoginWhenNoEmail() throws Exception {
                mockMvc.perform(post("/events/1/rsvp/update").param("status", "YES"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/login"));
        }

        @Test
        void updateRsvp_shouldRedirectBackToRsvpWhenNoExistingRsvp() throws Exception {
                Event event = new Event();
                when(eventService.getEventById(1L)).thenReturn(event);
                when(rsvpService.getRsvpByEventAndEmail(1L, "test@example.com")).thenReturn(null);

                mockMvc.perform(post("/events/1/rsvp/update")
                                .param("status", "YES")
                                .session(getSessionWithEmail()))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/events/1/rsvp"));
        }

        @Test
        void updateRsvp_shouldUpdateExistingRsvp() throws Exception {
                Event event = new Event();
                Rsvp existing = new Rsvp();

                when(eventService.getEventById(1L)).thenReturn(event);
                when(rsvpService.getRsvpByEventAndEmail(1L,
                                "test@example.com")).thenReturn(existing);

                mockMvc.perform(post("/events/1/rsvp/update")
                                .param("status", "MAYBE")
                                .session(getSessionWithEmail()))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/events/1?rsvpUpdated=true"));

                verify(rsvpService).updateRsvp(existing);
        }

        @Test
        void updateRsvp_shouldReturnErrorPage_whenEventNotFound() throws Exception {
                // Arrange
                Long missingId = 42L;
                String email = "user@test.com";

                when(eventService.getEventById(missingId)).thenReturn(null);

                // Act & Assert
                mockMvc.perform(post("/events/{id}/rsvp/update", missingId)
                                .param("status", "GOING")
                                .sessionAttr("email", email))
                                .andExpect(status().isOk())
                                .andExpect(view().name("error/event-not-found"))
                                .andExpect(model().attribute("id", missingId));
        }

        @Test
        void eventDetails_shouldShowRsvpCancelledMessage_whenRsvpCancelledParamIsTrue() throws Exception {
                Event event = createTestEvent("Test Event", "Description",
                                "Club", "Academic", "Location", testDate, true, "creator");
                event.setId(1L);
                String userEmail = "test@example.com";

                when(eventService.getEventById(1L)).thenReturn(event);
                when(rsvpService.hasUserRsvped(1L, userEmail)).thenReturn(false);
                when(feedbackService.userHasSubmittedFeedback(1L, userEmail)).thenReturn(false);

                mockMvc.perform(get("/events/1")
                                .param("rsvpCancelled", "true")
                                .sessionAttr("email", userEmail))
                                .andExpect(status().isOk())
                                .andExpect(model().attribute("rsvpCancelled",
                                                "Your RSVP has been successfully cancelled"))
                                .andExpect(view().name("events/eventDetails/event-details"))
                                // UI verification: should render the message somewhere in page
                                .andExpect(content()
                                                .string(containsString("Your RSVP has been successfully cancelled")));
        }

        @Test
        void csvSafe_shouldHandleEmptyString() throws Exception {
                Method csvSafe = EventController.class.getDeclaredMethod("csvSafe", String.class);
                csvSafe.setAccessible(true);

                assertEquals("", csvSafe.invoke(null, ""));
        }

        @Test
        void csvSafe_shouldNotQuote_whenNoSpecialChars() throws Exception {
                Method csvSafe = EventController.class.getDeclaredMethod("csvSafe", String.class);
                csvSafe.setAccessible(true);

                assertEquals("simpletext", csvSafe.invoke(null, "simpletext"));
        }

        @Test
        void csvSafe_shouldQuote_whenContainsComma() throws Exception {
                Method csvSafe = EventController.class.getDeclaredMethod("csvSafe", String.class);
                csvSafe.setAccessible(true);

                assertEquals("\"hello,world\"", csvSafe.invoke(null, "hello,world"));
        }

        @Test
        void csvSafe_shouldQuote_whenContainsNewline() throws Exception {
                Method csvSafe = EventController.class.getDeclaredMethod("csvSafe", String.class);
                csvSafe.setAccessible(true);

                assertEquals("\"line1\nline2\"", csvSafe.invoke(null, "line1\nline2"));
        }

        @Test
        void csvSafe_shouldQuote_whenContainsQuote() throws Exception {
                Method csvSafe = EventController.class.getDeclaredMethod("csvSafe", String.class);
                csvSafe.setAccessible(true);

                assertEquals("\"he\"\"llo\"", csvSafe.invoke(null, "he\"llo"));
        }

        @Test
        void csvSafe_shouldQuote_whenContainsCarriageReturn() throws Exception {
                Method csvSafe = EventController.class.getDeclaredMethod("csvSafe", String.class);
                csvSafe.setAccessible(true);

                assertEquals("\"line1\rline2\"", csvSafe.invoke(null, "line1\rline2"));
        }

        // ========= DIRECT CALLS TO UNMAPPED eventRsvp(...) FOR COVERAGE =========

        @Test
        void eventRsvp_direct_shouldReturnNotFoundWhenEventMissing() {
                when(eventService.getEventById(123L)).thenReturn(null);

                Model model = new ExtendedModelMap();
                MockHttpSession session = new MockHttpSession();
                String view = eventController.eventRsvp(123L, model, session);

                assertEquals("error/event-not-found", view);
                assertEquals(123L, model.getAttribute("id"));
        }

        @Test
        void eventRsvp_direct_shouldShowFormAndSubmitActionWhenNoExistingRsvp() {
                Event e = new Event();
                e.setId(10L);
                when(eventService.getEventById(10L)).thenReturn(e);
                when(rsvpService.getRsvpByEventAndEmail(10L, "test@example.com")).thenReturn(null);

                Model model = new ExtendedModelMap();
                MockHttpSession session = new MockHttpSession();
                session.setAttribute("email", "test@example.com");

                String view = eventController.eventRsvp(10L, model, session);

                assertEquals("events/eventRsvp/event-rsvp", view);
                assertEquals(e, model.getAttribute("event"));
                // rsvp attribute should be null
                assertEquals(null, model.getAttribute("rsvp"));
                // action should be submit when no RSVP exists
                assertEquals("/events/10/rsvp/submit", model.getAttribute("rsvpAction"));
        }

        @Test
        void eventRsvp_direct_shouldShowFormAndUpdateActionWhenExistingRsvp() {
                Event e = new Event();
                e.setId(11L);
                Rsvp r = new Rsvp();
                r.setRsvpStatus("Going");

                when(eventService.getEventById(11L)).thenReturn(e);
                when(rsvpService.getRsvpByEventAndEmail(11L, "test@example.com")).thenReturn(r);

                Model model = new ExtendedModelMap();
                MockHttpSession session = new MockHttpSession();
                session.setAttribute("email", "test@example.com");

                String view = eventController.eventRsvp(11L, model, session);

                assertEquals("events/eventRsvp/event-rsvp", view);
                assertEquals(e, model.getAttribute("event"));
                assertEquals(r, model.getAttribute("rsvp"));
                // action should be update when RSVP exists
                assertEquals("/events/11/rsvp/update", model.getAttribute("rsvpAction"));
        }

        @Test
        void getRsvpEvents_shouldReturnEventsForUser() throws Exception {
                // Arrange
                String email = "user@test.com";
                Event e1 = new Event();
                e1.setId(1L);
                e1.setTitle("E1");
                Event e2 = new Event();
                e2.setId(2L);
                e2.setTitle("E2");

                when(rsvpService.getRsvpsForUser(email)).thenReturn(List.of(e1, e2));

                // Act & Assert
                mockMvc.perform(get("/rsvpEvents")
                                .sessionAttr("email", email))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/rsvpEvents"))
                                .andExpect(model().attributeExists("rsvpEvents"))
                                .andExpect(model().attribute("rsvpEvents", hasSize(2)))
                                .andExpect(model().attribute("rsvpEvents", hasItem(
                                                hasProperty("title", is("E1")))));
        }

        // --- /events/{id} GET ---
        @Test
        void eventDetails_eventFound_shouldAddAttributes() throws Exception {
                MockHttpSession session = getSessionWithEmail();

                Rsvp rsvp = new Rsvp();
                rsvp.setQrCode("qrdata".getBytes());

                when(eventService.getEventById(1L)).thenReturn(testEvent);
                when(rsvpService.getRsvpByEventAndEmail(1L, "test@example.com")).thenReturn(rsvp);
                when(feedbackService.userHasSubmittedFeedback(1L, "test@example.com")).thenReturn(false);
                when(ticketService.getTicketsByEventAndUser(1L, "test@example.com")).thenReturn(List.of());

                mockMvc.perform(get("/events/1").session(session))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/eventDetails/event-details"))
                                .andExpect(model().attributeExists("event"))
                                .andExpect(model().attributeExists("rsvp"))
                                .andExpect(model().attributeExists("hasRsvped"))
                                .andExpect(model().attributeExists("eventHasPassed"))
                                .andExpect(model().attributeExists("feedback"));
        }

        @Test
        void eventDetails_eventNotFound_returnsErrorView() throws Exception {
                when(eventService.getEventById(99L)).thenReturn(null);

                mockMvc.perform(get("/events/99"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("error/event-not-found"))
                                .andExpect(model().attribute("id", 99L));
        }

        // --- /events/{id}/rsvp/submit POST ---
        @Test
        void submitRsvp_noEmail_redirectsToLogin() throws Exception {
                mockMvc.perform(post("/events/1/rsvp/submit")
                                .param("status", "Going")
                                .param("tickets", "2"))
                                .andExpect(redirectedUrl("/login"));
        }

        @Test
        void submitRsvp_eventNotFound_showsErrorPage() throws Exception {
                MockHttpSession session = getSessionWithEmail();
                when(eventService.getEventById(1L)).thenReturn(null);

                mockMvc.perform(post("/events/1/rsvp/submit")
                                .param("status", "Going")
                                .session(session))
                                .andExpect(status().isOk())
                                .andExpect(view().name("error/event-not-found"));
        }

        @Test
        void submitRsvp_restrictedEvent_redirectsToPayment() throws Exception {
                MockHttpSession session = getSessionWithEmail();
                testEvent.setRestricted(true);
                when(eventService.getEventById(1L)).thenReturn(testEvent);

                mockMvc.perform(post("/events/1/rsvp/submit")
                                .param("status", "Going")
                                .param("tickets", "3")
                                .session(session))
                                .andExpect(redirectedUrl("/events/1/payment"));
        }

        @Test
        void submitRsvp_publicEvent_savesRsvpAndShowsConfirmation() throws Exception {
                MockHttpSession session = getSessionWithEmail();
                testEvent.setRestricted(false);
                when(eventService.getEventById(1L)).thenReturn(testEvent);

                mockMvc.perform(post("/events/1/rsvp/submit")
                                .param("status", "Going")
                                .param("tickets", "1")
                                .session(session))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/eventRsvp/event-rsvp-confirmation.html"));

                verify(rsvpService, times(1)).saveRsvp(any(Rsvp.class));
        }

        // --- /events/recommended GET ---
        @Test
        void getRecommendedEvents_noUser_redirectsToLogin() throws Exception {
                mockMvc.perform(get("/events/recommended"))
                                .andExpect(redirectedUrl("/login"));
        }

        @Test
        void getRecommendedEvents_validUser_returnsRecommendedView() throws Exception {
                MockHttpSession session = getSessionWithEmail();

                recommendedEvents.setRecommendedEvents(List.of(testEvent));
                recommendedEvents.setCategoryCounts(Map.of("Music", 2L));

                when(eventService.getRecommendedEvents("tester")).thenReturn(recommendedEvents);

                mockMvc.perform(get("/events/recommended").session(session))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/recommendedEvents"))
                                .andExpect(model().attributeExists("recommendedEvents"))
                                .andExpect(model().attributeExists("categoryCounts"));
        }

        // --- /events/{eventId}/tickets/{ticketId}/scan ---
        @Test
        void scanTicket_validTicket_marksAsAttended() throws Exception {
                Ticket t = new Ticket();
                t.setTicketId(10L);
                t.setEventId(1L);
                t.setAttended(false);

                when(ticketService.getTicketById(10L)).thenReturn(t);

                mockMvc.perform(get("/events/1/tickets/10/scan"))
                                .andExpect(redirectedUrl("/events/1"));

                verify(ticketService, times(1)).markTicketAsAttended(10L);
        }

        @Test
        void scanTicket_ticketAlreadyAttended_addsInfoMessage() throws Exception {
                Ticket t = new Ticket();
                t.setTicketId(10L);
                t.setEventId(1L);
                t.setAttended(true);

                when(ticketService.getTicketById(10L)).thenReturn(t);

                mockMvc.perform(get("/events/1/tickets/10/scan"))
                                .andExpect(redirectedUrl("/events/1"));

                verify(ticketService, never()).markTicketAsAttended(anyLong());
        }

        @Test
        void scanTicket_invalidTicket_showsError() throws Exception {
                when(ticketService.getTicketById(10L)).thenReturn(null);

                mockMvc.perform(get("/events/1/tickets/10/scan"))
                                .andExpect(redirectedUrl("/events/1"));
        }

        @Test
        void processPayment_noEmail_redirectsToLogin() throws Exception {
                mockMvc.perform(post("/events/1/payment/process"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/login"));
        }

        @Test
        void processPayment_eventNotFound_returnsErrorView() throws Exception {
                MockHttpSession session = getSessionWithEmail();
                when(eventService.getEventById(1L)).thenReturn(null);

                mockMvc.perform(post("/events/1/payment/process").session(session))
                                .andExpect(status().isOk())
                                .andExpect(view().name("error/event-not-found"))
                                .andExpect(model().attribute("id", 1L));
        }

        @Test
        void processPayment_success_savesRsvpAndTickets_returnsConfirmation() throws Exception {
                MockHttpSession session = getSessionWithEmail();
                session.setAttribute("pendingRsvpTickets", 2);
                session.setAttribute("pendingRsvpStatus", "Going");

                Event event = createTestEvent(
                                "Test Event",
                                "A fun event for testing",
                                "Test Club",
                                "Music",
                                "Test Location",
                                LocalDateTime.now().plusDays(1),
                                true,
                                "tester");

                when(eventService.getEventById(1L)).thenReturn(event);
                when(rsvpService.saveRsvp(any(Rsvp.class))).thenReturn(new Rsvp());

                mockMvc.perform(post("/events/1/payment/process").session(session))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/eventRsvp/event-rsvp-confirmation"))
                                .andExpect(model().attribute("event", event))
                                .andExpect(model().attribute("ticketCount", 2));

                verify(rsvpService, times(1)).saveRsvp(any(Rsvp.class));
                verify(ticketService, times(2)).createTicket(1L, "test@example.com");

                assertNull(session.getAttribute("pendingRsvpEventId"));
                assertNull(session.getAttribute("pendingRsvpTickets"));
                assertNull(session.getAttribute("pendingRsvpStatus"));
        }

        @Test
        void processPayment_defaultsToOneTicketAndGoingStatus_whenSessionAttrsMissing() throws Exception {
                MockHttpSession session = getSessionWithEmail();

                Event event = createTestEvent(
                                "Default Event",
                                "Description",
                                "Default Club",
                                "Music",
                                "Default Location",
                                LocalDateTime.now().plusDays(3),
                                true,
                                "tester");

                when(eventService.getEventById(1L)).thenReturn(event);
                when(rsvpService.saveRsvp(any(Rsvp.class))).thenReturn(new Rsvp());

                mockMvc.perform(post("/events/1/payment/process").session(session))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/eventRsvp/event-rsvp-confirmation"))
                                .andExpect(model().attribute("ticketCount", 1));

                verify(ticketService, times(1)).createTicket(1L, "test@example.com");
        }

        @Test
        void isOrganiser_returnsTrueWhenUsernameMatchesEventCreator() {
                MockHttpSession session = new MockHttpSession();
                session.setAttribute("username", "creator");

                Event event = createTestEvent(
                                "Title", "Desc", "Club", "Music", "Location",
                                LocalDateTime.now().minusDays(1), true, "creator");

                boolean result = invokeIsOrganiser(session, event);
                assertTrue(result);
        }

        @Test
        void isOrganiser_returnsFalseWhenNoUsernameOrMismatch() {
                MockHttpSession session = new MockHttpSession();
                Event event = createTestEvent(
                                "Title", "Desc", "Club", "Music", "Location",
                                LocalDateTime.now().minusDays(1), true, "someoneelse");

                // No username
                assertFalse(invokeIsOrganiser(session, event));

                // Mismatched username
                session.setAttribute("username", "wronguser");
                assertFalse(invokeIsOrganiser(session, event));
        }

        @Test
        void uploadEventImages_eventNotFound_redirectsToError() throws Exception {
                MockHttpSession session = new MockHttpSession();
                session.setAttribute("username", "creator");

                when(eventService.getEventById(1L)).thenReturn(null);

                MockMultipartFile file = new MockMultipartFile("files", "test.jpg", "image/jpeg", "dummy".getBytes());

                mockMvc.perform(multipart("/events/1/images").file(file).session(session))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/events?error=notfound"));
        }

        @Test
        void uploadEventImages_notOrganiser_redirectsUnauthorized() throws Exception {
                MockHttpSession session = new MockHttpSession();
                session.setAttribute("username", "user1");

                Event event = createTestEvent(
                                "Title", "Desc", "Club", "Music", "Location",
                                LocalDateTime.now().minusDays(1), true, "creator");

                when(eventService.getEventById(1L)).thenReturn(event);

                MockMultipartFile file = new MockMultipartFile("files", "test.jpg", "image/jpeg", "data".getBytes());

                mockMvc.perform(multipart("/events/1/images").file(file).session(session))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/events/1?error=unauthorized"));
        }

        @Test
        void uploadEventImages_eventNotPast_redirectsNotPast() throws Exception {
                MockHttpSession session = new MockHttpSession();
                session.setAttribute("username", "creator");

                Event futureEvent = createTestEvent(
                                "Future Event", "Desc", "Club", "Music", "Loc",
                                LocalDateTime.now().plusDays(3), true, "creator");

                when(eventService.getEventById(1L)).thenReturn(futureEvent);

                MockMultipartFile file = new MockMultipartFile("files", "future.jpg", "image/jpeg", "data".getBytes());

                mockMvc.perform(multipart("/events/1/images").file(file).session(session))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/events/1?error=not_past"));
        }

        @Test
        void uploadEventImages_successfulUpload_savesImagesAndRedirects() throws Exception {
                MockHttpSession session = new MockHttpSession();
                session.setAttribute("username", "creator");

                Event pastEvent = createTestEvent(
                                "Past Event", "Desc", "Club", "Music", "Loc",
                                LocalDateTime.now().minusDays(2), true, "creator");

                when(eventService.getEventById(1L)).thenReturn(pastEvent);

                MockMultipartFile file1 = new MockMultipartFile("files", "one.jpg", "image/jpeg", "data1".getBytes());
                MockMultipartFile file2 = new MockMultipartFile("files", "two.jpg", "image/jpeg", "data2".getBytes());

                mockMvc.perform(multipart("/events/1/images").file(file1).file(file2).session(session))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/events/1?imagesUploaded=true"));

                verify(eventImageService, times(1)).saveAll(anyList());
        }

        @Test
        void uploadEventImages_noFiles_redirectsWithNoFilesError() throws Exception {
                MockHttpSession session = new MockHttpSession();
                session.setAttribute("username", "creator");

                Event pastEvent = createTestEvent(
                                "Past Event", "Desc", "Club", "Music", "Loc",
                                LocalDateTime.now().minusDays(3), true, "creator");

                when(eventService.getEventById(1L)).thenReturn(pastEvent);

                // Empty multipart file
                MockMultipartFile emptyFile = new MockMultipartFile("files", "", "image/jpeg", new byte[0]);

                mockMvc.perform(multipart("/events/1/images").file(emptyFile).session(session))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/events/1?error=no_files"));

                verify(eventImageService, never()).saveAll(anyList());
        }

        @Test
        void eventGallery_eventNotFound_redirectsToError() throws Exception {
                when(eventService.getEventById(1L)).thenReturn(null);

                mockMvc.perform(get("/events/1/gallery"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/events?error=notfound"));
        }

        @Test
        void eventGallery_validEvent_addsAttributesAndReturnsView() throws Exception {
                Event event = createTestEvent(
                                "Gallery Event", "Desc", "Club", "Music", "Loc",
                                LocalDateTime.now().minusDays(5), true, "creator");

                when(eventService.getEventById(1L)).thenReturn(event);
                when(eventImageService.getByEvent(1L)).thenReturn(List.of(new EventImage()));

                mockMvc.perform(get("/events/1/gallery"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/eventGallery/eventGallery"))
                                .andExpect(model().attribute("event", event))
                                .andExpect(model().attributeExists("images"));

                verify(eventImageService, times(1)).getByEvent(1L);
        }

        @Test
        void eventDetails_nonRestrictedEvent_doesNotAddTickets() throws Exception {
                Event openEvent = createTestEvent(
                                "Public Event",
                                "Description",
                                "Club",
                                "Music",
                                "Location",
                                LocalDateTime.now().minusDays(2),
                                true,
                                "organiser");
                openEvent.setRestricted(false);

                when(eventService.getEventById(1L)).thenReturn(openEvent);
                when(rsvpService.getRsvpByEventAndEmail(anyLong(), any())).thenReturn(null);
                when(feedbackService.userHasSubmittedFeedback(anyLong(), any())).thenReturn(false);

                mockMvc.perform(get("/events/1"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("events/eventDetails/event-details"))
                                .andExpect(model().attributeDoesNotExist("tickets"));
        }

        // uploadEventImages no username
        @Test
        void uploadEventImages_noUsername_redirectsToLogin() throws Exception {
                MockMultipartFile dummy = new MockMultipartFile(
                                "files", "dummy.txt", "text/plain", "data".getBytes());

                mockMvc.perform(multipart("/events/1/images").file(dummy))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/login"));
        }

        // processPayment exception
        @Test
        void processPayment_exceptionDuringProcessing_returnsPaymentViewWithError() {
                MockHttpSession session = getSessionWithEmail();
                session.setAttribute("pendingRsvpTickets", 1);
                session.setAttribute("pendingRsvpStatus", "Going");

                Event event = createTestEvent(
                                "Error Event", "Desc", "Club", "Music", "Loc",
                                LocalDateTime.now().plusDays(2), true, "tester");

                when(eventService.getEventById(1L)).thenReturn(event);
                when(rsvpService.saveRsvp(any(Rsvp.class))).thenThrow(new RuntimeException("DB Error"));

                Model model = mock(Model.class);

                String view = eventController.processPayment(1L, session, model);

                assertEquals("events/payment", view);
                verify(model).addAttribute(eq("error"), contains("Failed to process payment"));
        }

        @Test
        void paymentPage_userNotLoggedIn_redirectsToLogin() throws Exception {
                MockHttpSession session = new MockHttpSession(); // no email set

                mockMvc.perform(get("/events/1/payment").session(session))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/login"));
        }

        @Test
        void paymentPage_eventNotFound_returnsErrorView() {
                MockHttpSession session = getSessionWithEmail();
                Model model = mock(Model.class);

                when(eventService.getEventById(1L)).thenReturn(null);

                String view = eventController.paymentPage(1L, session, model);

                assertEquals("error/event-not-found", view);
                verify(model).addAttribute("id", 1L);
        }

        @Test
        void paymentPage_noPendingTickets_sessionDefaultsToOne() {
                MockHttpSession session = getSessionWithEmail(); // no pendingRsvpTickets
                Model model = mock(Model.class);

                Event event = createTestEvent(
                                "Test Event", "Desc", "Club", "Category", "Loc",
                                LocalDateTime.now().plusDays(1), true, "organiser");
                event.setCost(BigDecimal.valueOf(50));

                when(eventService.getEventById(1L)).thenReturn(event);

                String view = eventController.paymentPage(1L, session, model);

                assertEquals("events/payment", view);
                verify(model).addAttribute("event", event);
                verify(model).addAttribute("tickets", 1);
                verify(model).addAttribute("totalCost", BigDecimal.valueOf(50));
        }

        @Test
        void paymentPage_pendingTicketsFromSession_usedToCalculateTotalCost() {
                MockHttpSession session = getSessionWithEmail();
                session.setAttribute("pendingRsvpTickets", 3);
                Model model = mock(Model.class);

                Event event = createTestEvent(
                                "Test Event", "Desc", "Club", "Category", "Loc",
                                LocalDateTime.now().plusDays(1), true, "organiser");
                event.setCost(BigDecimal.valueOf(30));

                when(eventService.getEventById(1L)).thenReturn(event);

                String view = eventController.paymentPage(1L, session, model);

                assertEquals("events/payment", view);
                verify(model).addAttribute("event", event);
                verify(model).addAttribute("tickets", 3);
                verify(model).addAttribute("totalCost", BigDecimal.valueOf(90)); // 30 * 3
        }

        @Test
        void scanTicket_ticketForDifferentEvent_setsErrorFlashAndRedirects() {
                RedirectAttributes redirectAttributes = new RedirectAttributesModelMap();

                Ticket ticket = new Ticket();
                ticket.setTicketId(10L);
                ticket.setEventId(999L); // different event than scanned
                ticket.setAttended(false);

                when(ticketService.getTicketById(10L)).thenReturn(ticket);

                String view = eventController.scanTicket(1L, 10L, redirectAttributes);

                assertEquals("redirect:/events/1", view);
                assertEquals("Invalid ticket for this event", redirectAttributes.getFlashAttributes().get("error"));
        }

        @Test
        void scanTicket_ticketServiceThrowsException_setsErrorFlashAndRedirects() {
                RedirectAttributes redirectAttributes = new RedirectAttributesModelMap();

                when(ticketService.getTicketById(10L)).thenThrow(new RuntimeException("DB failure"));

                String view = eventController.scanTicket(1L, 10L, redirectAttributes);

                assertEquals("redirect:/events/1", view);
                assertTrue(redirectAttributes.getFlashAttributes().get("error").toString()
                                .contains("Error scanning ticket: DB failure"));
        }

        @Test
        void eventDetails_restrictedEventWithTickets_addsTicketsWithQrCodes() {
                // Arrange
                MockHttpSession session = new MockHttpSession();
                session.setAttribute("email", "user@example.com"); // userEmail not null

                Event restrictedEvent = createTestEvent(
                                "Restricted Event",
                                "Some description",
                                "Test Club",
                                "Category",
                                "Location",
                                LocalDateTime.now().minusDays(1),
                                true,
                                "organiser");
                restrictedEvent.setRestricted(true);
                restrictedEvent.setId(1L); // must match path variable

                // Ticket 1 with QR code
                Ticket ticket1 = new Ticket();
                ticket1.setTicketId(1L);
                ticket1.setEventId(1L);
                ticket1.setUsername("user@example.com");
                ticket1.setAttended(false);
                ticket1.setQrCode("QRDATA1".getBytes(StandardCharsets.UTF_8));

                // Ticket 2 with QR code
                Ticket ticket2 = new Ticket();
                ticket2.setTicketId(2L);
                ticket2.setEventId(1L);
                ticket2.setUsername("user@example.com");
                ticket2.setAttended(true);
                ticket2.setQrCode("QRDATA2".getBytes(StandardCharsets.UTF_8));

                List<Ticket> userTickets = List.of(ticket1, ticket2);

                when(eventService.getEventById(1L)).thenReturn(restrictedEvent);
                when(ticketService.getTicketsByEventAndUser(1L, "user@example.com")).thenReturn(userTickets);
                when(rsvpService.getRsvpByEventAndEmail(1L, "user@example.com")).thenReturn(null);
                when(feedbackService.userHasSubmittedFeedback(1L, "user@example.com")).thenReturn(false);

                Model model = mock(Model.class);

                // Act
                eventController.eventDetails(1L, null, null, null, session, model);

                // Assert
                ArgumentCaptor<List<Map<String, Object>>> captor = ArgumentCaptor.forClass(List.class);
                verify(model).addAttribute(eq("tickets"), captor.capture());

                List<Map<String, Object>> ticketsList = captor.getValue();
                assertEquals(2, ticketsList.size());

                // Verify ticket 1
                Map<String, Object> firstTicket = ticketsList.get(0);
                assertEquals(1L, firstTicket.get("ticketId"));
                assertEquals(1L, firstTicket.get("eventId"));
                assertEquals("user@example.com", firstTicket.get("username"));
                assertEquals(false, firstTicket.get("attended"));
                assertEquals(Base64.getEncoder().encodeToString("QRDATA1".getBytes(StandardCharsets.UTF_8)),
                                firstTicket.get("qrCodeBase64"));

                // Verify ticket 2
                Map<String, Object> secondTicket = ticketsList.get(1);
                assertEquals(2L, secondTicket.get("ticketId"));
                assertEquals(1L, secondTicket.get("eventId"));
                assertEquals("user@example.com", secondTicket.get("username"));
                assertEquals(true, secondTicket.get("attended"));
                assertEquals(Base64.getEncoder().encodeToString("QRDATA2".getBytes(StandardCharsets.UTF_8)),
                                secondTicket.get("qrCodeBase64"));
        }

        private boolean invokeIsOrganiser(HttpSession session, Event event) {
                try {
                        Method method = EventController.class.getDeclaredMethod("isOrganiser", HttpSession.class,
                                        Event.class);
                        method.setAccessible(true);
                        return (boolean) method.invoke(eventController, session, event);
                } catch (Exception e) {
                        throw new RuntimeException(e);
                }
        }

}
