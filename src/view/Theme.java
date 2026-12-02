package view;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.ui.FlatLineBorder;

import javax.swing.JButton;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Insets;
import java.awt.LayoutManager;

public final class Theme {
    static final Color BACKGROUND = Color.decode("#F1F5F3");
    static final Color SURFACE = Color.WHITE;
    static final Color INK = Color.decode("#172823");
    static final Color MUTED = Color.decode("#52655E");
    static final Color LINE = Color.decode("#DCE6E1");
    static final Color ACCENT = Color.decode("#11634F");
    static final Color ACCENT_LIGHT = Color.decode("#E2F1EB");
    static final Color HERO = Color.decode("#123E35");
    static final Color ERROR = Color.decode("#A02735");

    private Theme() {}

    public static void install() {
        FlatLightLaf.setup();
        UIManager.put("defaultFont", UIManager.getFont("Label.font").deriveFont(13f));
        UIManager.put("Component.accentColor", ACCENT);
        UIManager.put("Component.focusColor", Color.decode("#82B9A8"));
        UIManager.put("Component.focusedBorderColor", ACCENT);
        UIManager.put("Component.arc", 14);
        UIManager.put("Button.arc", 14);
        UIManager.put("TextComponent.arc", 14);
        UIManager.put("TextField.margin", new Insets(5, 10, 5, 10));
        UIManager.put("ComboBox.padding", new Insets(4, 9, 4, 9));
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("Label.foreground", INK);
        UIManager.put("Table.background", SURFACE);
        UIManager.put("Table.alternateRowColor", Color.decode("#F7FAF8"));
        UIManager.put("Table.selectionBackground", ACCENT_LIGHT);
        UIManager.put("Table.selectionForeground", INK);
        UIManager.put("TableHeader.background", Color.decode("#EDF4F0"));
        UIManager.put("TableHeader.foreground", MUTED);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.gridColor", LINE);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("TabbedPane.underlineColor", ACCENT);
        UIManager.put("TabbedPane.inactiveUnderlineColor", ACCENT);
        UIManager.put("ProgressBar.foreground", ACCENT);
    }

    static JButton button(String text) {
        JButton button = new JButton(text);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setMargin(new Insets(9, 14, 9, 14));
        return button;
    }

    static JButton primary(String text) {
        JButton button = button(text);
        button.putClientProperty(FlatClientProperties.STYLE,
                "background: #11634F; foreground: #FFFFFF; hoverBackground: #105A48; pressedBackground: #0C493B;"
                        + " focusedBackground: #11634F; default.background: #11634F; default.foreground: #FFFFFF");
        return button;
    }

    static JPanel panel(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    static JPanel card(LayoutManager layout, int padding) {
        JPanel panel = new JPanel(layout);
        styleCard(panel, padding);
        return panel;
    }

    static void styleCard(JPanel panel, int padding) {
        panel.setBackground(SURFACE);
        panel.putClientProperty(FlatClientProperties.STYLE, "arc: 22");
        panel.setBorder(new FlatLineBorder(new Insets(padding, padding, padding, padding), LINE, 1, 22));
    }

    static JPanel iconTile(Glyph glyph) {
        JPanel tile = new JPanel(new BorderLayout());
        tile.putClientProperty(FlatClientProperties.STYLE, "arc: 12");
        tile.setBackground(ACCENT_LIGHT);
        tile.setBorder(BorderFactory.createEmptyBorder(7, 7, 7, 7));
        tile.add(new JLabel(glyph.icon(ACCENT), SwingConstants.CENTER));
        return tile;
    }

    static JLabel heading(String text, String style) {
        JLabel label = new JLabel(text);
        label.putClientProperty(FlatClientProperties.STYLE_CLASS, style);
        return label;
    }

    static JLabel muted(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(MUTED);
        return label;
    }
}
