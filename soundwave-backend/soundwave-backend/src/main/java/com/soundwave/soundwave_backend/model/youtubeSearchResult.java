package com.soundwave.soundwave_backend.model;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;


@Builder
@Getter
@Setter
public class youtubeSearchResult {
    private String videoId;
    private String title;
    private String channelName;
    private String thumbnail;
    private String duration;
    private String publishedAt;
}
