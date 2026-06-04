package com.soundwave.soundwave_backend.repository;


import com.soundwave.soundwave_backend.model.Playlist;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface PlaylistRepository extends JpaRepository<Playlist, Long> {

    // Lấy tất cả playlist của 1 user
    List<Playlist> findByUserIdOrderByCreatedAtDesc(Long userId);

    // Tìm playlist theo id VÀ phải thuộc user đó
    // → tránh user A xem/sửa playlist của user B
    Optional<Playlist> findByIdAndUserId(Long id, Long userId);

    void deleteByUserId(Long userId);
}
