/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package compliancetool;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Point;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 *
 * @author louis
 */
public class UIAnimator {
 
    // ~60fps tick rate
    private static final int   FPS       = 16;
 
    // Fade speed — 0.06f = ~272ms to complete
    // Increase for faster fade, decrease for slower
    private static final float FADE_STEP = 0.06f;
 
    // Easing strength — 0.15f gives a smooth deceleration
    // Increase toward 1.0f for snappier, decrease for floatier
    private static final float EASE      = 0.15f;
 
    // ─────────────────────────────────────────────
    // 1. FADE IN
    //    Animates a FadePanel from alpha 0 → 1
    //    Completes in ~272ms
    // ─────────────────────────────────────────────
    public static void fadeIn(FadePanel comp) {
        if (comp == null) return;
        comp.setAlpha(0f);
        comp.setVisible(true);
 
        Timer t = new Timer(FPS, null);
        t.addActionListener(e -> {
            float a = comp.getAlpha() + FADE_STEP;
            if (a >= 1f) {
                comp.setAlpha(1f);
                t.stop();
            } else {
                comp.setAlpha(a);
            }
        });
        t.setRepeats(true);
        t.start();
    }
 
    // ─────────────────────────────────────────────
    // 2. FADE OUT
    //    Animates a FadePanel from alpha 1 → 0
    //    then calls onDone (use to open next screen)
    //
    //    Example:
    //      UIAnimator.fadeOut(panel, () -> {
    //          new Login().setVisible(true);
    //          frame.dispose();
    //      });
    // ─────────────────────────────────────────────
    public static void fadeOut(FadePanel comp, Runnable onDone) {
        if (comp == null) return;
        comp.setAlpha(1f);
        comp.setVisible(true);
 
        Timer t = new Timer(FPS, null);
        t.addActionListener(e -> {
            float a = comp.getAlpha() - FADE_STEP;
            if (a <= 0f) {
                comp.setAlpha(0f);
                comp.setVisible(false);
                t.stop();
                if (onDone != null) {
                    SwingUtilities.invokeLater(onDone);
                }
            } else {
                comp.setAlpha(a);
            }
        });
        t.setRepeats(true);
        t.start();
    }
 
    // ─────────────────────────────────────────────
    // 3. SLIDE IN
    //    Slides any JComponent from an offset into
    //    its current position using easing.
    //
    //    REQUIRES: parent container uses null layout.
    //    direction: "left" | "right" | "top" | "bottom"
    // ─────────────────────────────────────────────
    public static void slideIn(JComponent comp, String direction) {
        if (comp == null || comp.getParent() == null) return;
 
        final int targetX = comp.getX();
        final int targetY = comp.getY();
 
        int startX = targetX;
        int startY = targetY;
        switch (direction.toLowerCase()) {
            case "left"   -> startX = targetX - 80;
            case "right"  -> startX = targetX + 80;
            case "top"    -> startY = targetY - 60;
            case "bottom" -> startY = targetY + 60;
        }
 
        comp.setLocation(startX, startY);
        comp.setVisible(true);
 
        final int[] cur = {startX, startY};
 
        Timer t = new Timer(FPS, null);
        t.addActionListener(e -> {
            cur[0] += (int) Math.ceil((targetX - cur[0]) * EASE);
            cur[1] += (int) Math.ceil((targetY - cur[1]) * EASE);
            comp.setLocation(cur[0], cur[1]);
 
            if (Math.abs(targetX - cur[0]) <= 1
             && Math.abs(targetY - cur[1]) <= 1) {
                comp.setLocation(targetX, targetY);
                t.stop();
            }
        });
        t.setRepeats(true);
        t.start();
    }
 
