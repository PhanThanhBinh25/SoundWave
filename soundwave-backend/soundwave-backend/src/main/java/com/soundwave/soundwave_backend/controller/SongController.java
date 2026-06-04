package com.soundwave.soundwave_backend.controller;

import com.soundwave.soundwave_backend.dto.SongDto;
import com.soundwave.soundwave_backend.service.SongService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST Controller quản lý kho bài hát hệ thống (Songs).
 * Hỗ trợ các chức năng hiển thị danh sách bài hát mới, bài hát thịnh hành, và tìm kiếm bài hát cục bộ.
 */
@RestController
@RequestMapping("/api/songs")
@RequiredArgsConstructor
public class SongController {

    private final SongService songService;

    /**
     * Endpoint lấy danh sách bài hát mới nhất trong kho dữ liệu dưới dạng Phân trang (Pagination).
     * 
     * @param page Số thứ tự trang muốn lấy (mặc định là trang 0)
     * @param size Số lượng bản ghi bài hát trên mỗi trang (mặc định là 20)
     * @param req HttpServletRequest để trích xuất địa chỉ IP/Domain dựng ảnh Thumbnail tương ứng
     * @return Đối tượng Page chứa mảng kết quả bài hát đã chuyển đổi sang DTO và thông số phân trang
     */
    @GetMapping
    public Page<SongDto.Response> getAll(
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest req) {
        return songService.getAll(page, size, req);
    }

    /**
     * Endpoint lấy danh sách Top 20 bài hát thịnh hành nhất hệ thống (Sắp xếp theo số lượt nghe playCount cao nhất).
     * 
     * @param req HttpServletRequest để xây dựng link ảnh đầy đủ
     * @return Danh sách bài hát thịnh hành dạng DTO
     */
    @GetMapping("/top")
    public List<SongDto.Response> getTop(HttpServletRequest req) {
        return songService.getTop(req);
    }

    /**
     * Endpoint tìm kiếm bài hát cục bộ trong cơ sở dữ liệu dựa trên tiêu đề hoặc nghệ sĩ biểu diễn.
     * 
     * @param q Từ khóa cần tìm (ví dụ: "Chúng ta của tương lai")
     * @param req HttpServletRequest để xử lý link hình ảnh
     * @return Danh sách bài hát khớp từ khóa
     */
    @GetMapping("/search")
    public List<SongDto.Response> search(
            @RequestParam String q,
            HttpServletRequest req) {
        return songService.search(q, req);
    }

    /**
     * Endpoint xóa bỏ bài hát ra khỏi kho nhạc (áp dụng xóa mềm Soft Delete).
     * 
     * @param id ID bài hát cần xóa
     * @return Phản hồi thông báo xóa bài hát thành công
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long id) {
        songService.delete(id);
        return ResponseEntity.ok(Map.of("message", "Đã xóa bài hát id=" + id));
    }
}
