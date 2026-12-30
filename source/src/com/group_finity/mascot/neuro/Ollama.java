package com.group_finity.mascot.neuro;

import java.util.logging.Level;
import java.util.logging.Logger;

/** Local small LLM through Ollama's HTTP API. CPU by default (num_gpu 0), short keep_alive. */
public final class Ollama {
    private static final Logger log = Logger.getLogger(Ollama.class.getName());
    private static volatile long checkedAt = 0;
    private static volatile boolean available = false;
    /** Test hook: when set, used instead of HTTP (prompt -> answer). */
    public static volatile java.util.function.BiFunction<String, String, String> mock = null;

    private Ollama() {}

    /** Another model than the one that came with the pet was chosen, and the user's own Ollama has it: that one is asked then. */
    private static volatile boolean away = false;
    private static String chatBase() { return away && bundled() ? typed() : base(); }
    /** The address in the settings; the usual one however it was written (localhost, without http://, with a / or /v1 behind it, or left empty). */
    private static String typed() { return tidy(NeuroCfg.get("LlmUrl")); }
    private static final java.util.regex.Pattern USUAL = java.util.regex.Pattern.compile("(?i)https?://(localhost|127\\.0\\.0\\.1|0\\.0\\.0\\.0|\\[::1\\])(:11434)?");
    static String tidy(String address) {
        String u = address.trim().replaceAll("/+$", "").replaceAll("(?i)/(v1|api)(/.*)?$", "").replaceAll("/+$", "");
        if (!u.isEmpty() && !u.matches("(?i)https?://.*")) u = "http://" + u;
        return u.isEmpty() || USUAL.matcher(u).matches() ? NeuroCfg.DEFAULTS.get("LlmUrl") : u;
    }
    /** An address of the user's own where nobody answered: then the small model of the pet is used, if it is there. */
    private static volatile String deaf = null;
    /** Asks that address again. Not on the event thread. */
    static void listen() {
        String u = typed();
        if (!here() || u.equals(NeuroCfg.DEFAULTS.get("LlmUrl"))) { deaf = null; return; }
        boolean there;
        try { there = Http.request("GET", u + "/api/tags", null, 800, 1500).code == 200; } catch (Throwable t) { there = false; }
        if (!there && !u.equals(deaf)) log.info("nobody answers at the address for Ollama, using the small model of the pet");
        deaf = there ? null : u;
        if (there && own != null) stopOwn();
    }
    /** The small model is in the folder of the pet. */
    private static boolean here() { return Desktop.WIN && Own.file("ai/ollama.exe").isFile(); }
    static String base() {
        if (bundled()) return "http://127.0.0.1:" + OWN_PORT;
        return typed();
    }

    // ------------------------------------------------------------ the one that came with the pet

    private static final int OWN_PORT = Integer.getInteger("neuro.llmPort", 11436);     // not the usual one: an Ollama that is installed as well is left alone
    private static final long OWN_START = 20000;
    static final long OWN_MB = 1500;                                                    // free memory the model that came with the pet needs
    private static volatile Process own = null;
    private static volatile long ownAt = 0;
    private static volatile boolean shortOfMemory = false;

    /** ./ai/ollama.exe is there, and no other address was entered in the settings (or nobody answers there). */
    static boolean bundled() { String u = typed(); return (u.equals(NeuroCfg.DEFAULTS.get("LlmUrl")) || u.equals(deaf)) && here(); }

