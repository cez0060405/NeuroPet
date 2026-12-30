package com.group_finity.mascot.neuro;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.MouseInfo;
import java.awt.Point;
import java.awt.PointerInfo;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JSeparator;
import javax.swing.KeyStroke;
import javax.swing.MenuElement;
import javax.swing.MenuSelectionManager;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicCheckBoxMenuItemUI;
import javax.swing.plaf.basic.BasicMenuItemUI;
import javax.swing.plaf.basic.BasicMenuUI;
import javax.swing.plaf.basic.BasicPopupMenuUI;
import javax.swing.plaf.basic.BasicRadioButtonMenuItemUI;
import javax.swing.plaf.basic.BasicSeparatorUI;

/** Dark pink look for every popup menu of the pet, a header with a close button, and "click anywhere else to close". */
public final class NeuroMenus {
    private NeuroMenus() {}

    static Color BG, HEAD, HOVER, EDGE, RULE, DANGER, TEXT, MUTED, DISABLED;
    static void applyTheme(boolean d) {
        if (d) {
            BG = new Color(0x1E, 0x1B, 0x24); HEAD = new Color(0x17, 0x14, 0x1C); HOVER = new Color(0x33, 0x26, 0x2A);
            EDGE = new Color(0x32, 0x2D, 0x3A); RULE = new Color(0x2A, 0x25, 0x30); DANGER = new Color(0xE0, 0x7A, 0x72);
            TEXT = new Color(0xED, 0xE6, 0xE3); MUTED = new Color(0x9C, 0x94, 0x9E); DISABLED = new Color(0x6A, 0x64, 0x70);
        } else {
            BG = new Color(0xFF, 0xFF, 0xFF); HEAD = new Color(0xFA, 0xF8, 0xF5); HOVER = new Color(0xF5, 0xE6, 0xD3);
            EDGE = new Color(0xE8, 0xDD, 0xD3); RULE = new Color(0xED, 0xE6, 0xDE); DANGER = new Color(0xC7, 0x5B, 0x5B);
            TEXT = new Color(0x1A, 0x1A, 0x1A); MUTED = new Color(0x71, 0x6A, 0x65); DISABLED = new Color(0xB8, 0xAF, 0xA7);
        }
    }
    public static final String DANGER_KEY = "neuro.danger";

    static Font font() { return NeuroSettings.ui(Font.PLAIN, 13); }

    // ------------------------------------------------------------------ styling

