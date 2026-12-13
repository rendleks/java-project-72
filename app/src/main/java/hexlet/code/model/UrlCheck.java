package hexlet.code.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class UrlCheck {
    private Long id;
    private int statusCode;
    private String title;
    private String h1;
    private String description;
    private Long urlId;
    private LocalDateTime createdAt;

    public UrlCheck(
            int statusCode,
            String title,
            String h1,
            String description
    ) {
        this.statusCode = statusCode;
        this.title = title.length() <= 200 ? title : "...";
        this.h1 = h1.length() <= 200 ? h1 : "...";
        this.description = description.length() <= 200 ? description : "...";
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getId() {
        return id;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public void setUrlId(Long urlId) {
        this.urlId = urlId;
    }

    public Long getUrlId() {
        return  urlId;
    }


    public String getTitle() {
        return title;
    }

    public String getH1() {
        return h1;
    }

    public String getDescription() {
        return description;
    }

    public String getCreatedAt() {
        return createdAt.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
