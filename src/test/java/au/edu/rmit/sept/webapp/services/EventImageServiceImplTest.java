package au.edu.rmit.sept.webapp.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import au.edu.rmit.sept.webapp.models.EventImage;
import au.edu.rmit.sept.webapp.repositories.EventImageRepository;

@SpringBootTest
public class EventImageServiceImplTest {

    @MockBean
    private EventImageRepository eventImageRepository;

    @Autowired
    private EventImageService eventImageService;

    private EventImage image1;
    private EventImage image2;

    @BeforeEach
    void setUp() {
        image1 = new EventImage();
        image1.setImageId(1L);
        image1.setEventId(100L);
        image1.setFilePath("https://example.com/image1.jpg");

        image2 = new EventImage();
        image2.setImageId(2L);
        image2.setEventId(100L);
        image2.setFilePath("https://example.com/image2.jpg");
    }

    @Test
    void saveAll_shouldDelegateToRepository() {
        List<EventImage> images = Arrays.asList(image1, image2);

        eventImageService.saveAll(images);

        verify(eventImageRepository).saveAll(images);
    }

    @Test
    void getByEvent_shouldReturnImagesFromRepository() {
        List<EventImage> expectedImages = Arrays.asList(image1, image2);
        when(eventImageRepository.findByEventId(100L)).thenReturn(expectedImages);

        List<EventImage> result = eventImageService.getByEvent(100L);

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals("https://example.com/image1.jpg", result.get(0).getFilePath());
        assertEquals("https://example.com/image2.jpg", result.get(1).getFilePath());
        verify(eventImageRepository).findByEventId(100L);
    }

    @Test
    void getByEvent_shouldReturnEmptyList_whenNoImages() {
        when(eventImageRepository.findByEventId(999L)).thenReturn(Arrays.asList());

        List<EventImage> result = eventImageService.getByEvent(999L);

        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(eventImageRepository).findByEventId(999L);
    }
}
