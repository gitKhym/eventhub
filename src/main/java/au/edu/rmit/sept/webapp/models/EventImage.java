package au.edu.rmit.sept.webapp.models;

import java.time.LocalDateTime;
import java.util.Objects;

public class EventImage {

    private Long imageId;
    private Long eventId;
    private String fileName;
    private String filePath; 
    private String uploadedBy;
    private LocalDateTime uploadedAt;

    public EventImage() {
    }

    public EventImage(Long imageId,
            Long eventId,
            String fileName,
            String filePath,
            String uploadedBy,
            LocalDateTime uploadedAt) {
        this.imageId = imageId;
        this.eventId = eventId;
        this.fileName = fileName;
        this.filePath = filePath;
        this.uploadedBy = uploadedBy;
        this.uploadedAt = uploadedAt;
    }

    public Long getImageId() {
        return imageId;
    }

    public void setImageId(Long imageId) {
        this.imageId = imageId;
    }

    public Long getEventId() {
        return eventId;
    }

    public void setEventId(Long eventId) {
        this.eventId = eventId;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public String getUploadedBy() {
        return uploadedBy;
    }

    public void setUploadedBy(String uploadedBy) {
        this.uploadedBy = uploadedBy;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }

    public void setUploadedAt(LocalDateTime uploadedAt) {
        this.uploadedAt = uploadedAt;
    }

}