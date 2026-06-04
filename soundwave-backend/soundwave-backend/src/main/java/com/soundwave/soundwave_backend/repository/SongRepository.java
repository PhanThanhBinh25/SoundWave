package com.soundwave.soundwave_backend.repository;


import com.soundwave.soundwave_backend.model.Song;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface SongRepository extends JpaRepository<Song, Long> {

    // Lấy danh sách chưa xóa, mới nhất lên trước
    Page<Song> findByDeletedFalseOrderByCreatedDesc(Pageable pageable);

    // Tìm kiếm theo tên, nghệ sĩ, album
    @Query("""
        SELECT s FROM Song s
        WHERE s.deleted = false
        AND (
            LOWER(s.title)  LIKE LOWER(CONCAT('%', :q, '%')) OR
            LOWER(s.artist) LIKE LOWER(CONCAT('%', :q, '%')) OR
            LOWER(s.album)  LIKE LOWER(CONCAT('%', :q, '%'))
        )
        ORDER BY s.playCount DESC
    """)
    List<Song> search(@Param("q") String query);

    // Kiểm tra YouTube ID đã tồn tại chưa
    Optional<Song> findByYoutubeIdAndDeletedFalse(String youtubeId);

    // Tăng lượt nghe
    @Modifying
    @Query("UPDATE Song s SET s.playCount = s.playCount + 1 WHERE s.id = :id")
    void incrementPlayCount(@Param("id") Long id);

    // Xóa mềm
    @Modifying
    @Query("UPDATE Song s SET s.deleted = true WHERE s.id = :id")
    void softDelete(@Param("id") Long id);

    // Top 20 bài nghe nhiều nhất
    List<Song> findTop20ByDeletedFalseOrderByPlayCountDesc();
}