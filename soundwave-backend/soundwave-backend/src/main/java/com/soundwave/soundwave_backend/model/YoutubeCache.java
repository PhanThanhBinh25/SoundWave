package com.soundwave.soundwave_backend.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "youtube_search_cache", indexes = {
    @Index(name = "idx_keyword", columnList = "keyword")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class YoutubeCache {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String keyword;

    @Column(name = "video_id", nullable = false)
    private String videoId;

    private String title;
    
    @Column(name = "channel_name")
    private String channelName;
    
    private String thumbnail;
    private String duration;
    
    @Column(name = "published_at")
    private String publishedAt;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
