package au.edu.rmit.sept.webapp.repositories;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.models.EventImage;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Tests for EventImageRepositoryImpl
 * Covers: happy-path saveAll+find, ordering, empty results, and SQLException
 * wrapping.
 */
@SpringBootTest
@Transactional
public class EventImageRepositoryImplTest {

    @Autowired
    private Flyway flyway;

    @Autowired
    private DataSource dataSource;

    private EventRepository eventRepository;
    private EventImageRepository imageRepository;

    @BeforeEach
    void setUp() throws Exception {
        flyway.migrate();
        eventRepository = new EventRepositoryImpl(dataSource);
        imageRepository = new EventImageRepositoryImpl(dataSource);

        // Seed a couple of users (pattern matches your other tests)
        try (Connection conn = dataSource.getConnection();
                PreparedStatement stmt = conn.prepareStatement(
                        "INSERT INTO users (username, email, password, role) VALUES (?, ?, ?, ?)")) {
            stmt.setString(1, "organiser");
            stmt.setString(2, "org@example.com");
            stmt.setString(3, "pass");
            stmt.setString(4, "USER");
            stmt.executeUpdate();

            stmt.setString(1, "someone");
            stmt.setString(2, "someone@example.com");
            stmt.setString(3, "pass");
            stmt.setString(4, "USER");
            stmt.executeUpdate();
        }
    }

    @AfterEach
    void tearDown() {
        flyway.clean();
    }

    // --- Helpers -------------------------------------------------------------

    private Event createEvent(String title) {
        Event e = new Event();
        e.setTitle(title);
        e.setDescription("desc");
        e.setClub("Club");
        e.setCategory("Academic");
        e.setLocation("RMIT");
        e.setDate(LocalDateTime.now().plusDays(2));
        e.setPublished(true);
        e.setCreatedBy("organiser");
        return eventRepository.saveEvent(e);
    }

    private EventImage img(long eventId, String fileName, String path, String by, LocalDateTime at) {
        EventImage i = new EventImage();
        i.setEventId(eventId);
        i.setFileName(fileName);
        i.setFilePath(path);
        i.setUploadedBy(by);
        i.setUploadedAt(at);
        return i;
    }

    // --- Tests ---------------------------------------------------------------

    @Test
    void saveAll_and_findByEventId_shouldRoundTripAndMapAllFields() {
        Event ev = createEvent("Images Roundtrip");
        LocalDateTime t1 = LocalDateTime.now().minusMinutes(5).withNano(0);
        LocalDateTime t2 = LocalDateTime.now().withNano(0);

        EventImage a = img(ev.getId(), "a.jpg", "/img/a.jpg", "organiser", t1);
        EventImage b = img(ev.getId(), "b.png", "/img/b.png", "someone", t2);

        imageRepository.saveAll(Arrays.asList(a, b));

        List<EventImage> out = imageRepository.findByEventId(ev.getId());

        assertEquals(2, out.size(), "should return all saved images");
        // Ordered by uploaded_at DESC, image_id DESC -> b (newer) then a
        assertEquals("b.png", out.get(0).getFileName());
        assertEquals("/img/b.png", out.get(0).getFilePath());
        assertEquals("someone", out.get(0).getUploadedBy());
        assertEquals(t2, out.get(0).getUploadedAt());

        assertEquals("a.jpg", out.get(1).getFileName());
        assertEquals("/img/a.jpg", out.get(1).getFilePath());
        assertEquals("organiser", out.get(1).getUploadedBy());
        assertEquals(t1, out.get(1).getUploadedAt());

        assertNotNull(out.get(0).getImageId());
        assertNotNull(out.get(1).getImageId());
        assertTrue(out.get(0).getImageId() > 0 && out.get(1).getImageId() > 0);
    }

    @Test
    void findByEventId_shouldReturnEmpty_whenNoImages() {
        Event ev = createEvent("No Images");
        List<EventImage> out = imageRepository.findByEventId(ev.getId());
        assertNotNull(out);
        assertTrue(out.isEmpty());
    }

    @Test
    void ordering_shouldUseImageIdDesc_whenTimestampsEqual() {
        Event ev = createEvent("Tie Breaker");
        LocalDateTime same = LocalDateTime.of(2030, 1, 1, 10, 0).withNano(0);

        // insert two images with equal uploaded_at; second insert should have higher
        // image_id
        EventImage first = img(ev.getId(), "first.jpg", "/p/first.jpg", "organiser", same);
        EventImage second = img(ev.getId(), "second.jpg", "/p/second.jpg", "organiser", same);

        imageRepository.saveAll(Arrays.asList(first, second));

        List<EventImage> out = imageRepository.findByEventId(ev.getId());
        assertEquals(2, out.size());

        // With same uploaded_at, ORDER BY uploaded_at DESC, image_id DESC -> higher id
        // first (second inserted)
        assertEquals("second.jpg", out.get(0).getFileName());
        assertEquals("first.jpg", out.get(1).getFileName());

        // sanity: timestamps equal as intended
        assertEquals(same, out.get(0).getUploadedAt());
        assertEquals(same, out.get(1).getUploadedAt());
    }

    @Test
    void saveAll_shouldWrapSQLException_onConnectionFailure() throws Exception {
        DataSource broken = mock(DataSource.class);
        when(broken.getConnection()).thenThrow(new SQLException("boom"));

        EventImageRepository badRepo = new EventImageRepositoryImpl(broken);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> badRepo.saveAll(List.of(img(1L, "x.jpg", "/x.jpg", "u", LocalDateTime.now()))));

        assertTrue(ex.getMessage().contains("Error saving event images"));
        assertTrue(ex.getCause() instanceof SQLException);
        assertEquals("boom", ex.getCause().getMessage());
    }

    @Test
    void saveAll_shouldWrapSQLException_onPrepareStatementFailure() throws Exception {
        DataSource ds = mock(DataSource.class);
        Connection conn = mock(Connection.class);
        when(ds.getConnection()).thenReturn(conn);
        when(conn.prepareStatement(anyString())).thenThrow(new SQLException("prep failed"));

        EventImageRepository badRepo = new EventImageRepositoryImpl(ds);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> badRepo.saveAll(List.of(img(1L, "x.jpg", "/x.jpg", "u", LocalDateTime.now()))));

        assertTrue(ex.getMessage().contains("Error saving event images"));
        assertTrue(ex.getCause() instanceof SQLException);
        assertEquals("prep failed", ex.getCause().getMessage());
    }

    @Test
    void findByEventId_shouldWrapSQLException_onConnectionFailure() throws Exception {
        DataSource broken = mock(DataSource.class);
        when(broken.getConnection()).thenThrow(new SQLException("db down"));

        EventImageRepository badRepo = new EventImageRepositoryImpl(broken);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> badRepo.findByEventId(123L));
        assertTrue(ex.getMessage().contains("Error loading event images"));
        assertTrue(ex.getCause() instanceof SQLException);
        assertEquals("db down", ex.getCause().getMessage());
    }

    @Test
    void constructor_shouldInitializeWithDataSource() {
        assertNotNull(new EventImageRepositoryImpl(dataSource));
    }
}