    /** Restyles a popup and everything in it (submenus too). Safe to call more than once. */
    public static JPopupMenu style(JPopupMenu p) {
        try {
            if (!(p.getUI() instanceof PopupUI)) p.setUI(new PopupUI());
            p.setBackground(BG);
            p.setOpaque(true);
            p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(EDGE, 1), new EmptyBorder(4, 3, 5, 3)));
            for (Component c : p.getComponents()) styleComponent(c);
        } catch (Throwable t) { }
        return p;
    }

    static void styleComponent(Component c) {
        if (c instanceof JMenu) {
            JMenu m = (JMenu) c;
            if (!(m.getUI() instanceof MenuUI)) m.setUI(new MenuUI());
            item(m);
            style(m.getPopupMenu());
        } else if (c instanceof JCheckBoxMenuItem) {
            if (!(((JMenuItem) c).getUI() instanceof CheckUI)) ((JMenuItem) c).setUI(new CheckUI());
            item((JMenuItem) c);
        } else if (c instanceof JRadioButtonMenuItem) {
            if (!(((JMenuItem) c).getUI() instanceof RadioUI)) ((JMenuItem) c).setUI(new RadioUI());
            item((JMenuItem) c);
        } else if (c instanceof JMenuItem) {
            if (!(((JMenuItem) c).getUI() instanceof ItemUI)) ((JMenuItem) c).setUI(new ItemUI());
            item((JMenuItem) c);
        } else if (c instanceof JSeparator) {
            ((JSeparator) c).setUI(new RuleUI());
        } else if (c instanceof JLabel) {
            c.setForeground(MUTED);
            c.setFont(NeuroSettings.ui(Font.BOLD, 11.5f));
            ((JLabel) c).setBorder(new EmptyBorder(6, 8, 3, 8));
        } else if (c instanceof Container && !(c instanceof JComponent && ((JComponent) c).getClientProperty("neuro.keep") != null)) {
            for (Component k : ((Container) c).getComponents()) styleComponent(k);
        }
    }

    static void item(JMenuItem m) {
        if (m.getClientProperty("neuro.said") == null) {                       // once: a menu can be styled again
            m.putClientProperty("neuro.said", Boolean.TRUE);
            m.setText(Lang.t(m.getText()));
            if (m.getToolTipText() != null) m.setToolTipText(Lang.t(m.getToolTipText()));
        }
        m.setFont(font());
        m.setOpaque(true);
        m.setBackground(BG);
        m.setForeground(Boolean.TRUE.equals(m.getClientProperty(DANGER_KEY)) ? DANGER : TEXT);
        m.setBorder(new EmptyBorder(6, 8, 6, 14));
        m.setIconTextGap(8);
    }

    static boolean lit(JMenuItem m) {
        if (!m.isEnabled()) return false;
        return m instanceof JMenu ? ((JMenu) m).isSelected() || m.getModel().isArmed() : m.getModel().isArmed();
    }

    static void paintItemBg(Graphics g0, JMenuItem m) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setColor(BG);
        g.fillRect(0, 0, m.getWidth(), m.getHeight());
        if (lit(m)) {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(HOVER);
            g.fill(new RoundRectangle2D.Double(2, 1, m.getWidth() - 4, m.getHeight() - 2, 10, 10));
            g.setColor(NeuroSettings.ACCENT);
            g.fillRoundRect(2, 5, 3, m.getHeight() - 10, 3, 3);
        }
        g.dispose();
    }

    static void colours(BasicMenuItemUI ui, JMenuItem m) {
        boolean danger = Boolean.TRUE.equals(m.getClientProperty(DANGER_KEY));
        set(ui, "selectionBackground", HOVER);
        set(ui, "selectionForeground", danger ? DANGER : Color.WHITE);
        set(ui, "disabledForeground", DISABLED);
        set(ui, "acceleratorForeground", MUTED);
        set(ui, "acceleratorSelectionForeground", Color.WHITE);
    }

    private static void set(BasicMenuItemUI ui, String field, Color c) {
        try { java.lang.reflect.Field f = BasicMenuItemUI.class.getDeclaredField(field); f.setAccessible(true); f.set(ui, c); } catch (Throwable t) { }
    }

    static final class ItemUI extends BasicMenuItemUI {
        @Override protected void installDefaults() { super.installDefaults(); colours(this, menuItem); checkIcon = null; arrowIcon = null; }
        @Override protected void paintBackground(Graphics g, JMenuItem m, Color bg) { paintItemBg(g, m); }
    }
    static final class CheckUI extends BasicCheckBoxMenuItemUI {
        @Override protected void installDefaults() { super.installDefaults(); colours(this, menuItem); checkIcon = new Tick(false); }
        @Override protected void paintBackground(Graphics g, JMenuItem m, Color bg) { paintItemBg(g, m); }
    }
    static final class RadioUI extends BasicRadioButtonMenuItemUI {
        @Override protected void installDefaults() { super.installDefaults(); colours(this, menuItem); checkIcon = new Tick(true); }
        @Override protected void paintBackground(Graphics g, JMenuItem m, Color bg) { paintItemBg(g, m); }
    }
    static final class MenuUI extends BasicMenuUI {
        @Override protected void installDefaults() { super.installDefaults(); colours(this, menuItem); arrowIcon = new Arrow(); checkIcon = null; }
        @Override protected void paintBackground(Graphics g, JMenuItem m, Color bg) { paintItemBg(g, m); }
    }
    static final class PopupUI extends BasicPopupMenuUI { }

    /** Thin line between groups. */
    static final class RuleUI extends BasicSeparatorUI {
        @Override public void paint(Graphics g, JComponent c) {
            g.setColor(RULE);
            g.fillRect(10, c.getHeight() / 2, c.getWidth() - 20, 1);
        }
        @Override public Dimension getPreferredSize(JComponent c) { return new Dimension(10, 9); }
    }

    /** Pill check box / radio dot. */
    static final class Tick implements Icon {
        final boolean radio;
        Tick(boolean radio) { this.radio = radio; }
        public int getIconWidth() { return 16; }
        public int getIconHeight() { return 16; }
        public void paintIcon(Component c, Graphics g0, int x, int y) {
            boolean on = c instanceof AbstractButton && ((AbstractButton) c).isSelected();
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (radio) {
                g.setColor(on ? NeuroSettings.ACCENT : MUTED);
                g.setStroke(new BasicStroke(1.6f));
                g.drawOval(x + 2, y + 2, 12, 12);
                if (on) g.fillOval(x + 5, y + 5, 6, 6);
            } else if (on) {
                g.setColor(NeuroSettings.ACCENT);
                g.fillRoundRect(x + 1, y + 1, 14, 14, 5, 5);
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawPolyline(new int[]{x + 4, x + 7, x + 12}, new int[]{y + 8, y + 11, y + 5}, 3);
            } else {
                g.setColor(MUTED);
                g.setStroke(new BasicStroke(1.4f));
                g.drawRoundRect(x + 2, y + 2, 12, 12, 5, 5);
            }
            g.dispose();
        }
    }

    static final class Arrow implements Icon {
        public int getIconWidth() { return 10; }
        public int getIconHeight() { return 12; }
        public void paintIcon(Component c, Graphics g0, int x, int y) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(c instanceof JMenuItem && lit((JMenuItem) c) ? Color.WHITE : MUTED);
            g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawPolyline(new int[]{x + 3, x + 7, x + 3}, new int[]{y + 2, y + 6, y + 10}, 3);
            g.dispose();
        }
    }

    // ------------------------------------------------------------------ header, section, separator

    /** Section title inside a menu (pink dot + small text). */
    public static JComponent section(final String said) {
        final String text = Lang.t(said);
        JComponent h = new JComponent() {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(BG);
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(NeuroSettings.ACCENT);
                g.fillOval(11, getHeight() / 2 - 2, 5, 5);
                g.setFont(NeuroSettings.ui(Font.BOLD, 11.5f));
                g.setColor(MUTED);
                g.drawString(text, 23, getHeight() / 2 + g.getFontMetrics().getAscent() / 2 - 1);
                g.dispose();
            }
        };
        h.putClientProperty("neuro.keep", Boolean.TRUE);
        h.setPreferredSize(new Dimension(Math.max(150, 40 + h.getFontMetrics(NeuroSettings.ui(Font.BOLD, 11.5f)).stringWidth(text)), 24));
        return h;
    }

    public static JSeparator rule() { JSeparator s = new JSeparator(); s.setUI(new RuleUI()); return s; }

    /** Header row: round picture, title + subtitle, and an ✕ that runs {@code onClose}. */
    public static JComponent header(BufferedImage avatar, String title, String subtitle, final Runnable onClose) {
        JPanel h = new JPanel(new BorderLayout(10, 0)) {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setColor(BG);
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(HEAD);
                g.fill(new RoundRectangle2D.Double(2, 1, getWidth() - 4, getHeight() - 4, 14, 14));
                g.dispose();
            }
        };
        h.putClientProperty("neuro.keep", Boolean.TRUE);
        h.setOpaque(false);
        h.setBorder(new EmptyBorder(8, 10, 10, 6));
        if (avatar != null) h.add(new UiArt.Avatar(avatar, 34, NeuroSettings.ACCENT), BorderLayout.WEST);
        JLabel t = new JLabel("<html><b style='font-size:11pt;color:#FFFFFF'>" + Lang.t(title) + "</b>"
            + (subtitle == null ? "" : "<br><span style='color:#9C90B2'>" + Lang.t(subtitle) + "</span>") + "</html>");
        t.setFont(NeuroSettings.ui(Font.PLAIN, 11.5f));
        h.add(t, BorderLayout.CENTER);
        h.add(new CloseButton(onClose), BorderLayout.EAST);
        return h;
    }

    /** Round ✕ button, drawn with lines (no font needed). */
    public static final class CloseButton extends JComponent {
        boolean hover;
        public CloseButton(final Runnable onClose) {
            setPreferredSize(new Dimension(28, 28));
            setToolTipText(Lang.t("關閉選單（也可以點選單外面，或按 Esc）"));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
                @Override public void mouseReleased(MouseEvent e) { if (contains(e.getPoint()) && onClose != null) onClose.run(); }
            });
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int s = Math.min(getWidth(), getHeight()) - 4, x = (getWidth() - s) / 2, y = (getHeight() - s) / 2;
            g.setColor(hover ? NeuroSettings.ACCENT : NeuroSettings.HOVER);
            g.fillOval(x, y, s, s);
            g.setColor(hover ? Color.WHITE : TEXT);
            g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int c = s / 2, d = 5;
            g.drawLine(x + c - d, y + c - d, x + c + d, y + c + d);
            g.drawLine(x + c + d, y + c - d, x + c - d, y + c + d);
            g.dispose();
        }
    }

    // ------------------------------------------------------------------ mascot right-click menu

    /** Adds the header, styles the popup, and closes it on Esc or on a click anywhere outside it. */
    public static void prepareMascotPopup(final JPopupMenu popup, final com.group_finity.mascot.Mascot mascot) {
        String imageSet = mascot.getImageSet();
        Runnable close = () -> { MenuSelectionManager.defaultManager().clearSelectedPath(); popup.setVisible(false); };
        final Stats stats = new Stats(mascot);
        JComponent head = header(UiArt.face(imageSet), displayName(imageSet), null, close);
        ((JPanel) head).add(stats, BorderLayout.SOUTH);
        stats.title = (JLabel) ((BorderLayout) ((JPanel) head).getLayout()).getLayoutComponent(BorderLayout.CENTER);
        stats.name = displayName(imageSet);
        stats.refresh();
        popup.insert(head, 0);
        final Timer live = new Timer(1000, e -> stats.refresh());
        style(popup);
        popup.registerKeyboardAction(e -> close.run(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        popup.addPopupMenuListener(new PopupMenuListener() {
            ClickAway watch;
            @Override public void popupMenuWillBecomeVisible(PopupMenuEvent e) {
                watch = ClickAway.start(NeuroMenus::openPopupBounds, close);
                live.start();
            }
            @Override public void popupMenuWillBecomeInvisible(PopupMenuEvent e) { if (watch != null) watch.stop(); live.stop(); }
            @Override public void popupMenuCanceled(PopupMenuEvent e) { if (watch != null) watch.stop(); live.stop(); }
        });
    }

    /** Mood / affinity / boredom bars for the menu header (live while the menu is open). */
    static final class Stats extends JComponent {
        final com.group_finity.mascot.Mascot m;
        JLabel title; String name;
        double mood, aff, bored; boolean sulk;
        int bars = 40;                                                         // where they begin, right of the words
        Stats(com.group_finity.mascot.Mascot m) {
            this.m = m;
            setPreferredSize(new Dimension(236, 52));
            setToolTipText(Lang.t("心情：被摸會變好、被甩太多會變差｜好感：常跟牠說話、摸牠會上升｜無聊：太久沒理牠會跑來找滑鼠"));
            for (String s : new String[]{"心情", "好感", "無聊"}) bars = Math.max(bars, 14 + getFontMetrics(NeuroSettings.ui(Font.PLAIN, 11)).stringWidth(Lang.t(s)));
        }
        void refresh() {
            try {
                Brain.Life l = Brain.life(m);
                mood = l.mood; aff = l.affinity; bored = l.boredom; sulk = l.sulking();
            } catch (Throwable t) { }
            if (title != null) {
                String feel = sulk ? "生氣中" : mood < 35 ? "有點難過" : mood > 75 ? "心情很好" : "普通";
                String col = sulk ? "#FF86A4" : mood < 35 ? "#9FB4FF" : mood > 75 ? "#FFB3DA" : "#9C90B2";
                Integer left = Clones.secondsLeft(m);
                if (left != null) { feel = left > 0 ? "暫時分身，" + left + " 秒後消失" : "暫時分身，關掉選單就會消失"; col = "#8FD3FF"; }
                title.setText("<html><b style='font-size:11pt;color:#FFFFFF'>" + name + "</b><br><span style='color:" + col + "'>" + Lang.t(feel) + "</span></html>");
            }
            repaint();
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Object[][] rows = {{"心情", mood, NeuroSettings.ACCENT}, {"好感", aff, new Color(0xFF, 0x6B, 0x8E)}, {"無聊", bored, new Color(0x9C, 0x7C, 0xE0)}};
            g.setFont(NeuroSettings.ui(Font.PLAIN, 11));
            int y = 8, bx = bars, bw = getWidth() - bx - 36;
            for (Object[] r : rows) {
                double v = Math.max(0, Math.min(100, (Double) r[1]));
                g.setColor(MUTED);
                g.drawString(Lang.t((String) r[0]), 4, y + 8);
                g.setColor(NeuroSettings.HOVER);
                g.fillRoundRect(bx, y + 1, bw, 7, 7, 7);
                g.setColor((Color) r[2]);
                g.fillRoundRect(bx, y + 1, Math.max(7, (int) Math.round(bw * v / 100)), 7, 7, 7);
                g.setColor(TEXT);
                String n = String.valueOf((int) Math.round(v));
                g.drawString(n, getWidth() - 4 - g.getFontMetrics().stringWidth(n), y + 8);
                y += 15;
            }
            g.dispose();
        }
    }

    public static String displayName(String set) {
        if (set == null) return "Neuro";
        switch (set) {
            case "Neuron": return "Neuro";
            case "Eviling": return "Evil";
            case "Tuteling": return "Tutel";
            case "Weuron": return "Weuron";
            default: return set;
        }
    }

    /** Screen rectangles of every popup menu that is open right now. */
    static List<Rectangle> openPopupBounds() {
        List<Rectangle> out = new ArrayList<Rectangle>();
        for (MenuElement el : MenuSelectionManager.defaultManager().getSelectedPath()) {
            Component c = el.getComponent();
            if (c instanceof JPopupMenu && c.isShowing()) out.add(new Rectangle(c.getLocationOnScreen(), c.getSize()));
        }
        return out;
    }

    // ------------------------------------------------------------------ tray panel

    /** Turns the tray icon's button panel into a dark card with a header; null entries become separators. */
    public static void styleTrayForm(final JDialog form, BufferedImage avatar, JComponent[] rows) {
        final Runnable close = () -> { MenuSelectionManager.defaultManager().clearSelectedPath(); form.dispose(); };
        JPanel card = new JPanel(new GridBagLayout()) {
            @Override protected void paintComponent(Graphics g) { g.setColor(BG); g.fillRect(0, 0, getWidth(), getHeight()); }
        };
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(EDGE, 1), new EmptyBorder(5, 5, 7, 5)));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.gridy = 0; g.fill = GridBagConstraints.HORIZONTAL; g.weightx = 1;
        g.insets = new Insets(0, 0, 4, 0);
        card.add(header(avatar, "Neuro 桌寵", "點外面或按 Esc 關閉", close), g);
        g.insets = new Insets(0, 0, 0, 0);
        for (JComponent r : rows) {
            g.gridy++;
            if (r == null) { card.add(rule(), g); continue; }
            if (r instanceof JButton) trayButton((JButton) r);
            card.add(r, g);
        }
        form.setContentPane(card);
        form.getRootPane().registerKeyboardAction(e -> close.run(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        form.addWindowListener(new java.awt.event.WindowAdapter() {
            ClickAway watch;
            @Override public void windowOpened(java.awt.event.WindowEvent e) {
                watch = ClickAway.start(() -> {
                    List<Rectangle> in = openPopupBounds();
                    if (form.isShowing()) in.add(form.getBounds());
                    return in;
                }, close);
            }
            @Override public void windowClosed(java.awt.event.WindowEvent e) { if (watch != null) watch.stop(); }
        });
    }

    public static void trayButton(final JButton b) {
        b.setUI(new BasicButtonUI() {
            @Override public void paint(Graphics g0, JComponent c) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(BG);
                g.fillRect(0, 0, c.getWidth(), c.getHeight());
                if (b.getModel().isRollover() || b.getModel().isPressed()) {
                    g.setColor(b.getModel().isPressed() ? NeuroSettings.LINE : HOVER);
                    g.fill(new RoundRectangle2D.Double(1, 1, c.getWidth() - 2, c.getHeight() - 2, 10, 10));
                    g.setColor(NeuroSettings.ACCENT);
                    g.fillRoundRect(1, 6, 3, c.getHeight() - 12, 3, 3);
                }
                g.dispose();
                super.paint(g0, c);
            }
        });
        b.setText(Lang.t(b.getText()));
        b.setRolloverEnabled(true);
        b.setOpaque(false);
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setHorizontalAlignment(JButton.LEFT);
        b.setFont(font());
        b.setForeground(Boolean.TRUE.equals(b.getClientProperty(DANGER_KEY)) ? DANGER : TEXT);
        b.setBorder(new EmptyBorder(7, 14, 7, 20));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    // ------------------------------------------------------------------ click-away watcher

    interface User32Keys extends com.sun.jna.Library { int GetSystemMetrics(int index); short GetAsyncKeyState(int vKey); }
    private static User32Keys user32;
    private static boolean user32Failed;

    /** Test hooks: when set, they replace the real mouse button state / pointer position. */
    public static volatile Boolean mockDown = null;
    public static volatile Point mockPoint = null;

    private static boolean keys() {
        if (user32 == null && !user32Failed) {
            try { user32 = com.sun.jna.Native.load("user32", User32Keys.class); } catch (Throwable t) { user32Failed = true; }
        }
        return user32 != null;
    }
    /** Is this one key held down (whatever program is in front)? */
    static boolean down(int key) { try { return keys() && (user32.GetAsyncKeyState(key) & 0x8000) != 0; } catch (Throwable t) { return false; } }

    /** The button one takes things with, and the other one (Windows can have them the other way round). */
    static boolean button(boolean second) { try { return keys() && (user32.GetAsyncKeyState(second != (user32.GetSystemMetrics(23) != 0) ? 0x02 : 0x01) & 0x8000) != 0; } catch (Throwable t) { return false; } }

    static boolean anyButtonDown() {
        if (mockDown != null) return mockDown;
        if (!keys()) return false;
        try {
            return (user32.GetAsyncKeyState(0x01) & 0x8000) != 0 || (user32.GetAsyncKeyState(0x02) & 0x8000) != 0
                || (user32.GetAsyncKeyState(0x04) & 0x8000) != 0;
        } catch (Throwable t) { return false; }
    }

    /** Polls the global mouse buttons; a press outside every given rectangle closes the menu (works on the desktop and other apps too). */
    static final class ClickAway {
        final Timer timer;
        boolean wasDown;
        static ClickAway start(final Supplier<List<Rectangle>> inside, final Runnable close) {
            return new ClickAway(inside, close);
        }
        private ClickAway(final Supplier<List<Rectangle>> inside, final Runnable close) {
            wasDown = anyButtonDown();
            timer = new Timer(35, null);
            timer.addActionListener(e -> {
                boolean down = anyButtonDown();
                if (down && !wasDown) {
                    PointerInfo pi = mockPoint != null ? null : MouseInfo.getPointerInfo();
                    Point p = mockPoint != null ? mockPoint : (pi == null ? null : pi.getLocation());
                    boolean hit = false;
                    if (p != null) for (Rectangle r : inside.get()) if (r.contains(p)) { hit = true; break; }
                    if (!hit && p != null) { stop(); close.run(); return; }
                }
                wasDown = down;
            });
            timer.start();
        }
        void stop() { timer.stop(); }
    }
}
