package com.soundwave.soundwave_backend.service;

import com.soundwave.soundwave_backend.dto.YoutubeImportRequest;
import com.soundwave.soundwave_backend.model.Song;
import com.soundwave.soundwave_backend.model.youtubeSearchResult;
import com.soundwave.soundwave_backend.model.YoutubeCache;
import com.soundwave.soundwave_backend.repository.SongRepository;
import com.soundwave.soundwave_backend.repository.YoutubeCacheRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service trung tâm đảm nhiệm toàn bộ nghiệp vụ tương tác với Google YouTube Data API v3.
 * Tích hợp cơ chế bộ đệm cơ sở dữ liệu (Database Cache Layer) thông minh giúp giảm số lượt gọi API ngoài và tối ưu hóa thời gian phản hồi.
 */
@Slf4j
@Service
public class YoutubeService {

    @Autowired
    private YoutubeCacheRepository cacheRepository;

    @Autowired
    private SongRepository songRepository;

    // Khóa API YouTube (lấy từ cấu hình application.yaml)
    @Value("${youtube.api-key}")
    private String apiKey;

    // Đường dẫn gốc của YouTube API (lấy từ cấu hình application.yaml)
    @Value("${youtube.api-url}")
    private String apiUrl;

    // Sử dụng WebClient của Spring WebFlux để gửi các HTTP Request bất đồng bộ hiệu năng cao
    private final WebClient webClient = WebClient.create();

    /**
     * Xóa toàn bộ cache YouTube cũ khi ứng dụng khởi động.
     * Đảm bảo bộ lọc bản quyền (embeddable + syndicated) được áp dụng ngay lập tức cho tất cả từ khóa.
     */
    @jakarta.annotation.PostConstruct
    public void clearOldCacheOnStartup() {
        long count = cacheRepository.count();
        if (count > 0) {
            cacheRepository.deleteAll();
            log.info("🧹 Đã xóa {} bản ghi cache YouTube cũ khi khởi động để áp dụng bộ lọc bản quyền mới.", count);
        }
    }

