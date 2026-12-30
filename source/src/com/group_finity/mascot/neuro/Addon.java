package com.group_finity.mascot.neuro;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/**
 * Parts one can do without: they are not in the package, and only fetched when somebody presses "install" (at the first start or later in the settings).
 * Without them everything else works as before. Each comes from the people who make it, and can be taken away again.
 */
enum Addon {
    MODEL("小模型", "牠們自己想的話和聊天用，在這台電腦上跑，不用連網、不用錢", 1000),
    VOICE("即時語音", "沒有預錄的話（自己想的、有你名字的）當場念出來。沒裝的話，那些只有文字；預錄的台詞照樣有聲音", 970),
    EAR("語音輸入", "按住 F8 就能用說的，不用打字。聲音只在這台電腦上變成文字，不存檔、不上傳", 199),
    EYE("看圖", "問「我在幹嘛？」時真的看一眼螢幕。截圖只給看圖模型看（這台電腦的 Ollama，或你填的 API 看圖模型），不存檔", 1900),
    WORDS("歌詞翻譯", "從網站點的歌也附上歌詞翻譯。平常聊天不會用到它", 4700);

    private static final Logger log = Logger.getLogger(Addon.class.getName());
    final String title, about; final int mb;
    Addon(String title, String about, int mb) { this.title = title; this.about = about; this.mb = mb; }

    /** What translates the words of songs; the small one for chatting is too weak for it. */
    static final String WORDS_MODEL = "qwen2.5:7b";
    // whisper.cpp (MIT) by its authors, and OpenAI's small model (MIT) in the form they publish; where from: parts.tsv
    private static final String PROGRAM_SHA = "ecca07b277d943e9b9f4712856a144b857271a6b333104e511e1988e80db582b",
        HEARS_SHA = "ae85e4a935d7a567bd102fe55afc16bb595bdb618e11b2fc7591bc08120411bb";
    static final String MODEL_FILE = "ggml-small-q5_1.bin";
    private static final String NEEDED = "whisper-server\\.exe|whisper\\.dll|ggml(-base|-cpu(-[a-z0-9]+)?)?\\.dll";

    /** 0..100 while it is being fetched, -1 otherwise; what went wrong the last time. */
    volatile int percent = -1;
    volatile String wrong = null;
    private volatile boolean stop = false;

    // ---- MODEL and VOICE: a zip with a folder of the pet in it (made by tools_src/pack/parts.py, which also writes parts.tsv)

