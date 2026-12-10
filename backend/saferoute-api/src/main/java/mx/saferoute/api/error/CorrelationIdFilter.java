package mx.saferoute.api.error;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.regex.Pattern;
import mx.saferoute.domain.common.UuidV7;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Identificador de correlación de cada petición (SDD §7.1): se acepta el de {@code
 * X-Correlation-Id} si tiene un formato seguro, si no se genera uno. Se devuelve en la respuesta,
 * va en los logs (MDC) y en cada problem+json. Corre antes que la cadena de seguridad para que los
 * 401 también lo lleven.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {

  public static final String HEADER = "X-Correlation-Id";
  static final String ATTRIBUTE = CorrelationIdFilter.class.getName();
  private static final String MDC_KEY = "correlationId";
  private static final Pattern SAFE_VALUE = Pattern.compile("^[A-Za-z0-9-]{1,64}$");

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    String received = request.getHeader(HEADER);
    String correlationId =
        received != null && SAFE_VALUE.matcher(received).matches()
            ? received
            : UuidV7.next().toString();
    request.setAttribute(ATTRIBUTE, correlationId);
    response.setHeader(HEADER, correlationId);
    MDC.put(MDC_KEY, correlationId);
    try {
      filterChain.doFilter(request, response);
    } finally {
      MDC.remove(MDC_KEY);
    }
  }

  /** Identificador de la petición; si el filtro no corrió (no debería), uno nuevo. */
  static String of(HttpServletRequest request) {
    Object value = request.getAttribute(ATTRIBUTE);
    return value instanceof String correlationId ? correlationId : UuidV7.next().toString();
  }
}
