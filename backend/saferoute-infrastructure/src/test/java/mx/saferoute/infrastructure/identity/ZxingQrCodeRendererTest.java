package mx.saferoute.infrastructure.identity;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.Base64;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("RF-015")
class ZxingQrCodeRendererTest {

  private static final String PREFIX = "data:image/png;base64,";

  private final ZxingQrCodeRenderer renderer = new ZxingQrCodeRenderer();

  @Test
  void toPngDataUri_enlaceDeVinculacion_produceUnPngQueSeLeeConElMismoContenido() throws Exception {
    String dataUri = renderer.toPngDataUri("saferoute://pair?code=482913");

    assertThat(dataUri).startsWith(PREFIX);
    BufferedImage image =
        ImageIO.read(
            new ByteArrayInputStream(
                Base64.getDecoder().decode(dataUri.substring(PREFIX.length()))));
    assertThat(image.getWidth()).isEqualTo(image.getHeight()).isBetween(200, 400);
    int[] pixels =
        image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    Result decoded =
        new QRCodeReader()
            .decode(
                new BinaryBitmap(
                    new HybridBinarizer(
                        new RGBLuminanceSource(image.getWidth(), image.getHeight(), pixels))));

    assertThat(decoded.getText()).isEqualTo("saferoute://pair?code=482913");
  }
}
