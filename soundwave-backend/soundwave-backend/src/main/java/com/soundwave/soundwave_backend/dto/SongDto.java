package com.soundwave.soundwave_backend.dto;

import com.soundwave.soundwave_backend.model.Song;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

public class SongDto {

    @Data
    @Builder
    public static class Response {
        private Long id;
        private String title;
        private String artist;
        private String album;
        private Integer duration;
        private String durationFormatted;
        private String streamUrl;
        private String thumbnailUrl;
        private Long playCount;
        private LocalDateTime createdAt;
        private String youtubeId;
        private String source;

        public static Response from(Song song, String baseUrl) {
            return Response.builder()
                    .id(song.getId())
                    .title(song.getTitle())
                    .artist(song.getArtist())
                    .album(song.getAlbum())
                    .duration(song.getDuration())
                    .durationFormatted(formatDuration(song.getDuration()))
                    .streamUrl(baseUrl + "/api/stream/" + song.getId())
                    .thumbnailUrl(song.getThumbnailUrl())
                    .playCount(song.getPlayCount())
                    .createdAt(song.getCreated())
                    .youtubeId(song.getYoutubeId())
                    .source(song.getSource() != null ? song.getSource().name() : null)
                    .build();
        }

        private static String formatDuration(Integer seconds) {
            if (seconds == null) return "0:00";
            int m = seconds / 60;
            int s = seconds % 60;
            return m + ":" + String.format("%02d", s);
        }
    }
}
