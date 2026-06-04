package com.soundwave.soundwave_backend.service;

import com.soundwave.soundwave_backend.model.Song;
import com.soundwave.soundwave_backend.model.User;
import com.soundwave.soundwave_backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * Service xử lý các logic nghiệp vụ đặc quyền dành cho quản trị viên (Admin).
 */
@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;
    private final SongRepository songRepository;
    private final FavoriteRepository favoriteRepository;
    private final PlaylistRepository playlistRepository;

    /**
     * Tính toán số liệu thống kê tổng số lượng tài khoản, bài hát, lượt thích và danh sách phát.
     * 
     * @return Bản đồ chứa các chỉ số thống kê
     */
    public Map<String, Object> getStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalUsers", userRepository.count());
        stats.put("totalSongs", songRepository.count());
        stats.put("totalFavorites", favoriteRepository.count());
        stats.put("totalPlaylists", playlistRepository.count());
        return stats;
    }

    /**
     * Truy xuất toàn bộ danh sách người dùng trong hệ thống để phục vụ giao diện quản lý.
     * 
     * @return Danh sách thông tin tài khoản người dùng
     */
    public List<Map<String, Object>> getAllUsers() {
        return userRepository.findAll().stream()
                .map(u -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", u.getId());
                    m.put("username", u.getUsername());
                    m.put("email", u.getEmail());
                    m.put("role", u.getRole());
                    m.put("createdAt", u.getCreateAt());
                    return m;
                })
                .toList();
    }

    /**
     * Logic xóa tài khoản người dùng.
     * Kiểm tra bảo mật (Không tự xóa hoặc xóa Admin khác), thực hiện xóa liên đới (Cascade Delete) các danh sách
     * bài hát yêu thích và playlist của họ để tránh lỗi xung đột khóa ngoại trong DB.
     * 
     * @param id ID người dùng cần xóa
     */
    @Transactional
    public void deleteUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy user id=" + id));
        
        // Ngăn chặn hành vi xóa tài khoản Admin khác từ giao diện quản trị
        if ("ADMIN".equals(user.getRole())) {
            throw new RuntimeException("Không thể xóa tài khoản Admin!");
        }
        
        // 1. Thực hiện xóa toàn bộ danh sách bài hát yêu thích của người dùng này trước
        favoriteRepository.deleteByUserId(id);
        
        // 2. Thực hiện xóa toàn bộ các playlist thuộc sở hữu của người dùng này
        playlistRepository.deleteByUserId(id);
        
        // 3. Xóa chính thức tài khoản người dùng khỏi bảng User
        userRepository.delete(user);
    }

    /**
     * Thay đổi phân quyền (Role) của người dùng giữa USER (Thường) và ADMIN (Quản trị).
     * 
     * @param id ID người dùng cần thay đổi quyền
     */
    @Transactional
    public void toggleRole(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy user id=" + id));
        // Đảo ngược quyền từ ADMIN sang USER và ngược lại
        String newRole = "ADMIN".equals(user.getRole()) ? "USER" : "ADMIN";
        user.setRole(newRole);
        userRepository.save(user); // Cập nhật lại vào DB
    }

    /**
     * Truy xuất toàn bộ danh sách bài hát trong hệ thống kèm thông số lượt nghe, nguồn phát.
     * 
     * @return Danh sách các bài hát trong DB
     */
    public List<Map<String, Object>> getAllSongs() {
        return songRepository.findAll().stream()
                .map(s -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", s.getId());
                    m.put("title", s.getTitle());
                    m.put("artist", s.getArtist());
                    m.put("source", s.getSource());
                    m.put("youtubeId", s.getYoutubeId());
                    m.put("playCount", s.getPlayCount());
                    m.put("deleted", s.getDeleted());
                    m.put("createdAt", s.getCreated());
                    return m;
                })
                .toList();
    }

    /**
     * Xóa bài hát khỏi hệ thống (Sử dụng Xóa mềm / Soft Delete).
     * Cập nhật trường 'deleted' thành true thay vì xóa bản ghi vật lý để tránh lỗi liên kết khóa ngoại
     * nếu bài hát đó đang nằm trong Playlist hoặc mục Yêu thích của người dùng khác.
     * 
     * @param id ID bài hát cần xóa mềm
     */
    @Transactional
    public void deleteSong(Long id) {
        songRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy bài hát id=" + id));
        songRepository.softDelete(id); // Đánh dấu deleted=true thông qua Repository
    }
}
