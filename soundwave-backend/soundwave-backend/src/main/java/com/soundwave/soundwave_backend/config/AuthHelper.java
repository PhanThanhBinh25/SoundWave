package com.soundwave.soundwave_backend.config;


import com.soundwave.soundwave_backend.model.User;
import com.soundwave.soundwave_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AuthHelper {

    private final UserRepository userRepository;

    // Lấy username từ JWT token
    public String getCurrentUsername() {
        return SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();
    }

    // Lấy User đầy đủ từ DB
    public User getCurrentUser() {
        return userRepository.findByUsername(getCurrentUsername())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy user!"));
    }
}
