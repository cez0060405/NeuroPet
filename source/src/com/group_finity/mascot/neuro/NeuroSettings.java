package com.group_finity.mascot.neuro;

import com.group_finity.mascot.Mascot;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JColorChooser;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/** The 「對話與語音設定」 window: sidebar pages, cards of settings, live caption preview. */
final class NeuroSettings {
    // palette (matches the pink NimROD theme of the menus)
    /* The colours of vedal.ai: deep plum night, hairline borders, Neuro pink and Evil coral. */
    static final Color ACCENT = new Color(0xF2, 0xA5, 0xB6), ACCENT_DARK = new Color(0xE0, 0x8A, 0x9E), MAUVE = new Color(0x8B, 0x45, 0x67), ROSE = new Color(0xF9, 0xC9, 0xD3);
    static final Color NEURO = new Color(0xF2, 0xA5, 0xB6), EVIL = new Color(0xE8, 0x63, 0x6B), MINT = new Color(0x7E, 0xD9, 0xA8);
    static final Color SIDE = new Color(0x0B, 0x09, 0x10), SIDE2 = new Color(0x1A, 0x10, 0x18), SIDE_SEL = new Color(0x34, 0x24, 0x2E), SIDE_TEXT = new Color(0xE9, 0xDF, 0xE3);
    static final Color SURF = new Color(0x15, 0x13, 0x1A), SURF2 = new Color(0x1E, 0x1B, 0x24), BG = new Color(0x0E, 0x0C, 0x10), CARD = new Color(0x15, 0x13, 0x1A), LINE = new Color(0x2A, 0x26, 0x30);
    static final Color TEXT = new Color(0xF0, 0xEC, 0xE8), MUTED = new Color(0x9E, 0x98, 0xA4);

    static Font ui(int style, float size) { return ui(style, size, Lang.menu()); }

    private static final Map<String, String> FAMILY = new LinkedHashMap<String, String>();
    /** The font for this language (what it lacks, e.g. a Chinese window title in an English text, comes from the fonts of Windows). */
    static synchronized Font ui(int style, float size, String lang) {
        String f = FAMILY.get(lang);
        if (f == null) {
            f = Font.DIALOG;
            for (String x : (lang.equals("ja") ? "Yu Gothic UI,Meiryo UI,Meiryo,Yu Gothic,MS UI Gothic" : lang.equals("ko") ? "Malgun Gothic,Gulim" : lang.equals("zh-CN") ? "Microsoft YaHei UI,Microsoft YaHei,SimSun"
                    : lang.equals("en") ? "Segoe UI,Tahoma" : "Microsoft JhengHei UI,Microsoft JhengHei,微軟正黑體").split(","))
                if (!new Font(x, Font.PLAIN, 12).getFamily().equals(Font.DIALOG)) { f = x; break; }
            FAMILY.put(lang, f);
        }
        Font x = new Font(f, style, Math.round(size));
        try { x = (Font) Class.forName("sun.font.FontUtilities").getMethod("getCompositeFontUIResource", Font.class).invoke(null, x); } catch (Throwable t) { }
        return x.deriveFont(size);
    }

    private static String t(String s) { return Lang.t(s); }

    /** The rounded font that comes with the pet, for headings; the UI font when it is not there. */
    static Font cute(int style, float size) {
        for (String n : new String[]{"GenSenRounded2 TW H", "GenSenRounded2 TW", "GenSenRounded2"}) {
            Font f = new Font(n, style, Math.round(size));
            if (f.getFamily().toLowerCase(java.util.Locale.ROOT).startsWith("gensen")) return f.deriveFont(size);
        }
        return ui(Font.BOLD, size);
    }

    /** Soft pink backdrop of the pages, with a few hearts and sparkles. */
    static void cuteBackdrop(Graphics g0, int w, int h) {
        if (w <= 0 || h <= 0) return;
        Graphics2D g = Light.smooth(g0);
        g.setPaint(new GradientPaint(0, 0, new Color(0x12, 0x0F, 0x15), w, h, new Color(0x0C, 0x0A, 0x0E)));
        g.fillRect(0, 0, w, h);
        g.setPaint(new java.awt.RadialGradientPaint(new java.awt.geom.Point2D.Double(w * 0.92, 16), (float) Math.max(140, w * 0.42), new float[]{0f, 1f},
            new Color[]{new Color(0xF2, 0xA5, 0xB6, 42), new Color(0xF2, 0xA5, 0xB6, 0)}));
        g.fillRect(0, 0, w, h);
        g.setPaint(new java.awt.RadialGradientPaint(new java.awt.geom.Point2D.Double(w * 0.04, h - 10), (float) Math.max(120, w * 0.36), new float[]{0f, 1f},
            new Color[]{new Color(0x8B, 0x45, 0x67, 70), new Color(0x8B, 0x45, 0x67, 0)}));
        g.fillRect(0, 0, w, h);
        g.setColor(new Color(0x2A, 0x26, 0x30, 120));             // a faint dotted grid, like the site's hairlines
        for (int yy = 18; yy < h; yy += 34) for (int xx = (yy / 34 % 2) * 17 + 10; xx < w; xx += 34) g.fillOval(xx, yy, 2, 2);
        Object[][] marks = {{"♥", 0.985, 0.10, 14, new Color(0xF2, 0xA5, 0xB6, 118)}, {"✦", 0.955, 0.16, 12, new Color(0xF9, 0xC9, 0xD3, 150)},
            {"♡", 0.03, 0.36, 16, new Color(0xE8, 0x63, 0x6B, 110)}, {"♥", 0.045, 0.88, 11, new Color(0xF2, 0xA5, 0xB6, 95)}, {"✦", 0.96, 0.72, 10, new Color(0xF9, 0xC9, 0xD3, 130)}};
        for (int i = 0; i < marks.length; i++) {
            Object[] m = marks[i];
            g.setFont(cute(Font.PLAIN, (Integer) m[3]));
            Color mc = (Color) m[4];
            int a = (int) (mc.getAlpha() * (0.75 + 0.25 * Math.sin(phase * 1.4 + i * 1.7)));
            g.setColor(new Color(mc.getRed(), mc.getGreen(), mc.getBlue(), Math.max(20, Math.min(255, a))));
            int x = (int) (w * (Double) m[1]) - 8, y = (int) (h * (Double) m[2] + Math.sin(phase + i * 1.3) * 6);
            g.drawString((String) m[0], Math.max(8, Math.min(w - 24, x)), Math.max(24, y));
        }
        for (int i = 0; i < 7; i++) {             // slow little hearts drifting up
            double tt = (phase * 0.045 + i * 0.19) % 1.0;
            int x = (int) (w * ((i * 0.37 + 0.11) % 1.0) + Math.sin(phase * 0.7 + i) * 14);
            int y = (int) (h + 20 - tt * (h + 40));
            int al = (int) (88 * Math.sin(Math.PI * tt));
            if (al <= 2) continue;
            g.setColor(new Color(0xF2, 0xA5, 0xB6, al));
            g.setFont(cute(Font.PLAIN, 10 + (i % 3) * 3));
            g.drawString(i % 3 == 0 ? "♡" : "♥", Math.max(4, x), y);
        }
        g.dispose();
    }

