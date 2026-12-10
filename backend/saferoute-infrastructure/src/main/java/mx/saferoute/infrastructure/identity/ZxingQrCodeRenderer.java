package mx.saferoute.infrastructure.identity;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Base64;
import java.util.Map;
import javax.imageio.ImageIO;
import mx.saferoute.application.port.QrCodeRenderer;

/**
 * QR en PNG con ZXing (Apache 2.0). Corrección de errores M, margen de 4 módulos (el mínimo de la
 * norma) y 8 píxeles por módulo: unos 260 × 260 px para un enlace con el código de vinculación.
 */
public final class ZxingQrCodeRenderer implements QrCodeRenderer {

  private static final int PIXELS_PER_MODULE = 8;
  private static final int QUIET_ZONE_MODULES = 4;
  private static final int BLACK = 0xFF000000;
  private static final int WHITE = 0xFFFFFFFF;

  @Override
  public String toPngDataUri(String content) {
    BitMatrix modules = encode(content);
    int size = (modules.getWidth() + 2 * QUIET_ZONE_MODULES) * PIXELS_PER_MODULE;
    BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_BYTE_BINARY);
    for (int y = 0; y < size; y++) {
      for (int x = 0; x < size; x++) {
        int moduleX = x / PIXELS_PER_MODULE - QUIET_ZONE_MODULES;
        int moduleY = y / PIXELS_PER_MODULE - QUIET_ZONE_MODULES;
        boolean isDark =
            moduleX >= 0
                && moduleY >= 0
                && moduleX < modules.getWidth()
                && moduleY < modules.getHeight()
                && modules.get(moduleX, moduleY);
        image.setRGB(x, y, isDark ? BLACK : WHITE);
      }
    }
    return "data:image/png;base64," + Base64.getEncoder().encodeToString(png(image));
  }

  private static BitMatrix encode(String content) {
    try {
      // Tamaño 0: ZXing devuelve un módulo por punto, sin margen; el margen se agrega al pintar.
      return new QRCodeWriter()
          .encode(
              content,
              BarcodeFormat.QR_CODE,
              0,
              0,
              Map.of(
                  EncodeHintType.ERROR_CORRECTION,
                  ErrorCorrectionLevel.M,
                  EncodeHintType.MARGIN,
                  0));
    } catch (WriterException e) {
      throw new IllegalArgumentException("No se pudo generar el QR", e);
    }
  }

  private static byte[] png(BufferedImage image) {
    try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      ImageIO.write(image, "png", out);
      return out.toByteArray();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
