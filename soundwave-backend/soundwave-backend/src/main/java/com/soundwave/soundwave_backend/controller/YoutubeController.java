package com.soundwave.soundwave_backend.controller;

import com.soundwave.soundwave_backend.dto.YoutubeImportRequest;
import com.soundwave.soundwave_backend.model.youtubeSearchResult;
import com.soundwave.soundwave_backend.service.YoutubeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST Controller điều phối các tương tác tích hợp dịch vụ YouTube (Tìm kiếm, Nhập nhạc, Nhạc ngẫu nhiên).
 */
@RestController
@RequestMapping("/api/youtube")
@RequiredArgsConstructor
public class YoutubeController {

    private final YoutubeService youtubeService;

    /**
     * Endpoint tìm kiếm video ca nhạc trực tiếp từ YouTube.
     * Tự động kiểm tra bộ đệm Cache DB trước khi gọi API Google bên ngoài để tiết kiệm quota.
     * 
     * @param q Từ khóa tìm kiếm (ví dụ: "Sơn Tùng M-TP")
     * @param limit Số lượng kết quả giới hạn muốn lấy (mặc định là 100, tối đa là 200)
     * @return Bản đồ chứa thông số tìm kiếm và mảng danh sách kết quả phù hợp
     */
    @GetMapping("/search")
    public Map<String, Object> search(
            @RequestParam String q,
            @RequestParam(defaultValue = "100") int limit) {

        // Giới hạn số lượng tìm kiếm từ client tối đa là 200 bản ghi để đảm bảo tốc độ phản hồi mượt mà
        List<youtubeSearchResult> results = youtubeService.search(q, Math.min(limit, 200));
        return Map.of(
                "query",   q,
                "total",   results.size(),
                "results", results
        );
    }

    /**
     * Endpoint nhập (Import) thông tin video YouTube vào cơ sở dữ liệu bài hát của hệ thống.
     * Cần thiết để bài hát từ YouTube có thể được thêm vào Playlist hoặc thả tim Yêu thích.
     * 
     * @param req Đối tượng chứa thông tin video YouTube (videoId, title, channelName, thumbnail, duration)
     * @return ID của bài hát (Song ID) mới được tạo hoặc đã tồn tại trong Database cục bộ
     */
    @PostMapping("/import")
    public Long importSong(@RequestBody YoutubeImportRequest req) {
        return youtubeService.importSong(req);
    }

    /**
     * Endpoint lấy ngẫu nhiên 1 bài hát đã từng được lưu trữ trong danh sách cache tìm kiếm.
     * Thường dùng để làm tính năng "Phát bài ngẫu nhiên" đầy thú vị ở màn hình trang chủ.
     * 
     * @return Phản hồi chứa đối tượng bài hát hoặc mã lỗi 404 nếu bộ đệm cache trống rỗng
     */
    @GetMapping("/random")
    public ResponseEntity<youtubeSearchResult> getRandom() {
        youtubeSearchResult result = youtubeService.getRandomCachedSong();
        if (result == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(result);
    }
}