    /** Starts it if it is there and not running; it takes a second or two until it answers. Not on the event thread. */
    static synchronized void startOwn() {
        long now = System.currentTimeMillis();
        if (mock != null || !NeuroCfg.on("Llm") || Brain.eco() || own != null && own.isAlive() || ownAt != 0 && now - ownAt < 60000 || !bundled()) return;
        ownAt = now;
        try {
            java.io.File dir = Own.file("ai"), home = new java.io.File(dir, "home");
            home.mkdirs();
            ProcessBuilder b = new ProcessBuilder(new java.io.File(dir, "ollama.exe").getPath(), "serve").directory(dir);
            java.util.Map<String, String> e = b.environment();
            for (String k : new java.util.ArrayList<String>(e.keySet())) if (k.toUpperCase(java.util.Locale.ROOT).startsWith("OLLAMA_")) e.remove(k);      // meant for another one
            e.put("OLLAMA_HOST", "127.0.0.1:" + OWN_PORT);
            e.put("OLLAMA_MODELS", new java.io.File(dir, "models").getPath());
            e.put("OLLAMA_NOPRUNE", "1"); e.put("OLLAMA_NO_CLOUD", "1"); e.put("OLLAMA_MAX_LOADED_MODELS", "1"); e.put("OLLAMA_NUM_PARALLEL", "1");
            e.put("USERPROFILE", home.getPath()); e.put("HOME", home.getPath());          // it writes a little into the home folder: stay in the folder of the pet
            b.redirectErrorStream(true).redirectOutput(new java.io.File(dir, "server.log"));
            own = b.start();
            Own.tie(own);
            checkedAt = visionCheckedAt = 0;
            log.info("own small model started, port " + OWN_PORT);
        } catch (Throwable t) { log.log(Level.WARNING, "own small model", t); }
    }

    static synchronized void stopOwn() {
        Process p = own;
        own = null; ownAt = 0; available = visionOk = false;
        if (p == null) return;
        Own.end();
        try { p.destroy(); } catch (Throwable t) { }
    }

    /** It has just been started and does not answer yet: ask again soon, not in a minute. */
    private static long next(long now, boolean ok) { return !ok && ownAt != 0 && now - ownAt < OWN_START ? now - 59000 : now; }

    /** Cheap cached check (every 60 s) that Ollama answers and has the model. */
    public static boolean available() {
        if (mock != null) return true;
        if (Online.on()) return Online.available();
        long now = System.currentTimeMillis();
        if (now - checkedAt < 60000) return available;
        checkedAt = now;
        listen();
        startOwn();
        try {
            Http.Resp r = Http.request("GET", base() + "/api/tags", null, 800, 1500);
            String model = NeuroCfg.get("LlmModel");
            String m0 = model.contains(":") ? model : model + ":latest";
            boolean there = r.code == 200 && (r.text().contains("\"" + model + "\"") || r.text().contains("\"" + m0 + "\""));
            boolean other = false;
            if (!there && bundled()) try { other = mentions(Http.request("GET", typed() + "/api/tags", null, 800, 1500).text(), model); } catch (Throwable t) { }
            away = other; there |= other;
            shortOfMemory = there && !other && bundled() && LiveVoice.freeMB() < OWN_MB && !loaded();      // a small PC: rather the library than a PC that stands still
            available = there && !shortOfMemory;
        } catch (Throwable t) {
            available = false;
        }
        checkedAt = next(now, available || shortOfMemory);
        return available;
    }

    /** For the settings page: what was found out last (asks nothing). */
    static String status() {
        if (!NeuroCfg.on("Llm")) return "關著";
        if (Brain.eco() && !Online.on()) return "效能模式開著，先休息";
        if (Online.on()) return Online.status();
        if (mock != null || available) return "準備好了";
        if (checkedAt == 0 || own != null && own.isAlive() && System.currentTimeMillis() - ownAt < OWN_START) return "正在準備";
        if (shortOfMemory) return "記憶體不夠，先用台詞庫";
        return bundled() ? "沒有準備好，原因在 ai/server.log" : typed().equals(NeuroCfg.DEFAULTS.get("LlmUrl")) ? "還沒裝小模型，先用台詞庫" : "找不到 Ollama 或這個模型，先用台詞庫";
    }

    public static void invalidate() { checkedAt = 0; visionCheckedAt = 0; }

    /** Other settings: the small model may have been switched on or off. */
    static void renew() {
        invalidate();
        Online.renew();
        if (Online.on() && NeuroCfg.on("Llm")) { if (mock == null) stopOwn(); return; }      // it is started again when a picture is to be looked at
        if (mock != null) return;
        Thread t = new Thread(() -> {
            listen();
            boolean mine = NeuroCfg.on("Llm") && !Brain.eco() && bundled();
            if (mine) startOwn(); else stopOwn();
            long end = System.currentTimeMillis() + OWN_START;
            while (NeuroCfg.on("Llm") && !Brain.eco() && !available() && !shortOfMemory && mine && own != null && System.currentTimeMillis() < end) {
                try { Thread.sleep(500); } catch (InterruptedException e) { return; }
            }
            if (mine) log.info("own small model: " + (available ? "ready" : shortOfMemory ? "not enough memory" : "does not answer"));
        }, "NeuroOwnModel");
        t.setDaemon(true);
        t.start();
    }

