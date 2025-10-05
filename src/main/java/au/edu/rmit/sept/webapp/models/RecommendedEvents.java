package au.edu.rmit.sept.webapp.models;

import java.util.List;
import java.util.Map;

public class RecommendedEvents {
    private List<Event> recommendedEvents;
    private Map<String, Long> categoryCounts;

    public RecommendedEvents(List<Event> recommendedEvents, Map<String, Long> categoryCounts) {
        this.recommendedEvents = recommendedEvents;
        this.categoryCounts = categoryCounts;
    }

    public List<Event> getRecommendedEvents() {
        return recommendedEvents;
    }

    public void setRecommendedEvents(List<Event> recommendedEvents) {
        this.recommendedEvents = recommendedEvents;
    }

    public Map<String, Long> getCategoryCounts() {
        return categoryCounts;
    }

    public void setCategoryCounts(Map<String, Long> categoryCounts) {
        this.categoryCounts = categoryCounts;
    }
}
