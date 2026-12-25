package top.hytrix.journal;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
class BackgroundController {
    private static final int MAX_SIZE = 1024 * 1024;
    private record Background(String version, byte[] image, int blur, int brightness) {}
    private final JdbcClient db;
    // One site image per instance. Cache the absence of a custom image as well.
    private Optional<Background> cached;

    BackgroundController(JdbcClient db) {
        this.db = db;
    }

    @GetMapping("/background")
    synchronized ResponseEntity<byte[]> get() {
        if (cached == null) {
            cached = db.sql("SELECT version, image, blur, brightness FROM site_background WHERE id = 1")
                    .query((rs, i) -> new Background(rs.getString(1), rs.getBytes(2), rs.getInt(3), rs.getInt(4)))
                    .optional();
        }
        if (cached.isEmpty()) return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
        Background bg = cached.get();
        return ResponseEntity.ok().cacheControl(CacheControl.noCache()).eTag(bg.version())
                .contentType(MediaType.IMAGE_JPEG).header("X-Content-Type-Options", "nosniff")
                .header("X-Background-Blur", Integer.toString(bg.blur()))
                .header("X-Background-Brightness", Integer.toString(bg.brightness()))
                .body(bg.image());
    }

    @PutMapping(value = "/admin/background", consumes = MediaType.IMAGE_JPEG_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    synchronized void put(@RequestParam @Min(0) @Max(20) int blur,
                          @RequestParam @Min(50) @Max(145) int brightness, InputStream input) throws IOException {
        byte[] image = input.readNBytes(MAX_SIZE + 1);
        if (image.length > MAX_SIZE) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
        validateJpeg(image);
        String version = UUID.randomUUID().toString();
        db.sql("REPLACE INTO site_background (id, version, image, blur, brightness) VALUES (1, ?, ?, ?, ?)")
                .params(version, image, blur, brightness).update();
        cached = Optional.of(new Background(version, image, blur, brightness));
    }

    @DeleteMapping("/admin/background")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    synchronized void reset() {
        db.sql("DELETE FROM site_background WHERE id = 1").update();
        cached = Optional.empty();
    }

    private void validateJpeg(byte[] image) {
        var reader = ImageIO.getImageReadersByFormatName("jpeg").next();
        try (var stream = new MemoryCacheImageInputStream(new ByteArrayInputStream(image))) {
            reader.setInput(stream, true, true);
            if (reader.getWidth(0) > 2048 || reader.getHeight(0) > 2048) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            }
            reader.read(0);
        } catch (IOException | IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        } finally {
            reader.dispose();
        }
    }
}
