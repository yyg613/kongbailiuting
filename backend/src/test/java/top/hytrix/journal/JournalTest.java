package top.hytrix.journal;

import java.net.URI;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import java.net.http.*;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:journal;MODE=MySQL;DATABASE_TO_LOWER=TRUE",
        "JOURNAL_LOCAL_PHOTOS=target/test-photos", "JOURNAL_OSS_BUCKET=", "spring.datasource.password=", "spring.sql.init.mode=always",
        "journal.author-key=" + JournalTest.KEY, "journal.trust-local-proxy=true"
})
class JournalTest {
    @Test
    void privateBucketNeedsExplicitCredentials(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        var file = dir.resolve("journal-oss");
        java.nio.file.Files.writeString(file, "test-id\n");
        assertThrows(java.io.IOException.class, () ->
                new PhotoController("test-bucket", "cn-beijing", "", "", dir.toString()));
        java.nio.file.Files.writeString(file, "test-id\ntest-secret\n");
        new PhotoController("test-bucket", "cn-beijing", "", "", dir.toString()).close();
    }

    static final String KEY = "only-for-tests-000000000000000000";
    private static final String ESSAY = """
            {"title":" 海边 ","body":"晴天 🌊"}
            """;
    private static final String MESSAGE = """
            {"nickname":"猫","email":"reader@example.org","body":"收到！"}
            """;
    @Value("${local.server.port}") int port;
    @Autowired ObjectMapper json;
    @Autowired JdbcClient db;
    private final HttpClient client = HttpClient.newHttpClient();
    private int address = 1;

    private static final AtomicLong clock = new AtomicLong();
    @TestConfiguration
    static class TestClock {
        @Bean @Primary
        CommentLimiter fixedTimeLimiter() {
            return new CommentLimiter(clock::get);
        }
    }

    @BeforeEach
    void clearWindow() {
        clock.addAndGet(60_000);
    }

    private String call(String method, String path, String body, int status) throws Exception {
        String key = path.startsWith("admin/") && status != 401 ? KEY : null;
        return request(method, path, body, status, key).body();
    }

    private HttpResponse<String> request(String method, String path, String body,
                                         int status, String key) throws Exception {
        var req = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/" + path))
                .method(method, HttpRequest.BodyPublishers.ofString(body))
                .header("Content-Type", "application/json")
                .header("X-Real-IP", "192.0.2." + address);
        if (key != null) req.header("Authorization", "Bearer " + key);
        var result = client.send(req.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(status, result.statusCode(), path + " " + result.body());
        assertFalse(result.body().contains("reader@"));
        assertFalse(result.body().contains("\"email\""));
        return result;
    }

    @Test
    void photoMomentLifecycle() throws Exception {
        var out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(16,9,BufferedImage.TYPE_INT_RGB), "jpg",out);
        String host = "http://127.0.0.1:" + port;
        var req = HttpRequest.newBuilder(URI.create(host + "/api/admin/photos"))
                .header("Content-Type","image/jpeg").POST(HttpRequest.BodyPublishers.ofByteArray(out.toByteArray()));
        assertEquals(401,client.send(req.build(),HttpResponse.BodyHandlers.discarding()).statusCode());
        req.header("Authorization","Bearer "+KEY);
        var response = client.send(req.build(),HttpResponse.BodyHandlers.ofString());
        assertEquals(200,response.statusCode());
        String photo = json.readTree(response.body()).get("url").asString();
        assertArrayEquals(out.toByteArray(),client.send(HttpRequest.newBuilder(URI.create(host+photo)).build(),
                HttpResponse.BodyHandlers.ofByteArray()).body());
        String draft = """
                {"date":"2026-12-26","content":"下雪","pinned":true,"location":"锦州","tags":"冬","images":["PHOTO"]}
                """.replace("PHOTO",photo);
        call("POST","admin/moments",draft,401);
        call("POST","admin/moments",draft.replace(photo,"https://example.com"),400);
        call("POST","admin/moments",draft,204);
        var record = json.readTree(call("GET","moments","",200)).get(0);
        long id = record.get("id").asLong();
        assertTrue(record.get("pinned").asBoolean());
        call("PUT","admin/moments/"+id,draft.replace("下雪","晴天"),204);
        assertTrue(call("GET","moments","",200).contains("晴天"));
        call("POST","comments",MESSAGE.replace("{","{\"momentId\":"+id+","),201);
        assertFalse(call("GET","comments","",200).contains("收到"));
        assertTrue(call("GET","comments?momentId="+id,"",200).contains("收到"));
        call("DELETE","admin/moments/"+id,"",204);
        assertFalse(call("GET","comments?momentId="+id,"",200).contains("收到"));
    }

    @Test
    void publishingAndSeparateThreads() throws Exception {
        call("POST", "admin/essays", ESSAY, 401);
        call("GET", "admin/check", "", 204);
        long essay = json.readTree(call("POST", "admin/essays", ESSAY, 201)).get("id").asLong();
        assertTrue(call("GET", "essays", "", 200).contains("晴天"));
        call("PUT", "admin/essays/" + essay, ESSAY.replace("晴天", "阴天"), 204);
        assertTrue(call("GET", "essays/" + essay, "", 200).contains("阴天"));
        long comment = json.readTree(call("POST", "comments", MESSAGE, 201)).get("id").asLong();
        assertEquals("reader@example.org", db.sql("SELECT email FROM comments WHERE id = ?")
                .param(comment).query(String.class).single());
        String reply = MESSAGE.replace("{", "{\"essayId\":" + essay + ",").replace("收到", "海风");
        var rejected = request("POST", "comments", reply, 429, null);
        assertEquals("1", rejected.headers().firstValue("Retry-After").orElseThrow());
        address++;
        call("POST", "comments", MESSAGE.replace("reader@example.org", "reader@bad"), 400);
        address++;
        call("POST", "comments", reply, 201);
        String board = call("GET", "comments", "", 200);
        assertTrue(board.contains("收到") && !board.contains("海风"));
        String thread = call("GET", "comments?essayId=" + essay, "", 200);
        assertTrue(thread.contains("海风") && !thread.contains("收到"));
        call("DELETE", "admin/comments/" + comment, "", 401);
        call("DELETE", "admin/comments/" + comment, "", 204);
        call("DELETE", "admin/essays/" + essay, "", 204);
        call("GET", "essays/" + essay, "", 404);
        assertFalse(call("GET", "comments?essayId=" + essay, "", 200).contains("海风"));
    }