    // ─────────────────────────────────────────────
    // 4. SLIDE + FADE
    //    Combines slide and fade into one smooth motion.
    //    Best looking animation — use for screen entrances.
    //
    //    REQUIRES: FadePanel + null layout parent.
    //    direction: "left" | "right" | "top" | "bottom"
    // ─────────────────────────────────────────────
    public static void slideAndFade(FadePanel comp, String direction) {
        if (comp == null || comp.getParent() == null) return;
 
        final int targetX = comp.getX();
        final int targetY = comp.getY();
 
        int startX = targetX;
        int startY = targetY;
        switch (direction.toLowerCase()) {
            case "left"   -> startX = targetX - 80;
            case "right"  -> startX = targetX + 80;
            case "top"    -> startY = targetY - 60;
            case "bottom" -> startY = targetY + 60;
        }
 
        comp.setLocation(startX, startY);
        comp.setAlpha(0f);
        comp.setVisible(true);
 
        final int[]   cur   = {startX, startY};
        final float[] alpha = {0f};
 
        Timer t = new Timer(FPS, null);
        t.addActionListener(e -> {
            // slide with easing
            cur[0] += (int) Math.ceil((targetX - cur[0]) * EASE);
            cur[1] += (int) Math.ceil((targetY - cur[1]) * EASE);
            comp.setLocation(cur[0], cur[1]);
 
            // fade
            alpha[0] = Math.min(alpha[0] + FADE_STEP, 1f);
            comp.setAlpha(alpha[0]);
 
            boolean doneMoved = Math.abs(targetX - cur[0]) <= 1
                             && Math.abs(targetY - cur[1]) <= 1;
            boolean doneFaded = alpha[0] >= 1f;
 
            if (doneMoved && doneFaded) {
                comp.setLocation(targetX, targetY);
                comp.setAlpha(1f);
                t.stop();
            }
        });
        t.setRepeats(true);
        t.start();
    }
 
    // ─────────────────────────────────────────────
    // 5. STAGGER
    //    Runs slideAndFade on each panel in sequence,
    //    with a delay between each one.
    //
    //    Example — animate stat cards on dashboard load:
    //      UIAnimator.stagger(
    //          new FadePanel[]{card1, card2, card3, card4},
    //          "bottom", 100
    //      );
    // ─────────────────────────────────────────────
    public static void stagger(FadePanel[] comps,
                               String direction,
                               int delayBetweenMs) {
        if (comps == null) return;
        for (int i = 0; i < comps.length; i++) {
            final FadePanel c = comps[i];
            if (c == null) continue;
            Timer d = new Timer(i * delayBetweenMs, e -> slideAndFade(c, direction));
            d.setRepeats(false);
            d.start();
        }
    }
 
    // ─────────────────────────────────────────────
    // 6. SHAKE
    //    Shakes a component left and right.
    //    Use on text fields when validation fails.
    //
    //    Example:
    //      UIAnimator.shake(txtTIN);
    //      UIAnimator.shake(txtEmail);
    // ─────────────────────────────────────────────
    public static void shake(JComponent comp) {
        if (comp == null) return;
        final int   originX = comp.getX();
        final int   originY = comp.getY();
        final int[] offsets = {-8, 8, -6, 6, -4, 4, -2, 2, 0};
        final int[] index   = {0};
 
        Timer t = new Timer(45, null);
        t.addActionListener(e -> {
            if (index[0] >= offsets.length) {
                comp.setLocation(originX, originY);
                t.stop();
                return;
            }
            comp.setLocation(originX + offsets[index[0]], originY);
            index[0]++;
        });
        t.setRepeats(true);
        t.start();
    }
 
