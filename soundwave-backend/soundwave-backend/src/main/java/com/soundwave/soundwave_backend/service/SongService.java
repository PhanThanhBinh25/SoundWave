package com.soundwave.soundwave_backend.service;

import com.soundwave.soundwave_backend.dto.SongDto;
import com.soundwave.soundwave_backend.model.Song;
import com.soundwave.soundwave_backend.repository.SongRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service xử lý các logic nghiệp vụ liên quan đến quản lý và tìm kiếm bài hát (Songs).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SongService {

    private final SongRepository songRepository;

    /**
     * Lấy danh sách toàn bộ các bài hát chưa bị ẩn/xóa trong DB dưới dạng phân trang.
     * Sắp xếp theo ngày đăng mới nhất lên đầu.
     * 
     * @param page Số trang hiện tại
     * @param size Số phần tử trên một trang
     * @param req HttpServletRequest để xây dựng link ảnh tĩnh đầy đủ
     * @return Danh sách bài hát phân trang đã ánh xạ qua DTO
     */
    public Page<SongDto.Response> getAll(int page, int size, HttpServletRequest req) {
        String baseUrl = getBaseUrl(req);
        return songRepository
                .findByDeletedFalseOrderByCreatedDesc(PageRequest.of(page, size))
                .map(s -> SongDto.Response.from(s, baseUrl)); // Chuyển đổi Entity Song sang DTO Response
    }

    /**
     * Lấy danh sách Top 20 bài hát có lượt nghe lớn nhất trong kho nhạc.
     * 
     * @param req HttpServletRequest để sinh link ảnh đầy đủ
     * @return Mảng danh sách bài hát hot nhất
     */
    public List<SongDto.Response> getTop(HttpServletRequest req) {
        String baseUrl = getBaseUrl(req);
        return songRepository.findTop20ByDeletedFalseOrderByPlayCountDesc()
                .stream()
                .map(s -> SongDto.Response.from(s, baseUrl))
                .toList();
    }

    /**
     * Tìm kiếm bài hát cục bộ trong DB theo tiêu đề hoặc nghệ sĩ (không phân biệt hoa thường).
     * 
     * @param q Từ khóa tìm kiếm
     * @param req HttpServletRequest để dựng ảnh đại diện
     * @return Danh sách bài hát khớp từ khóa
     */
    public List<SongDto.Response> search(String q, HttpServletRequest req) {
        String baseUrl = getBaseUrl(req);
        return songRepository.search(q)
                .stream()
                .map(s -> SongDto.Response.from(s, baseUrl))
                .toList();
    }

    /**
     * Cộng dồn số lượt phát (Play count) của bài hát thêm 1 đơn vị khi có người click nghe.
     * 
     * @param id ID của bài hát
     */
    @Transactional
    public void incrementPlay(Long id) {
        songRepository.incrementPlayCount(id);
    }

    /**
     * Thực hiện ẩn/xóa mềm bài hát ra khỏi hệ thống.
     * 
     * @param id ID bài hát muốn xóa
     */
    @Transactional
    public void delete(Long id) {
        getById(id); // Xác thực bài hát có tồn tại không
        songRepository.softDelete(id); // Cập nhật deleted=true
    }

    /**
     * Tìm kiếm bài hát theo ID. Đảm bảo bài hát đó chưa bị xóa mềm trong DB.
     * 
     * @param id ID của bài hát cần tìm
     * @return Bài hát Entity tìm được
     */
    public Song getById(Long id) {
        return songRepository.findById(id)
                .filter(s -> !Boolean.TRUE.equals(s.getDeleted())) // Lọc bỏ nếu bài hát đã bị xóa mềm (deleted = true)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy bài hát id=" + id));
    }

    /**
     * Hàm hỗ trợ lấy địa chỉ gốc (Base URL) của server (ví dụ: "http://localhost:8081")
     * Dùng để ghép link đầy đủ cho các file ảnh tĩnh lưu trên server.
     * 
     * @param req HttpServletRequest gốc từ client gửi lên
     * @returns Chuỗi Base URL
     */
    private String getBaseUrl(HttpServletRequest req) {
        return req.getScheme() + "://" + req.getServerName() + ":" + req.getServerPort();
    }
}