    private final JDialog d;
    private final Map<String, Supplier<String>> values = new LinkedHashMap<String, Supplier<String>>();
    private final Map<String, Runnable> resetters = new LinkedHashMap<String, Runnable>();
    private final List<Runnable> onChange = new ArrayList<Runnable>();
    private final CardLayout cards = new CardLayout();
    private final JPanel pages = new JPanel(cards) {
        @Override protected void paintComponent(Graphics g0) { super.paintComponent(g0); cuteBackdrop(g0, getWidth(), getHeight()); }
    };
    private final JPanel side = new JPanel() {
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = Light.smooth(g0);
            g.setPaint(new GradientPaint(0, 0, SIDE2, 0, getHeight(), SIDE));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setPaint(new java.awt.RadialGradientPaint(new java.awt.geom.Point2D.Double(getWidth() * 0.5, getHeight() * 0.78), (float) Math.max(60, getWidth() * 1.1),
                new float[]{0f, 1f}, new Color[]{new Color(0xF2, 0xA5, 0xB6, 48), new Color(0xF2, 0xA5, 0xB6, 0)}));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setFont(cute(Font.PLAIN, 11));
            for (int i = 0; i < 6; i++) {
                int a = (int) (95 * (0.6 + 0.4 * Math.sin(phase * 1.2 + i)));
                g.setColor(new Color(0xF2, 0xA5, 0xB6, Math.max(10, a)));
                g.drawString(i % 2 == 0 ? "✦" : "♥", (int) (getWidth() * (0.12 + 0.16 * i) + Math.sin(phase + i) * 4), (int) (getHeight() * (0.12 + 0.15 * i) + Math.cos(phase * 0.8 + i) * 5));
            }
            g.dispose();
        }
    };
    private final List<SideItem> sideItems = new ArrayList<SideItem>();
    private static double phase;
    private final List<JComponent> ambient = new ArrayList<JComponent>();
    private javax.swing.Timer ambientTimer;
    private final Map<String, List<String>> pageKeys = new LinkedHashMap<String, List<String>>();
    private String currentPage;
    private List<String> collecting;

    static void open(final String page) {
        SwingUtilities.invokeLater(() -> {
            try { NeuroSettings ns = new NeuroSettings(false); if (page != null && ns.pageKeys.containsKey(page)) ns.select(page); ns.d.setVisible(true); }
            catch (Throwable t) { java.util.logging.Logger.getLogger(NeuroSettings.class.getName()).log(java.util.logging.Level.WARNING, "settings", t); }
        });
    }

    /** The very first time: only the page with the languages, in a window of its own that nobody has to answer at once. */
    static void first() {
        if (NeuroCfg.on("LanguageChosen")) return;
        SwingUtilities.invokeLater(() -> {
            try {
                NeuroSettings ns = new NeuroSettings(true);
                ns.d.setAlwaysOnTop(true);
                ns.d.setAutoRequestFocus(false);
                ns.d.addWindowListener(new java.awt.event.WindowAdapter() { @Override public void windowClosing(java.awt.event.WindowEvent e) { NeuroCfg.setAndStore("LanguageChosen", "true"); } });
                ns.d.setVisible(true);
            } catch (Throwable t) { java.util.logging.Logger.getLogger(NeuroSettings.class.getName()).log(java.util.logging.Level.WARNING, "language window", t); }
        });
    }

    NeuroSettings(boolean first) {
        d = new JDialog((java.awt.Frame) null, first ? "Neuro · Language · 語言" : t("Neuro 桌寵設定"), !first);
        d.setUndecorated(true);
        d.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        ambient.add(pages); ambient.add(side);
        ambientTimer = new javax.swing.Timer(70, e -> { if (d.isShowing()) for (JComponent c : ambient) c.repaint(); });
        ambientTimer.start();
        d.addWindowListener(new java.awt.event.WindowAdapter() { @Override public void windowClosed(java.awt.event.WindowEvent e) { ambientTimer.stop(); } });
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBackground(SIDE);
        side.setBorder(new EmptyBorder(18, 10, 14, 10));
        side.setPreferredSize(new Dimension(186, 10));
        JLabel brandText = new JLabel("<html><span style='font-size:13pt'>" + t("Neuro 桌寵") + "</span><br><span style='color:#FFB8DB'>♡ " + t("設定") + "</span></html>");
        brandText.setFont(cute(Font.BOLD, 13));
        brandText.setForeground(Color.WHITE);
        JPanel faces = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        faces.setOpaque(false);
        UiArt.Avatar nv = new UiArt.Avatar("avatar_neuro", 30, ROSE), ev = new UiArt.Avatar("avatar_evil", 30, EVIL);
        if (nv.present()) faces.add(nv);
        if (ev.present()) faces.add(ev);
        JPanel brand = new JPanel(new BorderLayout(8, 0));
        brand.setOpaque(false);
        brand.add(faces, BorderLayout.WEST);
        brand.add(brandText, BorderLayout.CENTER);
        brand.setBorder(new EmptyBorder(0, 6, 3, 0));
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        side.add(brand);
        pages.setBackground(BG);

        buildLanguagePage(first);
        if (!first) {
            buildCaptionPage();
            buildSpeechPage();
            buildVoicePage();
            buildLlmPage();
            buildPersonaPage();
            buildPerfPage();
            buildLifePage();
            buildRemindPage();
            buildEnginePage();
        }
        side.add(Box.createVerticalGlue());
        JComponent art = UiArt.get("side_neuro") != null ? new UiArt.Fade("side_neuro", 166, SIDE) : new UiArt.Twins(166);
        art.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(art);
        side.add(Box.createVerticalStrut(10));
        JLabel privacy = new JLabel("<html><div style='width:118px;color:#A6A0AC'>" + t("除了看有沒有新版本、你按「安裝」、從網站點歌、打開天氣反應、自己填的 API 和 NeoTTS／Ollama 位址，全部在本機執行。") + "</div></html>");
        privacy.setFont(ui(Font.PLAIN, 10));
        privacy.setBorder(new EmptyBorder(0, 10, 0, 0));
        privacy.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(privacy);

        JPanel south = new JPanel(new BorderLayout());
        south.setBackground(BG);
        south.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, LINE), new EmptyBorder(10, 16, 10, 16)));
        JButton reset = flatButton("還原這一頁的預設值", false);
        reset.addActionListener(e -> { List<String> ks = pageKeys.get(currentPage); if (ks != null) for (String k : ks) { Runnable r = resetters.get(k); if (r != null) r.run(); } changed(); });
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        JButton cancel = flatButton("取消", false), ok = flatButton("儲存", true);
        cancel.addActionListener(e -> d.dispose());
        ok.addActionListener(e -> save());
        if (!first) { right.add(cancel); south.add(reset, BorderLayout.WEST); }
        right.add(ok);
        south.add(right, BorderLayout.EAST);

        JPanel main = new JPanel(new BorderLayout());
        main.add(pages, BorderLayout.CENTER);
        main.add(south, BorderLayout.SOUTH);
        JPanel row = new JPanel(new BorderLayout());
        row.setBackground(BG);
        if (!first) row.add(side, BorderLayout.WEST);
        row.add(main, BorderLayout.CENTER);
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG);
        root.setBorder(BorderFactory.createLineBorder(LINE, 1));
        root.add(chrome(), BorderLayout.NORTH);
        root.add(row, BorderLayout.CENTER);
        d.getContentPane().setLayout(new BorderLayout());
        d.getContentPane().add(root, BorderLayout.CENTER);
        d.getRootPane().setDefaultButton(ok);
        d.setSize(first ? 690 : 860, first ? Math.min(850, GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds().height) : 640);
        d.setMinimumSize(new Dimension(first ? 690 : 860, 520));
        d.setLocationRelativeTo(null);
        try { d.setShape(new RoundRectangle2D.Double(0, 0, d.getWidth(), d.getHeight(), 18, 18)); } catch (Throwable ex) { }
        d.getRootPane().registerKeyboardAction(e -> d.dispose(), javax.swing.KeyStroke.getKeyStroke("ESCAPE"), javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW);
        select(sideItems.get(0).name);
    }

    /** The pet's own title bar: a small gradient strip with the two faces and a round close button. */
    private JPanel chrome() {
        final JPanel bar = new JPanel(new BorderLayout(8, 0)) {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = Light.smooth(g0);
                g.setPaint(new GradientPaint(0, 0, SIDE2, getWidth(), 0, new Color(0x6B, 0x30, 0x4C)));
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setFont(cute(Font.PLAIN, 12));
                for (int i = 0; i < 10; i++) {
                    g.setColor(new Color(255, 255, 255, 26 + (int) (18 * Math.sin(phase * 1.3 + i))));
                    g.drawString(i % 2 == 0 ? "♥" : "✦", 170 + i * 44 + (int) (Math.sin(phase + i) * 5), 14 + (i * 29) % 22);
                }
                g.setColor(new Color(0xF2, 0xA5, 0xB6, 40)); g.fillRect(0, 0, getWidth(), 1); g.setColor(new Color(0x2A, 0x26, 0x30)); g.fillRect(0, getHeight() - 1, getWidth(), 1);
                g.dispose();
            }
        };
        bar.setOpaque(false);
        bar.setBorder(new EmptyBorder(6, 12, 6, 8));
        bar.setPreferredSize(new Dimension(10, 42));
        JPanel left = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));
        left.setOpaque(false);
        UiArt.Avatar n = new UiArt.Avatar("avatar_neuro", 26, new Color(255, 255, 255, 190)), ev = new UiArt.Avatar("avatar_evil", 26, new Color(255, 255, 255, 190));
        if (n.present()) left.add(n);
        if (ev.present()) left.add(ev);
        JLabel name = new JLabel("<html><span style='font-size:12pt'>" + t("Neuro 桌寵") + "</span> <span style='color:#F2A5B6'>♡</span> <span style='color:#A6A0AC;font-size:9.5pt'>" + t("設定") + "</span></html>");
        name.setFont(cute(Font.BOLD, 13)); name.setForeground(Color.WHITE);
        left.add(name);
        bar.add(left, BorderLayout.WEST);
        JButton close = flatButton("×", false);
        close.setPreferredSize(new Dimension(34, 28));
        close.setFont(ui(Font.PLAIN, 17));
        close.setToolTipText(t("關閉"));
        close.addActionListener(e -> d.dispose());
        JPanel right = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 0, 0));
        right.setOpaque(false); right.add(close);
        bar.add(right, BorderLayout.EAST);
        new Dragger(d, bar, left, name, close);
        return bar;
    }

    private static final class Dragger extends java.awt.event.MouseAdapter {
        final JDialog w;
        java.awt.Point press, at;
        Dragger(JDialog w, JComponent... cs) { this.w = w; for (JComponent c : cs) { c.addMouseListener(this); c.addMouseMotionListener(this); } }
        @Override public void mousePressed(java.awt.event.MouseEvent e) { press = e.getLocationOnScreen(); at = w.getLocation(); }
        @Override public void mouseDragged(java.awt.event.MouseEvent e) {
            if (press == null) return;
            java.awt.Point p = e.getLocationOnScreen();
            w.setLocation(at.x + p.x - press.x, at.y + p.y - press.y);
        }
    }

    /** The tiered headings of the sidebar, like the sections of the official site. */
    static String sideGroup(String name) {
        String n = name == null ? "" : name, l = n.toLowerCase(java.util.Locale.ROOT);
        if (n.contains("語言") || l.contains("language")) return "L A N G U A G E";
        if (n.contains("字幕") || l.contains("caption")) return "S T Y L E   &   V O I C E";
        if (n.contains("小模型") || l.contains("llm") || l.contains("model")) return "M I N D";
        if (n.contains("效能") || l.contains("perf") || l.contains("game")) return "L I F E";
        if (n.contains("桌寵基本") || l.contains("desktop")) return "P E T";
        return null;
    }

    /** A little hand-drawn looking icon for every page in the sidebar. */
    static String sideIconKey(String name) {
        String n = name == null ? "" : name;
        if (n.contains("語言") || n.matches("(?i).*language.*")) return "globe";
        if (n.contains("字幕") || n.matches("(?i).*caption.*")) return "palette";
        if (n.contains("講話") || n.matches("(?i).*speech.*")) return "bubble";
        if (n.contains("語音") || n.matches("(?i).*voice.*")) return "mic";
        if (n.contains("模型") || n.contains("偷看") || n.matches("(?i).*(llm|model|look).*")) return "chip";
        if (n.contains("個性") || n.contains("提示") || n.matches("(?i).*(persona|prompt).*")) return "star";
        if (n.contains("效能") || n.contains("遊戲") || n.matches("(?i).*(perf|game).*")) return "pad";
        if (n.contains("心情") || n.contains("行為") || n.matches("(?i).*(mood|behav).*")) return "cloud";
        if (n.contains("提醒") || n.contains("記憶") || n.matches("(?i).*(remind|memory).*")) return "bell";
        if (n.contains("桌寵") || n.contains("基本") || n.matches("(?i).*(desktop|basic).*")) return "paw";
        return "heart";
    }

    static void paintSideIcon(Graphics2D g, String key, double cx, double cy, Color c) {
        Graphics2D q = (Graphics2D) g.create();
        q.setColor(c);
        q.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double r = 7;
        if ("mic".equals(key)) {
            q.fill(new RoundRectangle2D.Double(cx - 2.6, cy - 8, 5.2, 9.5, 4, 4));
            q.draw(new java.awt.geom.Arc2D.Double(cx - 6, cy - 4, 12, 11, 200, 140, java.awt.geom.Arc2D.OPEN));
            q.draw(new java.awt.geom.Line2D.Double(cx, cy + 7, cx, cy + 10));
            q.draw(new java.awt.geom.Line2D.Double(cx - 4, cy + 10, cx + 4, cy + 10));
        } else if ("bubble".equals(key)) {
            q.fill(new RoundRectangle2D.Double(cx - 8, cy - 7, 16, 11, 6, 6));
            q.fill(new java.awt.Polygon(new int[]{(int) cx - 4, (int) cx - 1, (int) cx + 1}, new int[]{(int) cy + 3, (int) cy + 3, (int) cy + 8}, 3));
            q.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 200));
            q.fill(new java.awt.geom.Ellipse2D.Double(cx - 4.5, cy - 2.5, 2, 2)); q.fill(new java.awt.geom.Ellipse2D.Double(cx - 1, cy - 2.5, 2, 2)); q.fill(new java.awt.geom.Ellipse2D.Double(cx + 2.5, cy - 2.5, 2, 2));
        } else if ("palette".equals(key)) {
            q.fill(new RoundRectangle2D.Double(cx - 8, cy - 6, 16, 12, 6, 6));
            q.setColor(new Color(255, 255, 255, 190));
            q.fill(new java.awt.geom.Ellipse2D.Double(cx - 5, cy - 3, 2.4, 2.4)); q.fill(new java.awt.geom.Ellipse2D.Double(cx - 1, cy - 3.5, 2.4, 2.4)); q.fill(new java.awt.geom.Ellipse2D.Double(cx + 3, cy - 2.5, 2.4, 2.4));
            q.fill(new RoundRectangle2D.Double(cx - 5, cy + 1, 9, 2, 2, 2));
        } else if ("chip".equals(key)) {
            q.draw(new RoundRectangle2D.Double(cx - 6, cy - 6, 12, 12, 3, 3));
            q.fill(new RoundRectangle2D.Double(cx - 2.4, cy - 2.4, 4.8, 4.8, 1.5, 1.5));
            for (int i = -3; i <= 3; i += 3) {
                q.draw(new java.awt.geom.Line2D.Double(cx + i, cy - 9, cx + i, cy - 6));
                q.draw(new java.awt.geom.Line2D.Double(cx + i, cy + 6, cx + i, cy + 9));
                q.draw(new java.awt.geom.Line2D.Double(cx - 9, cy + i, cx - 6, cy + i));
                q.draw(new java.awt.geom.Line2D.Double(cx + 6, cy + i, cx + 9, cy + i));
            }
        } else if ("star".equals(key)) {
            java.awt.geom.Path2D.Double pstar = new java.awt.geom.Path2D.Double();
            for (int i = 0; i < 8; i++) {
                double a = -Math.PI / 2 + i * Math.PI / 4, rr = i % 2 == 0 ? r + 1.5 : r * 0.42;
                double x = cx + Math.cos(a) * rr, y = cy + Math.sin(a) * rr;
                if (i == 0) pstar.moveTo(x, y); else pstar.lineTo(x, y);
            }
            pstar.closePath(); q.fill(pstar);
            q.fill(new java.awt.geom.Ellipse2D.Double(cx + 6, cy - 8, 2.2, 2.2));
        } else if ("pad".equals(key)) {
            q.fill(new RoundRectangle2D.Double(cx - 9, cy - 4, 18, 9, 8, 8));
            q.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 210));
            q.fill(new RoundRectangle2D.Double(cx - 6, cy - 0.9, 5.5, 1.8, 1, 1)); q.fill(new RoundRectangle2D.Double(cx - 4.1, cy - 2.8, 1.8, 5.5, 1, 1));
            q.setColor(new Color(255, 255, 255, 210));
            q.fill(new java.awt.geom.Ellipse2D.Double(cx + 2.4, cy - 2.2, 2.3, 2.3)); q.fill(new java.awt.geom.Ellipse2D.Double(cx + 5.2, cy + 0.2, 2.3, 2.3));
        } else if ("cloud".equals(key)) {
            q.fill(new java.awt.geom.Ellipse2D.Double(cx - 8, cy - 3, 9, 8)); q.fill(new java.awt.geom.Ellipse2D.Double(cx - 2, cy - 6, 9, 10)); q.fill(new java.awt.geom.Ellipse2D.Double(cx + 2, cy - 1, 7, 6));
            q.setColor(new Color(255, 255, 255, 200)); Light.paintHeart(q, cx - 0.5, cy + 2.2, 2.4);
        } else if ("bell".equals(key)) {
            q.fill(new java.awt.geom.Arc2D.Double(cx - 6.5, cy - 8, 13, 14, 0, 180, java.awt.geom.Arc2D.CHORD));
            q.fill(new RoundRectangle2D.Double(cx - 7, cy - 1, 14, 3, 2, 2));
            q.fill(new java.awt.geom.Ellipse2D.Double(cx - 2, cy + 4, 4, 4));
            q.fill(new java.awt.geom.Ellipse2D.Double(cx - 6, cy - 10, 3, 3));
        } else if ("paw".equals(key)) {
            q.fill(new java.awt.geom.Ellipse2D.Double(cx - 4.5, cy - 0.5, 9, 7));
            q.fill(new java.awt.geom.Ellipse2D.Double(cx - 7.5, cy - 6, 3.6, 4)); q.fill(new java.awt.geom.Ellipse2D.Double(cx - 2, cy - 8.5, 3.6, 4.2));
            q.fill(new java.awt.geom.Ellipse2D.Double(cx + 3.5, cy - 6, 3.6, 4));
            q.fill(new java.awt.geom.Ellipse2D.Double(cx + 5.5, cy - 1, 3, 3));
        } else if ("globe".equals(key)) {
            q.draw(new java.awt.geom.Ellipse2D.Double(cx - 7.5, cy - 7.5, 15, 15));
            q.draw(new java.awt.geom.Ellipse2D.Double(cx - 3, cy - 7.5, 6, 15));
            q.draw(new java.awt.geom.Line2D.Double(cx - 7.5, cy, cx + 7.5, cy));
        } else {
            Light.paintHeart(q, cx, cy, 6.5);
        }
        q.dispose();
    }

    void save() {
        boolean images = false, engine = false;
        String before = spoken();
        for (Map.Entry<String, Supplier<String>> e : values.entrySet()) {
            String k = e.getKey(), v = e.getValue().get();
            if (k.startsWith("@") && !v.equals(NeuroCfg.get(k))) {
                engine = true;
                if (k.equals("@Scaling") || k.equals("@Filter")) images = true;
            }
            NeuroCfg.set(k, v);
        }
        NeuroCfg.set("LanguageChosen", "true");
        for (Runnable r : onSave) r.run();
        NeuroCfg.store();
        if (engine) {
            final boolean reloadImages = images;
            SwingUtilities.invokeLater(() -> { try { com.group_finity.mascot.NeuroExtras.engineSettingsChanged(reloadImages); } catch (Throwable t) { } });
        }
        if (!before.equals(spoken())) Lang.changed();
        Ollama.renew();
        if (Brain.eco()) { try { NeoTts.stop(); LiveVoice.stop(); } catch (Throwable t) { } }
        Bubble.loadFonts();
        Ear.changed();
        Frames.changed();
        if (Brain.gameMode()) { try { NeoTts.stop(); LiveVoice.stop(); } catch (Throwable t) { } }
        d.dispose();
    }

    private static String spoken() { return NeuroCfg.get("Address") + NeuroCfg.get("AddressOwn") + Lang.text() + Lang.voice() + Lang.small() + Lang.menu(); }

    private void changed() { for (Runnable r : onChange) { try { r.run(); } catch (Throwable t) { } } }

    /** Current value in the form (unsaved), falling back to the saved setting. */
    String formValue(String k) { Supplier<String> s = values.get(k); return s != null ? s.get() : NeuroCfg.get(k); }

    // ------------------------------------------------------------------ pages

    private JPanel page(String name, String title, String subtitle) {
        SideItem si = new SideItem(name);
        sideItems.add(si);
        String group = sideGroup(name);
        if (group != null) {
            JLabel gh = new JLabel(group);
            gh.setFont(ui(Font.BOLD, 9.5f));
            gh.setForeground(new Color(0xC0, 0x8D, 0xA0));
            gh.setBorder(new EmptyBorder(9, 39, 2, 0));
            gh.setAlignmentX(Component.LEFT_ALIGNMENT);
            gh.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
            side.add(gh);
        }
        side.add(si);
        side.add(Box.createVerticalStrut(0));
        collecting = new ArrayList<String>();
        pageKeys.put(name, collecting);
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(22, 26, 22, 26));
        JPanel head = new JPanel(new BorderLayout(18, 0));
        head.setOpaque(false);
        head.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel words = new JPanel();
        words.setOpaque(false);
        words.setLayout(new BoxLayout(words, BoxLayout.Y_AXIS));
        words.add(Box.createVerticalGlue());
        JLabel t = new JLabel(t(title));
        t.setFont(cute(Font.BOLD, 24)); t.setForeground(TEXT);
        words.add(t);
        if (subtitle != null) {
            JLabel s = new JLabel("<html><div style='width:300px'>" + t(subtitle) + "</div></html>");
            s.setFont(ui(Font.PLAIN, 12.5f)); s.setForeground(MUTED);
            s.setBorder(new EmptyBorder(6, 0, 0, 0));
            words.add(s);
        }
        words.add(Box.createVerticalGlue());
        head.add(words, BorderLayout.CENTER);
        JComponent badge = new JComponent() {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = Light.smooth(g0);
                int sz = Math.min(getWidth(), getHeight());
                g.setPaint(new GradientPaint(0, 0, ROSE, sz, sz, ACCENT));
                g.fillOval(0, 0, sz, sz);
                g.setColor(new Color(255, 255, 255, 60)); g.fillOval((int) (sz * 0.14), (int) (sz * 0.10), (int) (sz * 0.45), (int) (sz * 0.3));
                g.setColor(new Color(255, 255, 255, 235)); Light.paintHeart(g, sz / 2.0, sz / 2.0 + 1, sz * 0.2);
                g.dispose();
            }
        };
        badge.setPreferredSize(new Dimension(44, 44));
        head.add(badge, BorderLayout.WEST);
        String heroName = HERO.get(name);
        UiArt.Card hero = heroName == null ? null : new UiArt.Card(heroName, 132, 132);
        if (hero != null && hero.present()) head.add(hero, BorderLayout.EAST);
        head.setBorder(new EmptyBorder(0, 0, 8, 0));
        head.setMaximumSize(new Dimension(Integer.MAX_VALUE, head.getPreferredSize().height));
        body.add(head);
        JPanel holder = new TrackWidth() {
            @Override protected void paintComponent(Graphics g0) { super.paintComponent(g0); cuteBackdrop(g0, getWidth(), getHeight()); }
        };
        holder.setBackground(BG);
        ambient.add(holder);
        holder.add(body, BorderLayout.NORTH);
        JScrollPane sp = Light.scroll(new JScrollPane(holder), BG);
        sp.getVerticalScrollBar().setUnitIncrement(18);
        sp.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sp.getViewport().setBackground(BG);
        pages.add(sp, name);
        return body;
    }

    private void select(String name) {
        currentPage = name;
        cards.show(pages, name);
        for (SideItem s : sideItems) s.repaint();
    }

    final class SideItem extends JComponent {
        final String name;
        boolean hover;
        SideItem(String name) {
            this.name = name;
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
            setPreferredSize(new Dimension(160, 30));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { select(SideItem.this.name); }
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            boolean sel = name.equals(currentPage);
            if (sel || hover) {
                if (sel) g.setPaint(new GradientPaint(0, 0, ACCENT, getWidth(), 0, MAUVE));
                else g.setColor(new Color(0xFF, 0xFF, 0xFF, 18));
                g.fill(new RoundRectangle2D.Double(0, 2, getWidth(), getHeight() - 4, 16, 16));
            }
            paintSideIcon(g, sideIconKey(name), 22, getHeight() / 2.0, sel ? Color.WHITE : new Color(0xF2, 0xA5, 0xB6));
            g.setFont(cute(sel ? Font.BOLD : Font.PLAIN, 13.5f));
            g.setColor(sel ? Color.WHITE : SIDE_TEXT);
            g.drawString(t(name), 40, getHeight() / 2 + g.getFontMetrics().getAscent() / 2 - 2);
            if (sel) { g.setFont(ui(Font.PLAIN, 12)); g.setColor(new Color(255, 255, 255, 200)); g.drawString("♥", getWidth() - 24, getHeight() / 2 + 4); }
            g.dispose();
        }
    }

    /** Page body that always fits the window's width (only scrolls vertically). */
    static class TrackWidth extends JPanel implements javax.swing.Scrollable {
        TrackWidth() { super(new BorderLayout()); }
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        public int getScrollableUnitIncrement(Rectangle r, int o, int dir) { return 18; }
        public int getScrollableBlockIncrement(Rectangle r, int o, int dir) { return Math.max(18, r.height - 40); }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() { return false; }
    }

    /** A white rounded card with rows. */
    final class Card extends JPanel {
        /** Width of a row (text and control together) when the window is as narrow as it can be. */
        static final int ROOM = 520;
        int row = 0;
        private JLabel title = null;
        @Override public void setVisible(boolean v) { super.setVisible(v); if (title != null) title.setVisible(v); }
        Card(JPanel page, String heading) {
            super(new GridBagLayout());
            setOpaque(false);
            setBorder(new EmptyBorder(14, 18, 12, 18));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            if (heading != null) {
                JLabel h = new JLabel("<html><span style='color:#F2A5B6'>♥</span>&nbsp; " + t(heading) + "</html>");
                h.setFont(cute(Font.BOLD, 12.5f));
                h.setForeground(ACCENT_DARK);
                h.setAlignmentX(Component.LEFT_ALIGNMENT);
                h.setBorder(new EmptyBorder(14, 4, 6, 0));
                page.add(title = h);
            }
            page.add(this);
        }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(0, 0, 0, 110));
            g.fill(new RoundRectangle2D.Double(0, 4, getWidth() - 1, getHeight() - 2, 20, 20));
            g.setPaint(new GradientPaint(0, 0, new Color(0x1B, 0x18, 0x21), 0, getHeight(), new Color(0x15, 0x13, 0x1A)));
            g.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 3, 20, 20));
            g.setColor(LINE);
            g.draw(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 3, 20, 20));
            g.dispose();
        }

        /** label (+ grey note) on the left, control on the right. */
        <T extends JComponent> T add(String label, String note, T control) {
            if (row > 0) {
                JPanel sep = new JPanel(null); sep.setBackground(LINE); sep.setPreferredSize(new Dimension(1, 1)); sep.setMinimumSize(new Dimension(1, 1));
                GridBagConstraints s = gbc(0, row++); s.gridwidth = 2; s.fill = GridBagConstraints.HORIZONTAL; s.insets = new Insets(2, 0, 2, 0);
                super.add(sep, s);
            }
            JPanel left = new JPanel();
            left.setOpaque(false);
            left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
            int room = ROOM - control.getPreferredSize().width;                                  // in HTML "1px" is 1.3 pixels
            JLabel l = new JLabel(t(label));
            l.setFont(ui(Font.BOLD, 13.5f)); l.setForeground(TEXT);
            if (l.getPreferredSize().width > room - 6) l.setText("<html><div style='width:" + (int) ((room - 6) / 1.3) + "px'>" + t(label) + "</div></html>");
            left.add(l);
            if (note != null) {
                JLabel n = new JLabel("<html><div style='width:" + Math.min(250, (int) (room / 1.3)) + "px'>" + t(note) + "</div></html>");
                n.setFont(ui(Font.PLAIN, 12)); n.setForeground(MUTED);
                n.setBorder(new EmptyBorder(2, 0, 0, 0));
                left.add(n);
            }
            GridBagConstraints a = gbc(0, row); a.weightx = 1; a.fill = GridBagConstraints.HORIZONTAL; a.insets = new Insets(8, 2, 8, 16);
            JPanel line = new JPanel(new GridBagLayout());                                       // every row divides its width by itself, a wide control elsewhere does not squeeze this text
            line.setOpaque(false);
            line.add(left, a);
            control.setMinimumSize(control.getPreferredSize());
            left.setMinimumSize(new Dimension(140, left.getPreferredSize().height));
            GridBagConstraints b = gbc(1, row); b.anchor = GridBagConstraints.EAST; b.insets = new Insets(8, 0, 8, 2);
            line.add(control, b);
            GridBagConstraints w = gbc(0, row++); w.gridwidth = 2; w.weightx = 1; w.fill = GridBagConstraints.HORIZONTAL;
            super.add(line, w);
            return control;
        }

        void note(String html) {
            JLabel n = new JLabel("<html><div style='width:" + (int) (ROOM / 1.3) + "px'>" + t(html) + "</div></html>");
            n.setFont(ui(Font.PLAIN, 12)); n.setForeground(MUTED);
            GridBagConstraints a = gbc(0, row++); a.gridwidth = 2; a.weightx = 1; a.fill = GridBagConstraints.HORIZONTAL; a.insets = new Insets(6, 2, 6, 2);
            super.add(n, a);
        }

        void full(JComponent c) {
            GridBagConstraints a = gbc(0, row++); a.gridwidth = 2; a.weightx = 1; a.fill = GridBagConstraints.HORIZONTAL; a.insets = new Insets(4, 0, 8, 0);
            super.add(c, a);
        }
    }

    static GridBagConstraints gbc(int x, int y) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = x; g.gridy = y; g.anchor = GridBagConstraints.WEST;
        return g;
    }

    // ------------------------------------------------------------------ controls (each registers its key)

    private void reg(String key, Supplier<String> get, Runnable reset) {
        values.put(key, get);
        resetters.put(key, reset);
        if (collecting != null) collecting.add(key);
    }

    Toggle toggle(Card c, String key, String label, String note) {
        final Toggle t = new Toggle(NeuroCfg.on(key));
        reg(key, () -> Boolean.toString(t.on), () -> t.set("true".equalsIgnoreCase(NeuroCfg.DEFAULTS.get(key))));
        return c.add(label, note, t);
    }

    JSpinner number(Card c, String key, String label, String note, double min, double max, double step) {
        boolean dbl = step < 1;
        double v = Math.max(min, Math.min(max, NeuroCfg.d(key)));
        final JSpinner s = new JSpinner(dbl ? new SpinnerNumberModel(v, min, max, step) : new SpinnerNumberModel((int) Math.round(v), (int) min, (int) max, (int) step));
        s.setPreferredSize(new Dimension(96, 30));
        s.setFont(ui(Font.PLAIN, 13));
        Light.spinner(s);
        s.addChangeListener(e -> changed());
        reg(key, () -> { Object o = s.getValue(); return dbl ? String.valueOf(Math.round(((Number) o).doubleValue() * 100) / 100.0) : String.valueOf(((Number) o).intValue()); },
            () -> { try { double dv = Double.parseDouble(NeuroCfg.DEFAULTS.get(key)); s.setValue(dbl ? (Object) dv : (Object) (int) Math.round(dv)); } catch (Exception e) { } });
        return c.add(label, note, s);
    }

    JSlider slider(Card c, String key, String label, String note) {
        final JSlider s = new JSlider(0, 100, Math.max(0, Math.min(100, NeuroCfg.i(key))));
        Light.slider(s);
        s.setPreferredSize(new Dimension(170, 30));
        final JLabel val = new JLabel(s.getValue() + "%");
        val.setFont(ui(Font.BOLD, 12.5f)); val.setForeground(ACCENT_DARK);
        val.setPreferredSize(new Dimension(42, 20));
        val.setHorizontalAlignment(SwingConstants.RIGHT);
        s.addChangeListener(e -> { val.setText(s.getValue() + "%"); changed(); });
        JPanel p = new JPanel(new BorderLayout(4, 0)); p.setOpaque(false);
        p.add(s, BorderLayout.CENTER); p.add(val, BorderLayout.EAST);
        reg(key, () -> String.valueOf(s.getValue()), () -> s.setValue(Integer.parseInt(NeuroCfg.DEFAULTS.get(key))));
        c.add(label, note, p);
        return s;
    }

    JComboBox<String> combo(Card c, String key, String label, String note, String[] shown, String[] stored, boolean editable) {
        final JComboBox<String> b = new JComboBox<String>(stored == null ? shown : words(shown));
        b.setEditable(editable);
        b.setFont(ui(Font.PLAIN, 13));
        Light.combo(b);
        b.setPreferredSize(new Dimension(220, 30));
        String cur = NeuroCfg.get(key);
        int idx = stored == null ? -1 : Arrays.asList(stored).indexOf(cur);
        if (idx >= 0) b.setSelectedIndex(idx); else b.setSelectedItem(cur);
        b.addActionListener(e -> changed());
        reg(key, () -> {
            int i = b.getSelectedIndex();
            if (stored != null && i >= 0 && i < stored.length && !editable) return stored[i];
            Object o = b.isEditable() ? b.getEditor().getItem() : b.getSelectedItem();
            return o == null ? "" : o.toString();
        }, () -> { String dv = NeuroCfg.DEFAULTS.get(key); int i = stored == null ? -1 : Arrays.asList(stored).indexOf(dv); if (i >= 0) b.setSelectedIndex(i); else b.setSelectedItem(dv); });
        return c.add(label, note, b);
    }

    JTextField text(Card c, String key, String label, String note, int cols) {
        final JTextField f = Light.field(new JTextField(NeuroCfg.get(key), cols));
        f.setFont(ui(Font.PLAIN, 13));
        reg(key, () -> f.getText().trim(), () -> f.setText(NeuroCfg.DEFAULTS.get(key)));
        return c.add(label, note, f);
    }

    JTextArea area(Card c, String key, String label, String note) {
        final JTextArea a = Light.area(new JTextArea(NeuroCfg.get(key).replace(",", "\n"), 4, 10));
        a.setFont(ui(Font.PLAIN, 12.5f));
        JScrollPane sp = Light.scroll(new JScrollPane(a), SURF2);
        sp.setBorder(BorderFactory.createLineBorder(LINE, 1, true));
        sp.setPreferredSize(new Dimension(260, 92));
        reg(key, () -> a.getText().trim().replaceAll("\\s*\\n\\s*", ","), () -> a.setText(NeuroCfg.DEFAULTS.get(key).replace(",", "\n")));
        c.add(label, note, sp);
        return a;
    }

    Swatch color(Card c, String key, String label, String note) {
        final Swatch s = new Swatch(NeuroCfg.color(key, Color.WHITE), t(label));
        reg(key, () -> NeuroCfg.hex(s.color), () -> s.set(Bubble.col(NeuroCfg.DEFAULTS.get(key), Color.WHITE)));
        return c.add(label, note, s);
    }

    private static String[] words(String[] s) { String[] r = new String[s.length]; for (int i = 0; i < r.length; i++) r[i] = t(s[i]); return r; }

    /** Two-or-more option segmented control stored as one key. */
    Segmented segmented(Card c, String key, String label, String note, String[] shown, String[] stored) {
        final Segmented s = new Segmented(shown, Math.max(0, Arrays.asList(stored).indexOf(NeuroCfg.get(key))));
        reg(key, () -> stored[s.sel], () -> s.set(Math.max(0, Arrays.asList(stored).indexOf(NeuroCfg.DEFAULTS.get(key)))));
        return c.add(label, note, s);
    }

    class Toggle extends JComponent {
        boolean on;
        Toggle(boolean on) {
            this.on = on;
            setPreferredSize(new Dimension(46, 26));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent e) { set(!Toggle.this.on); changed(); } });
        }
        void set(boolean v) { on = v; repaint(); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = 44, h = 24, y = (getHeight() - h) / 2;
            if (on) g.setPaint(new GradientPaint(0, y, ACCENT, w, y + h, MAUVE));
            else g.setColor(new Color(0x2A, 0x26, 0x30));
            g.fillRoundRect(0, y, w, h, h, h);
            g.setColor(new Color(0, 0, 0, 90));
            g.fillOval(on ? w - h + 3 : 3, y + 5, h - 6, h - 6);
            g.setColor(on ? new Color(0x1A, 0x10, 0x18) : new Color(0x8A, 0x84, 0x90));
            g.fillOval(on ? w - h + 3 : 3, y + 3, h - 6, h - 6);
            if (on) { g.setColor(new Color(255, 255, 255, 210)); g.setFont(ui(Font.BOLD, 10)); g.drawString("♥", w / 2 - 10, y + h / 2 + 4); }
            g.dispose();
        }
    }

    final class Swatch extends JComponent {
        Color color;
        Swatch(Color c, final String title) {
            color = c;
            setPreferredSize(new Dimension(96, 30));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText(t("點一下挑顏色"));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    Color nc = JColorChooser.showDialog(d, title, color);
                    if (nc != null) { set(nc); changed(); }
                }
            });
        }
        void set(Color c) { color = c; repaint(); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(SURF2); g.fillRoundRect(0, 1, getWidth() - 1, getHeight() - 3, 10, 10);
            g.setColor(LINE); g.drawRoundRect(0, 1, getWidth() - 1, getHeight() - 3, 10, 10);
            g.setColor(color); g.fillRoundRect(5, 6, 22, getHeight() - 13, 6, 6);
            g.setColor(new Color(0, 0, 0, 50)); g.drawRoundRect(5, 6, 22, getHeight() - 13, 6, 6);
            g.setFont(ui(Font.PLAIN, 12)); g.setColor(TEXT);
            g.drawString(NeuroCfg.hex(color), 33, getHeight() / 2 + 4);
            g.dispose();
        }
    }

    final class Segmented extends JComponent {
        final String[] labels;
        int sel;
        Segmented(String[] said, int sel) {
            this.labels = words(said); this.sel = sel;
            int wide = 72;
            for (String s : labels) wide = Math.max(wide, getFontMetrics(ui(Font.BOLD, 13)).stringWidth(s));
            setPreferredSize(new Dimension(Math.max(200, labels.length * (wide + 24)), 32));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { set(Math.min(Segmented.this.labels.length - 1, e.getX() * Segmented.this.labels.length / Math.max(1, getWidth()))); changed(); }
            });
        }
        void set(int i) { sel = i; repaint(); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight(), n = labels.length, cw = w / n;
            g.setColor(new Color(0x1E, 0x1B, 0x24)); g.fillRoundRect(0, 0, w - 1, h - 1, h, h);
            g.setColor(LINE); g.drawRoundRect(0, 0, w - 1, h - 1, h, h);
            g.setColor(new Color(0, 0, 0, 90)); g.fillRoundRect(sel * cw + 2, 3, cw - 4, h - 4, h - 4, h - 4);
            g.setPaint(new GradientPaint(sel * cw, 0, ACCENT, (sel + 1) * cw, 0, MAUVE));
            g.fillRoundRect(sel * cw + 2, 2, cw - 4, h - 5, h - 4, h - 4);
            g.setColor(new Color(255, 255, 255, 46)); g.drawRoundRect(sel * cw + 4, 3, cw - 8, h - 8, h - 6, h - 6);
            g.setFont(ui(Font.BOLD, 13));
            for (int i = 0; i < n; i++) {
                int tw = g.getFontMetrics().stringWidth(labels[i]);
                g.setColor(i == sel ? Color.WHITE : TEXT);
                g.drawString(labels[i], i * cw + (cw - tw) / 2, h / 2 + g.getFontMetrics().getAscent() / 2 - 2);
            }
            g.dispose();
        }
    }

    static JButton flatButton(String text, final boolean primary) {
        JButton b = new JButton(t(text)) {
            boolean hover;
            {
                setContentAreaFilled(false); setFocusPainted(false); setBorderPainted(false);
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                addMouseListener(new MouseAdapter() {
                    @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                    @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
                });
            }
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (primary) {
                    g.setColor(new Color(0, 0, 0, 110)); g.fillRoundRect(1, 3, getWidth() - 2, getHeight() - 2, 16, 16);
                    if (!isEnabled()) g.setColor(new Color(0x3A, 0x33, 0x3D));
                    else g.setPaint(hover ? new GradientPaint(0, 0, ROSE, getWidth(), 0, ACCENT) : new GradientPaint(0, 0, ACCENT, getWidth(), getHeight(), MAUVE));
                    g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 3, 16, 16);
                } else {
                    g.setColor(hover ? new Color(0x2A, 0x26, 0x30) : new Color(0x1E, 0x1B, 0x24)); g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 3, 16, 16);
                    g.setColor(hover ? ACCENT : LINE); g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 3, 16, 16);
                }
                g.dispose();
                super.paintComponent(g0);
            }
        };
        b.setFont(ui(Font.BOLD, 13));
        b.setForeground(primary ? Color.WHITE : TEXT);
        b.setBorder(new EmptyBorder(7, 18, 7, 18));
        return b;
    }

    // ------------------------------------------------------------------ live caption preview

    final class Preview extends JComponent {
        BufferedImage mascot;
        boolean dark = true;
        Preview() {
            setPreferredSize(new Dimension(10, 210));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText(t("點一下切換深色／淺色桌面"));
            try { File f = new File("./img/Neuron/shime1.png"); if (f.isFile()) mascot = ImageIO.read(f); } catch (Throwable t) { }
            addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent e) { dark = !dark; repaint(); } });
            onChange.add(this::repaint);
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            java.awt.Shape seen = g.getClip();
            g.clip(new RoundRectangle2D.Double(0, 0, w, h, 16, 16));
            g.setPaint(dark ? new GradientPaint(0, 0, new Color(0x2B, 0x31, 0x45), w, h, new Color(0x16, 0x1A, 0x26))
                            : new GradientPaint(0, 0, new Color(0xE9, 0xEE, 0xF5), w, h, new Color(0xC9, 0xD3, 0xE2)));
            g.fillRect(0, 0, w, h);
            g.setClip(seen);
            try {
                Bubble.Style st = Bubble.Style.from(NeuroSettings.this::formValue).of(NeuroSettings.this::formValue, "Neuron");
                String say = "我今天又變得更聰明了，大概。", big = formValue("Language"), small = formValue("Subtitle");
                BufferedImage p = Bubble.preview(Lang.in("Neuron", say, Lang.known(big) ? big : "en"), Lang.known(small) && !small.equals(big) ? Lang.in("Neuron", say, small) : null, st);
                int mx = w / 2, my = h - 8;
                Rectangle vis = new Rectangle(0, 0, 0, 0);
                if (mascot != null) {
                    int ix = mx - mascot.getWidth() / 2, iy = my - mascot.getHeight();
                    g.drawImage(mascot, ix, iy, null);
                    Rectangle o = Bubble.opaque(mascot);
                    vis = o == null ? new Rectangle(ix, iy, mascot.getWidth(), mascot.getHeight()) : new Rectangle(ix + o.x, iy + o.y, o.width, o.height);
                } else vis = new Rectangle(mx - 40, my - 120, 80, 120);
                int py = vis.y - p.getHeight() - st.gap + (st.caption ? Math.min(6, vis.height / 10) : 0);
                g.drawImage(p, vis.x + vis.width / 2 - p.getWidth() / 2, Math.max(4, py), null);
            } catch (Throwable t) { }
            g.setFont(ui(Font.PLAIN, 11)); g.setColor(dark ? new Color(255, 255, 255, 120) : new Color(0, 0, 0, 110));
            g.drawString(t("即時預覽（點一下換背景）"), 12, 20);
            g.dispose();
        }
    }

    // ------------------------------------------------------------------ the pages

    static final String LANGUAGE = "語言", VOICE = "語音";

    /** What they call the user. */
    private void addressRows(Card a) {
        final JComboBox<String> c = combo(a, "Address", "怎麼叫你", "也可以直接跟牠們說「叫我老大」", Address.NAMES, Address.KEYS, false);
        final JTextField f = text(a, "AddressOwn", "自訂的稱呼", "選「自訂」才會用到。沒有錄過音，裝了即時語音才念得出來；中文名字只有中文語音會念", 12);
        Runnable r = () -> f.setEnabled(c.getSelectedIndex() == 4);
        c.addActionListener(e -> r.run());
        r.run();
    }

    private interface Job { void run(Online.To to) throws Exception; }
    private final List<Runnable> onSave = new ArrayList<Runnable>();

    /** A model of a company on the internet, with the user's own key (see Online). */
    private void onlineRows(final Card c) {
        c.note("用你自己的 API 金鑰，聊天比較聰明，不用裝小模型。金鑰要到那家公司的網站申請，通常要付費。<b>你打給牠們的字和最近幾句對話會送到那家公司。</b>只有填了下面的「API 看圖模型」，問「我在幹嘛？」的截圖才會送過去。");
        final JComboBox<String> s = combo(c, "ApiService", "哪一家", null, Online.column(1), Online.column(0), false);
        s.setMaximumRowCount(12);
        final JTextField u = Light.field(new JTextField(18));
        u.setFont(ui(Font.PLAIN, 13));
        c.add("網址", "金鑰只會送到這裡", u);
        final String[] own = {NeuroCfg.get("ApiUrl")};
        reg("ApiUrl", () -> "other".equals(Online.SERVICES[s.getSelectedIndex()][0]) ? u.getText().trim() : own[0], () -> own[0] = "");
        final javax.swing.JPasswordField k = new javax.swing.JPasswordField(18);
        Light.field(k);
        k.setFont(ui(Font.PLAIN, 13));
        final JLabel has = new JLabel(" ");
        has.setFont(ui(Font.PLAIN, 11.5f)); has.setForeground(MUTED);
        final JButton gone = flatButton("清掉", false);
        final boolean[] drop = {false};
        JPanel kp = new JPanel(new BorderLayout(6, 4)); kp.setOpaque(false);
        JPanel kl = new JPanel(new BorderLayout()); kl.setOpaque(false); kl.add(has, BorderLayout.CENTER); kl.add(gone, BorderLayout.EAST);
        kp.add(k, BorderLayout.NORTH); kp.add(kl, BorderLayout.SOUTH);
        c.add("API 金鑰", "用你的 Windows 帳號加密，只存在這台電腦", kp);
        final JComboBox<String> m = combo(c, "ApiModel", "模型", "按「查模型」會列出這家有哪些；便宜、快的小模型就夠了", new String[]{NeuroCfg.get("ApiModel")}, null, true);
        combo(c, "ApiReasoning", "推理等級", "低＝跟以前一樣快；中、高＝讓模型先想一下，比較聰明但慢一點、花比較多 token。關＝盡量不想；只分開關的服務，低和關一樣都不思考", new String[]{"關", "低", "中", "高"}, new String[]{"off", "low", "medium", "high"}, false);
        text(c, "ApiVisionModel", "API 看圖模型", "留空＝用這台電腦的看圖模型；填了以後，問「我在幹嘛？」的截圖會送到這家 API。要填會看圖片的模型，例如 gpt-4o、gemini-…、claude-…、qwen-vl…", 18);
        final JButton list = flatButton("查模型", false), test = flatButton("試試看", true);
        final JLabel said = new JLabel(" ");
        said.setFont(ui(Font.PLAIN, 12.5f)); said.setForeground(MUTED);
        JPanel t = new JPanel(new BorderLayout(10, 0)), tb = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        t.setOpaque(false); tb.setOpaque(false); tb.add(list); tb.add(test);
        t.add(tb, BorderLayout.WEST); t.add(said, BorderLayout.CENTER);
        t.setPreferredSize(new Dimension(100, 48));
        c.full(t);
        toggle(c, "ApiSelf", "牠們自己開口時也用", "關著的話，只有你跟牠們說話才會用到，比較省錢");
        toggle(c, "ApiTitles", "可以把視窗標題送過去", "這樣牠們才能用它聊你在做什麼。標題裡可能有檔名、聊天對象的名字");

        final Supplier<String> at = () -> Online.address(Online.SERVICES[s.getSelectedIndex()][0], u.getText());
        final Runnable shown = () -> { boolean y = !drop[0] && Online.hasKey(at.get()); has.setText(t(y ? "已經存好了，要換再填" : "還沒填")); gone.setVisible(y); };
        final Runnable service = () -> {
            String[] x = Online.SERVICES[s.getSelectedIndex()];
            boolean o = x[2].isEmpty();
            u.setText(o ? own[0] : x[2]); u.setEditable(o); u.setCaretPosition(0);
            k.setText(""); drop[0] = false; said.setText(" ");
            shown.run();
        };
        final int[] was = {s.getSelectedIndex()};
        s.addActionListener(e -> { if (s.getSelectedIndex() == was[0]) return; if (Online.SERVICES[was[0]][2].isEmpty()) own[0] = u.getText().trim(); was[0] = s.getSelectedIndex(); m.setSelectedItem(""); service.run(); });
        u.addFocusListener(new java.awt.event.FocusAdapter() { @Override public void focusLost(java.awt.event.FocusEvent e) { shown.run(); } });
        gone.addActionListener(e -> { drop[0] = true; k.setText(""); shown.run(); });
        service.run();
        final Supplier<Online.To> to = () -> {
            String typed = Online.clean(new String(k.getPassword()));
            Object o = m.getEditor().getItem();
            return new Online.To(Online.SERVICES[s.getSelectedIndex()][0], u.getText(), o == null ? "" : o.toString(), !typed.isEmpty() ? typed : drop[0] ? null : Online.key(at.get()));
        };
        final java.util.function.BiConsumer<String, Boolean> say = (x, bad) -> SwingUtilities.invokeLater(() -> {
            said.setText("<html><div style='width:250px'>" + x.replace("&", "&amp;").replace("<", "&lt;") + "</div></html>"); said.setForeground(bad ? new Color(0xC0, 0x32, 0x4A) : TEXT);
            list.setEnabled(true); test.setEnabled(true);
        });
        final java.util.function.Consumer<Job> work = j -> {
            final Online.To x = to.get();
            list.setEnabled(false); test.setEnabled(false); said.setText(t("連線中……")); said.setForeground(MUTED);
            Thread th = new Thread(() -> { try { j.run(x); } catch (Online.Refused e) { say.accept(t(e.getMessage()), true); } catch (Throwable e) { say.accept(t("連不上，檢查一下網路和網址"), true); } }, "NeuroApiTry");
            th.setDaemon(true); th.start();
        };
        list.addActionListener(e -> work.accept(x -> {
            List<String> l = Online.models(x);
            SwingUtilities.invokeLater(() -> {
                Object cur = m.getEditor().getItem();
                m.setModel(new javax.swing.DefaultComboBoxModel<String>(l.toArray(new String[0])));
                m.setSelectedItem(cur == null ? "" : cur);
                if (m.isShowing() && !l.isEmpty()) m.showPopup();
            });
            say.accept(t(l.isEmpty() ? "這家沒有列出模型，自己填名稱" : "找到了，從上面的清單選一個"), false);
        }));
        test.addActionListener(e -> work.accept(x -> {
            boolean zh = Lang.text().startsWith("zh") || Lang.menu().startsWith("zh");
            String a = Online.ask(x, zh ? "你扮演Evil，電腦桌面上的小桌寵，嘴巴很壞，其實很關心人。只用台灣的繁體中文說一句話，不超過20個字。" : "You are Evil, a tiny desktop pet with a sharp tongue who secretly cares. Answer with one short sentence.", new ArrayList<String[]>(), zh ? "你好，聽得到我說話嗎？" : "Hello, can you hear me?", 0.7, 300);
            say.accept(a.isEmpty() ? t("連上了，可是沒有回答，換一個模型試試") : "Evil" + Words.colon(Lang.menu()) + (a.length() > 90 ? a.substring(0, 90) + "…" : a), a.isEmpty());
        }));
        onSave.add(() -> {
            String typed = Online.clean(new String(k.getPassword()));
            if (!typed.isEmpty()) Online.keep(at.get(), typed); else if (drop[0]) Online.keep(at.get(), null);
        });
    }

    private void buildLanguagePage(boolean first) {
        JPanel p = page(LANGUAGE, "語言", "牠們寫什麼字、說什麼話、怎麼叫你。");
        if (!first) new Card(p, null).full(new Preview());                  // the first window has the pet itself next to it, and the things to install must be seen without scrolling
        String[] none = new String[Lang.ALL.length + 1], off = new String[none.length], auto = new String[none.length], names = new String[none.length];
        for (int i = 0; i < none.length; i++) { off[i] = i == 0 ? "off" : Lang.ALL[i - 1]; none[i] = i == 0 ? "不顯示" : Lang.NAMES[i - 1]; auto[i] = i == 0 ? "auto" : Lang.ALL[i - 1]; names[i] = i == 0 ? "跟 Windows 一樣" : Lang.NAMES[i - 1]; }
        Card a = new Card(p, "牠們");
        combo(a, "Language", "文字", "頭上出現的字", Lang.NAMES, Lang.ALL, false);
        segmented(a, "VoiceLanguage", "語音", "只有英文和中文兩種", new String[]{"英文", "中文"}, new String[]{"en", "zh"});
        combo(a, "Subtitle", "翻譯字幕", "在字的下面用小字附上翻譯", none, off, false);
        final String jaKo = "日文和韓文：台詞庫裡的句子都翻好了。小模型臨時想的話，日文和韓文翻得不好，所以選了這兩種的時候，牠們自己開口只講台詞庫裡的話；你跟牠們說話時還是會回答，只是偶爾會怪怪的。";
        if (!first) { a.note(jaKo); addressRows(new Card(p, "稱呼")); }
        else {
        Card c = new Card(p, "可以另外裝的（不裝也可以）");
        for (Addon x : new Addon[]{Addon.MODEL, Addon.VOICE}) if (!x.own()) c.add(x.title, x.about, new Addon.Row(x));
        c.add(Addon.EAR.title, Addon.EAR.about, new Addon.Row(Addon.EAR));
        c.add(Addon.EYE.title, Addon.EYE.about, new Addon.Row(Addon.EYE));
        c.note("按「安裝」才會下載，裝的時候可以關掉這個視窗。之後在設定的「語音」和「小模型與偷看」頁隨時能裝、能移除。不想裝小模型，也可以在那一頁填自己的 API 金鑰。");
        addressRows(new Card(p, "稱呼"));
        }
        Card b = new Card(p, "選單");
        combo(b, "MenuLanguage", "選單和設定的語言", null, names, auto, false);
        if (first) b.note(jaKo);
    }

    private void buildCaptionPage() {
        JPanel p = page("字幕外觀", "字幕外觀", "講話時頭上出現的字。預設是跟直播一樣的字幕：白字、深色描邊、沒有底框，邊講邊一個字一個字出現。");
        Card pv = new Card(p, null);
        pv.full(new Preview());

        Card a = new Card(p, "樣式");
        segmented(a, "BubbleStyle", "顯示方式", "泡泡的底色、邊框都可以自己調", new String[]{"直播字幕", "對話泡泡"}, new String[]{"caption", "bubble"});
        toggle(a, "BubbleTypewriter", "逐字出現", "跟著語音的長度一個字一個字打出來");
        number(a, "BubbleGap", "離頭頂的距離", "像素；負數會再往下貼近頭髮", -40, 80, 1);
        number(a, "BubbleMaxWidth", "一行最寬", "像素；超過就換行", 120, 600, 10);

        Card f = new Card(p, "字體");
        List<String> fams = new ArrayList<String>(Bubble.bundledFamilies());
        LinkedHashSet<String> lat = new LinkedHashSet<String>(); lat.add("First Coffee"); lat.addAll(fams);
        LinkedHashSet<String> cjk = new LinkedHashSet<String>(); cjk.add("GenSenRounded2 TW H"); cjk.addAll(fams); cjk.add("Microsoft JhengHei");
        String[] sys = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        lat.addAll(Arrays.asList(sys)); cjk.addAll(Arrays.asList(sys));
        combo(f, "BubbleLatinFont", "英文字體", "預設 First Coffee（直播字幕那套）", lat.toArray(new String[0]), null, true);
        combo(f, "BubbleCjkFont", "中文字體", "預設源泉圓體 Heavy；兩套都在 fonts 資料夾", cjk.toArray(new String[0]), null, true);
        number(f, "BubbleFontSize", "字體大小", null, 10, 40, 1);

        Card cap = new Card(p, "直播字幕的顏色");
        color(cap, "CaptionTextColor", "字的顏色", null);
        toggle(cap, "CaptionByRole", "描邊照說話的人換顏色", "Neuro 粉色、Evil 紅色、Vedal（烏龜）綠色；對話泡泡換的是邊框");
        color(cap, "CaptionColorNeuron", "Neuro 的顏色", null);
        color(cap, "CaptionColorEviling", "Evil 的顏色", null);
        color(cap, "CaptionColorTuteling", "Vedal（烏龜）的顏色", null);
        color(cap, "CaptionOutlineColor", "描邊顏色", "沒有照人換顏色的時候");
        number(cap, "CaptionOutlineWidth", "描邊粗細", "0 = 不描邊", 0, 8, 1);
        toggle(cap, "CaptionShadow", "淡淡的陰影", "在淺色桌面上比較看得清楚");

        Card bub = new Card(p, "對話泡泡的顏色");
        color(bub, "BubbleBgColor", "底色", null);
        slider(bub, "BubbleBgAlpha", "底色不透明度", "100% = 完全不透明");
        color(bub, "BubbleBorderColor", "邊框顏色", null);
        color(bub, "BubbleTextColor", "字的顏色", null);
    }

    private void buildSpeechPage() {
        JPanel p = page("講話", "講話", "牠們多久講一次話、被叫閉嘴後安靜多久。");
        Card a = new Card(p, null);
        toggle(a, "Speech", "讓牠們講話", "自己隨機講話、回你的話");
        toggle(a, "Bubble", "顯示字幕", "關掉就只有聲音");
        number(a, "ChatIntervalSeconds", "平均幾秒講一次話", null, 10, 3600, 10);
        number(a, "BubbleSeconds", "字幕至少顯示幾秒", null, 1, 60, 1);
        Card b = new Card(p, "安靜");
        number(b, "ShutUpCooldownSeconds", "叫牠閉嘴後安靜幾秒", "右鍵選單的「閉嘴」，或點一下字幕", 0, 3600, 5);
        number(b, "QuietDefaultMinutes", "說「別吵」時安靜幾分鐘", "在「跟牠們說話」裡說「我要工作了別吵」之類的話", 1, 600, 5);
    }

    private void buildVoicePage() {
        JPanel p = page("語音", "語音", "固定的台詞用預錄語音；牠們臨時想出來的話，由處理器當場念出來，不吃顯卡。");
        Card a = new Card(p, null);
        toggle(a, "Voice", "開啟語音", null);
        slider(a, "VoiceVolume", "音量", null);
        toggle(a, "ClipVoice", "播放預錄語音", "voice 資料夾裡的 " + VoiceClips.count() + " 段");
        toggle(a, "ClipsWhenBusy", "忙碌或遊戲模式時照樣播預錄語音", null);
        toggle(a, "TutelSqueak", "Tutel 的啾啾聲", "想換成自己的聲音，就把 wav 或 mp3 放進 voice 資料夾裡的 Tuteling 資料夾");
        Card so = new Card(p, "唱歌");
        slider(so, "SongVolume", "唱歌的音量", "牠們唱歌時歌有多大聲；歌放在 songs 資料夾裡，現在有 " + Songs.all().size() + " 首");
        combo(so, "SongPlace", "在哪裡唱", "站在網頁或視窗上時，先一起跳下來再唱", new String[]{"螢幕最底層", "畫面下半部就好", "留在原地"}, new String[]{"floor", "low", "any"}, false);
        toggle(so, "Karaoke", "可以從 Karaoke 網站點歌", "右鍵 → 唱歌 → 從網站點歌。只有你搜尋和點歌的時候才會連過去");
        so.add("歌存在哪裡", Karaoke.where(46), Karaoke.opener());
        toggle(so, "KaraokeDelete", "從網站抓的歌唱完就刪掉", "平常會留著，下次不用再抓。打開後，唱完或停掉就連歌詞一起刪除，不能復原；你自己放的歌和歌單裡的不會動");
        toggle(so, "SongLights", "唱歌時有舞台燈光", "聚光燈從螢幕上方照下來，照拍子左右輪流閃：Neuro 粉色，Evil 紅色。不會擋到滑鼠");
        toggle(so, "SongLamps", "看得到燈具", "關掉就只有光束，上面的燈不會擋到畫面");
        toggle(so, "SongLightsMove", "燈光跟著節奏搖晃", "輪到的那盞甩過來對準她、彈一下");
        toggle(so, "SongCaption", "唱歌時顯示歌詞", "歌的旁邊有同名的 .lrc 檔才有；顏色照唱的人");
        toggle(so, "SongTranslation", "歌詞下面附上翻譯", "翻成「語言」頁選的翻譯字幕");
        toggle(so, "SongSway", "唱歌時跟著節拍搖擺", "關掉就站著唱，只有嘴巴動");
        toggle(so, "SongListen", "沒唱的坐在旁邊跟著搖頭", null);
        toggle(so, "SongGlow", "副歌時站起來揮螢光棒", null);
        toggle(so, "SongRide", "烏龜跳到頭上一起唱", "跟 Vedal 合唱的歌");
        toggle(so, "SongEncore", "唱完問要不要安可", "出現一張小卡片。關掉也可以打「安可」或「再來一首」");
        toggle(so, "SongCounts", "記住你最常點的歌", "點三次以上的會排成「你最常點的」，在 右鍵 → 唱歌 → 唱一份歌單。只存在這台電腦");
        toggle(so, "SongOffer", "偶爾問你要不要再聽常點的歌", null);
        toggle(so, "SingAlone", "偶爾自己唱起歌來", "不用你點。全螢幕、專心、遊戲模式、電腦在放音樂或你不在的時候不會唱");
        number(so, "SingAloneMinutes", "大約幾分鐘唱一次", null, 5, 600, 5);
        List<String> an = new ArrayList<String>(java.util.Arrays.asList("全部的歌", "你最常點的")), ak = new ArrayList<String>(java.util.Arrays.asList("all", "fav"));
        for (String n : Playlist.names()) { an.add(n); ak.add("list:" + n); }
        combo(so, "SingAloneFrom", "自己唱的時候從哪裡挑", "只挑已經在電腦裡的歌；網站上的歌要先唱過一次", an.toArray(new String[0]), ak.toArray(new String[0]), false);
        Card ea = new Card(p, "用說的（可以不裝）");
        ea.add(Addon.EAR.title, Addon.EAR.about, new Addon.Row(Addon.EAR));
        toggle(ea, "Ear", "開啟語音輸入", "只有按著的時候才開麥克風。對話視窗裡的麥克風按鈕也可以按住說話");
        combo(ea, "EarKey", "按住哪個鍵說話", "放開就送出；只輕碰一下不算", new String[]{"F8", "F9", "F10", "F6", "Pause", "Scroll Lock", "右邊的 Ctrl", "不用按鍵"}, Ear.KEYS, false);
        combo(ea, "EarLanguage", "你說哪種話", null, new String[]{"跟選單的語言一樣", "中文", "英文", "日文", "韓文", "自己判斷（比較慢）"}, new String[]{"menu", "zh", "en", "ja", "ko", "auto"}, false);
        Card b = new Card(p, "臨時想的話");
        b.add(Addon.VOICE.title, Addon.VOICE.about, new Addon.Row(Addon.VOICE));
        combo(b, "VoiceBackend", "怎麼念", "用處理器念時會多用約 1.4 GB 記憶體；電腦忙、記憶體不夠或一陣子沒用到就自動關掉",
            new String[]{"用處理器念", "用 NeoTTS 念（要自己開著，吃顯卡）", "不念，只顯示文字"}, new String[]{"cpu", "neotts", "off"}, false);
        b.note("目前狀態：<b>" + LiveVoice.status() + "</b>。還不能念的時候，牠們會改說錄好的台詞。");
        number(b, "NeoTtsIdleMinutes", "幾分鐘沒用到就關掉", null, 1, 240, 1);
        b = new Card(p, "NeoTTS 程式");
        text(b, "NeoTtsUrl", "NeoTTS 位址", "預設 http://127.0.0.1:18600", 18);
        text(b, "NeoTtsVoiceNeuron", "Neuro 的音色名稱", "要跟 NeoTTS 裡的音色名稱一樣", 10);
        text(b, "NeoTtsVoiceEviling", "Evil 的音色名稱", "要跟 NeoTTS 裡的音色名稱一樣", 10);
        text(b, "NeoTtsStartCommand", "自動啟動 NeoTTS 的指令", "留空＝不自動開，只在你自己開著時使用", 18);
        text(b, "NeoTtsFolder", "NeoTTS 資料夾", LiveVoice.bundled() ? "用處理器念的聲音檔案已經附在桌寵的資料夾裡，這裡不用填" : "用處理器念的時候，聲音檔案也是從這裡讀", 18);
    }

    private void buildLlmPage() {
        JPanel p = page("小模型與偷看", "小模型與偷看", "有模型，牠們才會自己想話說、好好跟你聊天。沒有的話只講台詞庫裡的話，打字也只會簡單回答。");
        Card a = new Card(p, null);
        boolean own = Ollama.bundled();
        toggle(a, "Llm", "讓牠們用模型想話說", null);
        final Segmented source = segmented(a, "LlmSource", "用哪一種", null, new String[]{"這台電腦的小模型", "網路上的（API）"}, new String[]{"local", "api"});
        a.note("目前狀態：<b>" + t(Ollama.status()) + "</b>");
        number(a, "LlmChance", "台詞由模型產生的機率", "0～1", 0, 1, 0.05);
        final Card online = new Card(p, "網路上的模型");
        onlineRows(online);
        final Card here = a = new Card(p, "這台電腦的小模型");
        Runnable which = () -> { online.setVisible(source.sel == 1); here.setVisible(source.sel == 0); };
        onChange.add(which);
        which.run();
        a.add(Addon.MODEL.title, Addon.MODEL.about, new Addon.Row(Addon.MODEL));
        combo(a, "LlmModel", "模型", "越大越像本人、也越慢：1.5b 約 1GB、3b 約 1.9GB、7b 約 4.7GB（要用顯卡）。3b、7b 要自己裝 Ollama 下載", new String[]{"qwen2.5:1.5b", "qwen2.5:3b", "qwen2.5:7b"}, null, true);
        toggle(a, "LlmUseGpu", "小模型用顯卡", own ? "附的這份只會用 CPU；要用顯卡請自己安裝 Ollama，再改下面的位址" : "預設關閉＝只用 CPU，不佔顯存");
        text(a, "LlmUrl", "Ollama 位址", null, 18);
        text(a, "LlmKeepAlive", "閒置多久卸載模型", "例如 3m", 6);
        Card b = new Card(p, "偷看視窗標題");
        toggle(b, "DesktopPeek", "偷看目前視窗的標題", "只讀視窗標題文字，不記錄鍵盤；除非你打開上面的「可以把視窗標題送過去」，不會上傳。關掉的話「我在幹嘛」也不看");
        toggle(b, "SwitchReact", "切換程式時馬上有反應", "打開或切到另一種程式，停留幾秒就會有一隻吐槽；同一種 15 分鐘內只講一次");
        number(b, "DesktopPeekChance", "平常聊到視窗的機率", "0～1；同一個程式待越久，會聊得越少", 0, 1, 0.05);
        area(b, "TitleBlacklist", "不讀的標題關鍵字", "一行一個。無痕視窗、網路銀行、密碼管理程式本來就不讀。畫面上有這些視窗時，問「我在幹嘛」也不會截圖");
        Card c = new Card(p, "問「我在幹嘛？」時看螢幕");
        c.add(Addon.EYE.title, Addon.EYE.about, new Addon.Row(Addon.EYE));
        toggle(c, "ScreenLook", "允許截圖給看圖模型看", "只在你問的時候截一張目前螢幕。用本機看圖模型時只送到本機 Ollama；填了 API 看圖模型時會送到那家 API。不存檔");
        combo(c, "VisionModel", "看圖模型", "qwen3-vl:2b 約 1.9GB；沒裝時改看視窗標題來猜", new String[]{"qwen3-vl:2b", "qwen2.5vl:3b"}, null, true);
        toggle(c, "VisionUseGpu", "看圖模型用顯卡", "用顯卡幾秒就看好，不用的話約半分鐘；電腦忙或遊戲模式時不會看圖");
        Card w = new Card(p, "翻譯歌詞");
        w.add(Addon.WORDS.title, Addon.WORDS.about, new Addon.Row(Addon.WORDS));
        w.note("用網路上的 API 時，翻譯會直接用 API 的模型，不用裝這個。");
    }

    static final String PERSONA = "個性與提示詞";
    /** The prompt: read it, change it, get the old one back. */
    private void buildPersonaPage() {
        JPanel p = page(PERSONA, PERSONA, "有小模型或 API 時，牠們照這裡寫的個性跟你聊天。改完按儲存，下一句就生效。");
        Card a = new Card(p, "Neuro");
        prompt(a, Persona.NEURO, "Neuro 的個性", 8);
        a = new Card(p, "Evil");
        prompt(a, Persona.EVIL, "Evil 的個性", 8);
        a = new Card(p, "牠們知道的事");
        a.note("一行一件：<b>關鍵字、關鍵字：內容</b>。你說的話裡有關鍵字，牠們才會想到那一件。可以寫你自己的事，例如「我的貓、布丁：主人的貓叫布丁，很怕洗澡。」");
        prompt(a, Persona.FACTS, null, 12);
        a = new Card(p, "示範對話");
        a.note("想要牠們怎麼回，寫幾句給牠們學最有用。一行一句：<b>你說的話 => 牠的回答</b>。原本附的示範照樣會用；把個性整個改掉的話，就只學你寫的。");
        prompt(a, Persona.NEURO_LIKE, "Neuro", 4);
        prompt(a, Persona.EVIL_LIKE, "Evil", 4);
        a = new Card(p, "自訂名句");
        a.note("你貼進來的句子，牠們偶爾會照著說。一行一句，不用小模型也能用。只想給其中一個說，前面加 <b>Neuro:</b> 或 <b>Evil:</b>");
        prompt(a, "OwnQuotes", null, 6);
        a = new Card(p, null);
        a.note("寫太長，小模型會變慢、也容易忘記前面。用網路上的 API 時，這些字會跟對話一起送到那家公司，不要寫密碼之類的東西。預錄的台詞不受影響。");
    }
    private void prompt(Card c, final String key, String label, int rows) {
        final JTextArea a = Light.area(new JTextArea(Persona.shown(key), rows, 10));
        a.setFont(ui(Font.PLAIN, 12.5f));
        a.setLineWrap(true);
        a.setCaretPosition(0);
        JScrollPane sp = Light.scroll(new JScrollPane(a), SURF2);
        sp.setBorder(BorderFactory.createLineBorder(LINE, 1, true));
        sp.setPreferredSize(new Dimension(100, rows * 19 + 14));
        reg(key, () -> Persona.stored(key, a.getText()), () -> { a.setText(Persona.standard(key)); a.setCaretPosition(0); });
        JPanel box = new JPanel(new BorderLayout(0, 5));
        box.setOpaque(false);
        if (label != null) { JLabel l = new JLabel(t(label)); l.setFont(ui(Font.PLAIN, 13)); l.setForeground(TEXT); box.add(l, BorderLayout.NORTH); }
        box.add(sp, BorderLayout.CENTER);
        c.full(box);
    }

    private void buildPerfPage() {
        JPanel p = page("效能與遊戲", "效能與遊戲", "電腦很忙時，牠們不用小模型、不即時合成語音（預錄語音照樣播）。");
        Card s = new Card(p, null);
        s.note("目前狀態：<b>" + (Perf.isBusy() ? "忙碌中（" + Perf.reason() + "）" : "不忙") + (Brain.quiet() ? "；安靜模式中" : "") + "</b>");
        Card a = new Card(p, null);
        toggle(a, "GameMode", "遊戲模式", "手動關掉小模型和即時語音，直到你再關掉遊戲模式");
        toggle(a, "PerfMode", "效能模式", "一鍵關掉小模型、即時語音、補幀、舞台燈光，給比較慢的電腦用。照樣會動、會唱歌、會說錄好的台詞；關掉就回到原本的設定");
        toggle(a, "PerfDetect", "自動偵測電腦很忙", "關掉的話，下面的條件全部不生效");
        toggle(a, "LlmNotice", "小模型暫停／恢復時跳出提示", "右下角的小卡片，5 秒後自己消失，點一下也會關掉");

        Card r = new Card(p, "哪些情況要關掉小模型");
        toggle(r, "PerfCpu", "CPU 使用率太高", "取平均值，短暫衝高不算，牠們自己想話、念話也不算");
        number(r, "CpuBusyPercent", "　超過幾 %", null, 10, 100, 5);
        toggle(r, "PerfGpu", "顯示卡使用率太高", "每 10 秒讀一次；顯示卡在休息時（例如動態桌布）不算");
        number(r, "GpuBusyPercent", "　超過幾 %", null, 10, 100, 5);
        toggle(r, "FullscreenSilent", "最上層是全螢幕程式", "全螢幕遊戲、全螢幕看影片等");
        toggle(r, "PerfPorts", "這些連接埠有程式在用", null);
        text(r, "BusyPorts", "　連接埠", "8188 是 ComfyUI；多個用逗號分隔", 12);

        Card b = new Card(p, "這些程式在跑時要關掉小模型");
        toggle(b, "PerfProcesses", "使用程式清單", "關掉的話，整份清單都不生效");
        b.note("每個程式可以單獨開關；預設全部照清單。下面可以加入你自己的遊戲（填執行檔名稱，例如 Palworld-Win64-Shipping.exe）。");
        b.full(new ProcessList());
    }

    static final Map<String, String> HERO = new LinkedHashMap<String, String>();
    static {
        HERO.put("字幕外觀", "hero_caption");
        HERO.put("講話", "hero_speech");
        HERO.put("語音", "hero_voice");
        HERO.put("小模型與偷看", "hero_llm");
        HERO.put("效能與遊戲", "hero_perf");
        HERO.put("心情與行為", "hero_life");
        HERO.put("桌寵基本", "hero_basic");
    }

    static final Map<String, String> FRIENDLY = new LinkedHashMap<String, String>();
    static {
        FRIENDLY.put("minecraft.windows.exe", "Minecraft");
        FRIENDLY.put("starrail.exe", "崩壞：星穹鐵道");
        FRIENDLY.put("genshinimpact.exe", "原神");
        FRIENDLY.put("zenlesszonezero.exe", "絕區零");
        FRIENDLY.put("valorant-win64-shipping.exe", "VALORANT");
        FRIENDLY.put("league of legends.exe", "英雄聯盟");
        FRIENDLY.put("cs2.exe", "Counter-Strike 2");
        FRIENDLY.put("robloxplayerbeta.exe", "Roblox");
        FRIENDLY.put("hd-player.exe", "BlueStacks");
    }

    /** Busy-program checklist: each row has its own switch; stored as BusyProcesses (all) + BusyProcessesOff (switched off). */
    final class ProcessList extends JPanel {
        final List<String> names = new ArrayList<String>();
        final java.util.Set<String> off = new java.util.HashSet<String>();
        final JPanel rows = new JPanel();

        ProcessList() {
            super(new BorderLayout(0, 8));
            setOpaque(false);
            rows.setOpaque(false);
            rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
            add(rows, BorderLayout.CENTER);
            final JTextField f = Light.field(new JTextField(20));
            f.setFont(ui(Font.PLAIN, 13));
            JButton addB = flatButton("加入", true);
            Runnable doAdd = () -> {
                String s = f.getText().trim();
                if (s.isEmpty()) return;
                if (!s.toLowerCase(java.util.Locale.ROOT).endsWith(".exe")) s = s + ".exe";
                for (String n : names) if (n.equalsIgnoreCase(s)) { f.setText(""); return; }
                names.add(s);
                f.setText("");
                rebuild();
            };
            addB.addActionListener(e -> doAdd.run());
            f.addActionListener(e -> doAdd.run());
            JPanel addRow = new JPanel(new BorderLayout(8, 0));
            addRow.setOpaque(false);
            addRow.add(f, BorderLayout.CENTER);
            addRow.add(addB, BorderLayout.EAST);
            add(addRow, BorderLayout.SOUTH);
            load(NeuroCfg.get("BusyProcesses"), NeuroCfg.get("BusyProcessesOff"));
            reg("BusyProcesses", () -> String.join(",", names), () -> load(NeuroCfg.DEFAULTS.get("BusyProcesses"), NeuroCfg.DEFAULTS.get("BusyProcessesOff")));
            reg("BusyProcessesOff", () -> {
                List<String> o = new ArrayList<String>();
                for (String n : names) if (off.contains(n.toLowerCase(java.util.Locale.ROOT))) o.add(n);
                return String.join(",", o);
            }, () -> { });
        }

        void load(String all, String offList) {
            names.clear(); off.clear();
            for (String s : all.split(",")) if (!s.trim().isEmpty()) names.add(s.trim());
            for (String s : offList.split(",")) if (!s.trim().isEmpty()) off.add(s.trim().toLowerCase(java.util.Locale.ROOT));
            rebuild();
        }

        void rebuild() {
            rows.removeAll();
            for (final String n : names) {
                final String key = n.toLowerCase(java.util.Locale.ROOT);
                JPanel row = new JPanel(new BorderLayout(10, 0));
                row.setOpaque(false);
                row.setBorder(new EmptyBorder(4, 2, 4, 2));
                row.setAlignmentX(Component.LEFT_ALIGNMENT);
                final Toggle t = new Toggle(!off.contains(key)) {
                    @Override void set(boolean v) { super.set(v); if (v) off.remove(key); else off.add(key); }
                };
                String friendly = t(FRIENDLY.get(key));
                JLabel l = new JLabel("<html><b>" + (friendly != null ? friendly : n.replaceAll("(?i)\\.exe$", "")) + "</b>"
                    + "&nbsp;&nbsp;<span style='color:#A6A0AC'>" + n + "</span></html>");
                l.setFont(ui(Font.PLAIN, 13));
                l.setForeground(TEXT);
                JButton del = flatButton("刪除", false);
                del.setBorder(new EmptyBorder(4, 12, 4, 12));
                del.addActionListener(e -> { names.remove(n); off.remove(key); rebuild(); changed(); });
                row.add(t, BorderLayout.WEST);
                row.add(l, BorderLayout.CENTER);
                row.add(del, BorderLayout.EAST);
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
                rows.add(row);
            }
            rows.revalidate();
            rows.repaint();
            revalidate();
        }
    }

    private void buildLifePage() {
        JPanel p = page("心情與行為", "心情與行為", "心情、無聊、好感度會影響牠們做什麼、說什麼。");
        Card a = new Card(p, null);
        toggle(a, "Life", "心情、無聊、好感度系統", null);
        number(a, "LonelyMinutes", "幾分鐘沒理牠就跑來找滑鼠", null, 1, 240, 1);
        number(a, "SquabblePerHour", "Neuro 和 Evil 每小時大約吵幾次架", null, 0, 30, 1);
        Card i = new Card(p, "互動");
        toggle(i, "PokeReact", "點牠會有反應", "按頭＝摸頭（什麼姿勢都可以），點身體＝戳一下（連戳會生氣），點兩下＝打開說話視窗；抓著牠、一直盯著牠也會有反應");
        toggle(i, "ShellSlide", "烏龜縮殼時可以推", "往旁邊快速撥一下，牠會像冰壺一樣滑出去；慢慢拖就是拿起來");
        toggle(i, "HeadHop", "烏龜會跳到她們頭上", "偶爾自己跳上去坐一下再下來。想馬上看：打「烏龜跳到 Evil 頭上」");
        toggle(i, "Cookies", "餅乾", "右鍵 → 點心 → 給餅乾，或打「給你餅乾」。可以拿起來餵，也可以從牠們手上偷回來");
        toggle(i, "CookieBank", "餅乾存款", "猜拳贏的、偷來的都記帳，右鍵 → 點心 → 誰最有錢。偷了 Evil 的，她會來討債。只存在這台電腦");
        toggle(i, "Diary", "每日小日記", "記今天摸了幾次頭、吃了幾塊餅乾、誰猜贏，認識滿 7、30、100 天會慶祝。只記次數，不記你說了什麼，只存在這台電腦。右鍵 → 拍照 → 今天的日記，或打「今天的日記」");
        toggle(i, "FileDrop", "可以把檔案丟給牠們", "把檔案拖到牠們身上，會對檔名說點什麼。只看名字：不打開、不移動、不刪除、不上傳");
        toggle(i, "Replay", "可以錄下剛剛 10 秒", "右鍵 → 拍照 → 錄下剛剛 10 秒，或打「錄下剛剛」。只記得牠們自己的動作，不會拍到你的桌面");
        toggle(i, "Rps", "偶爾自己猜拳", "Neuro 和 Evil 自己玩起來，烏龜當裁判。想馬上玩：右鍵 → 遊戲，或打「你們猜拳」「跟我猜拳」");
        toggle(i, "Lonely", "偶爾跳孤單的舞", "一個人舉著雙手左右搖，另一個走過來陪她。想馬上看：右鍵 → 跳舞 → 孤單的舞，或打「跳孤單的舞」");
        toggle(i, "PetHearts", "摸頭時冒愛心", "摸得越勤，愛心越多");
        toggle(i, "Banter", "牠們會互相接話", "一隻講完，另一隻有時會回嘴或附和；Neuro 和 Evil 也會自己聊起天來");
        number(i, "BanterChance", "接話的機率", "0～1；越高也越常自己聊起來", 0, 1, 0.05);
        toggle(i, "SitOnUi", "坐在全螢幕的網頁和遊戲裡", "找畫面裡的圖片、按鈕、框框來坐。只找顏色的邊緣，看完就丟：不認內容、不存檔、不上傳");
        toggle(i, "SitInWindows", "小視窗裡面也坐", "最前面的網頁、影片、聊天視窗沒有放到最大時也一樣。移動視窗牠們會跟著走；工作用的程式不坐");
        toggle(i, "MusicDance", "聽到音樂會跳舞", "電腦在放音樂時，有空的會跟著節拍跳。只看聲音多大，不錄音、不存檔、不上傳");
        toggle(i, "NewYear", "跨年一起倒數", "十二月三十一日晚上一起數到零點，然後放煙火。全螢幕、專心、遊戲模式時不放，等你回來再補。想先看：右鍵 → 跳舞 → 跨年倒數彩排");
        toggle(i, "LockRest", "鎖定畫面時安靜不動", "不出聲、不說話、停下動作，解鎖就回來。那段時間到的提醒會等你回來再說");
        toggle(i, "Greetings", "打招呼", "離開一陣子回來會說歡迎回來（鍵盤滑鼠都沒動才算離開）、早上說早安、半夜叫你去睡");
        number(i, "AwayMinutes", "離開幾分鐘算「回來」", null, 1, 120, 1);
        Card w = new Card(p, "天氣");
        toggle(w, "Weather", "看天氣撐傘、圍圍巾", "要連網，所以本來是關著的。打開後每半小時問一次 open-meteo.com，只送出下面填的城市，不用帳號");
        text(w, "WeatherTown", "城市", "例如 台北、Tokyo、London", 14);
        number(w, "WeatherCold", "幾度以下圍圍巾", "攝氏", -20, 30, 1);
        w.note(t("現在：") + t(Weather.status()) + "<br>Weather data by Open-Meteo.com (CC BY 4.0) · GeoNames");
        Card z = new Card(p, "睡覺時間");
        toggle(z, "BedUrge", "半夜催我去睡", "你還開著電腦時，牠們會打哈欠、來催你，最後自己先睡。玩遊戲、看影片、專心的時候不吵。打「不要催我」，今晚就不再催");
        number(z, "BedHour", "幾點開始催", "到早上五點為止", 0, 23, 1);
        Card b = new Card(p, "生氣");
        number(b, "SulkThrows", "短時間被甩幾次就生氣", "生氣時會躲開滑鼠、不想抱抱", 1, 50, 1);
        number(b, "SulkWindowSeconds", "「短時間」是幾秒", null, 10, 3600, 10);
        number(b, "SulkSeconds", "生氣多久（秒）", "摸摸牠會比較快消氣", 5, 3600, 5);
        StringBuilder st = new StringBuilder();
        for (Mascot m : Brain.mascots()) {
            Brain.Life li = Brain.life(m);
            st.append(t(NeuroUi.nice(Brain.base(m.getImageSet())) + "：心情 " + Math.round(li.mood) + "、無聊 " + Math.round(li.boredom) + "、好感 " + Math.round(li.affinity) + (li.sulking() ? "（生氣中）" : ""))).append("<br>");
        }
        if (st.length() > 0) { Card c = new Card(p, "現在的狀態"); c.note(st.toString()); }
    }

    static final String REMIND = "提醒與記憶";
    private void buildRemindPage() {
        JPanel p = page(REMIND, REMIND, "到時間叫你、記住你的事。都只存在你的電腦裡。");
        Card a = new Card(p, "提醒");
        toggle(a, "Reminders", "幫我記時間", "在說話視窗打「30 分鐘後叫我收衣服」「明天早上七點叫我起床」「每小時提醒我喝水」。桌寵開著才叫得到你");
        toggle(a, "RemindSound", "叫我之前先叮一聲", null);
        a.full(new Kept(true));
        Card b = new Card(p, "記得你");
        toggle(b, "Memory", "記住我說的事", "名字、生日、喜歡和不喜歡的東西，還有叫牠們記住的事。打字說就好：「叫我小明」「我喜歡拉麵」「記住鑰匙在抽屜裡」");
        b.full(new Kept(false));
        b.note("只存在這台電腦的 conf\\memory.txt。別把密碼告訴牠們：會被念出來。");
        Card h = new Card(p, "我的生日");
        final JTextField f = Light.field(new JTextField(NeuroCfg.get("Birthday"), 11)); f.setFont(ui(Font.PLAIN, 13));
        reg("Birthday", () -> Party.tidy(f.getText()), () -> f.setText("")); final Color ink = f.getForeground();
        f.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            private void look() { f.setForeground(f.getText().trim().isEmpty() || Party.parse(f.getText()) != null ? ink : new Color(0xD0, 0x30, 0x40)); }
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { look(); } @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { look(); } @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { look(); }
        });
        h.add("月-日，例如 05-12", "那天牠們會端蛋糕出來、唱生日歌，點蠟燭把它吹熄。寫成 2001-05-12，蠟燭就是你的歲數。紅字表示看不懂。想先看：右鍵 → 點心 → 生日蛋糕", f);
    }

    /** What they are to say at some time, or what they know about the user; each with a button that takes it away at once. */
    private final class Kept extends JPanel {
        private final boolean remind;
        private final JPanel rows = new JPanel();
        private final JButton all = flatButton("全部忘掉", false);
        private boolean sure = false;

        Kept(boolean remind) {
            super(new BorderLayout(0, 6));
            this.remind = remind;
            setOpaque(false);
            rows.setOpaque(false);
            rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
            add(rows, BorderLayout.CENTER);
            if (!remind) {
                JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
                row.setOpaque(false);
                row.add(all);
                all.addActionListener(e -> {
                    if (sure) { sure = false; Memory.forgetAll(); } else { sure = true; all.setText(t("真的要全部忘掉？再按一次")); }
                });
                add(row, BorderLayout.SOUTH);
            }
            final Runnable again = () -> SwingUtilities.invokeLater(this::rebuild);
            if (remind) Reminders.watcher = again; else Memory.watcher = again;
            d.addWindowListener(new java.awt.event.WindowAdapter() { @Override public void windowClosed(java.awt.event.WindowEvent e) { if (Reminders.watcher == again) Reminders.watcher = null; if (Memory.watcher == again) Memory.watcher = null; } });
            rebuild();
        }

        private void rebuild() {
            rows.removeAll();
            String lang = Lang.menu();
            if (remind) for (final Reminders.Item i : Reminders.list()) row(When.listed(i.due, i.every, Reminders.now(), lang), i.what.isEmpty() ? t(i.wake ? "叫你起床" : "叫你一聲") : i.what, () -> Reminders.remove(i));
            else for (final Memory.Fact f : Memory.all()) row(t(Memory.kind(f)), f.kind.equals(Memory.BIRTHDAY) ? Memory.date(f.what, lang) : f.what, () -> Memory.forget(f));
            if (rows.getComponentCount() == 0) {
                JLabel l = new JLabel(t(remind ? "現在沒有要提醒的事。" : "還沒有記住什麼。"));
                l.setFont(ui(Font.PLAIN, 12.5f)); l.setForeground(MUTED);
                l.setBorder(new EmptyBorder(6, 2, 6, 2));
                rows.add(l);
                sure = false;
            }
            all.setVisible(!Memory.all().isEmpty());
            all.setText(t(sure ? "真的要全部忘掉？再按一次" : "全部忘掉"));
            rows.revalidate();
            rows.repaint();
            revalidate();
        }

        private void row(String small, String big, final Runnable gone) {
            JPanel row = new JPanel(new BorderLayout(10, 0));
            row.setOpaque(false);
            row.setBorder(new EmptyBorder(4, 2, 4, 2));
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            JLabel l = new JLabel("<html><div style='width:310px'><span style='color:#A6A0AC'>" + TalkBox.esc(small) + "</span>&nbsp;&nbsp;<b>" + TalkBox.esc(big) + "</b></div></html>");
            l.setFont(ui(Font.PLAIN, 13, TalkBox.script(big)));
            l.setForeground(TEXT);
            JButton del = flatButton("刪除", false);
            del.setBorder(new EmptyBorder(4, 12, 4, 12));
            del.addActionListener(e -> gone.run());
            row.add(l, BorderLayout.CENTER);
            row.add(del, BorderLayout.EAST);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
            rows.add(row);
        }
    }

    private void buildEnginePage() {
        JPanel p = page("桌寵基本", "桌寵基本", "大小、畫質、能做哪些動作。原本工作列「設定」裡的東西都在這裡。");
        Card u = new Card(p, "更新");
        u.add("目前的版本", "v" + Updater.version(), new Updater.Row());
        JButton news = flatButton("看看", false); news.addActionListener(e -> News.show());
        if (!News.items(Lang.menu()).isEmpty()) u.add("這版更新了什麼", null, news);
        toggle(u, "UpdateCheck", "有新版本時告訴我", "一天看兩次有沒有新版本，不會送出你的任何資料。你按「現在更新」才會下載");
        Card a = new Card(p, "外觀");
        number(a, "@Scaling", "大小（倍）", "原始大小是 1；改了會重新載入牠們", 0.5, 4, 0.1);
        segmented(a, "@Filter", "放大時的畫質", "像素：銳利的點陣風；平滑：柔和", new String[]{"像素", "平滑", "hqx"}, new String[]{"nearest", "bicubic", "hqx"});
        toggle(a, "Smooth", "流暢動作", "移動時每秒畫 60 次（原本 25 次），圖都是原圖；CPU 很忙或有全螢幕程式時自動減半");
        toggle(a, "Tween", "補幀", "動作之間多畫幾張圖。關掉就只用原本的圖，跟以前一樣；右鍵選單也可以開關");
        segmented(a, "TweenWhat", "補幀用在哪裡", "全部動作：爬、坐、抱、掙扎這些也有重新畫的中間圖，原本的圖都還在", new String[]{"全部動作", "只有走路跑步"}, new String[]{"all", "walk"});
        segmented(a, "@ActivityLevel", "活潑程度", "越活潑越常換動作", new String[]{"安靜", "普通", "活潑"}, new String[]{"calm", "normal", "active"});
        Card b = new Card(p, "允許的動作");
        toggle(b, "@Throwing", "丟來丟去", "丟視窗，也包含 Neuro 甩 Evil、丟 Tutel");
        toggle(b, "@Breeding", "分裂／複製", "會自己多出一隻，而且一直留著");
        toggle(b, "TempClones", "暫時分身", "分出來的過一段時間會自己消失。開著的話，就算上面的「分裂／複製」關著也會分身，而且分出來的都是暫時的");
        number(b, "TempCloneSeconds", "分身幾秒後消失", "抓著牠、正在抱抱或開著選單時不會消失", 5, 3600, 5);
        number(b, "TempCloneMax", "最多同時幾隻分身", "分身自己不會再分身", 1, 20, 1);
        toggle(b, "@Transformation", "變身", "例如變身成魔女");
        toggle(b, "@ThrowCollision", "被丟出去會撞到東西", null);
        String[][] sc = Screens.choices();
        combo(b, "StayOn", "待在哪個螢幕", "選了一個就只待在那裡，拖去別的螢幕也會自己回來。那個螢幕沒接上的時候先到主螢幕", sc[0], sc[1], false);
        toggle(b, "@Multiscreen", "可以跑到別的螢幕", "上面選「都可以」的時候才有用");
        toggle(b, "@Sounds", "音效", "動作音效，不影響說話語音");
        Card c = new Card(p, "其他");
        toggle(c, "@ClickThrough", "滑鼠穿透", "開了以後點不到牠們（右鍵選單也叫不出來，要從工作列圖示關掉）");
        toggle(c, "@RememberPositions", "記住牠們的位置", "下次開啟時回到原本的地方");
        toggle(c, "@Transients", "特效用分身", "給有特效動畫的角色用，Neuro、Evil、Tutel 都用不到");
        toggle(c, "@AlwaysShowShimejiChooser", "每次啟動都先選角色", null);
        JButton choose = flatButton("選擇角色…", false);
        choose.addActionListener(e -> { save(); SwingUtilities.invokeLater(() -> com.group_finity.mascot.Main.getInstance().neuroChooseShimeji()); });
        c.add("要出現哪些角色", "Neuro、Evil、Tutel…（會先儲存這裡的設定）", choose);
        JButton legacy = flatButton("開啟…", false);
        legacy.addActionListener(e -> { save(); SwingUtilities.invokeLater(() -> com.group_finity.mascot.Main.getInstance().neuroLegacySettings()); });
        c.add("原版進階設定", "可互動視窗清單、環境等較少用的選項（會先儲存這裡的設定）", legacy);
    }
}
