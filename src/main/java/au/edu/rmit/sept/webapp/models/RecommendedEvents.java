package au.edu.rmit.sept.webapp.models;

import java.util.List;
import java.util.Map;

public class RecommendedEvents {

  private List<Event> events;
  private Map<String, Long> categoryCounts;

  public RecommendedEvents(List<Event> events, Map<String, Long> categoryCounts) {
    this.events = events;
    this.categoryCounts = categoryCounts;
  }

  public List<Event> getEvents() {
    return events;
  }

  public void setEvents(List<Event> events) {
    this.events = events;
  }

  public Map<String, Long> getCategoryCounts() {
    return categoryCounts;
  }

  public void setCategoryCounts(Map<String, Long> categoryCounts) {
    this.categoryCounts = categoryCounts;
  }
}
