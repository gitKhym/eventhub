package au.edu.rmit.sept.webapp.models;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Event {
    private int eventId;
    private String title;
    private String description;
    private String club;
    private String location; // could be a location object eg. Location(suburb, streetNumber, ...). Might
                             // need to implement for google maps
    private List<String> categories = new ArrayList<>();
    private List<String> feedbacks = new ArrayList<>(); // TODO: change to List<Feedback> in Sprint 2
    private List<String> users = new ArrayList<>(); // TODO: change to List<User>
    private LocalDateTime date;
    private Boolean published;

    // Default constructor for form binding
    public Event() {
        this.categories = new ArrayList<>();
        this.feedbacks = new ArrayList<>();
        this.users = new ArrayList<>();
    }

    public Event(int id, String title, String description) {
        this.eventId = id;
        this.title = title;
        this.description = description;
    }

    // Getters
    public int getId() {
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

    public Boolean isEventPublished() {
        return published;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public List<String> getCategories() {
        return categories;
    }

    public String getLocation() {
        return location;
    }

    // Setters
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

    public void setCategories(List<String> categories) {
        this.categories = categories;
    }

    public void setLocation(String location) {
        this.location = location;
    }

}
