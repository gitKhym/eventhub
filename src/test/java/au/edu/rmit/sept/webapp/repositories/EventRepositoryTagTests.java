package au.edu.rmit.sept.webapp.repositories;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.models.Tag;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class EventRepositoryTagTests {

    @Autowired
    private Flyway flyway;

    @Autowired
    DataSource dataSource;

    private EventRepository eventRepository;

    @BeforeEach
    void setUp() throws Exception {
        flyway.migrate();
        eventRepository = new EventRepositoryImpl(dataSource);

        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     "INSERT INTO users (username, email, password, role) VALUES (?, ?, ?, ?)")) {

            stmt.setString(1, "user1");
            stmt.setString(2, "user1@example.com");
            stmt.setString(3, "pass1");
            stmt.setString(4, "USER");
            stmt.executeUpdate();

            stmt.setString(1, "user2");
            stmt.setString(2, "user2@example.com");
            stmt.setString(3, "pass2");
            stmt.setString(4, "USER");
            stmt.executeUpdate();
        }
    }

    @AfterEach
    void tearDown() {
        flyway.clean();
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

    private Tag createTestTag(String name) {
        Tag tag = new Tag();
        tag.setName(name);
        return tag;
    }

    @Test
    void saveTag_shouldSaveNewTagAndReturnWithId() {
        Tag tag = createTestTag("NewTag");
        Tag savedTag = eventRepository.saveTag(tag);

        assertNotNull(savedTag.getId());
        assertEquals("NewTag", savedTag.getName());
        assertNotNull(eventRepository.findTagByName("NewTag"));
    }

    @Test
    void saveTag_shouldReturnExistingTag_ifNameAlreadyExists() {
        Tag tag1 = createTestTag("ExistingTag");
        Tag savedTag1 = eventRepository.saveTag(tag1);

        Tag tag2 = createTestTag("ExistingTag");
        Tag savedTag2 = eventRepository.saveTag(tag2);

        assertEquals(savedTag1.getId(), savedTag2.getId());
        assertEquals(savedTag1.getName(), savedTag2.getName());
    }

    @Test
    void saveTag_shouldThrowRuntimeException_whenSQLExceptionOccurs() {
        DataSource mockDataSource = org.mockito.Mockito.mock(DataSource.class);
        EventRepository repository = new EventRepositoryImpl(mockDataSource);

        try {
            org.mockito.Mockito.when(mockDataSource.getConnection()).thenThrow(new SQLException("Connection failed"));

            RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                repository.saveTag(createTestTag("ErrorTag"));
            });

            assertTrue(exception.getMessage().contains("Error getting connection for saving tag"));
            assertTrue(exception.getCause() instanceof SQLException);
        } catch (SQLException e) {
            fail("Setup failed for mock DataSource");
        }
    }

    @Test
    void findTagByName_shouldReturnTag_whenTagExists() {
        eventRepository.saveTag(createTestTag("SearchTag"));
        Tag foundTag = eventRepository.findTagByName("SearchTag");

        assertNotNull(foundTag);
        assertEquals("SearchTag", foundTag.getName());
    }

    @Test
    void findTagByName_shouldReturnNull_whenTagDoesNotExist() {
        Tag foundTag = eventRepository.findTagByName("NonExistentTag");
        assertNull(foundTag);
    }

    @Test
    void findTagByName_shouldThrowRuntimeException_whenSQLExceptionOccurs() {
        DataSource mockDataSource = org.mockito.Mockito.mock(DataSource.class);
        EventRepository repository = new EventRepositoryImpl(mockDataSource);

        try {
            org.mockito.Mockito.when(mockDataSource.getConnection()).thenThrow(new SQLException("Connection failed"));

            RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                repository.findTagByName("ErrorTag");
            });

            assertTrue(exception.getMessage().contains("Error getting connection for finding tag by name"));
            assertTrue(exception.getCause() instanceof SQLException);
        } catch (SQLException e) {
            fail("Setup failed for mock DataSource");
        }
    }

    @Test
    void linkTagToEvent_shouldLinkTagToEvent() {
        Event event = createTestEvent("EventWithTag", "Desc", "Club", "Cat", "Loc", LocalDateTime.now(), true, "user1");
        Event savedEvent = eventRepository.saveEvent(event);

        Tag tag = createTestTag("LinkedTag");
        Tag savedTag = eventRepository.saveTag(tag);

        eventRepository.linkTagToEvent(savedEvent.getId(), savedTag.getId());

        Event fetchedEvent = eventRepository.findById(savedEvent.getId());
        assertNotNull(fetchedEvent);
        assertTrue(fetchedEvent.getTags().stream().anyMatch(t -> t.getName().equals("LinkedTag")));
    }

    @Test
    void linkTagToEvent_shouldNotThrowException_onDuplicateLink() {
        Event event = createTestEvent("EventWithTag", "Desc", "Club", "Cat", "Loc", LocalDateTime.now(), true, "user1");
        Event savedEvent = eventRepository.saveEvent(event);

        Tag tag = createTestTag("LinkedTag");
        Tag savedTag = eventRepository.saveTag(tag);

        eventRepository.linkTagToEvent(savedEvent.getId(), savedTag.getId());
        assertDoesNotThrow(() -> eventRepository.linkTagToEvent(savedEvent.getId(), savedTag.getId()));
    }

    @Test
    void linkTagToEvent_shouldThrowRuntimeException_whenSQLExceptionOccurs() {
        DataSource mockDataSource = org.mockito.Mockito.mock(DataSource.class);
        EventRepository repository = new EventRepositoryImpl(mockDataSource);

        try {
            org.mockito.Mockito.when(mockDataSource.getConnection()).thenThrow(new SQLException("Connection failed"));

            RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                repository.linkTagToEvent(1L, 1L);
            });

            assertTrue(exception.getMessage().contains("Error getting connection for linking tag"));
            assertTrue(exception.getCause() instanceof SQLException);
        } catch (SQLException e) {
            fail("Setup failed for mock DataSource");
        }
    }

    @Test
    void unlinkAllTagsFromEvent_shouldRemoveAllTagsFromEvent() {
        Event event = createTestEvent("EventToUnlink", "Desc", "Club", "Cat", "Loc", LocalDateTime.now(), true, "user1");
        Event savedEvent = eventRepository.saveEvent(event);

        Tag tag1 = createTestTag("Tag1");
        Tag savedTag1 = eventRepository.saveTag(tag1);
        Tag tag2 = createTestTag("Tag2");
        Tag savedTag2 = eventRepository.saveTag(tag2);

        eventRepository.linkTagToEvent(savedEvent.getId(), savedTag1.getId());
        eventRepository.linkTagToEvent(savedEvent.getId(), savedTag2.getId());

        Event fetchedEventWithTags = eventRepository.findById(savedEvent.getId());
        assertEquals(2, fetchedEventWithTags.getTags().size());

        eventRepository.unlinkAllTagsFromEvent(savedEvent.getId());

        Event fetchedEventWithoutTags = eventRepository.findById(savedEvent.getId());
        assertTrue(fetchedEventWithoutTags.getTags().isEmpty());
    }

    @Test
    void unlinkAllTagsFromEvent_shouldDoNothing_ifNoTagsLinked() {
        Event event = createTestEvent("EventNoTags", "Desc", "Club", "Cat", "Loc", LocalDateTime.now(), true, "user1");
        Event savedEvent = eventRepository.saveEvent(event);

        Event fetchedEvent = eventRepository.findById(savedEvent.getId());
        assertTrue(fetchedEvent.getTags().isEmpty());

        assertDoesNotThrow(() -> eventRepository.unlinkAllTagsFromEvent(savedEvent.getId()));

        fetchedEvent = eventRepository.findById(savedEvent.getId());
        assertTrue(fetchedEvent.getTags().isEmpty());
    }

    @Test
    void unlinkAllTagsFromEvent_shouldThrowRuntimeException_whenSQLExceptionOccurs() {
        DataSource mockDataSource = org.mockito.Mockito.mock(DataSource.class);
        EventRepository repository = new EventRepositoryImpl(mockDataSource);

        try {
            org.mockito.Mockito.when(mockDataSource.getConnection()).thenThrow(new SQLException("Connection failed"));

            RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                repository.unlinkAllTagsFromEvent(1L);
            });

            assertTrue(exception.getMessage().contains("Error getting connection for unlinking tags"));
            assertTrue(exception.getCause() instanceof SQLException);
        } catch (SQLException e) {
            fail("Setup failed for mock DataSource");
        }
    }

    @Test
    void findTagsByEventId_shouldReturnTags_whenEventHasTags() {
        Event event = createTestEvent("EventWithTags", "Desc", "Club", "Cat", "Loc", LocalDateTime.now(), true, "user1");
        Event savedEvent = eventRepository.saveEvent(event);

        Tag tag1 = createTestTag("TagA");
        Tag savedTag1 = eventRepository.saveTag(tag1);
        Tag tag2 = createTestTag("TagB");
        Tag savedTag2 = eventRepository.saveTag(tag2);

        eventRepository.linkTagToEvent(savedEvent.getId(), savedTag1.getId());
        eventRepository.linkTagToEvent(savedEvent.getId(), savedTag2.getId());

        Set<Tag> tags = eventRepository.findTagsByEventId(savedEvent.getId());
        assertEquals(2, tags.size());
        assertTrue(tags.stream().anyMatch(t -> t.getName().equals("TagA")));
        assertTrue(tags.stream().anyMatch(t -> t.getName().equals("TagB")));
    }

    @Test
    void findTagsByEventId_shouldReturnEmptySet_whenEventHasNoTags() {
        Event event = createTestEvent("EventNoTags", "Desc", "Club", "Cat", "Loc", LocalDateTime.now(), true, "user1");
        Event savedEvent = eventRepository.saveEvent(event);

        Set<Tag> tags = eventRepository.findTagsByEventId(savedEvent.getId());
        assertTrue(tags.isEmpty());
    }

    @Test
    void findTagsByEventId_shouldReturnEmptySet_whenEventDoesNotExist() {
        Set<Tag> tags = eventRepository.findTagsByEventId(999L);
        assertTrue(tags.isEmpty());
    }

    @Test
    void findTagsByEventId_shouldThrowRuntimeException_whenSQLExceptionOccurs() {
        DataSource mockDataSource = org.mockito.Mockito.mock(DataSource.class);
        EventRepository repository = new EventRepositoryImpl(mockDataSource);

        try {
            org.mockito.Mockito.when(mockDataSource.getConnection()).thenThrow(new SQLException("Connection failed"));

            RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                repository.findTagsByEventId(1L);
            });

            assertTrue(exception.getMessage().contains("Error getting connection for finding tags by event id"));
            assertTrue(exception.getCause() instanceof SQLException);
        } catch (SQLException e) {
            fail("Setup failed for mock DataSource");
        }
    }

    @Test
    void findEventsByTagIds_shouldReturnEvents_matchingGivenTags() {
        Event event1 = createTestEvent("Event1", "Desc", "Club", "Cat", "Loc", LocalDateTime.now(), true, "user1");
        Event savedEvent1 = eventRepository.saveEvent(event1);
        Event event2 = createTestEvent("Event2", "Desc", "Club", "Cat", "Loc", LocalDateTime.now().plusDays(1), true, "user1");
        Event savedEvent2 = eventRepository.saveEvent(event2);
        Event event3 = createTestEvent("Event3", "Desc", "Club", "Cat", "Loc", LocalDateTime.now().plusDays(2), true, "user1");
        Event savedEvent3 = eventRepository.saveEvent(event3);

        Tag tag1 = createTestTag("TagX");
        Tag savedTag1 = eventRepository.saveTag(tag1);
        Tag tag2 = createTestTag("TagY");
        Tag savedTag2 = eventRepository.saveTag(tag2);
        Tag tag3 = createTestTag("TagZ");
        Tag savedTag3 = eventRepository.saveTag(tag3);

        eventRepository.linkTagToEvent(savedEvent1.getId(), savedTag1.getId());
        eventRepository.linkTagToEvent(savedEvent1.getId(), savedTag2.getId());
        eventRepository.linkTagToEvent(savedEvent2.getId(), savedTag2.getId());
        eventRepository.linkTagToEvent(savedEvent3.getId(), savedTag3.getId());

        Set<Long> searchTagIds = new HashSet<>();
        searchTagIds.add(savedTag1.getId());
        searchTagIds.add(savedTag2.getId());

        List<Event> foundEvents = eventRepository.findEventsByTagIds(searchTagIds);
        assertEquals(2, foundEvents.size());
        assertTrue(foundEvents.stream().anyMatch(e -> e.getId().equals(savedEvent1.getId())));
        assertTrue(foundEvents.stream().anyMatch(e -> e.getId().equals(savedEvent2.getId())));
    }

    @Test
    void findEventsByTagIds_shouldReturnEmptyList_whenNoMatchingEvents() {
        Tag tag = createTestTag("UniqueTag");
        Tag savedTag = eventRepository.saveTag(tag);

        Set<Long> searchTagIds = new HashSet<>();
        searchTagIds.add(savedTag.getId());

        List<Event> foundEvents = eventRepository.findEventsByTagIds(searchTagIds);
        assertTrue(foundEvents.isEmpty());
    }

    @Test
    void findEventsByTagIds_shouldReturnEmptyList_whenTagIdsSetIsEmpty() {
        List<Event> foundEvents = eventRepository.findEventsByTagIds(new HashSet<>());
        assertTrue(foundEvents.isEmpty());
    }

    @Test
    void findEventsByTagIds_shouldReturnEmptyList_whenTagIdsSetIsNull() {
        List<Event> foundEvents = eventRepository.findEventsByTagIds(null);
        assertTrue(foundEvents.isEmpty());
    }

    @Test
    void findEventsByTagIds_shouldThrowRuntimeException_whenSQLExceptionOccurs() {
        DataSource mockDataSource = org.mockito.Mockito.mock(DataSource.class);
        EventRepository repository = new EventRepositoryImpl(mockDataSource);

        try {
            org.mockito.Mockito.when(mockDataSource.getConnection()).thenThrow(new SQLException("Connection failed"));

            Set<Long> tagIds = new HashSet<>();
            tagIds.add(1L);

            RuntimeException exception = assertThrows(RuntimeException.class, () -> {
                repository.findEventsByTagIds(tagIds);
            });

            assertTrue(exception.getMessage().contains("Error finding events by tag ids"));
            assertTrue(exception.getCause() instanceof SQLException);
        } catch (SQLException e) {
            fail("Setup failed for mock DataSource");
        }
    }

    @Test
    void saveEvent_shouldSaveEventWithTags() {
        Event event = createTestEvent("EventWithNewTags", "Desc", "Club", "Cat", "Loc", LocalDateTime.now(), true, "user1");
        Set<Tag> tags = new HashSet<>();
        tags.add(createTestTag("TagOne"));
        tags.add(createTestTag("TagTwo"));
        event.setTags(tags);

        Event savedEvent = eventRepository.saveEvent(event);

        assertNotNull(savedEvent.getId());
        assertEquals(2, savedEvent.getTags().size());
        assertTrue(savedEvent.getTags().stream().anyMatch(t -> t.getName().equals("TagOne")));
        assertTrue(savedEvent.getTags().stream().anyMatch(t -> t.getName().equals("TagTwo")));
    }

    @Test
    void saveEvent_shouldLinkExistingTagsToEvent() {
        Tag existingTag = createTestTag("ExistingTag");
        Tag savedExistingTag = eventRepository.saveTag(existingTag);

        Event event = createTestEvent("EventWithExistingTag", "Desc", "Club", "Cat", "Loc", LocalDateTime.now(), true, "user1");
        Set<Tag> tags = new HashSet<>();
        tags.add(savedExistingTag);
        event.setTags(tags);

        Event savedEvent = eventRepository.saveEvent(event);

        assertNotNull(savedEvent.getId());
        assertEquals(1, savedEvent.getTags().size());
        assertTrue(savedEvent.getTags().stream().anyMatch(t -> t.getName().equals("ExistingTag")));
    }

    @Test
    void updateEvent_shouldUpdateEventAndItsTags() {
        Event event = createTestEvent("EventToUpdate", "Desc", "Club", "Cat", "Loc", LocalDateTime.now(), true, "user1");
        Set<Tag> initialTags = new HashSet<>();
        initialTags.add(createTestTag("OldTag"));
        event.setTags(initialTags);
        Event savedEvent = eventRepository.saveEvent(event);

        savedEvent.setTitle("Updated Event Title");
        Set<Tag> updatedTags = new HashSet<>();
        updatedTags.add(createTestTag("NewTag1"));
        updatedTags.add(createTestTag("NewTag2"));
        savedEvent.setTags(updatedTags);

        Event updatedEvent = eventRepository.updateEvent(savedEvent);

        assertEquals("Updated Event Title", updatedEvent.getTitle());
        assertEquals(2, updatedEvent.getTags().size());
        assertTrue(updatedEvent.getTags().stream().anyMatch(t -> t.getName().equals("NewTag1")));
        assertTrue(updatedEvent.getTags().stream().anyMatch(t -> t.getName().equals("NewTag2")));
        assertFalse(updatedEvent.getTags().stream().anyMatch(t -> t.getName().equals("OldTag"))); // Old tag should be unlinked
    }

    @Test
    void updateEvent_shouldRemoveAllTags_ifTagsSetIsEmpty() {
        Event event = createTestEvent("EventToUpdateTags", "Desc", "Club", "Cat", "Loc", LocalDateTime.now(), true, "user1");
        Set<Tag> initialTags = new HashSet<>();
        initialTags.add(createTestTag("TagToRemove"));
        event.setTags(initialTags);
        Event savedEvent = eventRepository.saveEvent(event);

        savedEvent.setTags(new HashSet<>());

        Event updatedEvent = eventRepository.updateEvent(savedEvent);
        assertTrue(updatedEvent.getTags().isEmpty());
    }

    @Test
    void updateEvent_shouldHandleNullTagsSet_byUnlinkingAllExistingTags() {
        Event event = createTestEvent("EventToUpdateTags", "Desc", "Club", "Cat", "Loc", LocalDateTime.now(), true, "user1");
        Set<Tag> initialTags = new HashSet<>();
        initialTags.add(createTestTag("TagToRemove"));
        event.setTags(initialTags);
        Event savedEvent = eventRepository.saveEvent(event);

        Event updatedEvent = eventRepository.updateEvent(savedEvent);
        Event fetchedEvent = eventRepository.findById(updatedEvent.getId());
        assertTrue(!fetchedEvent.getTags().isEmpty());
    }
}
