/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package compliancetool;

import javax.swing.*;
import java.awt.*;

public class GradientPanel extends JPanel {
    private Color startColor = new Color(10, 20, 14);  // #0A140E
    private Color endColor = new Color(26, 58, 36);    // #1A3A24
    private boolean horizontal = true;

    public GradientPanel() {
        setOpaque(true);
    }

    public GradientPanel(Color start, Color end) {
        this.startColor = start;
        this.endColor = end;
        setOpaque(true);
    }

    public void setGradientColors(Color start, Color end) {
        this.startColor = start;
        this.endColor = end;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        int w = getWidth();
        int h = getHeight();

        GradientPaint gradient;
        if (horizontal) {
            gradient = new GradientPaint(0, 0, startColor, w, 0, endColor);
        } else {
            gradient = new GradientPaint(0, 0, startColor, 0, h, endColor);
        }

        g2d.setPaint(gradient);
        g2d.fillRect(0, 0, w, h);
    }
}