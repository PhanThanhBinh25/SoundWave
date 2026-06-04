package com.soundwave.soundwave_backend.service;

import com.soundwave.soundwave_backend.config.AuthHelper;
import com.soundwave.soundwave_backend.model.Song;
import com.soundwave.soundwave_backend.model.User;
import com.soundwave.soundwave_backend.model.Favorite;
import com.soundwave.soundwave_backend.repository.FavoriteRepository;
import com.soundwave.soundwave_backend.repository.SongRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * Service xử lý các logic nghiệp vụ liên quan đến quản lý Danh sách bài hát yêu thích (Favorites).
 */
@Service
@RequiredArgsConstructor
public class FavoriteService {

    private final FavoriteRepository favoriteRepository;
    private final SongRepository songRepository;
    private final AuthHelper authHelper;

    /**
     * Truy xuất toàn bộ các bài hát đã được người dùng hiện tại yêu thích.
     * 
     * @return Danh sách bài hát (Song) yêu thích
     */
    public List<Song> getMyFavorites() {
        User user = authHelper.getCurrentUser(); // Lấy User đang đăng nhập dựa trên JWT token
        return favoriteRepository.findSongsByUserId(user.getId());
    }

    /**
     * Thêm một bài hát mới vào danh sách yêu thích.
     * Kiểm tra tránh việc thả tim trùng lặp một bài hát nhiều lần.
     * 
     * @param songId ID của bài hát muốn thêm
     * @return Thông báo kết quả thêm thành công
     */
    public String add(Long songId) {
        User user = authHelper.getCurrentUser();

        // 1. Kiểm tra xem bài hát này đã tồn tại trong mục yêu thích của người dùng này chưa
        if (favoriteRepository.existsByUserIdAndSongId(user.getId(), songId))
            throw new RuntimeException("Bài hát đã có trong yêu thích!");

        // 2. Tìm bài hát trong database, báo lỗi nếu bài hát không tồn tại
        Song song = songRepository.findById(songId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy bài hát!"));

        // 3. Xây dựng bản ghi Favorite mới và lưu trữ vào database
        favoriteRepository.save(
                Favorite.builder().user(user).song(song).build()
        );
        return "Đã thêm vào yêu thích!";
    }

    /**
     * Xóa bài hát khỏi danh sách yêu thích.
     * 
     * @param songId ID của bài hát muốn bỏ thích
     * @return Thông báo kết quả bỏ thích thành công
     */
    public String remove(Long songId) {
        User user = authHelper.getCurrentUser();
        
        // 1. Tìm bản ghi Favorite liên kết giữa người dùng này và bài hát tương ứng
        Favorite fav = favoriteRepository.findByUserIdAndSongId(user.getId(), songId)
                .orElseThrow(() -> new RuntimeException("Bài hát không có trong yêu thích!"));
        
        // 2. Thực hiện xóa bản ghi Favorite khỏi Database
        favoriteRepository.delete(fav);
        return "Đã bỏ yêu thích!";
    }

    /**
     * Kiểm tra trạng thái bài hát đã được người dùng thả tim hay chưa.
     * 
     * @param songId ID của bài hát cần kiểm tra
     * @return true nếu đã yêu thích, ngược lại false
     */
    public boolean isFavorite(Long songId) {
        User user = authHelper.getCurrentUser();
        return favoriteRepository.existsByUserIdAndSongId(user.getId(), songId);
    }
}
