/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package compliancetool;

import java.awt.AlphaComposite;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import javax.swing.JPanel;

/**
 *
 * @author louis
 */
public class FadePanel extends JPanel {
 
    private float alpha = 1f;
 
    public FadePanel() {
        setOpaque(false);
    }
 
    public FadePanel(LayoutManager layout) {
        super(layout);
        setOpaque(false);
    }
 
    /** Set transparency — 0.0 = invisible, 1.0 = fully visible */
    public void setAlpha(float alpha) {
        this.alpha = Math.max(0f, Math.min(1f, alpha));
        repaint();
    }
 
    public float getAlpha() {
        return alpha;
    }
 
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setComposite(AlphaComposite.getInstance(
            AlphaComposite.SRC_OVER, alpha
        ));
        super.paintComponent(g2);
        g2.dispose();
    }
 
    @Override
    protected void paintChildren(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setComposite(AlphaComposite.getInstance(
            AlphaComposite.SRC_OVER, alpha
        ));
        super.paintChildren(g2);
        g2.dispose();
    }
}
 