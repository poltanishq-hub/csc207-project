package ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing;

import com.formdev.flatlaf.FlatLightLaf;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.table.TableCellRenderer;

/** The desktop palette, typography and controls shared by the game screens. */
public final class AtlasTheme {
  /** Warm paper background behind the main content. */
  public static final Color PAPER = new Color(0xF7F6EF);

  /** Dark ink used on paper and behind light text. */
  public static final Color INK = new Color(0x163B36);

  /** Secondary text on light surfaces. */
  public static final Color MUTED = new Color(0x4F655F);

  /** Primary interaction colour. */
  public static final Color GREEN = new Color(0x166452);

  /** Light rules and table outlines. */
  public static final Color LINE = new Color(0xCDD7CF);

  static final Color ERROR = new Color(0xA33328);

  private AtlasTheme() {}

  /** Installs the desktop look and feel before Swing creates any application widgets. */
  public static void install() {
    FlatLightLaf.setup();
    UIManager.put("defaultFont", new Font(Font.SANS_SERIF, Font.PLAIN, 14));
    UIManager.put("Panel.background", PAPER);
    UIManager.put("Label.foreground", INK);
    UIManager.put("Button.foreground", INK);
    UIManager.put("Button.background", Color.WHITE);
    UIManager.put("Button.arc", 12);
    UIManager.put("Button.margin", new Insets(7, 15, 7, 15));
    UIManager.put("Button.borderColor", LINE);
    UIManager.put("Component.arc", 10);
    UIManager.put("Component.focusColor", GREEN);
    UIManager.put("Component.focusWidth", 2);
    UIManager.put("TextComponent.arc", 10);
    UIManager.put("TextField.margin", new Insets(6, 10, 6, 10));
    UIManager.put("PasswordField.margin", new Insets(6, 10, 6, 10));
    UIManager.put("TableHeader.background", new Color(0xE8EEE6));
    UIManager.put("TableHeader.foreground", INK);
    UIManager.put("TableHeader.height", 38);
    UIManager.put("Table.alternateRowColor", new Color(0xF4F7F1));
    UIManager.put("Table.cellMargins", new Insets(0, 8, 0, 8));
    UIManager.put("TableHeader.cellMargins", new Insets(0, 8, 0, 8));
    UIManager.put("Table.selectionBackground", new Color(0xCDE6D7));
    UIManager.put("Table.selectionForeground", INK);
  }

  /**
   * Applies the display type used for page titles and scores.
   *
   * @param label label to style
   * @param size display font size in points
   */
  public static void heading(JLabel label, int size) {
    label.setFont(new Font(Font.SERIF, Font.BOLD, size));
    label.setForeground(INK);
  }

  /**
   * Marks a screen's main action using the filled accent button style.
   *
   * @param button primary action on the screen
   */
  public static void primary(JButton button) {
    button.putClientProperty(
        "FlatLaf.style",
        "background: #166452; foreground: #ffffff; borderColor: #166452;"
            + " hoverBackground: #105341; pressedBackground: #0b4738;"
            + " focusedBackground: #166452; focusedBorderColor: #09453b");
    button.setFont(button.getFont().deriveFont(Font.BOLD));
  }

  /**
   * Applies consistent page margins and the paper surface.
   *
   * @param panel screen to style
   */
  public static void page(JPanel panel) {
    panel.setBackground(PAPER);
    panel.setBorder(BorderFactory.createEmptyBorder(24, 28, 22, 28));
  }

  /**
   * Creates the shared results table surface, including its scrollable header and body.
   *
   * @param table table to display
   * @return scrollable table surface
   */
  public static JScrollPane tablePane(JTable table) {
    table.setRowHeight(38);
    table.setShowGrid(false);
    table.setIntercellSpacing(new Dimension(0, 0));
    table.setFillsViewportHeight(true);
    table.getTableHeader().setFont(table.getFont().deriveFont(Font.BOLD));
    TableCellRenderer header = table.getTableHeader().getDefaultRenderer();
    if (header instanceof JLabel) {
      ((JLabel) header).setHorizontalAlignment(SwingConstants.LEADING);
    }
    JScrollPane pane = new JScrollPane(table);
    pane.setBorder(BorderFactory.createLineBorder(LINE));
    pane.getViewport().setBackground(Color.WHITE);
    return pane;
  }
}
