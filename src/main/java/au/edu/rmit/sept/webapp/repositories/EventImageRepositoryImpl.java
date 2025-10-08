package au.edu.rmit.sept.webapp.repositories;

import au.edu.rmit.sept.webapp.models.EventImage;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
public class EventImageRepositoryImpl implements EventImageRepository {
    private final DataSource dataSource;

    public EventImageRepositoryImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void saveAll(List<EventImage> images) {
        String sql = "INSERT INTO event_images (event_id, file_name, file_path, uploaded_by, uploaded_at) VALUES (?,?,?,?,?)";
        try (Connection conn = dataSource.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            for (EventImage img : images) {
                ps.setLong(1, img.getEventId());
                ps.setString(2, img.getFileName());
                ps.setString(3, img.getFilePath());
                ps.setString(4, img.getUploadedBy());
                ps.setTimestamp(5, Timestamp.valueOf(img.getUploadedAt()));
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (SQLException e) {
            throw new RuntimeException("Error saving event images", e);
        }
    }

    @Override
    public List<EventImage> findByEventId(Long eventId) {
        String sql = "SELECT image_id, event_id, file_name, file_path, uploaded_by, uploaded_at FROM event_images WHERE event_id = ? ORDER BY uploaded_at DESC, image_id DESC";
        try (Connection conn = dataSource.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, eventId);
            List<EventImage> out = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    EventImage img = new EventImage();
                    img.setImageId(rs.getLong("image_id"));
                    img.setEventId(rs.getLong("event_id"));
                    img.setFileName(rs.getString("file_name"));
                    img.setFilePath(rs.getString("file_path"));
                    img.setUploadedBy(rs.getString("uploaded_by"));
                    img.setUploadedAt(rs.getTimestamp("uploaded_at").toLocalDateTime());
                    out.add(img);
                }
            }
            return out;
        } catch (SQLException e) {
            throw new RuntimeException("Error loading event images", e);
        }
    }
}
