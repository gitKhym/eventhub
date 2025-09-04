package au.edu.rmit.sept.webapp.models;

import java.sql.Date;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.cglib.core.Local;

public class Event {
    private Long eventId;
    private String title;
    private String description;
    private String club;
    private String location; // could be a location object eg. Location(suburb, streetNumber, ...). Might
                             // need to implement for google maps
    private String category;
    private LocalDateTime date;
    private boolean published;

    public Event() {
    };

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

    public boolean isPublished() {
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

    public void setPublished(boolean published) {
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

}
