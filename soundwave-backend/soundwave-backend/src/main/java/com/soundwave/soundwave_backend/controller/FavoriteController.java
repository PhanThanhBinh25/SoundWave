package com.soundwave.soundwave_backend.controller;

import com.soundwave.soundwave_backend.model.Song;
import com.soundwave.soundwave_backend.service.FavoriteService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

/**
 * REST Controller quản lý các tính năng liên quan đến bài hát yêu thích (Favorites) của người dùng.
 */
@RestController
@RequestMapping("/api/favorites")
@RequiredArgsConstructor
public class FavoriteController {

    private final FavoriteService favoriteService;

    /**
     * Endpoint lấy danh sách toàn bộ các bài hát đã được người dùng hiện tại thả tim yêu thích.
     * 
     * @return Danh sách các đối tượng bài hát yêu thích
     */
    @GetMapping
    public List<Song> getMyFavorites() {
        return favoriteService.getMyFavorites();
    }

    /**
     * Endpoint thêm một bài hát vào danh sách yêu thích của người dùng hiện tại.
     * 
     * @param songId ID của bài hát muốn thêm
     * @return Thông báo thêm vào yêu thích thành công
     */
    @PostMapping("/{songId}")
    public String add(@PathVariable Long songId) {
        return favoriteService.add(songId);
    }

    /**
     * Endpoint xóa một bài hát ra khỏi danh sách yêu thích của người dùng hiện tại.
     * 
     * @param songId ID của bài hát muốn xóa
     * @return Thông báo xóa khỏi yêu thích thành công
     */
    @DeleteMapping("/{songId}")
    public String remove(@PathVariable Long songId) {
        return favoriteService.remove(songId);
    }

    /**
     * Endpoint kiểm tra nhanh xem một bài hát cụ thể đã được người dùng thả tim hay chưa.
     * Thường dùng để hiển thị đúng màu nút tim (đỏ/trắng) trên giao diện player khi chuyển bài.
     * 
     * @param songId ID của bài hát cần kiểm tra
     * @return Bản đồ chứa thuộc tính 'isFavorite' (true/false)
     */
    @GetMapping("/{songId}/check")
    public Map<String, Boolean> check(@PathVariable Long songId) {
        return Map.of("isFavorite", favoriteService.isFavorite(songId));
    }
}