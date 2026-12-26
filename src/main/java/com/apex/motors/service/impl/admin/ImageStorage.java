package com.apex.motors.service.impl.admin;

import com.apex.motors.service.admin.AdminException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.*;
import java.util.Locale;
import java.util.UUID;
import static com.apex.motors.service.admin.AdminException.require;

@Component
public class ImageStorage {
    private final Path root = Path.of("uploads").toAbsolutePath().normalize();

    public String save(MultipartFile file) {
        require(file != null && !file.isEmpty() && file.getSize() <= 5 * 1024 * 1024, "请选择不超过 5 MB 的图片");
        String name = file.getOriginalFilename();
        require(name != null && !name.contains("/") && !name.contains("\\") && !name.contains(".."), "文件名无效");
        String lower = name.toLowerCase(Locale.ROOT);
        boolean png = lower.endsWith(".png") && "image/png".equals(file.getContentType());
        boolean jpg = (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) && "image/jpeg".equals(file.getContentType());
        require(png || jpg, "仅支持 PNG 或 JPEG 图片");
        String format = png ? "png" : "jpg";
        String filename = UUID.randomUUID() + "." + format;
        Path path = root.resolve(filename);
        try (var stream = ImageIO.createImageInputStream(file.getInputStream())) {
            var readers = ImageIO.getImageReaders(stream);
            require(readers.hasNext(), "图片内容无效");
            var reader = readers.next();
            try {
                require(reader.getFormatName().equalsIgnoreCase(png ? "PNG" : "JPEG"), "图片类型与内容不符");
                reader.setInput(stream);
                require((long) reader.getWidth(0) * reader.getHeight(0) <= 16000000, "图片超过 1600 万像素");
                var image = reader.read(0);
                Files.createDirectories(root);
                require(!Files.isSymbolicLink(root), "上传目录无效");
                try (var out = Files.newOutputStream(path, StandardOpenOption.CREATE_NEW)) {
                    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                        public void afterCompletion(int status) {
                            if (status == STATUS_ROLLED_BACK) {
                                try { Files.deleteIfExists(path); }
                                catch (IOException ex) { throw new IllegalStateException("清理上传文件失败", ex); }
                            }
                        }
                    });
                    require(ImageIO.write(image, format, out), "图片编码失败");
                }
            } finally {
                reader.dispose();
            }
        } catch (IOException ex) {
            throw new AdminException(HttpStatus.BAD_REQUEST, "图片读取或保存失败");
        }
        return "uploads/" + filename;
    }
}
