package mx.saferoute.app.core.notifications;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Reintentos del registro del token con WorkManager. */
public class PushRetryPolicyTest {

  @Test
  public void decide_respuestaCorrecta_terminaConExito() {
    assertEquals(PushRetryPolicy.Decision.SUCCESS, PushRetryPolicy.decide(204, 0));
  }

  @Test
  public void decide_sinRedOErrorTransitorio_reintenta() {
    assertEquals(PushRetryPolicy.Decision.RETRY, PushRetryPolicy.decide(0, 0));
    assertEquals(PushRetryPolicy.Decision.RETRY, PushRetryPolicy.decide(503, 3));
    assertEquals(PushRetryPolicy.Decision.RETRY, PushRetryPolicy.decide(429, 1));
  }

  @Test
  public void decide_errorPermanenteOIntentosAgotados_falla() {
    assertEquals(PushRetryPolicy.Decision.FAILURE, PushRetryPolicy.decide(401, 0));
    assertEquals(PushRetryPolicy.Decision.FAILURE, PushRetryPolicy.decide(422, 0));
    assertEquals(
        PushRetryPolicy.Decision.FAILURE,
        PushRetryPolicy.decide(503, PushRetryPolicy.MAX_ATTEMPTS - 1));
  }
}
