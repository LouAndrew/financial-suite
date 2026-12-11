package simple_pos;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Window;
import javax.swing.JButton;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.table.JTableHeader;

public final class AppTheme {
    private static final Color BACKGROUND = new Color(0x111714);
    private static final Color SURFACE = new Color(0x19231D);
    private static final Color SURFACE_RAISED = new Color(0x202B25);
    private static final Color BORDER = new Color(0x2B3931);
    private static final Color FOREGROUND = new Color(0xEEF4F0);
    private static final Color MUTED = new Color(0xA3B1A8);
    private static final Color ACCENT = new Color(0x53D69A);
    private static final Color ACCENT_HOVER = new Color(0x6CE6AA);
    private static final Color SELECTION = new Color(0x244333);

    private AppTheme() {
    }

    public static void setup() {
        UIManager.put("defaultFont", AppFonts.regular(13f));
        UIManager.put("background", BACKGROUND);
        UIManager.put("foreground", FOREGROUND);
        UIManager.put("disabledBackground", SURFACE);
        UIManager.put("disabledForeground", MUTED);
        UIManager.put("selectionBackground", SELECTION);
        UIManager.put("selectionForeground", FOREGROUND);

        UIManager.put("Component.focusWidth", 2);
        UIManager.put("Component.innerFocusWidth", 0);
        UIManager.put("Component.focusColor", ACCENT);
        UIManager.put("Component.borderColor", BORDER);
        UIManager.put("Component.focusedBorderColor", ACCENT);
        UIManager.put("Component.arc", 12);
        UIManager.put("Button.arc", 12);
        UIManager.put("TextField.arc", 10);
        UIManager.put("PasswordField.arc", 10);
        UIManager.put("TextArea.arc", 10);
        UIManager.put("ScrollPane.arc", 10);
        UIManager.put("Popup.dropShadowBorder", true);

        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("Panel.foreground", FOREGROUND);
        UIManager.put("Label.foreground", FOREGROUND);
        UIManager.put("Button.background", SURFACE_RAISED);
        UIManager.put("Button.foreground", FOREGROUND);
        UIManager.put("Button.hoverBackground", new Color(0x2A3930));
        UIManager.put("Button.pressedBackground", ACCENT);
        UIManager.put("Button.borderColor", BORDER);
        UIManager.put("Button.focusedBorderColor", ACCENT);
        UIManager.put("Button.default.background", ACCENT);
        UIManager.put("Button.default.foreground", new Color(0x102017));
        UIManager.put("Button.default.hoverBackground", ACCENT_HOVER);
        UIManager.put("ToggleButton.background", SURFACE_RAISED);
        UIManager.put("ToggleButton.foreground", FOREGROUND);
        UIManager.put("ToggleButton.hoverBackground", new Color(0x2A3930));
        UIManager.put("ToggleButton.selectedBackground", SELECTION);
        UIManager.put("ToggleButton.selectedForeground", ACCENT_HOVER);

        UIManager.put("TextField.background", SURFACE);
        UIManager.put("TextField.foreground", FOREGROUND);
        UIManager.put("TextField.placeholderForeground", MUTED);
        UIManager.put("TextField.focusedBorderColor", ACCENT);
        UIManager.put("PasswordField.background", SURFACE);
        UIManager.put("PasswordField.foreground", FOREGROUND);
        UIManager.put("PasswordField.placeholderForeground", MUTED);
        UIManager.put("ComboBox.background", SURFACE);
        UIManager.put("ComboBox.foreground", FOREGROUND);
        UIManager.put("ComboBox.popupBackground", SURFACE_RAISED);
        UIManager.put("ComboBox.selectionBackground", SELECTION);
        UIManager.put("ComboBox.selectionForeground", FOREGROUND);

        UIManager.put("Table.background", BACKGROUND);
        UIManager.put("Table.foreground", FOREGROUND);
        UIManager.put("Table.alternateRowColor", SURFACE);
        UIManager.put("Table.selectionBackground", SELECTION);
        UIManager.put("Table.selectionForeground", FOREGROUND);
        UIManager.put("Table.gridColor", BORDER);
        UIManager.put("TableHeader.background", SURFACE);
        UIManager.put("TableHeader.foreground", MUTED);
        UIManager.put("TableHeader.separatorColor", BORDER);
        UIManager.put("ScrollPane.background", BACKGROUND);
        UIManager.put("ScrollPane.borderColor", BORDER);
        UIManager.put("ScrollBar.thumb", BORDER);
        UIManager.put("ScrollBar.thumbHoverColor", ACCENT);
        UIManager.put("ProgressBar.foreground", ACCENT);
    }

    public static void styleWindow(Window window) {
        if (window instanceof javax.swing.RootPaneContainer rootPaneContainer) {
            rootPaneContainer.getContentPane().setBackground(BACKGROUND);
        }
        styleComponentTree(window);
    }

    public static void styleComponentTree(Component component) {
        Font font = component.getFont();
        if (font != null && AppFonts.REGULAR != null) {
            component.setFont(AppFonts.REGULAR.deriveFont(font.getStyle(), font.getSize2D()));
        }

        if (component instanceof JButton) {
            component.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        if (component instanceof JTable table) {
            table.setRowHeight(Math.max(table.getRowHeight(), 36));
            table.setIntercellSpacing(new Dimension(0, 0));
            table.setShowGrid(false);
            table.setFillsViewportHeight(true);
            JTableHeader header = table.getTableHeader();
            if (header != null) {
                header.setPreferredSize(new Dimension(header.getPreferredSize().width, 40));
                Font headerFont = header.getFont();
                if (headerFont != null && AppFonts.REGULAR != null) {
                    header.setFont(AppFonts.REGULAR.deriveFont(Font.BOLD, headerFont.getSize2D()));
                }
            }
        }
        if (component instanceof JScrollPane scrollPane) {
            scrollPane.getViewport().setBackground(BACKGROUND);
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                styleComponentTree(child);
            }
        }
    }
}
