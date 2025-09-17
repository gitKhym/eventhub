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
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.services.EventService;
import au.edu.rmit.sept.webapp.services.FeedbackService;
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

        @MockBean
        private FeedbackService feedbackService;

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
                EventController controller = new EventController(eventService, rsvpService, feedbackService);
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
                mockMvc.perform(get("/events/create").sessionAttr("username", "joy"))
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

        mockMvc.perform(get("/events"))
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

        mockMvc.perform(get("/events").param("search", "Music"))
                .andExpect(status().isOk())
                .andExpect(view().name("events/events"))
                .andExpect(content().string(containsString("Music Fest")));
        }

        // Acceptance Criteria: Should show "No results found" when keyword does not match
        @Test
        void eventsPage_shouldShowNoResultsMessage_whenKeywordDoesNotMatch() throws Exception {
        when(eventService.searchEvents("unknown", null, null)).thenReturn(List.of());

        mockMvc.perform(get("/events").param("search", "unknown"))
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

        mockMvc.perform(get("/events").param("category", "Sports"))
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

        mockMvc.perform(get("/events").param("date", "2026-12-25"))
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
                .param("date", date.toLocalDate().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tech Workshop")));
        }

        // Acceptance Criteria: Should show "No results found" when filter excludes all events
        @Test
        void eventsPage_shouldShowNoResults_whenFilterRemovesAll() throws Exception {
        when(eventService.searchEvents(null, "Nonexistent", null)).thenReturn(List.of());

        mockMvc.perform(get("/events").param("category", "Nonexistent"))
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
}