package top.hytrix.journal;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.LongSupplier;
import org.springframework.stereotype.Component;

@Component
final class CommentLimiter {
    private static final int SECOND = 1_000;
    private static final int MINUTE = 60 * SECOND;
    private static final int SITE_PER_SECOND = 6;
    private static final int SITE_PER_MINUTE = 90;
    private static final int IP_PER_MINUTE = 10;

    private record Attempt(String ip, long time) {}
    // Only admitted requests are retained, at most SITE_PER_MINUTE entries.
    private final Deque<Attempt> recent = new ArrayDeque<>();
    private final LongSupplier clock;

    CommentLimiter() {
        this(() -> System.nanoTime() / 1_000_000);
    }

    CommentLimiter(LongSupplier clock) {
        this.clock = clock;
    }

    // A zero result reserves a slot atomically. Rejections never prolong the cooldown.
    synchronized int retryAfterSeconds(String ip) {
        long now = clock.getAsLong();
        while (!recent.isEmpty() && now - recent.getFirst().time >= MINUTE) {
            recent.removeFirst();
        }
        long wait = 0;
        int site = 0;
        int perIp = 0;
        // In a sliding window of N slots, the Nth newest request determines the wait.
        for (var iterator = recent.descendingIterator(); iterator.hasNext();) {
            var attempt = iterator.next();
            long age = now - attempt.time;
            site++;
            if (site == SITE_PER_SECOND) wait = Math.max(wait, SECOND - age);
            if (site == SITE_PER_MINUTE) wait = Math.max(wait, MINUTE - age);
            if (ip.equals(attempt.ip)) {
                perIp++;
                if (perIp == 1) wait = Math.max(wait, SECOND - age);
                if (perIp == IP_PER_MINUTE) wait = Math.max(wait, MINUTE - age);
            }
        }
        if (wait > 0) return (int) ((wait + SECOND - 1) / SECOND);
        recent.addLast(new Attempt(ip, now));
        return 0;
    }
}
