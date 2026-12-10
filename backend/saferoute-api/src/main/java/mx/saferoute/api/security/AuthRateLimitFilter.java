package mx.saferoute.api.security;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import mx.saferoute.domain.error.Errors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Límite de peticiones por IP en los endpoints de credenciales (OWASP A07): inicio de sesión,
 * registro, Google, renovación, recuperación de contraseña y vinculación del dispositivo. Ventana
 * fija de un minuto; el exceso responde 429 con AUT-005 y Retry-After. La IP sale de
 * forward-headers-strategy (el proxy inverso reescribe X-Forwarded-For). Complementa el límite por
 * código de vinculación (CaffeinePairingAttemptLimiter).
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class AuthRateLimitFilter extends OncePerRequestFilter {

  static final Duration WINDOW = Duration.ofMinutes(1);

  private static final Set<String> PATHS =
      Set.of(
          "/api/v1/auth/login",
          "/api/v1/auth/register",
          "/api/v1/auth/google",
          "/api/v1/auth/refresh",
          "/api/v1/auth/password/forgot",
          "/api/v1/auth/password/reset",
          "/api/v1/auth/email/verify",
          "/api/v1/device/pair",
          "/api/v1/device/token/refresh");

  private final int limitPerWindow;
  private final Cache<String, AtomicInteger> counters;

  public AuthRateLimitFilter(
      @Value("${saferoute.rate-limit.auth-per-minute:20}") int limitPerWindow) {
    this.limitPerWindow = limitPerWindow;
    this.counters = Caffeine.newBuilder().expireAfterWrite(WINDOW).maximumSize(100_000).build();
  }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    return !HttpMethod.POST.matches(request.getMethod())
        || !PATHS.contains(request.getRequestURI());
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    String key = request.getRemoteAddr() + "|" + request.getRequestURI();
    int count = counters.get(key, ignored -> new AtomicInteger()).incrementAndGet();
    if (count > limitPerWindow) {
      var error = Errors.Auth.TOO_MANY_ATTEMPTS;
      response.setStatus(error.httpStatus());
      response.setHeader("Retry-After", String.valueOf(WINDOW.toSeconds()));
      response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
      response
          .getWriter()
          .write(
              "{\"type\":\"https://api.saferoute.example/errors/"
                  + error.code()
                  + "\",\"title\":\""
                  + error.title()
                  + "\",\"status\":"
                  + error.httpStatus()
                  + ",\"code\":\""
                  + error.code()
                  + "\"}");
      return;
    }
    chain.doFilter(request, response);
  }
}
