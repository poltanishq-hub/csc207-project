package ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing;

import java.awt.Graphics;
import java.text.NumberFormat;
import java.text.ParsePosition;
import javax.swing.table.DefaultTableCellRenderer;

/** Shows the exact score with a proportional bar underneath for quick comparisons. */
public final class ScoreCellRenderer extends DefaultTableCellRenderer {
  private final int maximum;
  private final NumberFormat numbers = NumberFormat.getIntegerInstance();
  private double fraction;

  /**
   * Creates a renderer for a column whose scores share an upper bound.
   *
   * @param maximum maximum points for this column
   */
  public ScoreCellRenderer(int maximum) {
    this.maximum = maximum;
  }

  @Override
  protected void setValue(Object value) {
    super.setValue(value);
    Number score =
        value instanceof Number ? (Number) value : numbers.parse(getText(), new ParsePosition(0));
    fraction = score == null ? 0 : Math.min(1, Math.max(0, score.doubleValue() / maximum));
  }

  @Override
  protected void paintComponent(Graphics g) {
    super.paintComponent(g);
    int width = Math.max(0, getWidth() - 16);
    g.setColor(AtlasTheme.LINE);
    g.fillRoundRect(8, getHeight() - 6, width, 3, 3, 3);
    g.setColor(AtlasTheme.GREEN);
    g.fillRoundRect(8, getHeight() - 6, (int) Math.round(width * fraction), 3, 3, 3);
  }
}
