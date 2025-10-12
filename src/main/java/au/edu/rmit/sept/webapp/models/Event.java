package au.edu.rmit.sept.webapp.models;

import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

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
    private boolean restricted;
    private BigDecimal cost;
    private Boolean deleted = false;
    private String deletedBy;
    private String deletionReason;
    private Set<Tag> tags = new HashSet<>();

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

    public boolean isRestricted() {
        return restricted;
    }

    public BigDecimal getCost() {
        return cost;
    }

    public boolean getDeleted() {
        return deleted;
    }

    public String getDeletedBy() {
        return deletedBy;
    }

    public String getDeletionReason() {
        return deletionReason;
    }

    public Set<Tag> getTags() {
        return tags;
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

    public void setRestricted(boolean restricted) {
        this.restricted = restricted;
    }

    public void setCost(BigDecimal cost) {
        this.cost = cost;
    }

    public void setDeleted(boolean deleted) {
        this.deleted = deleted;
    }

    public void setDeletedBy(String deletedBy) {
        this.deletedBy = deletedBy;
    }

    public void setDeletionReason(String deletionReason) {
        this.deletionReason = deletionReason;
    }

    public void setTags(Set<Tag> tags) {
        this.tags = tags;
    }
}
