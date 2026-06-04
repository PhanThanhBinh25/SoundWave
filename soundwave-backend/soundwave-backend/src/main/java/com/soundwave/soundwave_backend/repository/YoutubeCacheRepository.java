package com.soundwave.soundwave_backend.repository;

import com.soundwave.soundwave_backend.model.YoutubeCache;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface YoutubeCacheRepository extends JpaRepository<YoutubeCache, Long> {
    
    // Tìm các kết quả đã cache dựa trên từ khóa
    List<YoutubeCache> findByKeyword(String keyword);
    
    // Xóa cache cũ của một từ khóa sử dụng Transactional ở layer service
    @Modifying
    void deleteByKeyword(String keyword);

    // Lấy ngẫu nhiên 1 bài hát từ cache
    @org.springframework.data.jpa.repository.Query(value = "SELECT * FROM youtube_search_cache ORDER BY RAND() LIMIT 1", nativeQuery = true)
    java.util.Optional<YoutubeCache> findRandomCache();
}
