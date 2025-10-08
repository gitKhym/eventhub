package au.edu.rmit.sept.webapp.models;

public class User {
    private String username;
    private String email;
    private String password;
    private Role role;
    private Boolean banned = false;
    private java.time.LocalDateTime bannedAt;
    private String bannedBy;
    private String bannedReason;

    public User() {}

    public User(String username, String email, String password, Role role) {
        this.username = username;
        this.email = email;
        this.password = password;
        this.role = role;
    }

    public String getUsername()   { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getEmail()      { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword()   { return password; }
    public void setPassword(String password) { this.password = password; }

    public Role getRole()         { return role; }
    public void setRole(Role role) { this.role = role; }

    public Boolean getBanned() { return banned; }
    public void setBanned(Boolean banned) { this.banned = banned; }

    public java.time.LocalDateTime getBannedAt() { return bannedAt; }
    public void setBannedAt(java.time.LocalDateTime bannedAt) { this.bannedAt = bannedAt; }

    public String getBannedBy() { return bannedBy; }
    public void setBannedBy(String bannedBy) { this.bannedBy = bannedBy; }

    public String getBannedReason() { return bannedReason; }
    public void setBannedReason(String bannedReason) { this.bannedReason = bannedReason; }
}