    // ─────────────────────────────────────────────
    // 7. COLOUR TRANSITION
    //    Smoothly animates the background colour of
    //    any JComponent from one colour to another.
    //
    //    Example — nav button active state change:
    //      UIAnimator.colorTransition(
    //          btnDashboard,
    //          new Color(0x1A2420),   // inactive
    //          new Color(0x1F3D2A)    // active
    //      );
    // ─────────────────────────────────────────────
    public static void colorTransition(JComponent comp,
                                       Color from,
                                       Color to) {
        if (comp == null || from == null || to == null) return;
        final float[] progress = {0f};
 
        Timer t = new Timer(FPS, null);
        t.addActionListener(e -> {
            progress[0] = Math.min(progress[0] + 0.08f, 1f);
            float p = progress[0];
 
            int r = Math.max(0, Math.min(255,
                (int)(from.getRed()   + (to.getRed()   - from.getRed())   * p)));
            int g = Math.max(0, Math.min(255,
                (int)(from.getGreen() + (to.getGreen() - from.getGreen()) * p)));
            int b = Math.max(0, Math.min(255,
                (int)(from.getBlue()  + (to.getBlue()  - from.getBlue())  * p)));
 
            comp.setBackground(new Color(r, g, b));
            comp.repaint();
 
            if (progress[0] >= 1f) t.stop();
        });
        t.setRepeats(true);
        t.start();
    }
 
    // ─────────────────────────────────────────────
    // 8. COUNT UP
    //    Animates a JLabel counting from 0 up to a
    //    target number. Perfect for dashboard stat cards.
    //
    //    Example:
    //      UIAnimator.countUp(lblThisMonth,    142, "",      "");
    //      UIAnimator.countUp(lblSubmitted,    139, "",      "");
    //      UIAnimator.countUp(lblVatLiability, 4200000, "UGX ", "");
    // ─────────────────────────────────────────────
    public static void countUp(JLabel label,
                               int targetValue,
                               String prefix,
                               String suffix) {
        if (label == null) return;
        final String pre = (prefix != null) ? prefix : "";
        final String suf = (suffix != null) ? suffix : "";
        final int[]  cur = {0};
        final int    step = Math.max(1, targetValue / 40);
 
        Timer t = new Timer(FPS, null);
        t.addActionListener(e -> {
            cur[0] = Math.min(cur[0] + step, targetValue);
            label.setText(pre + cur[0] + suf);
            if (cur[0] >= targetValue) {
                label.setText(pre + targetValue + suf);
                t.stop();
            }
        });
        t.setRepeats(true);
        t.start();
    }
 
    // ─────────────────────────────────────────────
    // 9. PULSE
    //    Brief grow then shrink on any JComponent.
    //    Call after countUp finishes to draw attention.
    //
    //    Example:
    //      UIAnimator.countUp(lbl, 142, "", "");
    //      UIAnimator.delay(700, () -> UIAnimator.pulse(lbl));
    // ─────────────────────────────────────────────
    public static void pulse(JComponent comp) {
        if (comp == null) return;
        final int origW = comp.getWidth();
        final int origH = comp.getHeight();
        final int origX = comp.getX();
        final int origY = comp.getY();
        final int padX  = 6;
        final int padY  = 3;
 
        // grow
        comp.setSize(origW + padX, origH + padY);
        comp.setLocation(origX - padX / 2, origY - padY / 2);
        comp.repaint();
 
        // shrink back after 130ms
        Timer t = new Timer(130, e -> {
            comp.setSize(origW, origH);
            comp.setLocation(origX, origY);
            comp.repaint();
        });
        t.setRepeats(false);
        t.start();
    }
 
    // ─────────────────────────────────────────────
    // 10. DELAY
    //     Run any code after a delay in milliseconds.
    //     Use to chain animations together cleanly.
    //
    //     Example — stagger stat card count-ups:
    //       UIAnimator.countUp(lbl1, 50, "", "");
    //       UIAnimator.delay(200, () -> UIAnimator.countUp(lbl2, 4200000, "UGX ", ""));
    //       UIAnimator.delay(400, () -> UIAnimator.countUp(lbl3, 139, "", ""));
    //       UIAnimator.delay(600, () -> UIAnimator.countUp(lbl4, 5, "", ""));
    // ─────────────────────────────────────────────
    public static void delay(int ms, Runnable action) {
        if (action == null) return;
        Timer t = new Timer(ms, e -> action.run());
        t.setRepeats(false);
        t.start();
    }
}
