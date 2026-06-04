package com.soundwave.soundwave_backend.service;

import com.soundwave.soundwave_backend.model.Song;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.io.*;
import java.nio.file.*;

/**
 * Service xử lý phân mảnh file âm thanh vật lý và truyền tải luồng dữ liệu (Streaming Engine).
 * Hỗ trợ "HTTP Range Requests" - chuẩn kỹ thuật bắt buộc để trình duyệt có thể tua nhạc nhanh (seek).
 */
@Slf4j
@Service
public class StreamService {

    // Bộ nhớ đệm (Buffer size) khi đọc/ghi file, đặt là 64KB giúp stream mượt mà, không tốn RAM máy chủ
    private static final int BUFFER = 64 * 1024;

    /**
     * Phân tích yêu cầu và ghi luồng bài hát tương ứng về Client.
     * 
     * @param song Đối tượng bài hát cần phát
     * @param req Yêu cầu HTTP chứa header phạm vi tua nhạc (Range)
     * @param res Phản hồi HTTP để đẩy luồng âm thanh nhị phân
     * @throws IOException Lỗi đọc ghi tệp tin
     */
    public void stream(Song song,
                       HttpServletRequest req,
                       HttpServletResponse res) throws IOException {

        Path path = Paths.get(song.getFilePath());

        // 1. Kiểm tra xem file nhạc vật lý có thực sự tồn tại trên máy chủ hay không
        if (!Files.exists(path)) {
            res.sendError(404, "File không tồn tại trên hệ thống!");
            return;
        }

        long fileSize    = Files.size(path);
        String rangeHeader = req.getHeader("Range"); // Định dạng ví dụ: "bytes=0-1048576"

        // Thiết lập các header HTTP tiêu chuẩn dành cho Stream âm thanh mpeg
        res.setContentType("audio/mpeg");
        res.setHeader("Accept-Ranges", "bytes"); // Báo cho trình duyệt biết server có hỗ trợ tua nhạc bằng byte
        res.setHeader("Access-Control-Expose-Headers", "Content-Range, Content-Length");

        // TRƯỜNG HỢP A: Trình duyệt KHÔNG gửi Range Header (Yêu cầu tải toàn bộ bài hát từ đầu)
        if (rangeHeader == null) {
            res.setStatus(200); // HTTP 200 OK
            res.setContentLengthLong(fileSize);
            writeBytes(path, res.getOutputStream(), 0, fileSize - 1);
            return;
        }

        // TRƯỜNG HỢP B: Trình duyệt GỬI Range Header (Yêu cầu tải một đoạn nhỏ, xảy ra khi đang phát tiếp hoặc tua nhạc)
        long[] range  = parseRange(rangeHeader, fileSize);
        long start    = range[0];
        long end      = range[1];
        long length   = end - start + 1;

        res.setStatus(206); // HTTP 206 Partial Content (Báo hiệu chỉ trả về 1 phần file)
        res.setHeader("Content-Range", "bytes " + start + "-" + end + "/" + fileSize);
        res.setContentLengthLong(length);

        log.debug("Phát nhạc phân đoạn: {} bytes={}-{}", song.getTitle(), start, end);
        writeBytes(path, res.getOutputStream(), start, end); // Đẩy đúng đoạn byte yêu cầu về Client
    }

    /**
     * Đọc tệp tin vật lý ngẫu nhiên bằng RandomAccessFile và ghi dữ liệu ra luồng xuất của HTTP Response.
     * 
     * @param path Đường dẫn file
     * @param out Luồng ghi dữ liệu phản hồi
     * @param start Vị trí byte bắt đầu đọc
     * @param end Vị trí byte kết thúc đọc
     * @throws IOException Lỗi đọc ghi tệp
     */
    private void writeBytes(Path path, OutputStream out,
                             long start, long end) throws IOException {
        try (RandomAccessFile raf = new RandomAccessFile(path.toFile(), "r")) {
            raf.seek(start); // Di chuyển con trỏ đọc file đến đúng vị trí byte yêu cầu
            byte[] buf = new byte[BUFFER];
            long remaining = end - start + 1; // Số lượng byte còn lại cần phải truyền tải
            
            while (remaining > 0) {
                // Đọc một lượng byte tối đa bằng buffer hoặc bằng lượng byte còn thiếu
                int read = raf.read(buf, 0, (int) Math.min(buf.length, remaining));
                if (read < 0) break; // Hết file đột ngột
                out.write(buf, 0, read); // Ghi dữ liệu ra response
                remaining -= read;
            }
        }
    }

    /**
     * Hàm bóc tách chuỗi Range Header từ trình duyệt để quy đổi thành vị trí byte bắt đầu và kết thúc
     * 
     * @param header Chuỗi range header (ví dụ: "bytes=50000-")
     * @param fileSize Tổng dung lượng file vật lý
     * @return Mảng long chứa 2 phần tử [byte_bắt_đầu, byte_kết_thúc]
     */
    private long[] parseRange(String header, long fileSize) {
        String range = header.replace("bytes=", "").trim();
        String[] parts = range.split("-");
        long start = Long.parseLong(parts[0]);
        // Nếu không chỉ định byte kết thúc, tự động gán là byte cuối cùng của tệp tin
        long end = (parts.length > 1 && !parts[1].isEmpty())
                ? Long.parseLong(parts[1])
                : fileSize - 1;
        return new long[]{ start, Math.min(end, fileSize - 1) };
    }
}
