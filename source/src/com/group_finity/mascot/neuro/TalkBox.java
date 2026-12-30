package com.group_finity.mascot.neuro;

import com.group_finity.mascot.Mascot;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/** 「跟牠們說話」: pick who you talk to (everyone or one of them), chat history, quick phrases. */
public final class TalkBox {
    static TalkBox current;
    final JDialog d;
    String to = "all";
    final List<Chip> chips = new ArrayList<Chip>();
    final JPanel log = new JPanel();
    final JScrollPane logScroll;
    final JLabel title = new JLabel(), status = new JLabel(" ");
    final UiArt.Avatar avatar;
    final JTextField field = new JTextField(24);
    int messages = 0;
    /** What was said (who, or null for the user, and the line), to show it again in another language. */
    private static final List<String[]> said = new ArrayList<String[]>();

    static final String[][] WHO = {{"all", "大家"}, {"Neuron", "Neuro"}, {"Eviling", "Evil"}, {"Tuteling", "Tutel"}};

    /** Opens the box; {@code who} pre-selects the one to talk to (null keeps the last choice). */
    public static void open(String who) { open(who, null); }

    /** {@code by}: the mascot it was opened from; the box then appears next to it. */
    public static void open(final String who, final Mascot by) {
        SwingUtilities.invokeLater(() -> {
            try {
                if (current == null) current = new TalkBox();
                if (who != null) current.select(who);
                current.refreshChips();
                if (Brain.llmAllowed()) { Ollama.warmUp(); LiveVoice.warmUp(); }      // ready by the time something is typed
                if (by != null && !current.d.isShowing()) current.near(by.getBounds());
                current.d.setVisible(true);
                current.d.toFront();
                current.field.requestFocusInWindow();
            } catch (Throwable t) { java.util.logging.Logger.getLogger(TalkBox.class.getName()).log(java.util.logging.Level.WARNING, "talk box", t); }
        });
    }

    /** With the beginning of a sentence already typed. */
    static void open(final String who, final Mascot by, final String typed) {
        open(who, by);
        SwingUtilities.invokeLater(() -> { if (current != null) { current.field.setText(typed); current.field.setCaretPosition(typed.length()); } });
    }

    /** Another language was chosen. */
    static void renew() {
        TalkBox old = current;
        if (old == null) return;
        boolean open = old.d.isVisible();
        java.awt.Point at = old.d.getLocation();
        String typed = old.field.getText();
        old.d.dispose();
        current = new TalkBox();
        current.select(old.to);
        current.field.setText(typed);
        current.refreshChips();
        for (String[] s : said) current.add(new Msg(s[0], s[1]));
        current.d.setLocation(at);
        if (open) current.d.setVisible(true);
    }

    private static String t(String s) { return Lang.t(s); }

