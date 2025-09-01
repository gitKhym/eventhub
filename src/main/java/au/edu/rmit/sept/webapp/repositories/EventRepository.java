package au.edu.rmit.sept.webapp.repositories;

import au.edu.rmit.sept.webapp.models.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {

    // Search by event name (case-insensitive)
    List<Event> findByNameContainingIgnoreCase(String keyword);

    // Filter by category (case-insensitive)
    List<Event> findByCategoryIgnoreCase(String category);

    // Search + filter together
    List<Event> findByNameContainingIgnoreCaseAndCategoryIgnoreCase(String keyword, String category);
}