    private static volatile long visionCheckedAt = 0;
    private static volatile boolean visionOk = false;
    /** Test hook for the picture model (prompt, image base64) -> answer. */
    public static volatile java.util.function.BiFunction<String, String, String> visionMock = null;

    /** Ollama is there (the one that came with the pet is started for it). Not on the event thread. */
    static boolean answers() {
        listen();
        startOwn();
        for (int i = 0; i < (bundled() ? 40 : 1); i++) {
            try { if (Http.request("GET", base() + "/api/tags", null, 800, 1500).code == 200) return true; } catch (Throwable t) { }
            if (bundled()) try { Thread.sleep(250); } catch (InterruptedException e) { return false; }
        }
        return false;
    }
    /** Is this model there? Asked anew every time. */
    static boolean has(String model) { try { return Http.request("GET", base() + "/api/tags", null, 800, 1500).text().contains("\"" + (model.contains(":") ? model : model + ":latest") + "\""); } catch (Throwable t) { return false; } }

    /** Whether the picture model (VisionModel, e.g. qwen3-vl:2b) is installed. Cached 60 s. */
    public static boolean visionAvailable() {
        if (visionMock != null) return true;
        long now = System.currentTimeMillis();
        if (now - visionCheckedAt < 60000) return visionOk;
        visionCheckedAt = now;
        if (Online.visionOn() && Online.available()) { visionOk = true; return true; }
        if (Online.on() && bundled()) answers();
        try {
            Http.Resp r = Http.request("GET", base() + "/api/tags", null, 800, 1500);
            String model = NeuroCfg.get("VisionModel").trim();
            String m0 = model.contains(":") ? model : model + ":latest";
            visionOk = !model.isEmpty() && r.code == 200 && (r.text().contains("\"" + model + "\"") || r.text().contains("\"" + m0 + "\""));
        } catch (Throwable t) { visionOk = false; }
        return visionOk;
    }

    /** One answer about a picture; null on any problem. */
    public static String vision(String system, String prompt, String imageB64, int maxTokens) { return vision(system, prompt, imageB64, maxTokens, "你"); }
    /** {@code first}: the word the answer starts with (it speaks to the user). */
    static String vision(String system, String prompt, String imageB64, int maxTokens, String first) {
        try {
            if (visionMock != null) return visionMock.apply(prompt, imageB64);
            if (Online.visionOn()) {
                String s = Online.vision(system, prompt, imageB64, maxTokens);
                if (s != null) return s;
            }
            if (Online.on() && bundled()) answers();      // the API failed: the model of this PC may look instead
            StringBuilder b = new StringBuilder("{");
            String model = NeuroCfg.get("VisionModel").trim();
            b.append("\"model\":").append(Http.q(model));
            b.append(",\"messages\":[{\"role\":\"system\",\"content\":").append(Http.q(system)).append("},{\"role\":\"user\",\"content\":").append(Http.q(prompt));
            b.append(",\"images\":[\"").append(imageB64).append("\"]}");
            // qwen3-vl thinks aloud although it is told not to, and has no words left for the answer: it is told that it has thought already, and gets the first word (it speaks to the user), else it goes round in circles
            boolean led = model.startsWith("qwen3");
            if (led) b.append(",{\"role\":\"assistant\",\"content\":\"<think>\\n\\n</think>\\n\\n" + first + "\"}");
            b.append("],\"stream\":false");
            b.append(",\"keep_alive\":").append(Http.q(NeuroCfg.get("VisionKeepAlive")));
            b.append(",\"options\":{\"temperature\":0.7,\"num_predict\":").append(maxTokens);
            if (!NeuroCfg.on("VisionUseGpu")) b.append(",\"num_gpu\":0");
            b.append("}}");
            Http.Resp r = think(base(), "/api/chat", b.toString(), 150000);
            if (r.code != 200) { log.fine("vision http " + r.code + " " + r.text()); return null; }
            String s = finished(r.text(), "content");
            if (s == null || !led) return s;
            int end = s.indexOf("</think>");
            s = (end >= 0 ? s.substring(0, end) : s).trim();
            return s.isEmpty() ? null : s.startsWith(first) ? s : first + (first.equals("你") || s.matches("(?s)['\u2019].*") ? "" : " ") + s;
        } catch (Throwable t) {
            log.log(Level.FINE, "vision failed", t);
            return null;
        }
    }

