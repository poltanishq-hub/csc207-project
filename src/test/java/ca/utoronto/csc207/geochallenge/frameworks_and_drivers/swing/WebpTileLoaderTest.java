package ca.utoronto.csc207.geochallenge.frameworks_and_drivers.swing;

import com.sun.javafx.iio.ImageFrame;
import com.sun.javafx.iio.ImageStorage;
import java.io.ByteArrayInputStream;
import java.nio.ByteBuffer;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class WebpTileLoaderTest {
    @Test
    void webViewCanDecodeTheMapTileFormat() throws Exception {
        // A locally generated 2x2 solid red WebP.
        byte[] image = Base64.getDecoder().decode("UklGRhwAAABXRUJQVlA4TA8AAAAvAUAAAAcQ/Y/+ByKi/wEA");
        WebpTileLoader.install();
        ImageFrame[] frames = ImageStorage.loadAll(new ByteArrayInputStream(image), null, 0, 0, true, 1, false);
        assertEquals(1, frames.length);
        assertEquals(2, frames[0].getWidth());
        assertEquals(2, frames[0].getHeight());
        assertEquals(0xff0000ff, ((ByteBuffer) frames[0].getImageData()).getInt(0));
    }
}
