package com.soundwave.soundwave_backend.service;

import com.soundwave.soundwave_backend.config.AuthHelper;
import com.soundwave.soundwave_backend.dto.AuthDto;
import com.soundwave.soundwave_backend.model.User;
import com.soundwave.soundwave_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Service xử lý logic nghiệp vụ liên quan đến Đăng ký, Đăng nhập, và Cập nhật tài khoản người dùng.
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final JwtService      jwtService;
    private final PasswordEncoder passwordEncoder;
    private final AuthHelper      authHelper;

    /**
     * Thực hiện logic Đăng ký tài khoản mới.
     * Kiểm tra trùng lặp Username và Email trước khi mã hóa mật khẩu và lưu vào database.
     * 
     * @param req Yêu cầu đăng ký từ phía client
     * @return Thông báo đăng ký thành công
     */
    public String register(AuthDto.RegisterRequest req) {
        // 1. Kiểm tra username xem đã tồn tại hay chưa
        if (userRepository.existsByUsername(req.getUsername())) {
            throw new RuntimeException("Username đã tồn tại!");
        }
        // 2. Kiểm tra email xem đã được liên kết với tài khoản nào chưa
        if (userRepository.existsByEmail(req.getEmail())) {
            throw new RuntimeException("Email đã được dùng!");
        }

        // 3. Xây dựng đối tượng User mới và mã hóa mật khẩu sử dụng BCrypt
        User user = User.builder()
                .username(req.getUsername())
                .email(req.getEmail())
                .password(passwordEncoder.encode(req.getPassword()))
                .role("USER") // Mặc định là quyền USER thông thường
                .build();

        userRepository.save(user); // Lưu dữ liệu vào database
        return "Đăng ký thành công!";
    }

    /**
     * Thực hiện đăng nhập, xác thực mật khẩu và sinh mã token bảo mật JWT.
     * 
     * @param req Yêu cầu đăng nhập chứa username và password
     * @return Dữ liệu phản hồi đăng nhập bao gồm mã token JWT và thông tin tài khoản cơ bản
     */
    public AuthDto.LoginResponse login(AuthDto.LoginRequest req) {
        // 1. Tìm người dùng dựa trên Username
        User user = userRepository.findByUsername(req.getUsername())
                .orElseThrow(() -> new RuntimeException("Username không tồn tại!"));

        // 2. So sánh mật khẩu dạng thô với mật khẩu băm đã mã hóa trong database
        if (!passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            throw new RuntimeException("Sai mật khẩu!");
        }

        // 3. Tạo mã token JWT chứa thông tin Username và vai trò quyền hạn (Role)
        String token = jwtService.generateToken(user.getUsername(), user.getRole());

        return AuthDto.LoginResponse.builder()
                .token(token)
                .username(user.getUsername())
                .email(user.getEmail())
                .role(user.getRole())
                .build();
    }

    /**
     * Cập nhật thông tin hồ sơ tài khoản (Username, Email) của người dùng hiện tại.
     * Kiểm tra chặt chẽ trùng lặp thông tin nếu người dùng thay đổi dữ liệu.
     * 
     * @param req Yêu cầu cập nhật thông tin cá nhân
     * @return Bản đồ chứa thông báo và các thông tin đã cập nhật mới
     */
    public Map<String, String> updateProfile(AuthDto.UpdateProfileRequest req) {
        // Lấy thông tin đối tượng User đang đăng nhập dựa trên token gửi kèm
        User user = authHelper.getCurrentUser();

        // 1. Nếu người dùng muốn đổi Username -> Kiểm tra trùng lặp
        if (req.getUsername() != null && !req.getUsername().equals(user.getUsername())) {
            if (userRepository.existsByUsername(req.getUsername())) {
                throw new RuntimeException("Username đã tồn tại!");
            }
            user.setUsername(req.getUsername());
        }

        // 2. Nếu người dùng muốn đổi Email -> Kiểm tra trùng lặp
        if (req.getEmail() != null && !req.getEmail().equals(user.getEmail())) {
            if (userRepository.existsByEmail(req.getEmail())) {
                throw new RuntimeException("Email đã được sử dụng!");
            }
            user.setEmail(req.getEmail());
        }

        userRepository.save(user); // Lưu cập nhật vào DB

        // Sinh token mới nếu username thay đổi
        String newToken = jwtService.generateToken(user.getUsername(), user.getRole());

        return Map.of(
                "message", "Cập nhật thành công!",
                "username", user.getUsername(),
                "email", user.getEmail(),
                "token", newToken
        );
    }

    /**
     * Thay đổi mật khẩu người dùng hiện tại.
     * Xác thực tính chính xác của mật khẩu cũ trước khi mã hóa mật khẩu mới.
     * 
     * @param req Yêu cầu đổi mật khẩu chứa mật khẩu cũ và mật khẩu mới
     * @return Bản đồ thông báo kết quả thành công
     */
    public Map<String, String> changePassword(AuthDto.ChangePasswordRequest req) {
        User user = authHelper.getCurrentUser();

        // 1. Kiểm tra mật khẩu cũ xem có khớp với mật khẩu đang lưu không
        if (!passwordEncoder.matches(req.getOldPassword(), user.getPassword())) {
            throw new RuntimeException("Mật khẩu hiện tại không đúng!");
        }

        // 2. Mã hóa mật khẩu mới và cập nhật lại vào database
        user.setPassword(passwordEncoder.encode(req.getNewPassword()));
        userRepository.save(user);

        return Map.of("message", "Đổi mật khẩu thành công!");
    }
}
