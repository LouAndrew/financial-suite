package simple_pos;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

public class RoundedImageIcon implements Icon {
    private final Image image;
    private final int width, height, arc;

    public RoundedImageIcon(Image image, int width, int height, int arc) {
        this.image = image;
        this.width = width;
        this.height = height;
        this.arc = arc;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setClip(new RoundRectangle2D.Float(x, y, width, height, arc, arc));
        g2.drawImage(image, x, y, width, height, c);
        g2.dispose();
    }

    @Override
    public int getIconWidth() { return width; }

    @Override
    public int getIconHeight() { return height; }
}