    private String[] part = null;                                      // folder, file, bytes, unpacked, SHA-256, address
    boolean zipped() { return this == MODEL || this == VOICE; }
    // These downloads contain Windows executables. An independently installed
    // Ollama can still serve models on Linux, without the bundled installer.
    boolean windowsPackage() { return zipped() || this == EAR; }
    // A model alone cannot provide the missing desktop-capture backend.
    boolean unsupportedOnLinux() { return windowsPackage() || this == EYE; }
    private synchronized String[] part() throws IOException { return part == null ? part = row(name()) : part; }
    /** One line of parts.tsv without its name; the addresses (the last) have spaces between them: first one that is quick in China, then where it comes from. */
    private static String[] row(String name) throws IOException {
        String[] part = null;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(System.getProperty("neuro.parts") != null ? new java.io.FileInputStream(System.getProperty("neuro.parts")) : Addon.class.getResourceAsStream("/parts.tsv"), StandardCharsets.UTF_8))) {
            for (String l; (l = r.readLine()) != null; ) { String[] p = l.split("\t"); if (p.length == 7 && p[0].equals(name)) part = java.util.Arrays.copyOfRange(p, 1, 7); }
        }
        if (part == null) throw new IOException("no address for " + name);
        return part;
    }
    /** It is in the folder of the pet (and not somewhere else on this PC): then it can be taken away again. */
    boolean own() { return this == MODEL ? Ollama.bundled() : this == VOICE ? LiveVoice.bundled() : installed(); }

    static int LOOK_AGAIN_MS = 1500;
    /** {@code zip}: a file somebody has already, or null to fetch it. */
    private void unpack(File zip, final Runnable changed) throws IOException {
        final String[] p = part();
        final long bytes = Long.parseLong(p[2]);
        final int[] shown = {-1};
        File dir = Own.file(p[0]), got = new File(Own.file("."), p[1]);
        boolean ours = zip == null, lost = false;
        if (ours && got.length() == bytes) zip = got;                      // still there from the last time, when something took a file away
        boolean fetched = zip == null;
        try {
            if (fetched) { zip = got; Net.file(p[5], got, p[4], bytes + 1000, (n, all) -> { step((int) (n * 85 / bytes), shown, changed); return !stop; }); }
            else {
                if (zip.length() != bytes) throw new IOException("這不是對的檔案，要選 " + p[1]);
                java.security.MessageDigest d = java.security.MessageDigest.getInstance("SHA-256");
                long n = 0;
                try (InputStream in = new java.io.FileInputStream(zip)) {
                    byte[] b = new byte[1 << 18];
                    for (int k; (k = in.read(b)) > 0; ) { d.update(b, 0, k); n += k; step((int) (n * 40 / bytes), shown, changed); if (stop) throw new Net.Stopped(); }
                }
                StringBuilder h = new StringBuilder();
                for (byte x : d.digest()) h.append(String.format("%02x", x & 255));
                if (!h.toString().equalsIgnoreCase(p[4])) throw new IOException("檔案壞了，重新下載一次");
            }
            int from = percent;
            long n = 0, all = Long.parseLong(p[3]);
            java.util.List<File> put = new java.util.ArrayList<File>();
            boolean done = false;
            try (ZipInputStream in = new ZipInputStream(new java.io.BufferedInputStream(new java.io.FileInputStream(zip), 1 << 18))) {
                byte[] b = new byte[1 << 18];
                for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
                    String name = e.getName();
                    if (e.isDirectory()) continue;
                    File f = Own.file(name);
                    if (!name.startsWith(p[0] + "/") || name.contains("..") || name.contains(":") || !f.toPath().startsWith(dir.toPath())) throw new IOException("not a file of this part: " + name);
                    File d = f.getParentFile();
                    if (!d.isDirectory() && !d.mkdirs()) throw new IOException("no folder " + d);
                    put.add(f);
                    try (OutputStream o = new java.io.FileOutputStream(f)) { for (int k; (k = in.read(b)) > 0; ) { o.write(b, 0, k); n += k; step(from + (int) (n * (99 - from) / Math.max(1, all)), shown, changed); if (stop) throw new Net.Stopped(); } }
                }
                Thread.sleep(LOOK_AGAIN_MS);                                 // a virus scanner takes a moment
                for (File f : put) if (!f.isFile()) { lost = true; throw new IOException("裝好的 " + f.getName() + " 不見了，可能是防毒軟體拿走的。把桌寵的資料夾設成例外，再按一次安裝"); }
                done = true;
            } catch (InterruptedException e) { throw new IOException(e);
            } finally { if (!done) { for (File f : put) f.delete(); empty(dir); } }
        } catch (java.security.NoSuchAlgorithmException e) { throw new IOException(e); }
        finally { if (ours && !lost) got.delete(); }
    }

    /** Folders with nothing in them. */
    private static void empty(File d) { File[] l = d.listFiles(); if (l != null) for (File f : l) if (f.isDirectory()) empty(f); d.delete(); }

    /** A whole folder of the pet; a link to somewhere else is left alone. */
    private static boolean clear(File d) throws IOException {
        java.nio.file.attribute.BasicFileAttributes a = Files.readAttributes(d.toPath(), java.nio.file.attribute.BasicFileAttributes.class, java.nio.file.LinkOption.NOFOLLOW_LINKS);
        if (a.isSymbolicLink() || a.isOther()) return false;
        boolean all = true;
        File[] l = d.listFiles();
        if (l != null) for (File f : l) all &= f.isDirectory() ? clear(f) : f.delete();
        return d.delete() && all;
    }

    String model() { return this == EYE ? NeuroCfg.get("VisionModel").trim() : WORDS_MODEL; }
    /** Where the program for listening is. */
    static File ear() { String f = NeuroCfg.get("EarFolder").trim(); File d = new File(f.isEmpty() ? "ear" : f); return d.isAbsolute() ? d : Own.file(d.getPath()); }
    static File server() { return new File(ear(), "app/whisper-server.exe"); }

    /** Asks the disk or the model program: not on the event thread. */
    boolean installed() {
        if (!Desktop.WIN && this == EYE) return false;
        if (this == EAR) return Desktop.WIN && server().isFile() && new File(ear(), MODEL_FILE).isFile();
        if (this == MODEL) Ollama.listen();
        if (this == MODEL) return Ollama.bundled() || Ollama.has(NeuroCfg.get("LlmModel"));
        if (this == VOICE) return LiveVoice.bundled() || LiveVoice.installed();
        return Ollama.has(model());
    }

    /** Null: it can be installed here. */
    String missing() { return this == EAR || zipped() || Ollama.answers() ? null : "要先有小模型（ai 資料夾）或自己裝的 Ollama"; }

    /** MB on the disk it goes to; an Ollama of the user's own keeps its models wherever it likes. */
    private long free() {
        if (this != EAR && !zipped() && !Ollama.bundled()) return Long.MAX_VALUE;
        File d = this == EAR ? ear() : Own.file(zipped() ? "." : "ai");
        while (d != null && !d.isDirectory()) d = d.getParentFile();
        return d == null ? 0 : d.getUsableSpace() / 1000000;
    }

    void install(Runnable changed) { install(null, changed); }
    synchronized void install(final File zip, final Runnable changed) {
        if (!Desktop.WIN && unsupportedOnLinux()) {
            wrong = this == EYE ? "Screen capture is not available on Linux." :
                    "Bundled installer requires Windows; use external Ollama on Linux.";
            changed.run();
            return;
        }
        if (percent >= 0) return;
        percent = 0; wrong = null; stop = false;
        Thread t = new Thread(() -> {
            try {
                String no = missing();
                if (no != null) throw new IOException(no);
                if (free() < (zipped() ? Long.parseLong(part()[3]) / 1000000 + (zip == null ? mb - new File(Own.file("."), part()[1] + ".part").length() / 1000000 : 0) : mb + mb / 2) + 200) throw new IOException("硬碟空間不夠");
                if (zipped()) unpack(zip, changed); else if (this == EAR) fetchEar(changed); else pull(model(), changed);
                log.info("part added: " + name());
            } catch (Net.Stopped e) { log.info("part not added, stopped: " + name()); }
            catch (Throwable e) {
                log.log(Level.WARNING, "part " + name(), e);
                String m = e.getMessage();
                wrong = m != null && Lang.han(m) > 0 ? m : "下載失敗，檢查網路後再按一次";
            }
            percent = -1;
            Ollama.invalidate();
            if (this == MODEL) Ollama.renew();
            if (this == VOICE) LiveVoice.again();
            Ear.changed();
            changed.run();
        }, "NeuroAddon");
        t.setDaemon(true);
        t.start();
    }
    void cancel() { stop = true; }

    private void fetchEar(final Runnable changed) throws IOException {
        final File d = ear(), zip = new File(d, "program.zip"), app = new File(d, "app");
        final int[] shown = {-1};
        if (!server().isFile()) {
            Net.file(System.getProperty("neuro.earProgram", row("EAR_PROGRAM")[5]), zip, PROGRAM_SHA, 60000000L, (got, all) -> { step((int) (got / 2000000), shown, changed); return !stop; });
            try (ZipInputStream in = new ZipInputStream(new java.io.FileInputStream(zip))) {
                if (!app.isDirectory() && !app.mkdirs()) throw new IOException("no folder " + app);
                for (ZipEntry e; (e = in.getNextEntry()) != null; ) {                                               // only what is needed of it; its folders do not matter
                    String n = e.getName().substring(e.getName().lastIndexOf('/') + 1);
                    if (!n.matches(NEEDED)) continue;
                    File part = new File(app, n + ".part");
                    Files.copy(in, part.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    Files.move(part.toPath(), new File(app, n).toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
            } finally { zip.delete(); }
            if (!server().isFile()) throw new IOException("the program is not in it");
        }
        File m = new File(d, MODEL_FILE);
        if (!m.isFile()) Net.file(System.getProperty("neuro.earModel", row("EAR_MODEL")[5]), m, HEARS_SHA, 400000000L, (got, all) -> { step(5 + (int) (got * 95 / Math.max(1, all)), shown, changed); return !stop; });
    }

    private void step(int p, int[] shown, Runnable changed) { p = Math.max(0, Math.min(99, p)); percent = p; if (p != shown[0]) { shown[0] = p; changed.run(); } }

    /** Ollama fetches its models itself, and tells how far it is. */
    private void pull(String model, Runnable changed) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(Ollama.base() + "/api/pull").openConnection();
        c.setConnectTimeout(3000);
        c.setReadTimeout(180000);
        c.setRequestMethod("POST");
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/json");
        try (OutputStream o = c.getOutputStream()) { o.write(("{\"model\":" + Http.q(model) + ",\"stream\":true}").getBytes(StandardCharsets.UTF_8)); }
        if (c.getResponseCode() != 200) throw new IOException("answer " + c.getResponseCode());
        int[] shown = {-1};
        boolean done = false;
        long biggest = 0;
        try (InputStream in = c.getInputStream(); BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            for (String l; (l = r.readLine()) != null; ) {
                if (stop) { c.disconnect(); throw new Net.Stopped(); }                                              // first: closing the stream would read the rest
                if (l.trim().isEmpty()) continue;
                Map<String, Object> m = Json.map(Json.read(l));
                if (m.get("error") != null) throw new IOException(String.valueOf(m.get("error")));
                if ("success".equals(m.get("status"))) done = true;
                long all = (long) Json.number(m.get("total"));
                if (all > 0 && all >= biggest) { biggest = all; step((int) (Json.number(m.get("completed")) * 100 / all), shown, changed); }       // the largest piece is what takes the time
            }
        } finally { c.disconnect(); }
        if (!done) throw new IOException("not complete");
    }

    /** Only what install() has put there. */
    void remove() {
        if (!Desktop.WIN && unsupportedOnLinux()) return;
        try {
            if (zipped()) {
                if (!own()) return;
                if (this == MODEL) Ollama.stopOwn(); else LiveVoice.stop();
                File d = Own.file(this == MODEL ? "ai" : "voice_engine");
                for (int i = 0; i < 12 && d.isDirectory() && !clear(d); i++) Thread.sleep(500);                         // the program that has just been stopped still holds its files for a moment
            } else if (this == EAR) {
                Ear.end();
                Thread.sleep(400);
                File app = new File(ear(), "app");
                File[] l = app.listFiles((d, n) -> n.matches(NEEDED));
                if (l != null) for (File f : l) f.delete();
                new File(ear(), MODEL_FILE).delete();
                new File(ear(), "server.log").delete();
                app.delete(); ear().delete();                                                                       // empty now; otherwise they stay
            } else Http.request("DELETE", Ollama.base() + "/api/delete", "{\"model\":" + Http.q(model()) + "}", 2000, 20000);
        } catch (Throwable t) { log.log(Level.WARNING, "remove " + name(), t); }
        Ollama.invalidate();
        Ear.changed();
    }

    static String size(int mb) { return mb < 1000 ? "約 " + mb + " MB" : "約 " + String.format(java.util.Locale.ROOT, "%.1f", mb / 1000.0) + " GB"; }

    // ------------------------------------------------------------ on the settings page

    /** State and button of one part. */
    static final class Row extends JPanel {
        private final Addon a; private final JLabel state = new JLabel(" "); private final JPanel buttons = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 6, 0));
        private final JButton get = NeuroSettings.flatButton("安裝", true), halt = NeuroSettings.flatButton("取消", false), away = NeuroSettings.flatButton("移除", false), pick = NeuroSettings.flatButton("選檔案", false);
        private volatile Boolean there = null;
        private boolean sure = false, mine = true;
        Row(Addon a) {
            super(new BorderLayout(0, 5));
            this.a = a;
            setOpaque(false); buttons.setOpaque(false);
            state.setFont(NeuroSettings.ui(Font.PLAIN, 11.5f)); state.setHorizontalAlignment(SwingConstants.RIGHT); state.setVerticalAlignment(SwingConstants.TOP);
            add(buttons, BorderLayout.NORTH); add(state, BorderLayout.CENTER);
            pick.setToolTipText(Lang.t("已經用別的方法下載好了：選那個 zip 檔"));
            pick.addActionListener(e -> {
                java.awt.FileDialog f = new java.awt.FileDialog((java.awt.Dialog) SwingUtilities.getWindowAncestor(this), Lang.t("選下載好的 zip 檔"), java.awt.FileDialog.LOAD);
                try { f.setFile(a.part()[1]); } catch (IOException x) { }
                f.setVisible(true);
                if (f.getFile() != null) { a.install(new File(f.getDirectory(), f.getFile()), this::look); showState(); }
            });
            get.addActionListener(e -> { a.install(this::look); showState(); });
            halt.addActionListener(e -> a.cancel());
            away.addActionListener(e -> {
                if (!sure) { sure = true; away.setText(Lang.t("真的移除？")); return; }                               // the first click only asks
                sure = false; away.setText(Lang.t("移除")); there = null; showState();
                new Thread(() -> { a.remove(); look(); }, "NeuroAddon").start();
            });
            showState();
            look();
        }
        /** As high as what it says (one line most of the time, more when something went wrong), with room for the bar below it. */
        @Override public Dimension getPreferredSize() { return new Dimension(a.zipped() ? 200 : 178, Math.max(60, super.getPreferredSize().height + 9)); }
        /** Finds out in the background. */
        void look() {
            if (a.percent >= 0) { SwingUtilities.invokeLater(this::showState); return; }
            Thread t = new Thread(() -> { there = a.installed(); mine = a.own(); SwingUtilities.invokeLater(this::showState); }, "NeuroAddonLook");
            t.setDaemon(true); t.start();
        }
        private void put(JButton... l) { buttons.removeAll(); for (JButton b : l) buttons.add(b); buttons.revalidate(); buttons.repaint(); }
        private void showState() {
            int p = a.percent; Boolean there = this.there;
            if (!Desktop.WIN && a.unsupportedOnLinux()) {
                put();
                state.setText(a == MODEL ? "Use external Ollama on Linux" :
                        a == EYE ? "Screen capture unavailable on Linux" : "Windows-only bundle");
                state.setForeground(NeuroSettings.MUTED);
                return;
            }
            String s;
            if (p >= 0) { put(halt); s = "下載中 " + p + "%"; }
            else if (there == null) { put(); s = "…"; }
            else if (there) { if (mine) put(away); else put(); s = mine ? "已經裝好了" : a == MODEL ? "用你自己裝的 Ollama" : "用你自己裝的 NeoTTS"; }
            else { if (a.zipped()) put(pick, get); else put(get); s = a.wrong != null ? a.wrong : "還沒裝，" + Addon.size(a.mb); }
            state.setText("<html><div style='width:128px;text-align:right'>" + Lang.t(s) + "</div></html>");
            state.setForeground(a.wrong != null && p < 0 && Boolean.FALSE.equals(there) ? new Color(0xC0, 0x32, 0x4A) : NeuroSettings.MUTED);
            repaint();
        }
        @Override protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            if (a.percent < 0) return;
            Graphics2D g = Light.smooth(g0);
            int w = getWidth() - 2, y = getHeight() - 5;
            g.setColor(Light.GROOVE); g.fillRoundRect(0, y, w, 4, 4, 4);
            g.setColor(NeuroSettings.ACCENT); g.fillRoundRect(0, y, Math.max(4, w * a.percent / 100), 4, 4, 4);
            g.dispose();
        }
    }
}