    /** One completion; returns null on any problem. json=true asks Ollama for JSON output. */
    public static String generate(String system, String prompt, boolean json, int maxTokens) {
        try {
            if (mock != null) return mock.apply(system, prompt);
            if (Online.on()) return Online.chat(system, new java.util.ArrayList<String[]>(), prompt, json ? 0.2 : 0.9, maxTokens, json, 25000);
            StringBuilder b = new StringBuilder("{");
            b.append("\"model\":").append(Http.q(NeuroCfg.get("LlmModel")));
            b.append(",\"system\":").append(Http.q(system));
            b.append(",\"prompt\":").append(Http.q(prompt));
            b.append(",\"stream\":false,\"think\":false");
            b.append(",\"keep_alive\":").append(Http.q(NeuroCfg.get("LlmKeepAlive")));
            if (json) b.append(",\"format\":\"json\"");
            b.append(",\"options\":{\"temperature\":").append(json ? "0.2" : "0.9");
            if (!NeuroCfg.on("LlmUseGpu")) b.append(",\"num_gpu\":0");
            String r = ask("/api/generate", b.toString(), "response", maxTokens);
            return r == null ? null : json ? unthought(Http.str(r, "response")) : finished(r, "response");
        } catch (Throwable t) {
            log.log(Level.FINE, "ollama failed", t);
            available = false;
            return null;
        }
    }

    /** A request that makes the model work (its load is not "the PC is busy"). */
    private static Http.Resp think(String base, String path, String body, int limit) throws Exception {
        Perf.own(true);
        try { return Http.request("POST", base + path, body, 1500, limit); } finally { Perf.own(false); }
    }

    private static final int LIMIT_MS = 60000, ROOM = 1500;
    /** The model that thinks before it speaks although it is told not to: it needs room for that. */
    private static volatile String thinker = "";

    /** Asks the model for at most {@code max} tokens ({@code open}: the request up to the options). One that has used them all up for thinking is asked once more, with room for it. Null: no answer. */
    private static String ask(String path, String open, String field, int max) throws Exception {
        String model = NeuroCfg.get("LlmModel");
        long began = System.currentTimeMillis();
        for (boolean room = model.equals(thinker); ; room = true) {
            long left = LIMIT_MS - (System.currentTimeMillis() - began);
            if (left < 3000) return null;
            Http.Resp r = think(chatBase(), path, open + ",\"num_predict\":" + (room ? max + ROOM : max) + "}}", (int) left);
            if (r.code != 200) { log.fine("ollama http " + r.code + " " + r.text()); return null; }
            String t = r.text(), said = unthought(Http.str(t, field));
            if (said != null && !said.trim().isEmpty()) return t;
            if (room || !"length".equals(Http.str(t, "done_reason"))) return null;
            thinker = model;
            log.info("this model thinks first, it gets more room");
        }
    }

    /** Without what it thought aloud, also when it never came to an end with that. */
    static String unthought(String s) { return s == null ? null : s.replaceAll("(?s)<think>.*?</think>", "").replaceAll("(?s)<think>.*", "").replaceAll("(?s)^.*</think>", ""); }

    /** The answer; when the model reached its limit in the middle of a sentence, without that rest. */
    private static String finished(String json, String field) {
        String s = unthought(Http.str(json, field));
        return s != null && "length".equals(Http.str(json, "done_reason")) ? shorten(s.trim(), s.trim().length()) : s;
    }

    /** At most max characters, but whole sentences (she would stop in the middle of a word); without one, up to the last comma. */
    static String shorten(String s, int max) {
        int open = 0, end = 0, comma = 0;
        for (int i = 0; i < Math.min(s.length(), max); i++) {
            char c = s.charAt(i);
            if ("「『（(《".indexOf(c) >= 0) open++;
            else if ("」』）)》".indexOf(c) >= 0) open = Math.max(0, open - 1);
            else if (open > 0) continue;                               // not in the middle of a title
            else if ("。！？!?～~…\n".indexOf(c) >= 0) end = i + 1;
            else if ("，,；;".indexOf(c) >= 0) comma = i;
        }
        return end >= 8 ? s.substring(0, end).trim() : comma >= 8 ? s.substring(0, comma) + "…" : s.length() > max ? s.substring(0, max) + "…" : s;
    }

