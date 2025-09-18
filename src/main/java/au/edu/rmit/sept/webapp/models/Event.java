package au.edu.rmit.sept.webapp.models;

import java.time.LocalDateTime;

public class Event {
    private Long eventId;
    private String title;
    private String description;
    private String club;
    private String location;
    private String category;
    private LocalDateTime date;
    private Boolean published = false;
    private String createdBy;

    public Event() {
    }

    public Event(Long id, String title, String description) {
        this.eventId = id;
        this.title = title;
        this.description = description;
    }

    // Getters
    public Long getId() {
        return eventId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getClub() {
        return club;
    }

    public Boolean getPublished() {
        return published;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public String getCategory() {
        return category;
    }

    public String getLocation() {
        return location;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    // Setters
    public void setId(Long id) {
        this.eventId = id;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setClub(String club) {
        this.club = club;
    }

    public void setPublished(Boolean published) {
        this.published = published;
    }

    public void setDate(LocalDateTime date) {
        this.date = date;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }
}
