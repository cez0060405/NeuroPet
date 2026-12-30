package com.group_finity.mascot.neuro;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Translates the words of a song that has none yet, ten lines at a time, with the model of Addon.WORDS on this PC (or the API model when LlmSource is api); without one nothing happens. Lines it is not sure of stay without. */
final class Verse {
    private Verse() {}
    private static final Logger log = Logger.getLogger(Verse.class.getName());
    private static final Set<String> tried = new HashSet<String>();
    /** For the tests: (what to do, the numbered lines) -> the answer; how many are being worked on. */
    static volatile java.util.function.BiFunction<String, String, String> mock = null;
    static volatile int working = 0;

    private static final Map<String, String> NAMES = new HashMap<String, String>();
    static {
        NAMES.put("zh-TW", "Traditional Chinese (Taiwan usage)"); NAMES.put("zh-CN", "Simplified Chinese"); NAMES.put("ja", "Japanese"); NAMES.put("ko", "Korean"); NAMES.put("en", "English");
    }

    /** In the background, once for each song and language. */
    static void want(final File song) {
        final String lang = Lyrics.wanted(), base = song.getPath().substring(0, song.getPath().lastIndexOf('.'));
        final File from = new File(base + ".lrc"), to = new File(base + "." + lang + ".lrc");
        if (!NeuroCfg.on("SongTranslation") || !from.isFile() || to.isFile() || lang.startsWith("zh") && new File(base + (lang.equals("zh-TW") ? ".zh-CN" : ".zh-TW") + ".lrc").isFile()) return;      // the other Chinese is there: Lyrics changes the characters
        synchronized (tried) { if (!tried.add(to.getPath())) return; }
        Thread t = new Thread(() -> {
            working++;
            try {
                boolean ready = Online.on() ? Brain.llmAllowed() && Online.available() : !Brain.busy() && Addon.WORDS.installed();
                if (mock == null && !ready) { synchronized (tried) { tried.remove(to.getPath()); } return; }      // perhaps another time
                String text = new String(Files.readAllBytes(from.toPath()), StandardCharsets.UTF_8), out = translate(text, lang);
                if (out == null || !song.isFile()) return;                                                          // (deleted meanwhile)
                Files.write(to.toPath(), out.getBytes(StandardCharsets.UTF_8));
                Lyrics.version++;
                log.info("words translated: " + song.getName());
            } catch (Throwable e) { log.log(Level.INFO, "words of " + song.getName(), e); }
            finally { working--; }
        }, "NeuroVerse");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    /** The song was deleted: should it come again its words are translated again. */
    static void forget(File song) { String base = song.getPath().substring(0, song.getPath().lastIndexOf('.')); synchronized (tried) { for (String l : Lang.ALL) tried.remove(base + "." + l + ".lrc"); } }

    private static final Pattern LINE = Pattern.compile("^((?:\\[\\d+:[\\d.:]+\\])+)(.*)$"), NUMBERED = Pattern.compile("^\\s*(\\d+)\\s*[.、:：)]\\s*(.+)$");

    /** The same file with the other words, or null when it is in that language already or nothing came out of it. */
    static String translate(String lrc, String lang) throws Exception {
        List<String[]> lines = new ArrayList<String[]>();
        Set<String> all = new java.util.LinkedHashSet<String>();
        for (String s : lrc.split("\r?\n")) { Matcher m = LINE.matcher(s.trim()); if (m.matches()) { String w = m.group(2).trim(); lines.add(new String[]{m.group(1), w}); if (!w.isEmpty()) all.add(w); } }
        List<String> words = new ArrayList<String>(all);
        String two = lang.substring(0, 2);
        words.removeIf(w -> Lang.typed(w).equals(two));
        if (words.isEmpty()) return null;
        Map<String, String> found = new LinkedHashMap<String, String>();
        String how = "You are a lyricist. You translate the lyrics of a song into natural, fluent " + NAMES.get(lang) + " that reads like subtitles. You get numbered lines that belong together. "
            + "Understand them as sentences that run over several lines, then answer with exactly the same numbers, one short line in " + NAMES.get(lang) + " for each. No other language, no notes.";
        for (int k = 0; k < words.size(); k += 10) {
            List<String> ten = words.subList(k, Math.min(words.size(), k + 10));
            for (int again = 0; again < 2; again++) {
                StringBuilder q = new StringBuilder();
                for (int i = 0; i < ten.size(); i++) q.append(i + 1).append(". ").append(ten.get(i)).append('\n');
                String a = ask(how, q.toString().trim(), again == 0 ? 0.3 : 0.6);
                if (a == null) return null;                                                                         // it is not there any more
                Map<Integer, String> got = new HashMap<Integer, String>();
                for (String s : a.split("\r?\n")) { Matcher m = NUMBERED.matcher(s); if (m.matches()) got.put(Integer.parseInt(m.group(1)) - 1, m.group(2).trim()); }
                if (got.size() != ten.size()) continue;                                                             // it has lost count: nothing of it can be trusted
                for (int i = 0; i < ten.size(); i++) { String z = tidy(got.get(i), lang); if (fits(z, ten.get(i), lang)) found.put(ten.get(i), z); }
                break;
            }
        }
        if (found.size() * 3 < words.size()) return null;
        StringBuilder o = new StringBuilder();
        for (String[] l : lines) if (l[1].isEmpty()) o.append(l[0]).append('\n'); else if (found.containsKey(l[1])) o.append(l[0]).append(found.get(l[1])).append('\n');
        return o.toString();
    }

    private static String tidy(String s, String lang) {
        if (s == null) return null;
        s = s.replaceAll("^[\\s\"「『“]+|[\\s\"」』”。，,]+$", "");
        return lang.equals("zh-TW") ? S2T.convert(s) : lang.equals("zh-CN") ? T2S.convert(s) : s;
    }

    private static final Set<String> SOUNDS = new HashSet<String>(Arrays.asList("yeah", "oh", "la", "ooh", "hey", "ai", "uh", "na", "whoa", "woah"));
    /** Nothing in it but this language, and at most a name out of the line itself. */
    static boolean fits(String z, String s, String lang) {
        if (z == null || z.isEmpty() || z.length() > Math.max(24, s.length() * 2)) return false;
        if (!Lang.typed(z).equals(lang.substring(0, 2)) && !(lang.equals("ja") && Lang.typed(z).equals("zh"))) return false;
        if (lang.equals("en")) return true;
        if (lang.startsWith("zh") && Pattern.compile("[^\\u4e00-\\u9fff\\u3000-\\u303f\\uff00-\\uffefA-Za-z0-9 ,.!?…—'%-]").matcher(z).find()) return false;
        Matcher m = Pattern.compile("[A-Za-z]+").matcher(z);
        List<String> own = Arrays.asList(s.split("[^A-Za-z]+"));
        while (m.find()) { String w = m.group(); if (!SOUNDS.contains(w.toLowerCase(Locale.ROOT)) && !(own.contains(w) && Character.isUpperCase(w.charAt(0)) && !s.startsWith(w))) return false; }
        return true;
    }

    private static String ask(String how, String q, double warm) throws Exception {
        java.util.function.BiFunction<String, String, String> f = mock;
        if (f != null) return f.apply(how, q);
        if (Online.on()) return Online.chat(how, new ArrayList<String[]>(), q, warm, 700, false, 90000);
        String b = "{\"model\":" + Http.q(Addon.WORDS_MODEL) + ",\"messages\":[{\"role\":\"system\",\"content\":" + Http.q(how) + "},{\"role\":\"user\",\"content\":" + Http.q(q) + "}],\"stream\":false,\"keep_alive\":\"30s\",\"options\":{\"temperature\":"
            + warm + ",\"seed\":7,\"num_predict\":700,\"num_ctx\":2048" + (NeuroCfg.on("VisionUseGpu") ? "" : ",\"num_gpu\":0") + "}}";
        Perf.own(true);
        try { Http.Resp r = Http.request("POST", Ollama.base() + "/api/chat", b, 1500, 400000); return r.code == 200 ? Http.str(r.text(), "content") : null; } finally { Perf.own(false); }
    }
}
