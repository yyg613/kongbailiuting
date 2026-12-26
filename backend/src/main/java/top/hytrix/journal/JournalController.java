package top.hytrix.journal;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.sql.Types;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
class JournalController {
    private final JdbcClient db;
    JournalController(JdbcClient db) {
        this.db = db;
    }

    private static final String SINGLE_LINE = "[^\\p{Cc}\\p{Zl}\\p{Zp}]+";

    record EssayInput(@NotBlank @Size(max = 100) @Pattern(regexp = SINGLE_LINE) String title,
                      @NotBlank @Size(max = 30000) String body) {}
    record Essay(long id, String title, String body, long createdAt) {}
    record CommentInput(@Positive Long essayId, @Positive Long momentId,
                        @NotBlank @Size(max = 32) @Pattern(regexp = SINGLE_LINE) String nickname,
                        @NotBlank @Email @Size(max = 254) @Pattern(regexp = "[^\\s@]+@[^\\s@]+\\.[^\\s@]+") String email,
                        @NotBlank @Size(max = 1000) String body) {}
    // Neither the public response type nor its SELECT includes email.
    record Comment(long id, String nickname, String body, long createdAt) {}
    record Page<T>(List<T> items, boolean more) {
        static <T> Page<T> of(List<T> rows) {
            return new Page<>(rows.subList(0, Math.min(10, rows.size())), rows.size() > 10);
        }
    }

    @GetMapping("/essays")
    Page<Essay> essays(@RequestParam(defaultValue = "9223372036854775807") @Positive long before) {
        return Page.of(db.sql("""
                SELECT id, title, LEFT(body, 140) AS body, created_at FROM essays
                WHERE id < ? ORDER BY id DESC LIMIT 11
                """).param(before).query(Essay.class).list());
    }

    @GetMapping("/essays/{id}")
    Essay essay(@PathVariable @Positive long id) {
        return db.sql("SELECT id, title, body, created_at FROM essays WHERE id = ?")
                .param(id).query(Essay.class).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @GetMapping("/admin/check")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void check() {}

    @PostMapping("/admin/essays")
    @ResponseStatus(HttpStatus.CREATED)
    Essay publish(@Valid @RequestBody EssayInput input) {
        var keys = new GeneratedKeyHolder();
        long now = System.currentTimeMillis();
        db.sql("INSERT INTO essays (title, body, created_at) VALUES (?, ?, ?)")
                .params(input.title().strip(), input.body().strip(), now).update(keys, "id");
        return new Essay(keys.getKey().longValue(), input.title().strip(), input.body().strip(), now);
    }

    @PutMapping("/admin/essays/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void edit(@PathVariable @Positive long id, @Valid @RequestBody EssayInput input) {
        requireRow(db.sql("UPDATE essays SET title = ?, body = ? WHERE id = ?")
                .params(input.title().strip(), input.body().strip(), id).update());
    }

    @DeleteMapping("/admin/essays/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteEssay(@PathVariable @Positive long id) {
        requireRow(db.sql("DELETE FROM essays WHERE id = ?").param(id).update());
    }

    @GetMapping("/comments")
    Page<Comment> comments(@RequestParam(required = false) @Positive Long essayId,
                           @RequestParam(required = false) @Positive Long momentId,
                           @RequestParam(defaultValue = "9223372036854775807") @Positive long before) {
        if (essayId != null && momentId != null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        String thread = momentId != null ? "moment_id = ?" : essayId != null ? "essay_id = ?" :
                "essay_id IS NULL AND moment_id IS NULL";
        var query = db.sql("SELECT id, nickname, body, created_at FROM comments WHERE id < ? AND "
                + thread + " ORDER BY id DESC LIMIT 11").param(before);
        if (momentId != null) query.param(momentId);
        if (essayId != null) query.param(essayId);
        return Page.of(query.query(Comment.class).list());
    }

    @PostMapping("/comments")
    @ResponseStatus(HttpStatus.CREATED)
    Comment comment(@Valid @RequestBody CommentInput input) {
        if (input.essayId() != null && input.momentId() != null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var keys = new GeneratedKeyHolder();
        long now = System.currentTimeMillis();
        try {
            db.sql("INSERT INTO comments (essay_id, moment_id, nickname, email, body, created_at) VALUES (?, ?, ?, ?, ?, ?)")
                    .param(1, input.essayId(), Types.BIGINT)
                    .param(2, input.momentId(), Types.BIGINT)
                    .params(input.nickname().strip(), input.email(), input.body().strip(), now)
                    .update(keys, "id");
        } catch (DataIntegrityViolationException ex) {
            // The foreign key also handles an essay removed during submission.
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return new Comment(keys.getKey().longValue(), input.nickname().strip(), input.body().strip(), now);
    }

    @DeleteMapping("/admin/comments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteComment(@PathVariable @Positive long id) {
        requireRow(db.sql("DELETE FROM comments WHERE id = ?").param(id).update());
    }

    private void requireRow(int changed) {
        if (changed == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
}
