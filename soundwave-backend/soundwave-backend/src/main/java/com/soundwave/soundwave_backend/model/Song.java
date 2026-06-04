package com.soundwave.soundwave_backend.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@Entity
@Table(name = "songs")
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Song {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String artist;

    private String album;
    private String genre;
    private Integer duration;
    private String filePath;
    private String youtubeId;
    private String thumbnailUrl;

    @Column(columnDefinition = "bigint default 0")
    private long playCount = 0L;

    @Column(columnDefinition = "boolean default false")
    private Boolean deleted = false;

    @Enumerated(EnumType.STRING)
    private SongSource source;

    private LocalDateTime created;

    @PrePersist
    public void prePersist() {
        this.created = LocalDateTime.now();
    }

    public enum SongSource {
        YOUTUBE
    }
}
