package au.edu.rmit.sept.webapp.repositories;

// TODO: Can be deleted or modified to RsvpRepositoryImpl and remove @Profile("mock")

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import au.edu.rmit.sept.webapp.models.Rsvp;

@Repository
@Profile("mock")
public class RsvpRepositoryMock implements RsvpRepository {

    private static final List<Rsvp> SEED = List.of(
            new Rsvp(101L, (long) 1, "Alex Chen", "alex@example.com", "Going", LocalDateTime.now().minusDays(3)),
            new Rsvp(102L, (long) 1, "Priya Singh", "priya@example.com", "Interested",
                    LocalDateTime.now().minusDays(1)),
            new Rsvp(103L, (long) 2, "Tom Nguyen", "tom@example.com", "Going", LocalDateTime.now().minusHours(20)),
            new Rsvp(104L, (long) 3, "Maya Patel", "maya@example.com", "Going", LocalDateTime.now().minusHours(10)));

    @Override
    public List<Rsvp> findAll() {
        return SEED;
    }
}
