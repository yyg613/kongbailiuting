package top.hytrix.journal;

import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class CommentLimiterTest {
    private final AtomicLong clock = new AtomicLong();
    private final CommentLimiter limiter = new CommentLimiter(clock::get);

    @Test
    void slidingSecondSpansClockBoundaries() {
        clock.set(999);
        assertEquals(0, limiter.retryAfterSeconds("a"));
        clock.set(1_000);
        assertEquals(1, limiter.retryAfterSeconds("a"));
        clock.set(1_998);
        assertEquals(1, limiter.retryAfterSeconds("a"));
        clock.set(1_999);
        assertEquals(0, limiter.retryAfterSeconds("a"));
    }

    @Test
    void longestWaitWinsAndRoundsUp() {
        for (int i = 0; i < 10; i++) {
            clock.set(i * 1_000L);
            assertEquals(0, limiter.retryAfterSeconds("a"));
        }
        assertEquals(51, limiter.retryAfterSeconds("a"));
        clock.set(58_999);
        assertEquals(2, limiter.retryAfterSeconds("a"));
        clock.set(59_999);
        assertEquals(1, limiter.retryAfterSeconds("a"));
        clock.set(60_000);
        assertEquals(0, limiter.retryAfterSeconds("a"));
    }

    @Test
    void siteMinuteBoundsRequestsFromDifferentAddresses() {
        for (int i = 0; i < 90; i++) {
            clock.set(i / 6 * 1_000L);
            assertEquals(0, limiter.retryAfterSeconds("client" + i));
        }
        assertEquals(46, limiter.retryAfterSeconds("other"));
        clock.set(60_000);
        assertEquals(0, limiter.retryAfterSeconds("other"));
    }

    @Test
    void concurrentReservationsRespectBothQuotas() {
        long oneClient = IntStream.range(0, 32).parallel()
                .filter(i -> limiter.retryAfterSeconds("same") == 0).count();
        assertEquals(1, oneClient);
        long others = IntStream.range(0, 32).parallel()
                .filter(i -> limiter.retryAfterSeconds("client" + i) == 0).count();
        assertEquals(5, others);
        clock.set(999);
        assertEquals(1, limiter.retryAfterSeconds("other"));
        clock.set(1_000);
        assertEquals(0, limiter.retryAfterSeconds("other"));
    }
}