    TalkBox() {
        d = new JDialog((java.awt.Frame) null, t("跟牠們說話"), false);
        d.setUndecorated(true);
        d.setAlwaysOnTop(true);
        Brain.talkWindow = d;

        // header: avatar of the one you talk to + title
        avatar = new UiArt.Avatar((BufferedImage) null, 46, Color.WHITE);
        title.setFont(NeuroSettings.cute(Font.BOLD, 18)); title.setForeground(Color.WHITE);
        JLabel hint = new JLabel(t("問「我在幹嘛？」牠會偷看一下你的螢幕"));
        hint.setFont(NeuroSettings.ui(Font.PLAIN, 12)); hint.setForeground(new Color(0xFF, 0xD3, 0xEA));
        JPanel words = new JPanel(new BorderLayout(0, 2)); words.setOpaque(false);
        words.add(title, BorderLayout.NORTH); words.add(hint, BorderLayout.SOUTH);
        final JPanel header = new JPanel(new BorderLayout(12, 0)) {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = Light.smooth(g0);
                g.setPaint(new GradientPaint(0, 0, NeuroSettings.SIDE2, getWidth(), getHeight(), NeuroSettings.MAUVE));
                g.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 26, 26));
                g.setColor(new Color(255, 255, 255, 34)); g.setFont(NeuroSettings.ui(Font.PLAIN, 12));
                for (int i = 0; i < 7; i++) g.drawString(i % 2 == 0 ? "♥" : "✦", 130 + i * 44, 16 + (i * 31) % 34);
                g.dispose();
            }
        };
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(12, 14, 12, 10));
        header.add(avatar, BorderLayout.WEST); header.add(words, BorderLayout.CENTER);
        JButton xclose = NeuroSettings.flatButton("×", false);
        xclose.setPreferredSize(new Dimension(34, 30));
        xclose.setFont(NeuroSettings.ui(Font.PLAIN, 17));
        xclose.setToolTipText(t("關閉"));
        xclose.addActionListener(e -> d.dispose());
        JPanel hright = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0)); hright.setOpaque(false); hright.add(xclose);
        header.add(hright, BorderLayout.EAST);
        java.awt.event.MouseAdapter drag = new java.awt.event.MouseAdapter() {
            java.awt.Point press, at;
            @Override public void mousePressed(MouseEvent e) { press = e.getLocationOnScreen(); at = d.getLocation(); }
            @Override public void mouseDragged(MouseEvent e) { if (press == null) return; java.awt.Point pt = e.getLocationOnScreen(); d.setLocation(at.x + pt.x - press.x, at.y + pt.y - press.y); }
        };
        for (java.awt.Component c : new java.awt.Component[]{header, words, title, hint, avatar}) { c.addMouseListener(drag); c.addMouseMotionListener(drag); }

        // who
        JPanel whoRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0)); whoRow.setOpaque(false);
        JLabel whoL = new JLabel(t("跟誰說：")); whoL.setFont(NeuroSettings.ui(Font.BOLD, 12.5f)); whoL.setForeground(NeuroSettings.MUTED);
        whoRow.add(whoL);
        for (String[] w : WHO) { Chip c = new Chip(w[0], t(w[1])); chips.add(c); whoRow.add(c); }

        // history
        log.setLayout(new BoxLayout(log, BoxLayout.Y_AXIS));
        log.setBackground(new Color(0x12, 0x10, 0x16));
        log.setBorder(new EmptyBorder(8, 8, 8, 8));
        JPanel logHolder = new NeuroSettings.TrackWidth();
        logHolder.setBackground(new Color(0x12, 0x10, 0x16));
        logHolder.add(log, BorderLayout.NORTH);
        logScroll = Light.scroll(new JScrollPane(logHolder), new Color(0x12, 0x10, 0x16));
        logScroll.setBorder(BorderFactory.createLineBorder(NeuroSettings.LINE, 1, true));
        logScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        logScroll.getVerticalScrollBar().setUnitIncrement(16);
        logScroll.setPreferredSize(new Dimension(470, 230));
        note("選好要跟誰說，然後打字。例如：我要工作了別吵、去跟 Evil 玩、你們兩個聊聊天。");
        note("也可以叫牠們提醒你或記住你的事：30 分鐘後叫我收衣服、明天早上七點叫我起床、叫我小明、我喜歡拉麵。");

        // quick phrases
        JPanel quick = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0)); quick.setOpaque(false);
        for (String q : new String[]{"我在幹嘛？", "陪我聊聊天", "安靜 30 分鐘", "過來"}) quick.add(new Quick(t(q)));

        // input
        field.setFont(NeuroSettings.ui(Font.PLAIN, 14));
        Light.field(field);
        field.setBorder(Light.edge(7, 10, 7, 10));
        JButton send = NeuroSettings.flatButton("說", true);
        send.addActionListener(e -> send(field.getText()));
        field.addActionListener(e -> send(field.getText()));
        JPanel row = new JPanel(new BorderLayout(8, 0)); row.setOpaque(false);
        JPanel right = new JPanel(new BorderLayout(6, 0)); right.setOpaque(false);
        right.add(new Mic(), BorderLayout.WEST); right.add(send, BorderLayout.EAST);
        row.add(field, BorderLayout.CENTER); row.add(right, BorderLayout.EAST);
        status.setFont(NeuroSettings.ui(Font.PLAIN, 12)); status.setForeground(NeuroSettings.MUTED);

        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(NeuroSettings.BG);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(NeuroSettings.LINE, 1), new EmptyBorder(12, 14, 10, 14)));
        for (JComponent c : new JComponent[]{header, whoRow, logScroll, quick, row, status}) {
            c.setAlignmentX(0f);
            p.add(c);
            p.add(Box.createVerticalStrut(c == header ? 12 : 8));
        }
        d.setContentPane(p);
        select(to);
        d.pack();
        d.setMinimumSize(d.getSize());
        d.setLocationRelativeTo(null);
        try { d.setShape(new RoundRectangle2D.Double(0, 0, d.getWidth(), d.getHeight(), 22, 22)); } catch (Throwable ex) { }
        d.getRootPane().registerKeyboardAction(e -> d.dispose(), javax.swing.KeyStroke.getKeyStroke("ESCAPE"), javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    /** Beside the mascot (the caption above its head stays visible), inside the screen. */
    void near(java.awt.Rectangle b) {
        java.awt.Rectangle wa = Bubble.workArea(new java.awt.Point(b.x + b.width / 2, b.y + b.height / 2));
        int w = d.getWidth(), h = d.getHeight(), x = b.x + b.width + 12;
        if (x + w > wa.x + wa.width) x = b.x - w - 12;
        d.setLocation(Math.max(wa.x, Math.min(x, wa.x + wa.width - w)), Math.max(wa.y, Math.min(b.y + b.height - h, wa.y + wa.height - h)));
    }

    void select(String who) {
        boolean known = false;
        for (String[] w : WHO) if (w[0].equals(who)) known = true;
        to = known ? who : "all";
        title.setText(t("all".equals(to) ? "跟牠們說話" : "跟 " + NeuroMenus.displayName(to) + " 說話"));
        d.setTitle(title.getText());
        avatar.setImage("all".equals(to) ? UiArt.get("avatar_evil_wink") : UiArt.face(to));
        for (Chip c : chips) c.repaint();
        field.requestFocusInWindow();
    }

    void refreshChips() {
        List<String> here = new ArrayList<String>();
        for (Mascot m : Brain.mascots()) here.add(Brain.base(m.getImageSet()));
        for (Chip c : chips) c.setEnabled("all".equals(c.set) || here.isEmpty() || here.contains(c.set));
    }

    void send(String s) {
        if (s == null || s.trim().isEmpty()) return;
        field.setText("");
        mine(s.trim());
        boolean look = "look".equals(Intent.keyword(s).type);
        final String who = "all".equals(to) ? "牠們" : NeuroMenus.displayName(to), thinks = look ? who + "正在偷看你的螢幕……" : who + "在想……";
        status.setText(t(thinks));
        final int mine = ++asks;
        final long since = System.currentTimeMillis();
        // the answer appears together with its voice: until then the line at the bottom tells what they are waiting for
        final javax.swing.Timer waits = new javax.swing.Timer(300, null);
        waits.addActionListener(e -> {
            if (mine != asks || System.currentTimeMillis() - since > 120000) { waits.stop(); return; }
            status.setText(t(!Brain.voicing ? thinks : LiveVoice.ready() ? who + "想好了，正在準備聲音……" : "聲音還在準備，好了就跟文字一起出來（剛打開時要半分鐘左右）"));
        });
        waits.start();
        Brain.userSays(s, to, in -> SwingUtilities.invokeLater(() -> {
            if (in.reply != null) pet(in.replier, in.reply);
            if (in.note != null) note(in.note);
            else if (!in.type.matches("remind|memo") && (in.reply == null || !"chat".equals(in.type) && !"look".equals(in.type))) note("牠們理解成：" + NeuroUi.describe(in));
            if (mine != asks) return;                                  // already waiting for the next answer
            waits.stop();
            String why = in.silent ? LiveVoice.silentBecause(in.replier) : null;
            status.setText(t(why != null ? why : lookNote(in)));
        }));
    }
    /** Number of the last question. */
    private int asks = 0;

    static String lookNote(Intent in) {
        if (!"look".equals(in.type)) return " ";
        String p = Brain.lastLookPath == null ? "" : Brain.lastLookPath;
        if (p.contains("vision")) return Online.visionOn() ? "看了螢幕截圖（傳給網路上的 API 看圖模型）" : "看了螢幕截圖（只傳給本機的看圖模型，不會上傳）";
        if (!p.startsWith("secret") && (p.equals("titles") || p.equals("template"))) {
            String b = String.valueOf(Brain.blind);
            return b.equals("busy") ? "只看了視窗標題：電腦正在忙，沒有截圖" : b.equals("off") ? "只看了視窗標題：設定裡沒有允許截圖" : b.equals("failed") ? "只看了視窗標題：看圖模型這次沒看懂，再問一次看看"
                : "只看了視窗標題。裝了「看圖」就看得到畫面：設定 →「小模型與偷看」";
        }
        if (p.equals("off")) return "偷看已關閉：設定 →「小模型與偷看」";
        if (p.startsWith("secret")) return "畫面上有「不讀的標題關鍵字」，所以沒截圖";
        return " ";
    }

    // ------------------------------------------------------------------ history rows

    void mine(String text) { row(null, text); }
    /** {@code text}: the line as the program knows it; shown in the language of the captions, with the translation under it. */
    void pet(String set, String text) { row(set, text); }
    private void row(String set, String text) {
        said.add(new String[]{set, text});
        if (said.size() > 40) said.remove(0);
        add(new Msg(set, text));
    }
    void note(String text) {
        JLabel l = new JLabel("<html><div style='width:310px'>" + esc(t(text)).replace("\n", "<br>") + "</div></html>");
        l.setFont(NeuroSettings.ui(Font.PLAIN, 11.5f));
        l.setForeground(NeuroSettings.MUTED);
        l.setBorder(new EmptyBorder(3, 6, 5, 6));
        add(l);
    }

    void add(JComponent c) {
        c.setAlignmentX(0f);
        log.add(c);
        if (++messages > 40) { log.remove(0); messages--; }
        log.revalidate();
        log.repaint();
        SwingUtilities.invokeLater(() -> { JScrollBar b = logScroll.getVerticalScrollBar(); b.setValue(b.getMaximum()); });
    }

    /** Whose letters are these: for the font. */
    static String script(String s) { String l = Lang.typed(s); return !l.equals("zh") ? l : Lang.menu().startsWith("zh") ? Lang.menu() : Lang.text().equals("zh-CN") || "zh-CN".equals(Lang.small()) ? "zh-CN" : "zh-TW"; }

    static String esc(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }

    /** One chat line: mine on the right in pink, theirs on the left with an avatar. */
    static final class Msg extends JPanel {
        Msg(String set, String line) {
            super(new BorderLayout(8, 0));
            setOpaque(false);
            setBorder(new EmptyBorder(3, 0, 3, 0));
            final boolean mine = set == null;
            final String whoSet = mine ? "" : Brain.base(set);
            final Color ink = "Eviling".equals(whoSet) ? NeuroSettings.EVIL : "Tuteling".equals(whoSet) ? NeuroSettings.MINT : NeuroSettings.NEURO;
            final Color face = "Eviling".equals(whoSet) ? new Color(0x2E, 0x17, 0x1A) : "Tuteling".equals(whoSet) ? new Color(0x16, 0x26, 0x1E) : new Color(0x2C, 0x1E, 0x28);
            final Color rim = "Eviling".equals(whoSet) ? new Color(0x6B, 0x30, 0x36) : "Tuteling".equals(whoSet) ? new Color(0x30, 0x5A, 0x44) : new Color(0x6B, 0x3D, 0x4F);
            String inkHex = String.format("#%02X%02X%02X", ink.getRed(), ink.getGreen(), ink.getBlue());
            String text = mine ? line : Lang.shown(set, line), under = mine ? null : Lang.under(set, line);
            JLabel t = new JLabel("<html><div style='width:" + (mine ? 250 : 270) + "px'>"
                + (mine ? "" : "<b style='color:" + inkHex + "'>" + NeuroMenus.displayName(set) + "</b><br>") + esc(text) + "</div></html>");
            t.setFont(NeuroSettings.ui(Font.PLAIN, 13, script(text)));
            t.setForeground(mine ? Color.WHITE : NeuroSettings.TEXT);
            JPanel bubble = new JPanel(new BorderLayout()) {
                @Override protected void paintComponent(Graphics g0) {
                    Graphics2D g = (Graphics2D) g0.create();
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    if (mine) g.setPaint(new GradientPaint(0, 0, NeuroSettings.ACCENT, getWidth(), getHeight(), NeuroSettings.MAUVE));
                    else { g.setColor(face); g.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, 18, 18)); g.setColor(rim); g.draw(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, 18, 18)); }
                    if (mine) g.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, 18, 18));
                    g.dispose();
                }
            };
            bubble.setOpaque(false);
            bubble.setBorder(new EmptyBorder(6, 10, 7, 10));
            bubble.add(t);
            if (under != null) {
                JLabel u = new JLabel("<html><div style='width:270px'>" + esc(under) + "</div></html>");
                u.setFont(NeuroSettings.ui(Font.PLAIN, 11.5f, script(under)));
                u.setForeground(NeuroSettings.MUTED);
                u.setBorder(new EmptyBorder(2, 0, 0, 0));
                bubble.add(u, BorderLayout.SOUTH);
            }
            JPanel wrap = new JPanel(new FlowLayout(mine ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 0));
            wrap.setOpaque(false);
            wrap.add(bubble);
            if (!mine) {
                BufferedImage f = UiArt.face(set);
                if (f != null) {
                    JPanel av = new JPanel(new BorderLayout()); av.setOpaque(false);
                    av.add(new UiArt.Avatar(f, 28, "Eviling".equals(whoSet) ? NeuroSettings.EVIL : NeuroSettings.NEURO), BorderLayout.NORTH);
                    add(av, BorderLayout.WEST);
                }
            }
            add(wrap, BorderLayout.CENTER);
        }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
    }

    // ------------------------------------------------------------------ chips

    /** 「跟誰說」 pill with a tiny face. */
    final class Chip extends JComponent {
        final String set, label;
        boolean hover;
        Chip(String set, String label) {
            this.set = set; this.label = label;
            setFont(NeuroSettings.ui(Font.BOLD, 12.5f));
            int w = getFontMetrics(getFont()).stringWidth(label) + ("all".equals(set) ? 26 : 46);
            setPreferredSize(new Dimension(w, 30));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText(t("all".equals(set) ? "對大家說" : "只對 " + label + " 說"));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
                @Override public void mouseReleased(MouseEvent e) { if (isEnabled() && contains(e.getPoint())) select(Chip.this.set); }
            });
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            UiArt.quality(g);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            boolean on = set.equals(to);
            int w = getWidth() - 1, h = getHeight() - 1;
            if (on) g.setPaint(new GradientPaint(0, 0, NeuroSettings.ACCENT, w, h, NeuroSettings.MAUVE));
            else g.setColor(hover && isEnabled() ? new Color(0x2A, 0x26, 0x30) : new Color(0x1E, 0x1B, 0x24));
            g.fill(new RoundRectangle2D.Double(0, 0, w, h, h, h));
            if (!on) { g.setColor(NeuroSettings.LINE); g.draw(new RoundRectangle2D.Double(0, 0, w, h, h, h)); }
            int x = 13;
            if (!"all".equals(set)) {
                BufferedImage f = UiArt.face(set);
                if (f != null) {
                    java.awt.Shape old = g.getClip();
                    g.clip(new java.awt.geom.Ellipse2D.Double(4, 4, h - 8, h - 8));
                    g.drawImage(f, 4, 4, h - 8, h - 8, null);
                    g.setClip(old);
                }
                x = h + 1;
            }
            g.setFont(getFont());
            g.setColor(!isEnabled() ? new Color(0x5A, 0x54, 0x60) : on ? Color.WHITE : NeuroSettings.TEXT);
            g.drawString(label, x, (getHeight() + g.getFontMetrics().getAscent()) / 2 - 2);
            g.dispose();
        }
    }

    /** Held down: they listen. Without the part that listens it leads to the page where it can be added. */
    static final class Mic extends JComponent {
        private boolean hover, mine;
        private final javax.swing.Timer t = new javax.swing.Timer(80, e -> repaint());
        Mic() {
            setPreferredSize(new Dimension(40, 34));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText(TalkBox.t("按住說話，放開就送出"));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
                @Override public void mousePressed(MouseEvent e) {
                    if (!SwingUtilities.isLeftMouseButton(e)) return;
                    if (!Ear.ready()) { NeuroUi.showSettings(NeuroSettings.VOICE); return; }
                    if (!Ear.busy()) { mine = true; t.start(); new Thread(Ear::begin, "NeuroEarButton").start(); }
                }
                @Override public void mouseReleased(MouseEvent e) { if (mine) { mine = false; t.stop(); repaint(); new Thread(() -> Ear.finish(true), "NeuroEarButton").start(); } }
            });
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            UiArt.quality(g);
            int w = getWidth() - 1, h = getHeight() - 1;
            g.setColor(mine ? NeuroSettings.EVIL : hover ? new Color(0x2A, 0x26, 0x30) : new Color(0x1E, 0x1B, 0x24));
            g.fill(new RoundRectangle2D.Double(0, 0, w, h, 12, 12));
            if (!mine) { g.setColor(NeuroSettings.LINE); g.draw(new RoundRectangle2D.Double(0, 0, w, h, 12, 12)); }
            Ear.Sign.mic(g, w / 2.0, h / 2.0 - 0.5, mine ? Color.WHITE : Ear.ready() ? NeuroSettings.ACCENT : NeuroSettings.MUTED);
            g.dispose();
        }
    }

    /** Quick phrase link. */
    final class Quick extends JLabel {
        Quick(final String text) {
            super(text);
            setFont(NeuroSettings.ui(Font.BOLD, 12));
            setForeground(NeuroSettings.ACCENT_DARK);
            setOpaque(true); setBackground(NeuroSettings.SURF2);
            setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0x4A, 0x36, 0x40), 1, true), new EmptyBorder(3, 9, 3, 9)));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText(t("直接說「" + text + "」"));
            addMouseListener(new MouseAdapter() { @Override public void mouseReleased(MouseEvent e) { if (contains(e.getPoint())) send(text); } });
        }
    }
}
