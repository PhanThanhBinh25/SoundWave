package com.soundwave.soundwave_backend.dto;

import lombok.Builder;
import lombok.Data;

public class AuthDto {

    // Dữ liệu frontend gửi lên khi đăng ký
    @Data
    public static class RegisterRequest {
        private String username;
        private String email;
        private String password;
    }

    // Dữ liệu frontend gửi lên khi đăng nhập
    @Data
    public static class LoginRequest {
        private String username;
        private String password;
    }

    // Dữ liệu server trả về sau khi đăng nhập thành công
    @Data
    @Builder
    public static class LoginResponse {
        private String token;
        private String username;
        private String email;
        private String role;
    }

    // Dữ liệu frontend gửi lên khi cập nhật thông tin tài khoản
    @Data
    public static class UpdateProfileRequest {
        private String username;
        private String email;
    }

    // Dữ liệu frontend gửi lên khi đổi mật khẩu
    @Data
    public static class ChangePasswordRequest {
        private String oldPassword;
        private String newPassword;
    }
}
