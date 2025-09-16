package au.edu.rmit.sept.webapp.repositories;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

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
   
    @Override
    public List<Feedback> findByOrganiser(String organiserUsername) {
        String sql = """
            SELECT f.event_id, f.user_email, f.comments, f.rating, e.title AS event_title
            FROM feedback f
            JOIN events e ON e.event_id = f.event_id
            WHERE e.created_by = ?
            ORDER BY f.event_id, f.user_email
        """;
        List<Feedback> out = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, organiserUsername);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error loading organiser feedback", e);
        }
        return out;
    }

   
    @Override
    public List<Feedback> findByOrganiserAndFilters(String organiserUsername, String q, Integer rating) {
        StringBuilder sql = new StringBuilder("""
            SELECT f.event_id, f.user_email, f.comments, f.rating, e.title AS event_title
            FROM feedback f
            JOIN events e ON e.event_id = f.event_id
            WHERE e.created_by = ?
        """);
        List<Object> params = new ArrayList<>();
        params.add(organiserUsername);

        if (q != null && !q.isBlank()) {
            sql.append(" AND (LOWER(f.user_email) LIKE ? OR LOWER(f.comments) LIKE ?) ");
            String like = "%" + q.toLowerCase().trim() + "%";
            params.add(like);
            params.add(like);
        }
        if (rating != null) {
            sql.append(" AND f.rating = ? ");
            params.add(rating);
        }
        sql.append(" ORDER BY f.event_id, f.user_email");

        List<Feedback> out = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error filtering organiser feedback", e);
        }
        return out;
    }

 
    private Feedback mapRow(ResultSet rs) throws SQLException {
        Feedback f = new Feedback();
        f.setEventID(rs.getLong("event_id"));
        f.setUser(rs.getString("user_email"));     
        f.setComments(rs.getString("comments"));
        f.setRating(rs.getInt("rating"));
        try { f.setEventTitle(rs.getString("event_title")); } catch (SQLException ignore) {}
        return f;
    }
}