    @Test
    void onlyAuthorCanReplaceBackgroundAndItsCache() throws Exception {
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(16, 9, BufferedImage.TYPE_INT_RGB), "jpg", bytes);
        var image = bytes.toByteArray();
        var write = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port +
                "/api/admin/background?blur=3&brightness=115"))
                .header("Content-Type", "image/jpeg");
        var read = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/background"));
        var binary = HttpResponse.BodyHandlers.ofByteArray();
        assertEquals(204, client.send(read.build(), binary).statusCode());
        assertEquals(401, client.send(write.PUT(HttpRequest.BodyPublishers.ofByteArray(image)).build(), binary).statusCode());
        write.header("Authorization", "Bearer " + KEY);
        assertEquals(400, client.send(write.PUT(HttpRequest.BodyPublishers.ofString("Not an image")).build(), binary).statusCode());
        assertEquals(413, client.send(write.PUT(HttpRequest.BodyPublishers.ofByteArray(new byte[1048577])).build(), binary).statusCode());
        write.PUT(HttpRequest.BodyPublishers.ofByteArray(image));
        assertEquals(204, client.send(write.build(), binary).statusCode());
        var result = client.send(read.build(), binary);
        assertEquals(200, result.statusCode());
        assertArrayEquals(image, result.body());
        assertEquals("3", result.headers().firstValue("X-Background-Blur").orElseThrow());
        assertEquals("115", result.headers().firstValue("X-Background-Brightness").orElseThrow());
        read.header("If-None-Match", result.headers().firstValue("ETag").orElseThrow());
        assertEquals(304, client.send(read.build(), binary).statusCode());
        assertEquals(204, client.send(write.build(), binary).statusCode());
        assertEquals(200, client.send(read.build(), binary).statusCode());
        call("DELETE", "admin/background", "", 401);
        call("DELETE", "admin/background", "", 204);
        assertEquals(204, client.send(read.build(), binary).statusCode());
    }

    @Test
    void paginationKeepsCommentsInOrderAndRespectsTheThread() throws Exception {
        long id = json.readTree(call("POST", "admin/essays", ESSAY, 201)).get("id").asLong();
        String thread = "comments?essayId=" + id;
        for (int i = 0; i < 11; i++) {
            clock.addAndGet(7_000);
            call("POST", "comments", MESSAGE.replace("{", "{\"essayId\":" + id + ",")
                    .replace("收到！", "第" + i + "条"), 201);
        }
        var page = json.readTree(call("GET", thread, "", 200));
        assertTrue(page.get("more").asBoolean());
        assertEquals(10, page.get("items").size());
        assertEquals("第10条", page.get("items").get(0).get("body").asString());
        long cursor = page.get("items").get(9).get("id").asLong();
        var tail = json.readTree(call("GET", thread + "&before=" + cursor, "", 200));
        assertFalse(tail.get("more").asBoolean());
        assertEquals(1, tail.get("items").size());
        assertEquals("第0条", tail.get("items").get(0).get("body").asString());
        call("DELETE", "admin/essays/" + id, "", 204);
    }

    @Test
    void authorOnlyAndNoStore() throws Exception {
        var unauthorized = request("GET", "admin/check", "", 401, KEY + "wrong");
        assertEquals("Bearer", unauthorized.headers().firstValue("WWW-Authenticate").orElseThrow());
        var authorized = request("GET", "admin/check", "", 204, KEY);
        assertEquals("no-store", authorized.headers().firstValue("Cache-Control").orElseThrow());
        call("PUT", "admin/essays/1", ESSAY, 401);
        call("DELETE", "admin/essays/1", "", 401);
        call("POST", "admin/essays", ESSAY.replace("海边", "  "), 400);
        call("POST", "admin/essays", ESSAY.replace("海边", "晚霞\\n海边"), 400);
        call("GET", "essays?before=0", "", 400);
    }

    @Test
    void invalidCommentsStayPrivateAndOutOfGuestbook() throws Exception {
        for (String invalid : new String[] {
                MESSAGE.replace("\"email\":\"reader@example.org\",", ""),
                MESSAGE.replace("猫", " "),
                MESSAGE.replace("猫", "猫\\n猫"),
                MESSAGE.replace("猫", "猫".repeat(33)),
                MESSAGE.replace("收到！", "文".repeat(1001)),
                MESSAGE.replace("{", "{\"essayId\":123456,")
        }) {
            call("POST", "comments", invalid, 400);
            address++;
        }
        assertTrue(call("GET", "comments", "", 200).contains("\"items\":[]"));
    }

    @Test
    void retryAfterIncludesMinuteLimitEvenForInvalidRequests() throws Exception {
        for (int i = 0; i < 10; i++) {
            call("POST", "comments", "{}", 400);
            clock.addAndGet(1_000);
        }
        var rejected = request("POST", "comments", MESSAGE, 429, null);
        assertEquals("50", rejected.headers().firstValue("Retry-After").orElseThrow());
    }
}
