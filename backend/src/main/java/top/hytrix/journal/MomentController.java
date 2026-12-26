package top.hytrix.journal;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
class MomentController {
    private final JdbcClient db;
    MomentController(JdbcClient db) { this.db = db; }

    record Draft(@NotNull @Size(max=3000) String content, @NotNull LocalDate date,
                 @NotNull @Size(max=120) String location, @NotNull @Size(max=120) String tags,
                 boolean pinned, @NotNull @Size(max=9) List<@NotNull @Pattern(regexp="/api/photos/[a-f0-9]{32}") String> images) {
        Object[] values() {
            if ((content.isBlank() && images.isEmpty()) || date.getYear() < 1000 || date.getYear() > 9999)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            return new Object[]{content.strip(), date.toString(), location.strip(), tags.strip(), pinned, String.join(",",images)};
        }
    }
    record Moment(long id, String content, String date, String location, String tags, boolean pinned, List<String> images) {}

    @GetMapping("/moments")
    List<Moment> list() {
        return db.sql("SELECT id,content,day_text,place,tags,pinned,photos FROM moments ORDER BY pinned DESC, day_text DESC, id DESC")
                .query((rs,n) -> new Moment(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getString(4),
                        rs.getString(5),rs.getBoolean(6),rs.getString(7).isEmpty() ? List.of() : List.of(rs.getString(7).split(","))))
                .list();
    }

    @PostMapping("/admin/moments")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void publish(@Valid @RequestBody Draft draft) {
        db.sql("INSERT INTO moments(content,day_text,place,tags,pinned,photos) VALUES(?,?,?,?,?,?)")
                .params(draft.values()).update();
    }

    @PutMapping("/admin/moments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void edit(@PathVariable long id, @Valid @RequestBody Draft draft) {
        if (db.sql("UPDATE moments SET content=?,day_text=?,place=?,tags=?,pinned=?,photos=? WHERE id=?")
                .params(draft.values()).param(id).update() == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    @DeleteMapping("/admin/moments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(@PathVariable long id) {
        if (db.sql("DELETE FROM moments WHERE id=?").param(id).update() == 0)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
}
