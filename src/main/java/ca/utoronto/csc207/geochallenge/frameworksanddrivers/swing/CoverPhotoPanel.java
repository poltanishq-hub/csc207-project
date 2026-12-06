package ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;
import javax.swing.JPanel;

/** Crops the cover photograph to its container and shades the lower caption area. */
final class CoverPhotoPanel extends JPanel {
  private static final BufferedImage IMAGE = readImage();

  CoverPhotoPanel() {
    super(new BorderLayout());
    setBackground(AtlasTheme.INK);
  }

  private static BufferedImage readImage() {
    try (InputStream stream = CoverPhotoPanel.class.getResourceAsStream("/images/toronto.png")) {
      return stream == null ? null : ImageIO.read(stream);
    } catch (IOException unreadable) {
      return null;
    }
  }

  @Override
  protected void paintComponent(Graphics graphics) {
    super.paintComponent(graphics);
    Graphics2D g = (Graphics2D) graphics.create();
    try {
      int w = getWidth();
      int h = getHeight();
      if (IMAGE != null) {
        double scale = Math.max((double) w / IMAGE.getWidth(), (double) h / IMAGE.getHeight());
        int width = (int) Math.ceil(IMAGE.getWidth() * scale);
        int height = (int) Math.ceil(IMAGE.getHeight() * scale);
        g.setRenderingHint(
            RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        // Keep the tower in frame when the portrait is cropped for the wide Home banner.
        int top = (h - height) / 8;
        g.drawImage(IMAGE, (w - width) / 2, top, width, height, null);
      }
      g.setPaint(
          new GradientPaint(0, h * .21f, new Color(9, 30, 27, 0), 0, h, new Color(8, 29, 27, 232)));
      g.fillRect(0, 0, w, h);
    } finally {
      g.dispose();
    }
  }
}
