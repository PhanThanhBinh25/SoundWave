package com.soundwave.soundwave_backend.controller;

import com.soundwave.soundwave_backend.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST Controller dành riêng cho Quản trị viên (ADMIN).
 * Cung cấp các API thống kê số liệu và quản lý người dùng, quản lý bài hát trong toàn hệ thống.
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    /**
     * Lấy số liệu thống kê tổng quan của hệ thống (Số lượng user, bài hát, playlist, yêu thích).
     * 
     * @return Bản đồ chứa các cặp thông tin thống kê số lượng
     */
    @GetMapping("/stats")
    public Map<String, Object> getStats() {
        return adminService.getStats();
    }

    /**
     * Lấy danh sách toàn bộ người dùng có trên hệ thống.
     * 
     * @return Danh sách các bản ghi thông tin cơ bản của từng người dùng
     */
    @GetMapping("/users")
    public List<Map<String, Object>> getAllUsers() {
        return adminService.getAllUsers();
    }

    /**
     * Xóa tài khoản người dùng ra khỏi hệ thống dựa vào ID.
     * Chặn không cho phép xóa tài khoản của Admin khác để bảo vệ an toàn.
     * 
     * @param id ID của người dùng cần xóa
     * @return Phản hồi thông báo xóa người dùng thành công
     */
    @DeleteMapping("/users/{id}")
    public ResponseEntity<Map<String, String>> deleteUser(@PathVariable Long id) {
        adminService.deleteUser(id);
        return ResponseEntity.ok(Map.of("message", "Đã xóa user id=" + id));
    }

    /**
     * Thay đổi quyền hạn (Vai trò/Role) của người dùng giữa USER và ADMIN.
     * 
     * @param id ID của người dùng muốn chuyển đổi vai trò
     * @return Phản hồi thông báo đổi quyền hạn thành công
     */
    @PutMapping("/users/{id}/role")
    public ResponseEntity<Map<String, String>> toggleRole(@PathVariable Long id) {
        adminService.toggleRole(id);
        return ResponseEntity.ok(Map.of("message", "Đã đổi role user id=" + id));
    }

    /**
     * Lấy danh sách tất cả các bài hát đang có trên hệ thống (bao gồm cả nhạc Local và nhạc YouTube).
     * 
     * @return Danh sách các bài hát kèm thông tin metadata
     */
    @GetMapping("/songs")
    public List<Map<String, Object>> getAllSongs() {
        return adminService.getAllSongs();
    }

    /**
     * Thực hiện xóa bài hát (áp dụng hình thức Xóa mềm / Soft Delete).
     * Đánh dấu ẩn bài hát khỏi người dùng thay vì xóa vật lý dữ liệu.
     * 
     * @param id ID của bài hát muốn xóa
     * @return Phản hồi thông báo xóa bài hát thành công
     */
    @DeleteMapping("/songs/{id}")
    public ResponseEntity<Map<String, String>> deleteSong(@PathVariable Long id) {
        adminService.deleteSong(id);
        return ResponseEntity.ok(Map.of("message", "Đã xóa bài hát id=" + id));
    }
}
