package au.edu.rmit.sept.webapp.models;

import java.util.Date;
import java.util.List;

public class Event {
    public int eventId;
    public String title;
    public String description;
    public String club;
    public String location; // could be a location object eg. Location(suburb, streetNumber, ...). Might need to implement for google maps 
    public List<String> categories;
    public List<String> feedbacks; // TODO: change to List<Feedback> in Sprint 2
    public List<String> users; // TODO: change to List<User>
    public Date date;
}
