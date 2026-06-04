package com.soundwave.soundwave_backend.repository;


import com.soundwave.soundwave_backend.model.Song;
import com.soundwave.soundwave_backend.model.Favorite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface FavoriteRepository extends JpaRepository<Favorite, Long> {

    // Lấy danh sách bài yêu thích, mới like nhất lên trước
    @Query("SELECT s FROM Favorite f JOIN f.song s WHERE f.user.id = :userId ORDER BY f.createdAt DESC")
    List<Song> findSongsByUserId(@Param("userId") Long userId);

    // Kiểm tra đã like chưa
    boolean existsByUserIdAndSongId(Long userId, Long songId);

    // Tìm để xóa (unlike)
    Optional<Favorite> findByUserIdAndSongId(Long userId, Long songId);

    void deleteByUserId(Long userId);
}
