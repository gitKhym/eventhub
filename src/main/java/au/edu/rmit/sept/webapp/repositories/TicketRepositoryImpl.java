package au.edu.rmit.sept.webapp.repositories;

import au.edu.rmit.sept.webapp.models.Ticket;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
public class TicketRepositoryImpl implements TicketRepository {

    private final DataSource dataSource;

    public TicketRepositoryImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Ticket save(Ticket ticket) {
        String sql = "INSERT INTO tickets (event_id, username, qr_code, attended) VALUES (?, ?, ?, ?)";
        
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            statement.setLong(1, ticket.getEventId());
            statement.setString(2, ticket.getUsername());
            statement.setBytes(3, ticket.getQrCode());
            statement.setBoolean(4, ticket.isAttended());
            
            int rowsInserted = statement.executeUpdate();
            if (rowsInserted == 0) {
                throw new SQLException("Failed to create ticket");
            }
            
            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    ticket.setTicketId(generatedKeys.getLong(1));
                }
            }
            
            return ticket;
            
        } catch (SQLException e) {
            throw new RuntimeException("Error saving ticket", e);
        }
    }

    @Override
    public Ticket findById(Long ticketId) {
        String sql = "SELECT * FROM tickets WHERE ticket_id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            
            statement.setLong(1, ticketId);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
            
        } catch (SQLException e) {
            throw new RuntimeException("Error finding ticket with id " + ticketId, e);
        }
        return null;
    }

    @Override
    public List<Ticket> findByUsername(String username) {
        String sql = "SELECT * FROM tickets WHERE username = ?";
        List<Ticket> tickets = new ArrayList<>();
        
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            
            statement.setString(1, username);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    tickets.add(mapRow(rs));
                }
            }
            
        } catch (SQLException e) {
            throw new RuntimeException("Error finding tickets for user: " + username, e);
        }
        return tickets;
    }

    @Override
    public List<Ticket> findByEventId(Long eventId) {
        String sql = "SELECT * FROM tickets WHERE event_id = ?";
        List<Ticket> tickets = new ArrayList<>();
        
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            
            statement.setLong(1, eventId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    tickets.add(mapRow(rs));
                }
            }
            
        } catch (SQLException e) {
            throw new RuntimeException("Error finding tickets for event: " + eventId, e);
        }
        return tickets;
    }

    @Override
    public void markAsAttended(Long ticketId) {
        String sql = "UPDATE tickets SET attended = TRUE WHERE ticket_id = ?";
        
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            
            statement.setLong(1, ticketId);
            int rowsUpdated = statement.executeUpdate();
            if (rowsUpdated == 0) {
                throw new SQLException("Failed to mark ticket as attended: " + ticketId);
            }
            
        } catch (SQLException e) {
            throw new RuntimeException("Error marking ticket as attended", e);
        }
    }

    private Ticket mapRow(ResultSet rs) throws SQLException {
        Ticket ticket = new Ticket();
        ticket.setTicketId(rs.getLong("ticket_id"));
        ticket.setEventId(rs.getLong("event_id"));
        ticket.setUsername(rs.getString("username"));
        ticket.setQrCode(rs.getBytes("qr_code"));
        ticket.setAttended(rs.getBoolean("attended"));
        return ticket;
    }

    @Override
    public List<Ticket> findByEventIdAndUsername(Long eventId, String username) {
        String sql = "SELECT * FROM tickets WHERE event_id = ? AND username = ? ORDER BY ticket_id";
        List<Ticket> tickets = new ArrayList<>();
        
        try (Connection connection = dataSource.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)) {
            
            statement.setLong(1, eventId);
            statement.setString(2, username);
            
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    tickets.add(mapRow(rs));
                }
            }
            
        } catch (SQLException e) {
            throw new RuntimeException("Error finding tickets for event: " + eventId + " and user: " + username, e);
        }
        return tickets;
    }

    @Override
    public void updateQr(Long ticketId, byte[] qr) {
        String sql = "UPDATE tickets SET qr_code = ? WHERE ticket_id = ?";

        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            if (qr != null) {
                statement.setBytes(1, qr);
            } else {
                statement.setNull(1, Types.BLOB);
            }
            statement.setLong(2, ticketId);

            int rows = statement.executeUpdate();
            if (rows == 0) {
                throw new SQLException("Failed to update QR for ticket: " + ticketId);
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error updating QR for ticket " + ticketId, e);
        }
    }

    @Override
    public int countByEvent(Long eventId) {
        String sql = "SELECT COUNT(*) FROM tickets WHERE event_id = ?";

        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, eventId);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error counting tickets for event " + eventId, e);
        }
        return 0;
    }

    @Override
    public int countAttendedByEvent(Long eventId) {
        String sql = "SELECT COUNT(*) FROM tickets WHERE event_id = ? AND attended = TRUE";

        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, eventId);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error counting attended tickets for event " + eventId, e);
        }
        return 0;
    }

    @Override
    public int countByEventAndUsername(Long eventId, String username) {
        String sql = "SELECT COUNT(*) FROM tickets WHERE event_id = ? AND username = ?";
        try (Connection c = dataSource.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, eventId);
            ps.setString(2, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error counting tickets for event " + eventId + " and user " + username, e);
        }
    }

    @Override
    public int countAttendedByEventAndUsername(Long eventId, String username) {
        String sql = "SELECT COUNT(*) FROM tickets WHERE event_id = ? AND username = ? AND attended = TRUE";
        try (Connection c = dataSource.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, eventId);
            ps.setString(2, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error counting attended tickets for event " + eventId + " and user " + username,
                    e);
        }
    }

}