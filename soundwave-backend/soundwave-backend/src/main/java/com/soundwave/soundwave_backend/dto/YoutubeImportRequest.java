package com.soundwave.soundwave_backend.dto;

import lombok.Data;

@Data
public class YoutubeImportRequest {
    private String videoId;
    private String title;
    private String channelName;
    private String thumbnail;
    private String duration; // Có thể null
}
