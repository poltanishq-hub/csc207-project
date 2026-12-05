package ca.utoronto.csc207.geochallenge.frameworks_and_drivers.swing;

import com.sun.javafx.iio.*;
import com.sun.javafx.iio.common.ImageDescriptor;
import com.sun.javafx.iio.common.ImageLoaderImpl;
import com.sun.javafx.iio.common.ImageTools;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

/** Connects the WebP ImageIO reader to the JavaFX 17 image loader used by WebView. */
final class WebpTileLoader extends ImageLoaderImpl {
    private static final ImageFormatDescription FORMAT = new ImageDescriptor("WebP", new String[]{"webp"},
            new ImageFormatDescription.Signature[]{
                new ImageFormatDescription.Signature("RIFF".getBytes(StandardCharsets.US_ASCII))
            });
    private final InputStream input;

    private WebpTileLoader(InputStream input) {
        super(FORMAT);
        this.input = input;
    }

    static void install() {
        ImageStorage.addImageLoaderFactory(new ImageLoaderFactory() {
            public ImageFormatDescription getFormatDescription() { return FORMAT; }
            public ImageLoader createImageLoader(InputStream input) { return new WebpTileLoader(input); }
        });
    }

    @Override
    public ImageFrame load(int index, int width, int height, boolean preserveRatio, boolean smooth)
            throws IOException {
        if (index != 0) return null;
        BufferedImage image = ImageIO.read(new MemoryCacheImageInputStream(input));
        if (image == null) throw new IOException("Unreadable WebP image.");
        int w = image.getWidth();
        int h = image.getHeight();
        ImageMetadata metadata = new ImageMetadata(null, true, null, null, null, null, null,
                w, h, null, null, null);
        updateImageMetadata(metadata);
        ByteBuffer rgba = ByteBuffer.allocate(w * h * 4);
        for (int argb : image.getRGB(0, 0, w, h, null, 0, w)) {
            rgba.putInt((argb << 8) | (argb >>> 24));
        }
        rgba.flip();
        ImageFrame frame = new ImageFrame(ImageStorage.ImageType.RGBA, rgba, w, h, w * 4, null, metadata);
        int[] size = ImageTools.computeDimensions(w, h, width, height, preserveRatio);
        return size[0] == w && size[1] == h ? frame : ImageTools.scaleImageFrame(frame, size[0], size[1], smooth);
    }

    @Override
    public void dispose() {
        // WebView owns the input stream.
    }
}
