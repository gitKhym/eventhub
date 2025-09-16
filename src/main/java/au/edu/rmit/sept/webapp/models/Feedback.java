package au.edu.rmit.sept.webapp.models;

public class Feedback {
    private String user;
    private Long eventID;
    private int rating;
    private String comments;

    private String eventTitle;

    public Feedback() {

    }

    public Feedback(String user, Long eventID, int rating, String comments) {
        this.user = user;
        this.eventID = eventID;
        this.rating = rating;
        this.comments = comments;

        
    }

    // Getters
    public String getUser() {
        return this.user;
    }

    public Long getEventID() {
        return this.eventID;
    }

    public int getRating() {
        return this.rating;
    }

    public String getComments() {
        return this.comments;
    }

    public String getEventTitle() {
        return eventTitle;
    }

    public void setEventTitle(String eventTitle) {
        this.eventTitle = eventTitle;
    }

    // Setters
    public void setUser(String user) {
        this.user = user;
    }

    public void setEventID(Long id) {
        this.eventID = id;
    }

    public void setRating(int rating) {
        this.rating = rating;
    }

    public void setComments(String comments) {
        this.comments = comments;
    }

}