    /**
     * Logic Tìm kiếm video âm nhạc trên YouTube.
     * Quy trình chạy: Kiểm tra cache DB -> Nếu hợp lệ dùng luôn -> Nếu hết hạn hoặc chưa có, gọi API ngoài -> Lọc quyền nhúng -> Chuẩn hóa duration -> Lưu cache -> Trả về kết quả.
     * 
     * @param query Từ khóa tìm kiếm từ người dùng
     * @param limit Giới hạn kết quả trả về
     * @return Danh sách bài hát YouTube phù hợp đã qua xử lý lọc bản quyền
     */
    @Transactional
    @SuppressWarnings("unchecked")
    public List<youtubeSearchResult> search(String query, int limit) {
        log.info("Bắt đầu tìm kiếm YouTube: {}", query);
        String normalizedQuery = query.trim().toLowerCase();

        // ── BƯỚC 0: KIỂM TRA BỘ ĐỆM CACHE TRONG DATABASE ──
        List<YoutubeCache> cachedData = cacheRepository.findByKeyword(normalizedQuery);
        if (!cachedData.isEmpty()) {
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime cacheTime = cachedData.get(0).getCreatedAt();
            
            // Nếu cache được tạo trong vòng 24 giờ qua -> Tận dụng lại luôn để tiết kiệm lượt gọi API Google
            if (cacheTime != null && cacheTime.plusDays(1).isAfter(now)) {
                log.info("HIT CACHE DB cho từ khóa: {}", normalizedQuery);
                return cachedData.stream()
                        .map(c -> youtubeSearchResult.builder()
                                .videoId(c.getVideoId())
                                .title(c.getTitle())
                                .channelName(c.getChannelName())
                                .thumbnail(c.getThumbnail())
                                .duration(c.getDuration())
                                .publishedAt(c.getPublishedAt())
                                .build())
                        .limit(limit) // Chỉ lấy đúng số lượng limit được yêu cầu
                        .collect(Collectors.toList());
            }
            // Nếu đã quá 24h -> Cache đã lỗi thời (Expired) -> Xóa toàn bộ cache cũ của từ khóa này
            log.info("CACHE EXPIRED cho từ khóa: {}, đang tiến hành xóa và làm mới...", normalizedQuery);
            cacheRepository.deleteByKeyword(normalizedQuery);
        }

        // ── BƯỚC 1: GỌI YOUTUBE SEARCH API ĐỂ LẤY DANH SÁCH VIDEO PHÙ HỢP ──
        Map response = webClient.get()
                .uri(apiUrl + "/search", uri -> uri
                        .queryParam("part",           "snippet")
                        .queryParam("q",              query)
                        .queryParam("type",           "video")
                        .queryParam("videoCategoryId","10")    // music category (Giới hạn chỉ lấy video danh mục Âm nhạc)
                        .queryParam("videoEmbeddable","true")  // Bắt buộc video phải cho phép nhúng (embed)
                        .queryParam("videoSyndicated","true")  // Bắt buộc video cho phép phát ngoài youtube.com
                        .queryParam("maxResults",     limit)
                        .queryParam("key",            apiKey)
                        .build()
                )
                .retrieve()
                .bodyToMono(Map.class)
                .block(); // Đợi phản hồi đồng bộ

        List<youtubeSearchResult> results = new ArrayList<>();
        if (response == null) return results;

        List<Map> items = (List<Map>) response.get("items");
        if (items == null || items.isEmpty()) return results;

        // Mảng gom videoId lại phục vụ việc gọi API chi tiết ở bước sau
        List<String> videoIds = new ArrayList<>();

        for (Map item : items) {
            try {
                Map    id       = (Map)    item.get("id");
                Map    snippet  = (Map)    item.get("snippet");
                Map    thumbs   = (Map)    snippet.get("thumbnails");
                Map    medium   = (Map)    thumbs.get("medium");

                String videoId = (String) id.get("videoId");
                videoIds.add(videoId);

                // Tạo đối tượng tạm thời, thời lượng sẽ cập nhật đầy đủ ở bước sau
                results.add(youtubeSearchResult.builder()
                        .videoId(videoId)
                        .title((String) snippet.get("title"))
                        .channelName((String) snippet.get("channelTitle"))
                        .thumbnail((String) medium.get("url"))
                        .publishedAt((String) snippet.get("publishedAt"))
                        .duration(null) // Sẽ bổ sung sau
                        .build());
            } catch (Exception e) {
                log.warn("Bỏ qua phần tử bị lỗi trong danh sách trả về: {}", e.getMessage());
            }
        }

        // ── BƯỚC 2: GỌI YOUTUBE VIDEOS API ĐỂ LẤY THỜI LƯỢNG & KIỂM TRA QUYỀN NHÚNG ──
        if (!videoIds.isEmpty()) {
            try {
                String ids = String.join(",", videoIds);
                Map videoResponse = webClient.get()
                        .uri(apiUrl + "/videos", uri -> uri
                                .queryParam("part", "contentDetails,status")
                                .queryParam("id",   ids)
                                .queryParam("key",  apiKey)
                                .build()
                        )
                        .retrieve()
                        .bodyToMono(Map.class)
                        .block();

                if (videoResponse != null) {
                    List<Map> videoItems = (List<Map>) videoResponse.get("items");
                    if (videoItems != null) {
                        Map<String, String> durationMap = new HashMap<>();
                        Set<String> notEmbeddableIds = new HashSet<>();
                        
                        for (Map videoItem : videoItems) {
                            String vid = (String) videoItem.get("id");
                            
                            // 1. Phân tách thời lượng định dạng ISO 8601 (ví dụ: PT4M13S)
                            Map contentDetails = (Map) videoItem.get("contentDetails");
                            if (contentDetails != null) {
                                String isoDuration = (String) contentDetails.get("duration");
                                durationMap.put(vid, formatDuration(isoDuration)); // Dịch thành chuỗi dạng "4:13"
                            }
                            
                            // 2. Kiểm tra trạng thái cấp phép nhúng (embeddable status) của video
                            Map status = (Map) videoItem.get("status");
                            if (status != null) {
                                Boolean embeddable = (Boolean) status.get("embeddable");
                                // Nếu bị cấm nhúng (embeddable=false) -> Đưa vào danh sách đen để lọc bỏ
                                if (Boolean.FALSE.equals(embeddable)) {
                                    notEmbeddableIds.add(vid);
                                }
                            }
                        }

                        // Thực hiện lọc: Chỉ giữ lại các video hỗ trợ nhúng và cập nhật lại thời lượng cho chúng
                        Iterator<youtubeSearchResult> it = results.iterator();
                        while (it.hasNext()) {
                            youtubeSearchResult r = it.next();
                            if (notEmbeddableIds.contains(r.getVideoId())) {
                                log.info("Loại bỏ video do chủ sở hữu chặn quyền phát nhúng trên web ngoài (embeddable=false): {}", r.getVideoId());
                                it.remove();
                                continue;
                            }
                            
                            String dur = durationMap.get(r.getVideoId());
                            if (dur != null) {
                                r.setDuration(dur);
                            }
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("Không thể lấy chi tiết duration/status của danh sách video: {}", e.getMessage());
            }
        }

        // ── BƯỚC 3: LƯU TOÀN BỘ KẾT QUẢ MỚI VÀO DATABASE CACHE ──
        if (!results.isEmpty()) {
            List<YoutubeCache> newCacheList = results.stream()
                    .map(r -> YoutubeCache.builder()
                            .keyword(normalizedQuery)
                            .videoId(r.getVideoId())
                            .title(r.getTitle())
                            .channelName(r.getChannelName())
                            .thumbnail(r.getThumbnail())
                            .duration(r.getDuration())
                            .publishedAt(r.getPublishedAt())
                            .build())
                    .collect(Collectors.toList());
            cacheRepository.saveAll(newCacheList); // Lưu nhanh hàng loạt
            log.info("Lưu thành công {} kết quả cache cho từ khóa: {}", newCacheList.size(), normalizedQuery);
        }

        log.info("Trả về tổng cộng {} kết quả tìm kiếm", results.size());
        return results;
    }

    /**
     * Dịch đổi chuỗi thời lượng chuẩn ISO 8601 (Ví dụ: PT1H2M3S, PT4M13S) sang dạng phút:giây đọc được.
     * 
     * @param isoDuration Chuỗi dạng ISO 8601
     * @returns Chuỗi định dạng dễ đọc (ví dụ: '4:13' hoặc '1:02:03')
     */
    private String formatDuration(String isoDuration) {
        if (isoDuration == null) return "0:00";
        try {
            java.time.Duration d = java.time.Duration.parse(isoDuration);
            long hours   = d.toHours();
            long minutes = d.toMinutesPart();
            long seconds = d.toSecondsPart();
            if (hours > 0) {
                return String.format("%d:%02d:%02d", hours, minutes, seconds);
            }
            return String.format("%d:%02d", minutes, seconds);
        } catch (Exception e) {
            return "0:00";
        }
    }

    /**
     * Thực hiện logic nhập (Import) bài hát từ YouTube vào thư viện cục bộ của ứng dụng.
     * Hỗ trợ lưu trữ thông tin lâu dài giúp người dùng có thể thả tim bài hát YouTube hoặc thêm vào danh sách Playlist.
     * 
     * @param req Thông tin chi tiết của video YouTube gửi từ Client
     * @returns ID của bài hát vừa được import trong cơ sở dữ liệu cục bộ
     */
    @Transactional
    public Long importSong(YoutubeImportRequest req) {
        // 1. Kiểm tra xem video này đã từng được lưu/import trước đó chưa để tránh nhân bản trùng lặp dữ liệu
        Optional<Song> existing = songRepository.findByYoutubeIdAndDeletedFalse(req.getVideoId());
        if (existing.isPresent()) {
            return existing.get().getId(); // Có rồi -> Trả về ID luôn
        }

        // 2. Chuyển đổi định dạng chuỗi thời lượng "4:13" hoặc "1:02:03" sang tổng số giây để lưu trữ chuẩn trong DB
        int durationSeconds = 0;
        if (req.getDuration() != null && !req.getDuration().isEmpty()) {
            try {
                String[] parts = req.getDuration().split(":");
                if (parts.length == 2) {
                    durationSeconds = Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
                } else if (parts.length == 3) {
                    durationSeconds = Integer.parseInt(parts[0]) * 3600 + Integer.parseInt(parts[1]) * 60 + Integer.parseInt(parts[2]);
                }
            } catch (Exception e) {
                log.warn("Lỗi chuyển đổi thời lượng bài hát:", e);
            }
        }

        // 3. Tiến hành khởi tạo thực thể Song mới với nguồn là YOUTUBE
        Song song = Song.builder()
                .title(req.getTitle())
                .artist(req.getChannelName() != null ? req.getChannelName() : "Youtube")
                .youtubeId(req.getVideoId())
                .thumbnailUrl(req.getThumbnail())
                .duration(durationSeconds)
                .source(Song.SongSource.YOUTUBE)
                .deleted(false)
                .playCount(0L)
                .build();
        
        return songRepository.save(song).getId();
    }

    /**
     * Lấy ngẫu nhiên một bài hát từ trong bảng Cache tìm kiếm đã lưu để phục vụ tính năng phát nhạc ngẫu nhiên.
     * 
     * @returns Đối tượng kết quả tìm kiếm ngẫu nhiên hoặc null nếu cache rỗng
     */
    public youtubeSearchResult getRandomCachedSong() {
        return cacheRepository.findRandomCache()
                .map(c -> youtubeSearchResult.builder()
                        .videoId(c.getVideoId())
                        .title(c.getTitle())
                        .channelName(c.getChannelName())
                        .thumbnail(c.getThumbnail())
                        .duration(c.getDuration())
                        .publishedAt(c.getPublishedAt())
                        .build())
                .orElse(null);
    }
}
