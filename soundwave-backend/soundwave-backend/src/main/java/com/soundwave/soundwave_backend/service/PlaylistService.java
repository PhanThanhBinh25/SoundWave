package com.soundwave.soundwave_backend.service;

import com.soundwave.soundwave_backend.config.AuthHelper;
import com.soundwave.soundwave_backend.model.Playlist;
import com.soundwave.soundwave_backend.model.Song;
import com.soundwave.soundwave_backend.model.User;
import com.soundwave.soundwave_backend.repository.PlaylistRepository;
import com.soundwave.soundwave_backend.repository.SongRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

/**
 * Service xử lý các logic nghiệp vụ liên quan đến quản lý Danh sách phát (Playlists).
 */
@Service
@RequiredArgsConstructor
public class PlaylistService {

    private final PlaylistRepository playlistRepository;
    private final SongRepository songRepository;
    private final AuthHelper authHelper;

    /**
     * Lấy toàn bộ danh sách phát của người dùng hiện tại, sắp xếp theo ngày tạo giảm dần.
     * 
     * @return Danh sách Playlist thuộc sở hữu của User
     */
    public List<Playlist> getMyPlaylists() {
        User user = authHelper.getCurrentUser();
        return playlistRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
    }

    /**
     * Tạo một playlist mới.
     * 
     * @param name Tên danh sách phát
     * @param description Mô tả ngắn về danh sách phát
     * @return Đối tượng Playlist vừa tạo
     */
    public Playlist create(String name, String description) {
        User user = authHelper.getCurrentUser();
        return playlistRepository.save(
                Playlist.builder()
                        .name(name)
                        .description(description)
                        .user(user)
                        .build()
        );
    }

    /**
     * Thêm một bài hát vào danh sách phát.
     * Rà soát kiểm tra tránh việc thêm lặp lại cùng một bài hát vào chung một playlist.
     * 
     * @param playlistId ID danh sách phát
     * @param songId ID bài hát cần thêm
     * @return Đối tượng Playlist sau khi cập nhật
     */
    @Transactional
    public Playlist addSong(Long playlistId, Long songId) {
        User     user     = authHelper.getCurrentUser();
        
        // 1. Lấy playlist chỉ định và xác thực xem có đúng thuộc sở hữu của người dùng hiện tại không
        Playlist playlist = getPlaylist(playlistId, user.getId());
        
        // 2. Tìm bài hát trong database
        Song song     = songRepository.findById(songId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy bài hát!"));

        // 3. Nếu bài hát đã tồn tại trong danh sách phát -> Báo lỗi
        if (playlist.getSongs().contains(song))
            throw new RuntimeException("Bài hát đã có trong playlist!");

        playlist.getSongs().add(song); // Thêm bài hát vào danh sách liên kết
        return playlistRepository.save(playlist); // Lưu lại
    }

    /**
     * Xóa bài hát khỏi danh sách phát chỉ định.
     * 
     * @param playlistId ID danh sách phát
     * @param songId ID bài hát cần loại bỏ
     * @return Đối tượng Playlist sau khi cập nhật
     */
    @Transactional
    public Playlist removeSong(Long playlistId, Long songId) {
        User     user     = authHelper.getCurrentUser();
        Playlist playlist = getPlaylist(playlistId, user.getId());
        
        // Loại bỏ bài hát khớp với songId ra khỏi danh sách liên kết
        playlist.getSongs().removeIf(s -> s.getId().equals(songId));
        return playlistRepository.save(playlist);
    }

    /**
     * Xóa bỏ hoàn toàn một danh sách phát.
     * 
     * @param playlistId ID danh sách phát muốn xóa
     */
    public void delete(Long playlistId) {
        User user = authHelper.getCurrentUser();
        // Tìm playlist và xóa nó khỏi database
        playlistRepository.delete(getPlaylist(playlistId, user.getId()));
    }

    /**
     * Hàm dùng riêng để tìm kiếm Playlist theo ID và xác nhận người dùng sở hữu hợp lệ.
     * 
     * @param id ID của playlist
     * @param userId ID người dùng đang truy cập
     * @returns Đối tượng Playlist tìm được
     */
    private Playlist getPlaylist(Long id, Long userId) {
        return playlistRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy playlist!"));
    }
}
