package com.group_finity.mascot.neuro;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.JComponent;

/** Fan-art pictures for the UI, from ./ui (hand-checked, all-ages). Missing files simply draw nothing. */
public final class UiArt {
    private static final Map<String, BufferedImage> cache = new HashMap<String, BufferedImage>();
    private UiArt() {}

    public static synchronized BufferedImage get(String name) {
        if (cache.containsKey(name)) return cache.get(name);
        BufferedImage im = null;
        try { File f = new File("./ui/" + name + ".png"); if (f.isFile()) im = ImageIO.read(f); } catch (Throwable t) { }
        cache.put(name, im);
        return im;
    }

    /** Round-avatar picture for a character: fan art for Neuro / Evil, otherwise the top of its own sprite. */
    public static BufferedImage face(String set) {
        if ("Neuron".equals(set)) { BufferedImage a = get("avatar_neuro"); if (a != null) return a; }
        if ("Eviling".equals(set)) { BufferedImage a = get("avatar_evil"); if (a != null) return a; }
        String key = "sprite:" + set;
        synchronized (UiArt.class) { if (cache.containsKey(key)) return cache.get(key); }
        BufferedImage out = null;
        try {
            BufferedImage sp = ImageIO.read(new File("./img/" + set + "/shime1.png"));
            int x0 = sp.getWidth(), y0 = sp.getHeight(), x1 = -1, y1 = -1;
            for (int y = 0; y < sp.getHeight(); y++) for (int x = 0; x < sp.getWidth(); x++)
                if ((sp.getRGB(x, y) >>> 24) > 40) { x0 = Math.min(x0, x); x1 = Math.max(x1, x); y0 = Math.min(y0, y); y1 = Math.max(y1, y); }
            if (x1 > x0) {
                int w = x1 - x0 + 1, side = Math.max(8, (int) (w * 0.9)), cx = (x0 + x1) / 2;
                out = new BufferedImage(96, 96, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = out.createGraphics();
                quality(g);
                g.setColor(new Color(0x22, 0x18, 0x1E));
                g.fillRect(0, 0, 96, 96);
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                g.drawImage(sp, 6, 10, 90, 94, cx - side / 2, y0, cx + side / 2, y0 + side, null);
                g.dispose();
            }
        } catch (Throwable t) { }
        synchronized (UiArt.class) { cache.put(key, out); }
        return out;
    }

    static void quality(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    }

    /** Round avatar with a thin ring. */
    public static final class Avatar extends JComponent {
        BufferedImage im; final int size; final Color ring;
        public void setImage(BufferedImage im) { this.im = im; repaint(); }
        public Avatar(String name, int size, Color ring) { this(get(name), size, ring); }
        public Avatar(BufferedImage im, int size, Color ring) {
            this.im = im; this.size = size; this.ring = ring;
            setPreferredSize(new Dimension(size + 4, size + 4));
            setMinimumSize(getPreferredSize());
            setOpaque(false);
        }
        public boolean present() { return im != null; }
        @Override protected void paintComponent(Graphics g0) {
            if (im == null) return;
            Graphics2D g = (Graphics2D) g0.create();
            quality(g);
            java.awt.Shape seen = g.getClip();                         // in a list that scrolls: only the part inside its frame
            g.clip(new Ellipse2D.Double(2, 2, size, size));
            g.drawImage(im, 2, 2, size, size, null);
            g.setClip(seen);
            g.setStroke(new java.awt.BasicStroke(2f));
            g.setColor(ring);
            g.draw(new Ellipse2D.Double(2, 2, size, size));
            g.dispose();
        }
    }

    /** Rounded picture card with a soft shadow (page headers). */
    public static final class Card extends JComponent {
        final BufferedImage im; final int w, h;
        public Card(String name, int w, int h) {
            this.im = get(name); this.w = w; this.h = h;
            setPreferredSize(new Dimension(w + 8, h + 8));
            setMinimumSize(getPreferredSize());
            setOpaque(false);
        }
        public boolean present() { return im != null; }
        @Override protected void paintComponent(Graphics g0) {
            if (im == null) return;
            Graphics2D g = (Graphics2D) g0.create();
            quality(g);
            for (int i = 4; i >= 1; i--) { g.setColor(new Color(80, 30, 110, 10)); g.fill(new RoundRectangle2D.Double(4 - i, 6 - i, w + 2 * i, h + 2 * i, 26, 26)); }
            RoundRectangle2D r = new RoundRectangle2D.Double(4, 2, w, h, 22, 22);
            java.awt.Shape seen = g.getClip();
            g.clip(r);
            // cover-fit
            double s = Math.max((double) w / im.getWidth(), (double) h / im.getHeight());
            int dw = (int) Math.round(im.getWidth() * s), dh = (int) Math.round(im.getHeight() * s);
            g.drawImage(im, 4 + (w - dw) / 2, 2 + (h - dh) / 2, dw, dh, null);
            g.setColor(new Color(0x0E, 0x0C, 0x10, 74));               // a soft dark scrim so the bright art sits in the night theme
            g.fill(r);
            g.setClip(seen);
            g.setColor(NeuroSettings.ACCENT);
            g.setStroke(new java.awt.BasicStroke(2.4f));
            g.draw(r);
            g.dispose();
        }
    }

    /** The two sisters side by side, for the sidebar when the larger picture is not there. */
    public static final class Twins extends JComponent {
        final BufferedImage n, e;
        public Twins(int w) {
            n = get("avatar_neuro"); e = get("avatar_evil");
            setPreferredSize(new Dimension(w, 84));
            setMaximumSize(new Dimension(w, 84));
            setOpaque(false);
        }
        @Override protected void paintComponent(Graphics g0) {
            if (n == null && e == null) return;
            Graphics2D g = (Graphics2D) g0.create(); quality(g);
            int w = getWidth(), y = 4, s = 58, gap = 8, total = n != null && e != null ? s * 2 + gap : s, x = (w - total) / 2;
            g.setColor(new Color(0xFF, 0xFF, 0xFF, 26));
            g.fill(new RoundRectangle2D.Double(x - 12, y - 4, total + 24, s + 30, 18, 18));
            drawFace(g, n, x, y, s, new Color(0xFF, 0x7A, 0xBC));
            if (e != null) drawFace(g, e, x + (n != null ? s + gap : 0), y, s, new Color(0xE2, 0x3A, 0x5C));
            g.setColor(new Color(255, 255, 255, 220)); g.setFont(new java.awt.Font(Font.DIALOG, Font.BOLD, 14));
            String cap = "♥"; int cw = g.getFontMetrics().stringWidth(cap);
            g.drawString(cap, (w - cw) / 2, y + s + 20);
            g.setColor(new Color(255, 175, 216, 150)); g.setFont(new java.awt.Font(Font.DIALOG, Font.PLAIN, 10));
            for (int i = 0; i < 5; i++) { int sx = 10 + i * 32 + (i % 2) * 9, sy = 14 + (i * 37) % 78; g.drawString(i % 2 == 0 ? "✦" : "♥", sx, sy); }
            g.dispose();
        }
        private static void drawFace(Graphics2D g, BufferedImage im, int x, int y, int s, Color ring) {
            if (im == null) return;
            java.awt.Shape seen = g.getClip();
            g.clip(new Ellipse2D.Double(x, y, s, s));
            g.drawImage(im, x, y, s, s, null);
            g.setClip(seen);
            g.setColor(Color.WHITE); g.setStroke(new java.awt.BasicStroke(3f)); g.draw(new Ellipse2D.Double(x + 1, y + 1, s - 2, s - 2));
            g.setColor(ring); g.setStroke(new java.awt.BasicStroke(1.6f)); g.draw(new Ellipse2D.Double(x + 3, y + 3, s - 6, s - 6));
        }
    }

    /** Sidebar art that fades into the sidebar colour at the top. */
    public static final class Fade extends JComponent {
        final BufferedImage im; final Color bg; final int w;
        public Fade(String name, int w, Color bg) {
            this.im = get(name); this.bg = bg; this.w = w;
            int h = im == null ? 0 : (int) Math.round(im.getHeight() * (double) w / im.getWidth());
            setPreferredSize(new Dimension(w, h));
            setMaximumSize(getPreferredSize());
            setOpaque(false);
        }
        @Override protected void paintComponent(Graphics g0) {
            if (im == null) return;
            Graphics2D g = (Graphics2D) g0.create();
            quality(g);
            int h = getHeight();
            RoundRectangle2D r = new RoundRectangle2D.Double(0, 0, w, h, 18, 18);
            g.clip(r);
            g.drawImage(im, 0, 0, w, h, null);
            g.setComposite(AlphaComposite.SrcOver);
            g.setPaint(new GradientPaint(0, 0, bg, 0, h * 0.45f, new Color(bg.getRed(), bg.getGreen(), bg.getBlue(), 0)));
            g.fillRect(0, 0, w, h);
            g.dispose();
        }
    }
}
