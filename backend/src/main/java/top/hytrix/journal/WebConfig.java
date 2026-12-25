package top.hytrix.journal;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
class WebConfig implements WebMvcConfigurer {
    private final CommentLimiter limiter;
    private final byte[] bearer;
    private final boolean trustProxy;

    WebConfig(CommentLimiter limiter, @Value("${journal.author-key}") String authorKey,
              @Value("${journal.trust-local-proxy}") boolean trustProxy) {
        this.limiter = limiter;
        this.bearer = authorKey.isBlank() || authorKey.length() < 32 ? null
                : ("Bearer " + authorKey).getBytes(StandardCharsets.UTF_8);
        this.trustProxy = trustProxy;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
                res.setHeader("Cache-Control", "no-store");
                String header = req.getHeader("Authorization");
                if (bearer == null || header == null ||
                        !MessageDigest.isEqual(bearer, header.getBytes(StandardCharsets.UTF_8))) {
                    res.setHeader("WWW-Authenticate", "Bearer");
                    res.setStatus(401);
                    return false;
                }
                return true;
            }
        }).addPathPatterns("/api/admin/**");

        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
                if (!"POST".equals(req.getMethod())) return true;
                String ip = req.getRemoteAddr();
                // Only the local reverse proxy may supply a single, overwritten client address.
                String real = req.getHeader("X-Real-IP");
                if (trustProxy && "127.0.0.1".equals(ip) && real != null && real.matches("[0-9a-fA-F:.]{2,45}")) {
                    ip = real;
                }
                int delay = limiter.retryAfterSeconds(ip);
                if (delay == 0) return true;
                res.setHeader("Retry-After", Integer.toString(delay));
                res.setStatus(429);
                return false;
            }
        }).addPathPatterns("/api/comments");
    }
}
