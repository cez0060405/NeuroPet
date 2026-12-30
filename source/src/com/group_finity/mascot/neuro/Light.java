package com.group_finity.mascot.neuro;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.BasicFormattedTextFieldUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicScrollPaneUI;
import javax.swing.plaf.basic.BasicSliderUI;
import javax.swing.plaf.basic.BasicSpinnerUI;
import javax.swing.plaf.basic.BasicTextAreaUI;
import javax.swing.plaf.basic.BasicTextFieldUI;
import javax.swing.plaf.basic.ComboPopup;
import javax.swing.text.JTextComponent;

/** Light look for the controls in our own windows, whatever the pet's theme is (its dark theme paints them black). */
final class Light {
    private Light() {}

    static final Color EDGE = new Color(0x2A, 0x26, 0x30), PICK = new Color(0x4A, 0x2C, 0x38), GROOVE = new Color(0x24, 0x1F, 0x28);

    private static void colours(JTextComponent f) {
        f.setOpaque(true);
        f.setBackground(NeuroSettings.SURF2);
        f.setForeground(NeuroSettings.TEXT);
        f.setCaretColor(NeuroSettings.ACCENT_DARK);
        f.setSelectionColor(PICK);
        f.setSelectedTextColor(NeuroSettings.TEXT);
    }

