// RoundedBorder.java
package compliancetool;

import javax.swing.border.AbstractBorder;
import java.awt.*;

public class RoundedBorder extends AbstractBorder {

    private Color borderColor;
    private int   radius;
    private int   thickness;
    private Color fillColor;

    public RoundedBorder(Color borderColor, int radius, int thickness) {
        this.borderColor = borderColor;
        this.radius      = radius;
        this.thickness   = thickness;
        this.fillColor   = null;
    }

    // call this version to also fill the background
    public RoundedBorder(Color fillColor, Color borderColor,
                         int radius, int thickness) {
        this.fillColor   = fillColor;
        this.borderColor = borderColor;
        this.radius      = radius;
        this.thickness   = thickness;
    }

    @Override
    public void paintBorder(Component c, Graphics g,
                            int x, int y, int w, int h) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);

        // fill background if colour was given
        if (fillColor != null) {
            g2.setColor(fillColor);
            g2.fillRoundRect(x, y, w, h, radius, radius);
        }

        // draw border
        g2.setColor(borderColor);
        g2.setStroke(new BasicStroke(thickness));
        g2.drawRoundRect(x + thickness / 2,
                         y + thickness / 2,
                         w - thickness,
                         h - thickness,
                         radius, radius);
        g2.dispose();
    }

    @Override
    public Insets getBorderInsets(Component c) {
        return new Insets(radius / 2, radius / 2,
                          radius / 2, radius / 2);
    }

    // call this to change colour at runtime
    public void setBorderColor(Color c) {
        this.borderColor = c;
    }

    public void setFillColor(Color c) {
        this.fillColor = c;
    }
}