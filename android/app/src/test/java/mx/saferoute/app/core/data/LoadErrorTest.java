package mx.saferoute.app.core.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import mx.saferoute.app.core.network.RemoteException;
import org.junit.Test;

/** Clasificación de los errores de carga. */
public class LoadErrorTest {

  @Test
  public void fromHttpStatus_cadaEstado_devuelveSuCausa() {
    assertEquals(LoadError.OFFLINE, LoadError.fromHttpStatus(0));
    assertEquals(LoadError.UNAUTHORIZED, LoadError.fromHttpStatus(401));
    assertEquals(LoadError.FORBIDDEN, LoadError.fromHttpStatus(403));
    assertEquals(LoadError.NOT_FOUND, LoadError.fromHttpStatus(404));
    assertEquals(LoadError.INVALID_REQUEST, LoadError.fromHttpStatus(400));
    assertEquals(LoadError.INVALID_REQUEST, LoadError.fromHttpStatus(422));
    assertEquals(LoadError.INVALID_REQUEST, LoadError.fromHttpStatus(409));
    assertEquals(LoadError.SERVER, LoadError.fromHttpStatus(429));
    assertEquals(LoadError.SERVER, LoadError.fromHttpStatus(503));
  }

  @Test
  public void errorOf_fallaDeRedOHttp_devuelveSuCausa() {
    assertEquals(LoadError.OFFLINE, RemoteException.errorOf(new IOException("timeout")));
    assertEquals(LoadError.FORBIDDEN, RemoteException.errorOf(new RemoteException(403, "HTTP 403")));
    assertEquals(403, new RemoteException(403, "x").httpStatus());
  }

  @Test
  public void loaded_fabricas_combinanValorCacheYError() {
    Loaded<String> fresh = Loaded.fresh("a");
    assertEquals("a", fresh.value());
    assertFalse(fresh.isFromCache());
    assertNull(fresh.error());
    Loaded<String> cached = Loaded.cached("b", LoadError.OFFLINE);
    assertTrue(cached.isFromCache());
    assertEquals(LoadError.OFFLINE, cached.error());
    Loaded<String> failed = Loaded.failed(LoadError.SERVER);
    assertNull(failed.value());
    assertEquals(LoadError.SERVER, failed.error());
  }
}