    static Border edge(int top, int left, int bottom, int right) {
        return BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(EDGE, 1, true), new EmptyBorder(top, left, bottom, right));
    }

    static JTextField field(JTextField f) {
        f.setUI(new BasicTextFieldUI());
        colours(f);
        f.setBorder(edge(5, 8, 5, 8));
        return f;
    }

    static JTextArea area(JTextArea a) {
        a.setUI(new BasicTextAreaUI());
        colours(a);
        a.setBorder(new EmptyBorder(5, 7, 5, 7));
        return a;
    }

    static JSpinner spinner(JSpinner s) {
        s.setUI(new BasicSpinnerUI() {
            @Override protected Component createNextButton() { JButton b = new Arrow(true, true, 22, 14); installNextButtonListeners(b); return b; }
            @Override protected Component createPreviousButton() { JButton b = new Arrow(false, true, 22, 14); installPreviousButtonListeners(b); return b; }
        });
        s.setOpaque(true);
        s.setBackground(NeuroSettings.SURF2);
        s.setBorder(edge(1, 0, 1, 1));
        JComponent ed = s.getEditor();
        ed.setOpaque(true);
        ed.setBackground(NeuroSettings.SURF2);
        if (ed instanceof JSpinner.DefaultEditor) {
            JFormattedTextField f = ((JSpinner.DefaultEditor) ed).getTextField();
            f.setUI(new BasicFormattedTextFieldUI());
            colours(f);
            f.setFont(s.getFont());
            f.setBorder(new EmptyBorder(0, 8, 0, 6));
        }
        return s;
    }

    static <E> JComboBox<E> combo(JComboBox<E> b) {
        b.setUI(new BasicComboBoxUI() {
            @Override protected JButton createArrowButton() { return new Arrow(false, false, 26, 26); }
            @Override public void paintCurrentValueBackground(Graphics g, Rectangle r, boolean focus) { g.setColor(NeuroSettings.SURF2); g.fillRect(r.x, r.y, r.width, r.height); }
            @Override public void paintCurrentValue(Graphics g, Rectangle r, boolean focus) { super.paintCurrentValue(g, r, false); }
            @Override protected ComboPopup createPopup() {
                BasicComboPopup p = new BasicComboPopup(comboBox) {
                    @Override protected JScrollPane createScroller() { return scroll(super.createScroller(), NeuroSettings.SURF); }
                };
                p.setBorder(BorderFactory.createLineBorder(EDGE, 1));
                return p;
            }
        });
        b.setOpaque(true);
        b.setBackground(NeuroSettings.SURF2);
        b.setForeground(NeuroSettings.TEXT);
        b.setBorder(edge(0, 0, 0, 0));
        b.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object v, int i, boolean sel, boolean focus) {
                JLabel l = (JLabel) super.getListCellRendererComponent(list, v, i, sel, false);
                l.setOpaque(true);
                l.setBorder(new EmptyBorder(4, 8, 4, 8));
                l.setBackground(sel && i >= 0 ? PICK : NeuroSettings.SURF);
                l.setForeground(NeuroSettings.TEXT);
                return l;
            }
        });
        if (b.isEditable() && b.getEditor().getEditorComponent() instanceof JTextField) {
            JTextField f = (JTextField) b.getEditor().getEditorComponent();
            f.setUI(new BasicTextFieldUI());
            colours(f);
            f.setFont(b.getFont());
            f.setBorder(new EmptyBorder(0, 8, 0, 4));
        }
        return b;
    }

    static JSlider slider(JSlider s) {
        s.setUI(new BasicSliderUI(s) {
            @Override protected Dimension getThumbSize() { return new Dimension(16, 16); }
            @Override public void paintFocus(Graphics g) { }
            @Override public void paintTrack(Graphics g0) {
                Graphics2D g = smooth(g0);
                int y = trackRect.y + trackRect.height / 2 - 3;
                g.setPaint(new GradientPaint(trackRect.x, 0, GROOVE, trackRect.x + trackRect.width, 0, new Color(0x3A, 0x2E, 0x3A)));
                g.fillRoundRect(trackRect.x, y, trackRect.width, 6, 6, 6);
                g.setPaint(new GradientPaint(trackRect.x, 0, NeuroSettings.ACCENT, trackRect.x + trackRect.width, 0, NeuroSettings.MAUVE));
                g.fillRoundRect(trackRect.x, y, Math.max(6, thumbRect.x + thumbRect.width / 2 - trackRect.x), 6, 6, 6);
                g.dispose();
            }
            @Override public void paintThumb(Graphics g0) {
                Graphics2D g = smooth(g0);
                g.setColor(new Color(0, 0, 0, 90));
                g.fillOval(thumbRect.x, thumbRect.y + 2, 16, 14);
                g.setPaint(new GradientPaint(thumbRect.x, thumbRect.y, new Color(0x1E, 0x1B, 0x24), thumbRect.x + 15, thumbRect.y + 15, new Color(0x2A, 0x26, 0x30)));
                g.fillOval(thumbRect.x + 1, thumbRect.y + 1, 14, 14);
                g.setPaint(new GradientPaint(thumbRect.x, thumbRect.y, NeuroSettings.ACCENT, thumbRect.x + 15, thumbRect.y + 15, NeuroSettings.MAUVE));
                g.setStroke(new BasicStroke(2f));
                g.drawOval(thumbRect.x + 1, thumbRect.y + 1, 14, 14);
                g.setColor(NeuroSettings.ACCENT);
                paintHeart(g, thumbRect.x + 8, thumbRect.y + 8.5, 3.2);
                g.dispose();
            }
        });
        s.setOpaque(false);
        return s;
    }

    /** No border, thin rounded scroll bars. */
    static JScrollPane scroll(JScrollPane sp, Color bg) {
        sp.setUI(new BasicScrollPaneUI());
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setViewportBorder(null);
        sp.setBackground(bg);
        sp.getViewport().setBackground(bg);
        for (JScrollBar b : new JScrollBar[]{sp.getVerticalScrollBar(), sp.getHorizontalScrollBar()}) {
            if (b == null) continue;                 // drop-down lists have no horizontal bar
            b.setUI(new SlimBar(bg));
            b.setPreferredSize(new Dimension(8, 8));
            b.setBorder(null);
            b.setOpaque(false);
        }
        return sp;
    }

    static Graphics2D smooth(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g;
    }

    /** Small arrow for spinners and drop-down lists. */
    private static final class Arrow extends JButton {
        final boolean up, rim;
        /** {@code rim}: draws the outer edge itself (the theme lets spinner buttons cover the spinner's border). */
        Arrow(boolean up, boolean rim, int w, int h) {
            this.up = up;
            this.rim = rim;
            setPreferredSize(new Dimension(w, h));
            setMinimumSize(new Dimension(w, h));
            setBorder(null);
            setFocusable(false);
            setOpaque(false);
            setContentAreaFilled(false);
            setRolloverEnabled(true);
        }
        @Override public void updateUI() { setUI(new BasicButtonUI()); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = smooth(g0);
            g.setColor(getModel().isPressed() ? PICK : getModel().isRollover() ? new Color(0x2A, 0x26, 0x30) : new Color(0x1E, 0x1B, 0x24));
            g.fillRect(0, 0, getWidth(), getHeight());
            if (rim) {
                g.setColor(EDGE);
                g.fillRect(getWidth() - 1, 0, 1, getHeight());
                g.fillRect(0, up ? 0 : getHeight() - 1, getWidth(), 1);
            }
            g.setColor(isEnabled() ? NeuroSettings.ACCENT : EDGE);
            g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int x = getWidth() / 2, y = getHeight() / 2, d = up ? 2 : -2;
            g.drawPolyline(new int[]{x - 4, x, x + 4}, new int[]{y + d, y - d, y + d}, 3);
            g.dispose();
        }
    }

    /** A small heart, centre (cx, cy), roughly {@code r} across. */
    static void paintHeart(Graphics2D g, double cx, double cy, double r) {
        java.awt.geom.Path2D.Double p = new java.awt.geom.Path2D.Double();
        p.moveTo(cx, cy + r * 0.9);
        p.curveTo(cx - r * 1.2, cy - r * 0.1, cx - r * 0.75, cy - r * 1.0, cx, cy - r * 0.35);
        p.curveTo(cx + r * 0.75, cy - r * 1.0, cx + r * 1.2, cy - r * 0.1, cx, cy + r * 0.9);
        p.closePath();
        g.fill(p);
    }

    /** Thin candy scroll bar without arrow buttons: a pink heart on the thumb. */
    static final class SlimBar extends BasicScrollBarUI {
        final Color bg;
        SlimBar(Color bg) { this.bg = bg; }
        @Override protected JButton createDecreaseButton(int o) { return none(); }
        @Override protected JButton createIncreaseButton(int o) { return none(); }
        private static JButton none() {
            JButton b = new JButton();
            Dimension z = new Dimension(0, 0);
            b.setPreferredSize(z); b.setMinimumSize(z); b.setMaximumSize(z);
            return b;
        }
        @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            g.setColor(new Color(bg.getRed(), bg.getGreen(), bg.getBlue(), 0));       // no track: just the thumb floating on the page
        }
        @Override protected void paintThumb(Graphics g0, JComponent c, Rectangle r) {
            if (r.isEmpty() || r.width <= 0 || r.height <= 0) return;
            Graphics2D g = smooth(g0);
            boolean dark = bg.getRed() + bg.getGreen() + bg.getBlue() < 380;
            int x = r.x + 1, w = Math.max(6, r.width - 2), y = r.y + 2, h = Math.max(8, r.height - 4);
            if (dark) g.setPaint(new GradientPaint(0, y, isDragging ? NeuroSettings.ACCENT : new Color(0xC9, 0x86, 0x9A), 0, y + h, isDragging ? NeuroSettings.MAUVE : new Color(0x5A, 0x2D, 0x42)));
            else g.setPaint(new GradientPaint(0, y, isDragging ? NeuroSettings.ACCENT : isThumbRollover() ? new Color(0xFF, 0x9F, 0xD0) : new Color(0xFF, 0xC2, 0xE1), 0, y + h, isDragging ? NeuroSettings.ACCENT_DARK : isThumbRollover() ? new Color(0xF2, 0x62, 0xAA) : new Color(0xF7, 0x8F, 0xC6)));
            g.fillRoundRect(x, y, w, h, w, w);
            if (h >= 30 && w >= 7) { g.setColor(new Color(255, 255, 255, dark ? 150 : 215)); paintHeart(g, r.x + r.width / 2.0, y + Math.min(14, h / 2.0), w * 0.34); }
            g.dispose();
        }
    }
}