    private static boolean mentions(String json, String model) {
        model = model.trim();
        return !model.isEmpty() && (json.contains("\"" + model + "\"") || json.contains("\"" + model + ":latest\""));
    }

    /** Whether the chat model is in memory right now (the first load after switching on the PC can take over 10 s). */
    public static boolean loaded() {
        if (mock != null || Online.on()) return true;
        try {
            Http.Resp r = Http.request("GET", chatBase() + "/api/ps", null, 500, 1000);
            return r.code == 200 && mentions(r.text(), NeuroCfg.get("LlmModel"));
        } catch (Throwable t) { return false; }
    }

    /** Loads the chat model in the background, so that the first answer comes quickly. */
    public static void warmUp() {
        if (mock != null || Online.on()) return;
        Thread t = new Thread(() -> {
            try {
                if (!available() || loaded()) return;
                think(chatBase(), "/api/generate", "{\"model\":" + Http.q(NeuroCfg.get("LlmModel")) + ",\"keep_alive\":" + Http.q(NeuroCfg.get("LlmKeepAlive"))
                    + (NeuroCfg.on("LlmUseGpu") ? "" : ",\"options\":{\"num_gpu\":0}") + "}", 60000);
            } catch (Throwable e) { log.log(Level.FINE, "ollama warm-up", e); }
        }, "NeuroWarmUp");
        t.setDaemon(true);
        t.start();
    }

    /** Multi-turn chat (past = {what the user said, what the pet answered}); null on any problem. */
    public static String chat(String system, java.util.List<String[]> past, String user, int maxTokens) { return chat(system, past, user, maxTokens, 0.7); }

    static String chat(String system, java.util.List<String[]> past, String user, int maxTokens, double temperature) {
        try {
            if (mock != null) return mock.apply(system, user);
            if (Online.on()) return Online.chat(system, past, user, temperature, maxTokens);
            StringBuilder b = new StringBuilder("{");
            b.append("\"model\":").append(Http.q(NeuroCfg.get("LlmModel")));
            b.append(",\"messages\":[{\"role\":\"system\",\"content\":").append(Http.q(system)).append("}");
            for (String[] e : past) {
                b.append(",{\"role\":\"user\",\"content\":").append(Http.q(e[0])).append("}");
                b.append(",{\"role\":\"assistant\",\"content\":").append(Http.q(e[1])).append("}");
            }
            b.append(",{\"role\":\"user\",\"content\":").append(Http.q(user)).append("}]");
            b.append(",\"stream\":false,\"think\":false,\"keep_alive\":").append(Http.q(NeuroCfg.get("LlmKeepAlive")));
            b.append(",\"options\":{\"temperature\":").append(temperature);
            if (!NeuroCfg.on("LlmUseGpu")) b.append(",\"num_gpu\":0");
            String r = ask("/api/chat", b.toString(), "content", maxTokens);
            return r == null ? null : finished(r, "content");
        } catch (Throwable t) {
            log.log(Level.FINE, "ollama chat failed", t);
            available = false;
            return null;
        }
    }

    /** Clean a model answer into one short bubble line. */
    public static String cleanLine(String s) { return cleanLine(s, 40); }

    public static String cleanLine(String s, int max) {
        if (s == null) return null;
        s = s.replaceAll("(?s)<think>.*?</think>", "");
        s = s.trim();
        int nl = s.indexOf('\n');
        if (nl > 0) s = s.substring(0, nl).trim();
        s = s.replaceAll("^[\"「『“]+|[\"」』”]+$", "").replaceAll("^(Neuro|Evil|Tutel)\\s*[:：]\\s*", "").trim();
        s = s.replaceAll("^(我|她|Neuro|Evil|Tutel)?(說|回|回答|说)\\s*[:：]\\s*[「『“\"]*", "");      // 我說：「…」
        if (s.replace("「", "").length() != s.replace("」", "").length()) s = s.replaceAll("[「」]", "");      // half a pair
        s = S2T.convert(s);
        if (s.length() > max) s = shorten(s, max);
        return s.isEmpty() ? null : s;
    }
}
