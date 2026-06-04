package com.soundwave.soundwave_backend.controller;

import com.soundwave.soundwave_backend.model.Playlist;
import com.soundwave.soundwave_backend.service.PlaylistService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

/**
 * REST Controller quản lý toàn bộ các tính năng tương tác với danh sách phát cá nhân (Playlists).
 */
@RestController
@RequestMapping("/api/playlists")
@RequiredArgsConstructor
public class PlaylistController {

    private final PlaylistService playlistService;

    /**
     * Endpoint lấy danh sách tất cả các playlists thuộc sở hữu của người dùng hiện tại.
     * Sắp xếp theo thứ tự thời gian tạo mới nhất lên đầu.
     * 
     * @return Danh sách các đối tượng danh sách phát (Playlist)
     */
    @GetMapping
    public List<Playlist> getMyPlaylists() {
        return playlistService.getMyPlaylists();
    }

    /**
     * Endpoint tạo mới một danh sách phát trống.
     * 
     * @param body Bản đồ chứa tên 'name' và mô tả 'description' của playlist
     * @return Đối tượng Playlist vừa được tạo mới lưu trong DB
     */
    @PostMapping
    public Playlist create(@RequestBody Map<String, String> body) {
        return playlistService.create(
                body.get("name"),
                body.get("description")
        );
    }

    /**
     * Endpoint thêm một bài hát vào danh sách phát chỉ định.
     * 
     * @param playlistId ID của danh sách phát
     * @param songId ID của bài hát muốn thêm vào
     * @return Đối tượng Playlist sau khi đã được cập nhật thêm bài hát
     */
    @PostMapping("/{playlistId}/songs/{songId}")
    public Playlist addSong(@PathVariable Long playlistId,
                            @PathVariable Long songId) {
        return playlistService.addSong(playlistId, songId);
    }

    /**
     * Endpoint xóa bỏ một bài hát ra khỏi danh sách phát chỉ định.
     * 
     * @param playlistId ID của danh sách phát
     * @param songId ID của bài hát muốn loại bỏ
     * @return Đối tượng Playlist sau khi đã được cập nhật loại bỏ bài hát
     */
    @DeleteMapping("/{playlistId}/songs/{songId}")
    public Playlist removeSong(@PathVariable Long playlistId,
                               @PathVariable Long songId) {
        return playlistService.removeSong(playlistId, songId);
    }

    /**
     * Endpoint xóa bỏ hoàn toàn một danh sách phát.
     * 
     * @param id ID của danh sách phát muốn xóa
     * @return Bản đồ chứa thông báo xóa thành công
     */
    @DeleteMapping("/{id}")
    public Map<String, String> delete(@PathVariable Long id) {
        playlistService.delete(id);
        return Map.of("message", "Đã xóa playlist!");
    }
}
