package au.edu.rmit.sept.webapp.repositories;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import javax.sql.DataSource;

import org.springframework.stereotype.Repository;

import au.edu.rmit.sept.webapp.models.Feedback;

@Repository
public class FeedbackRepositoryImpl implements FeedbackRepository {

    private final DataSource dataSource;

    public FeedbackRepositoryImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Feedback createAndSaveEventFeedback(Feedback feedback) {
        String sql = """
                INSERT INTO feedback
                (event_id, user_email, comments, rating)
                VALUES (?, ?, ?, ?)
                """;

        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setLong(1, feedback.getEventID());
            statement.setString(2, feedback.getUser());
            statement.setString(3, feedback.getComments());
            statement.setInt(4, feedback.getRating());

            int rowsInserted = statement.executeUpdate();
            if (rowsInserted == 0) {
                throw new SQLException("Failed to save event feedback: " + feedback);
            }

            return feedback;

        } catch (SQLException e) {
            throw new RuntimeException("Error saving event feedback", e);
        }
    }

    @Override
    public boolean userHasSubmittedFeedback(Long eventId, String userEmail) {
        String sql = "SELECT COUNT(*) FROM feedback WHERE event_id = ? AND user_email = ?";

        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, eventId);
            statement.setString(2, userEmail);

            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error checking if user has submitted feedback", e);
        }

        return false;
    }
}
