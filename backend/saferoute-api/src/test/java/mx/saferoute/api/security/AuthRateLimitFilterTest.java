package mx.saferoute.api.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/** Límite por IP en los endpoints de credenciales (OWASP A07). */
class AuthRateLimitFilterTest {

  private final AuthRateLimitFilter filter = new AuthRateLimitFilter(3);

  private MockHttpServletResponse call(String method, String path, String ip) throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest(method, path);
    request.setRemoteAddr(ip);
    MockHttpServletResponse response = new MockHttpServletResponse();
    filter.doFilter(request, response, new MockFilterChain());
    return response;
  }

  @Test
  @Tag("RF-001")
  void excesoDesdeUnaIp_responde429ConRetryAfter() throws Exception {
    for (int i = 0; i < 3; i++) {
      assertThat(call("POST", "/api/v1/auth/login", "10.0.0.1").getStatus()).isEqualTo(200);
    }
    MockHttpServletResponse blocked = call("POST", "/api/v1/auth/login", "10.0.0.1");

    assertThat(blocked.getStatus()).isEqualTo(429);
    assertThat(blocked.getHeader("Retry-After")).isEqualTo("60");
    assertThat(blocked.getContentAsString()).contains("\"code\":\"AUT-005\"");
  }

  @Test
  void otrasIpsEndpointsYMetodos_noSeCuentanJuntos() throws Exception {
    for (int i = 0; i < 3; i++) {
      call("POST", "/api/v1/auth/login", "10.0.0.2");
    }
    assertThat(call("POST", "/api/v1/auth/login", "10.0.0.3").getStatus()).isEqualTo(200);
    assertThat(call("POST", "/api/v1/auth/register", "10.0.0.2").getStatus()).isEqualTo(200);
    for (int i = 0; i < 5; i++) {
      assertThat(call("GET", "/api/v1/me", "10.0.0.2").getStatus()).isEqualTo(200);
      assertThat(call("POST", "/api/v1/family-groups", "10.0.0.2").getStatus()).isEqualTo(200);
    }
  }
}
