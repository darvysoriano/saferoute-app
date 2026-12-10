package mx.saferoute.application.port;

/** Imagen QR del contenido indicado, para que el tutor la muestre al dispositivo del menor. */
public interface QrCodeRenderer {

  /** PNG codificado como data URI ({@code data:image/png;base64,...}). */
  String toPngDataUri(String content);
}
