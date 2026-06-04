package com.soundwave.soundwave_backend.controller;

import com.soundwave.soundwave_backend.model.Song;
import com.soundwave.soundwave_backend.service.SongService;
import com.soundwave.soundwave_backend.service.StreamService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import java.io.IOException;

/**
 * REST Controller chịu trách nhiệm phân phát luồng dữ liệu âm thanh (Audio Streaming) cho các file nhạc Local.
 */
@Slf4j
@RestController
@RequestMapping("/api/stream")
@RequiredArgsConstructor
public class StreamController {

    private final SongService songService;
    private final StreamService streamService;

    /**
     * Endpoint tải luồng phát nhạc của một bài hát cục bộ.
     * Tự động cộng dồn 1 lượt nghe cho bài hát khi có yêu cầu phát.
     * Hỗ trợ giao thức HTTP Range Requests giúp trình duyệt tua nhạc tùy ý.
     * 
     * @param id ID của bài hát cần stream
     * @param req Đối tượng HttpServletRequest chứa Range Header (phạm vi byte yêu cầu)
     * @param res Đối tượng HttpServletResponse để ghi luồng dữ liệu nhị phân trả về
     * @throws IOException Ngoại lệ xảy ra trong quá trình đọc/ghi file
     */
    @GetMapping("/{id}")
    public void stream(@PathVariable Long id,
                       HttpServletRequest req,
                       HttpServletResponse res) throws IOException {

        log.info("Yêu cầu Stream nhạc: id={}, Range Header={}", id, req.getHeader("Range"));
        
        // 1. Tự động tăng số lượt phát (Play count) của bài hát thêm 1 đơn vị
        songService.incrementPlay(id);
        
        // 2. Lấy thông tin bài hát từ Database (để lấy đường dẫn tệp tin vật lý filePath)
        Song song = songService.getById(id);
        
        // 3. Chuyển tiếp luồng xử lý phân cắt file và đẩy dữ liệu về cho Client
        streamService.stream(song, req, res);
    }
}
