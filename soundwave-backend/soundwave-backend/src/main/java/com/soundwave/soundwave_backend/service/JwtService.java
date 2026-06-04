package com.soundwave.soundwave_backend.service;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.crypto.SecretKey;
import java.util.Date;

/**
 * Service trung tâm chịu trách nhiệm sinh mã (Generate), giải mã (Extract) và xác thực tính hợp lệ của JWT Token.
 * Sử dụng thư viện io.jsonwebtoken (jjwt) bảo mật hàng đầu.
 */
@Service
public class JwtService {

    // Khóa bí mật dùng để mã hóa chữ ký số JWT, được cấu hình trong file application.yaml
    @Value("${jwt.secret}")
    private String secret;

    // Thời gian hết hạn của token (tính bằng mili-giây), được cấu hình trong file application.yaml
    @Value("${jwt.expiration}")
    private long expiration;

    /**
     * Tạo mã token JWT chứa thông tin định danh Username và phân quyền Role của tài khoản.
     * 
     * @param username Tên tài khoản người dùng đăng nhập
     * @param role Vai trò quyền hạn của người dùng (USER hoặc ADMIN)
     * @return Chuỗi mã Token JWT đã được mã hóa chữ ký bí mật
     */
    public String generateToken(String username, String role) {
        return Jwts.builder()
                .subject(username) // Gán tên tài khoản vào phần Subject (sub)
                .claim("role", role) // Nhúng phân quyền vào phần Claim tùy biến
                .issuedAt(new Date()) // Thời điểm phát hành token
                .expiration(new Date(System.currentTimeMillis() + expiration)) // Thời điểm token hết hiệu lực
                .signWith(getKey()) // Ký số bảo mật bằng SecretKey bí mật
                .compact(); // Nén lại thành chuỗi JWT ngắn gọn
    }

    /**
     * Giải mã token và trích xuất thông tin tên tài khoản (Username).
     * 
     * @param token Chuỗi token JWT nhận từ Client
     * @returns Tên tài khoản giải mã được
     */
    public String extractUsername(String token) {
        return Jwts.parser()
                .verifyWith(getKey()) // Xác thực chữ ký bằng mã khóa bí mật
                .build()
                .parseSignedClaims(token) // Giải mã cấu trúc JWT
                .getPayload()
                .getSubject(); // Trích xuất thuộc tính subject
    }

    /**
     * Giải mã token và trích xuất thông tin vai trò/quyền hạn (Role).
     * 
     * @param token Chuỗi token JWT nhận từ Client
     * @returns Quyền hạn giải mã được (USER hoặc ADMIN)
     */
    public String extractRole(String token) {
        return Jwts.parser()
                .verifyWith(getKey())
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .get("role", String.class); // Trích xuất thuộc tính role tùy biến
    }

    /**
     * Kiểm tra nhanh xem Token JWT gửi lên có thực sự hợp lệ và còn thời hạn sử dụng hay không.
     * 
     * @param token Chuỗi token cần kiểm tra
     * @returns true nếu hợp lệ và còn hạn, ngược lại false nếu bị giả mạo hoặc hết hạn
     */
    public boolean isValid(String token) {
        try {
            // Hàm parseSignedClaims sẽ ném ra ngoại lệ JwtException nếu token sai cấu trúc, sai chữ ký, hoặc hết hạn
            Jwts.parser().verifyWith(getKey()).build().parseSignedClaims(token);
            return true;
        } catch (JwtException e) {
            return false;
        }
    }

    /**
     * Hàm hỗ trợ chuyển đổi chuỗi Secret Key thô từ cấu hình sang khóa mật mã HMAC SecretKey chuẩn mã hóa AES/SHA.
     * 
     * @returns Đối tượng SecretKey mật mã
     */
    private SecretKey getKey() {
        return Keys.hmacShaKeyFor(secret.getBytes());
    }
}
