package com.soundwave.soundwave_backend.controller;

import com.soundwave.soundwave_backend.dto.AuthDto;
import com.soundwave.soundwave_backend.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST Controller quản lý các chức năng Xác thực và Tài khoản (Đăng nhập, Đăng ký, Thay đổi thông tin cá nhân).
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * Endpoint đăng ký tài khoản người dùng mới.
     * 
     * @param req Đối tượng chứa thông tin đăng ký (username, email, password)
     * @return Chuỗi thông báo kết quả đăng ký thành công
     */
    @PostMapping("/register")
    public String register(@RequestBody AuthDto.RegisterRequest req) {
        return authService.register(req);
    }

    /**
     * Endpoint đăng nhập hệ thống, cấp token bảo mật.
     * 
     * @param req Đối tượng chứa thông tin đăng nhập (username, password)
     * @return Đối tượng chứa token JWT và thông tin người dùng cơ bản
     */
    @PostMapping("/login")
    public AuthDto.LoginResponse login(@RequestBody AuthDto.LoginRequest req) {
        return authService.login(req);
    }

    /**
     * Endpoint cập nhật thông tin cá nhân (Username, Email) của người dùng hiện tại.
     * Yêu cầu người dùng phải gửi kèm token hợp lệ trong header Authorization.
     * 
     * @param req Đối tượng chứa thông tin cập nhật mới
     * @return Bản đồ (Map) chứa thông báo thành công và thông tin mới cập nhật
     */
    @PutMapping("/profile")
    public Map<String, String> updateProfile(@RequestBody AuthDto.UpdateProfileRequest req) {
        return authService.updateProfile(req);
    }

    /**
     * Endpoint thay đổi mật khẩu của người dùng hiện tại.
     * Yêu cầu người dùng phải gửi kèm token hợp lệ.
     * 
     * @param req Đối tượng chứa mật khẩu cũ và mật khẩu mới mong muốn
     * @return Bản đồ chứa thông báo đổi mật khẩu thành công
     */
    @PutMapping("/password")
    public Map<String, String> changePassword(@RequestBody AuthDto.ChangePasswordRequest req) {
        return authService.changePassword(req);
    }
}
