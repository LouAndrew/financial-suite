package compliancetool;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Window;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.table.JTableHeader;
import javax.swing.text.JTextComponent;

public final class ComplianceTheme {

    private static final Color BACKGROUND = new Color(0x111714);
    private static final Color SURFACE = new Color(0x19231D);
    private static final Color RAISED_SURFACE = new Color(0x202B25);
    private static final Color BORDER = new Color(0x2B3931);
    private static final Color FOREGROUND = new Color(0xEEF4F0);
    private static final Color MUTED = new Color(0xA3B1A8);
    private static final Color ACCENT = new Color(0x53D69A);
    private static final Color ACCENT_HOVER = new Color(0x6CE6AA);
    private static final Color SELECTION = new Color(0x244333);

    private ComplianceTheme() {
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
        UIManager.put("Button.background", RAISED_SURFACE);
        UIManager.put("Button.foreground", FOREGROUND);
        UIManager.put("Button.hoverBackground", new Color(0x2A3930));
        UIManager.put("Button.pressedBackground", ACCENT);
        UIManager.put("Button.borderColor", BORDER);
        UIManager.put("Button.focusedBorderColor", ACCENT);
        UIManager.put("Button.default.background", ACCENT);
        UIManager.put("Button.default.foreground", new Color(0x102017));
        UIManager.put("Button.default.hoverBackground", ACCENT_HOVER);
        UIManager.put("ToggleButton.background", RAISED_SURFACE);
        UIManager.put("ToggleButton.foreground", FOREGROUND);
        UIManager.put("ToggleButton.hoverBackground", new Color(0x2A3930));
        UIManager.put("ToggleButton.selectedBackground", SELECTION);
        UIManager.put("ToggleButton.selectedForeground", ACCENT_HOVER);

        UIManager.put("TextField.background", SURFACE);
        UIManager.put("TextField.foreground", FOREGROUND);
        UIManager.put("TextField.placeholderForeground", MUTED);
        UIManager.put("PasswordField.background", SURFACE);
        UIManager.put("PasswordField.foreground", FOREGROUND);
        UIManager.put("PasswordField.placeholderForeground", MUTED);
        UIManager.put("ComboBox.background", SURFACE);
        UIManager.put("ComboBox.foreground", FOREGROUND);
        UIManager.put("ComboBox.popupBackground", RAISED_SURFACE);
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
        window.setBackground(BACKGROUND);
        if (window instanceof javax.swing.RootPaneContainer rootPane) {
            rootPane.getContentPane().setBackground(BACKGROUND);
        }
        styleComponentTree(window);
    }

    private static void styleComponentTree(Component component) {
        Font font = component.getFont();
        if (font != null && AppFonts.REGULAR != null) {
            component.setFont(AppFonts.REGULAR.deriveFont(font.getStyle(), font.getSize2D()));
        }

        if (component instanceof GradientPanel gradientPanel) {
            gradientPanel.setGradientColors(BACKGROUND, new Color(0x173B2A));
        } else if (component instanceof RoundedPanel roundedPanel) {
            roundedPanel.setBackgroundColor(SURFACE);
            roundedPanel.setBorderColor(BORDER);
            roundedPanel.setCornerRadius(16);
        } else if (component instanceof javax.swing.JPanel panel
                && panel.isOpaque()) {
            panel.setBackground(BACKGROUND);
        }

        if (component instanceof JComponent swingComponent
                && swingComponent.getBorder() instanceof RoundedBorder roundedBorder) {
            roundedBorder.setBorderColor(BORDER);
            roundedBorder.setFillColor(SURFACE);
        }

        if (component instanceof JButton button) {
            button.setBackground(RAISED_SURFACE);
            button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        } else if (component instanceof JTextComponent textComponent) {
            textComponent.setBackground(SURFACE);
            textComponent.setForeground(FOREGROUND);
            textComponent.setCaretColor(ACCENT);
            textComponent.setSelectionColor(SELECTION);
            textComponent.setSelectedTextColor(FOREGROUND);
        } else if (component instanceof JTable table) {
            table.setBackground(BACKGROUND);
            table.setForeground(FOREGROUND);
            table.setSelectionBackground(SELECTION);
            table.setSelectionForeground(FOREGROUND);
            table.setGridColor(BORDER);
            table.setRowHeight(Math.max(table.getRowHeight(), 36));
            table.setIntercellSpacing(new Dimension(0, 0));
            table.setShowGrid(false);
            table.setFillsViewportHeight(true);
            JTableHeader header = table.getTableHeader();
            if (header != null) {
                header.setBackground(SURFACE);
                header.setForeground(MUTED);
                header.setPreferredSize(new Dimension(
                        header.getPreferredSize().width, 40));
                Font headerFont = header.getFont();
                if (headerFont != null && AppFonts.REGULAR != null) {
                    header.setFont(AppFonts.REGULAR.deriveFont(Font.BOLD,
                            headerFont.getSize2D()));
                }
            }
        } else if (component instanceof JScrollPane scrollPane) {
            scrollPane.getViewport().setBackground(BACKGROUND);
        }

        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                styleComponentTree(child);
            }
        }
    }
}
