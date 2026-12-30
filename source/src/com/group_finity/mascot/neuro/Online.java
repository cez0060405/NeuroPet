package com.group_finity.mascot.neuro;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.logging.Logger;

/**
 * A model of a company on the internet instead of the small one on this PC (setting LlmSource = api), with the user's own key.
 * What is sent: the instructions of the pets, what the user has typed to them and the last few answers. The names of windows only when "ApiTitles" is on; pictures of the screen never.
 * The key is kept encrypted for this Windows account (conf/api_key.dat), one for each address, and is never written anywhere else, not into the log either.
 */
final class Online {
    private static final Logger log = Logger.getLogger(Online.class.getName());
    private Online() {}

    /** id, name, address. */
    static final String[][] SERVICES = {
        {"deepseek", "DeepSeek", "https://api.deepseek.com"},
        {"qwen", "通義千問（阿里雲百煉）", "https://dashscope.aliyuncs.com/compatible-mode/v1"},
        {"siliconflow", "矽基流動 SiliconFlow", "https://api.siliconflow.cn/v1"},
        {"kimi", "Kimi（月之暗面）", "https://api.moonshot.cn/v1"},
        {"glm", "智譜 GLM", "https://open.bigmodel.cn/api/paas/v4"},
        {"openai", "OpenAI", "https://api.openai.com/v1"},
        {"gemini", "Google Gemini", "https://generativelanguage.googleapis.com/v1beta/openai"},
        {"claude", "Claude", "https://api.anthropic.com/v1"},
        {"groq", "Groq", "https://api.groq.com/openai/v1"},
        {"openrouter", "OpenRouter", "https://openrouter.ai/api/v1"},
        {"other", "其他（自己填網址）", ""}};
    static String[] column(int c) { String[] r = new String[SERVICES.length]; for (int i = 0; i < r.length; i++) r[i] = SERVICES[i][c]; return r; }

    /** How much the model may think before it answers (setting ApiReasoning). */
    static final String[] LEVELS = {"off", "low", "medium", "high"};
    /** What is added to a request so the model thinks less or more: {off, low, medium, high} for each service. */
    private static final Map<String, String[]> THINK = new HashMap<String, String[]>();
    static {
        // DeepSeek: a switch, and reasoning_effort low/high/max while it is on
        THINK.put("deepseek", new String[]{"\"thinking\":{\"type\":\"disabled\"}", "\"thinking\":{\"type\":\"disabled\"}",
            "\"thinking\":{\"type\":\"enabled\"}", "\"thinking\":{\"type\":\"enabled\"},\"reasoning_effort\":\"max\""});
        // Qwen and SiliconFlow: a switch only
        THINK.put("qwen", new String[]{"\"enable_thinking\":false", "\"enable_thinking\":false", "\"enable_thinking\":true", "\"enable_thinking\":true"});
        THINK.put("siliconflow", new String[]{"\"enable_thinking\":false", "\"enable_thinking\":false", "\"enable_thinking\":true", "\"enable_thinking\":true"});
        // Kimi (kimi-k2.5): a switch; a model that does not know it is asked again without it
        THINK.put("kimi", new String[]{"\"thinking\":{\"type\":\"disabled\"}", "\"thinking\":{\"type\":\"disabled\"}", "\"thinking\":{\"type\":\"enabled\"}", "\"thinking\":{\"type\":\"enabled\"}"});
        // GLM: a switch; a model that can no longer turn thinking off is asked again without it
        THINK.put("glm", new String[]{"\"thinking\":{\"type\":\"disabled\"}", "\"thinking\":{\"type\":\"disabled\"}", "\"thinking\":{\"type\":\"enabled\"}", "\"thinking\":{\"type\":\"enabled\"}"});
        // OpenAI, Gemini, Groq and any other compatible service: reasoning_effort
        String[] effort = {"\"reasoning_effort\":\"none\"", "\"reasoning_effort\":\"low\"", "\"reasoning_effort\":\"medium\"", "\"reasoning_effort\":\"high\""};
        THINK.put("openai", effort); THINK.put("gemini", effort); THINK.put("groq", effort); THINK.put("other", effort);
        // OpenRouter has its own reasoning object
        THINK.put("openrouter", new String[]{"\"reasoning\":{\"effort\":\"none\"}", "\"reasoning\":{\"effort\":\"low\"}", "\"reasoning\":{\"effort\":\"medium\"}", "\"reasoning\":{\"effort\":\"high\"}"});
        // Claude: effort (low is the least it has); off also turns thinking off
        THINK.put("claude", new String[]{"\"thinking\":{\"type\":\"disabled\"},\"output_config\":{\"effort\":\"low\"}", "\"output_config\":{\"effort\":\"low\"}",
            "\"output_config\":{\"effort\":\"medium\"}", "\"output_config\":{\"effort\":\"high\"}"});
    }
    /** What to add to a request for this service at this level; nothing for an unknown one. */
    static String thinking(String service, String level) {
        String[] l = THINK.get(service);
        if (l == null) return "";
        int i = java.util.Arrays.asList(LEVELS).indexOf(level);
        return l[i < 0 ? 1 : i];
    }

    static boolean on() { return "api".equals(NeuroCfg.get("LlmSource")); }
    /** Whether the names of windows may be sent. (The small model on this PC may always know them.) */
    static boolean titles() { return !on() || NeuroCfg.on("ApiTitles"); }
    /** Whether they may use it for what they say by themselves, not only for answers. */
    static boolean self() { return !on() || NeuroCfg.on("ApiSelf"); }
    /** Whether the screenshot goes to the API: the user named a picture model for it (ApiVisionModel). */
    static boolean visionOn() { return on() && !NeuroCfg.get("ApiVisionModel").trim().isEmpty(); }

    /** Where to ask and as whom. */
    static final class To {
        final String url, model, key, extra; final boolean claude;
        To(String service, String own, String model, String key) {
            String[] s = SERVICES[SERVICES.length - 1];
            for (String[] x : SERVICES) if (x[0].equals(service)) s = x;
            url = address(service, own);
            extra = thinking(service, NeuroCfg.get("ApiReasoning")); claude = host(url).equals("api.anthropic.com");
            this.model = model.trim(); this.key = key;
        }
        /** For the tests. */
        To(String url, String model, String key, String extra, boolean claude) { this.url = url; this.model = model; this.key = key; this.extra = extra; this.claude = claude; }
        private String id() { return url + " " + model; }
    }
    static String address(String service, String own) {
        for (String[] x : SERVICES) if (x[0].equals(service) && !x[2].isEmpty()) return x[2];
        return own.trim().replaceAll("/+$", "").replaceAll("/chat/completions$", "");
    }
    static String host(String url) { try { return new URL(url).getHost().toLowerCase(Locale.ROOT); } catch (Exception e) { return ""; } }
    private static boolean here(String url) { return host(url).matches("localhost|127\\.0\\.0\\.1|\\[::1\\]"); }

    private static volatile To now;
    private static To to() {
        To t = now;
        if (t == null) { String s = NeuroCfg.get("ApiService"), o = NeuroCfg.get("ApiUrl"); now = t = new To(s, o, NeuroCfg.get("ApiModel"), key(address(s, o))); }
        return t;
    }

    // ------------------------------------------------------------ the key

    private static File file() { return new File("./conf/api_key.dat"); }
    private static synchronized Map<String, String> stored() {
        Map<String, String> m = new LinkedHashMap<String, String>();
        try { if (file().isFile()) for (String l : Files.readAllLines(file().toPath(), StandardCharsets.US_ASCII)) { String[] p = l.split("\t"); if (p.length == 2) m.put(p[0], p[1]); } } catch (IOException e) { log.warning("api key file: " + e.getClass().getSimpleName()); }
        return m;
    }
    /** The key for this address, or null. A key is only ever sent to the address it was entered for. */
    static String key(String url) {
        String v = stored().get(host(url));
        if (v == null) return null;
        try { return new String(com.sun.jna.platform.win32.Crypt32Util.cryptUnprotectData(Base64.getDecoder().decode(v)), StandardCharsets.US_ASCII); }
        catch (Throwable t) { log.warning("api key cannot be read (another Windows account?)"); return null; }
    }
    static boolean hasKey(String url) { return !host(url).isEmpty() && stored().containsKey(host(url)); }
    /** Null or empty: takes it away. */
    static synchronized boolean keep(String url, String key) {
        String h = host(url);
        if (h.isEmpty()) return false;
        Map<String, String> m = stored();
        try {
            if (key == null || key.isEmpty()) m.remove(h);
            else m.put(h, Base64.getEncoder().encodeToString(com.sun.jna.platform.win32.Crypt32Util.cryptProtectData(key.getBytes(StandardCharsets.US_ASCII))));
            if (m.isEmpty()) Files.deleteIfExists(file().toPath());
            else {
                List<String> l = new ArrayList<String>();
                for (Map.Entry<String, String> e : m.entrySet()) l.add(e.getKey() + "\t" + e.getValue());
                Files.write(file().toPath(), l, StandardCharsets.US_ASCII);
            }
            return true;
        } catch (Throwable t) { log.warning("api key not stored: " + t.getClass().getSimpleName()); return false; }
        finally { now = null; }
    }
    static String clean(String key) { return key == null ? "" : key.replaceAll("[^\\x21-\\x7e]", ""); }

    // ------------------------------------------------------------ is it there?

    private static volatile String trouble = null;
    private static volatile long until = 0;
    static void renew() { now = null; trouble = null; until = 0; fits.clear(); thinkers.clear(); }

    /** Something is missing: what (for the settings), or null. */
    static String missing(To t) {
        if (host(t.url).isEmpty()) return "還沒填網址";
        if (!t.url.startsWith("https://") && !here(t.url)) return "網址要用 https:// 開頭，不然金鑰會被別人看到";
        if (t.key == null && !here(t.url)) return "還沒填金鑰";
        return t.model.isEmpty() ? "還沒選模型" : null;
    }
    static boolean available() { return missing(to()) == null && System.currentTimeMillis() >= until; }
    static String status() {
        String m = missing(to());
        return m != null ? m + "，先用台詞庫" : trouble != null ? trouble : "準備好了";
    }

    /** What went wrong, in plain words. */
    static final class Refused extends IOException {
        final boolean stays;                                           // the same again would not help until something is changed
        Refused(String s, boolean stays) { super(s); this.stays = stays; }
    }
    private static Refused refused(int code, String body) {
        String b = body.toLowerCase(Locale.ROOT);
        if (code == 402 || b.contains("insufficient") || b.contains("credit balance") || b.contains("arrearage") || b.contains("quota") && code != 401) return new Refused("額度或餘額不夠了，要到那家公司的網站儲值", true);
        if (code == 401) return new Refused("金鑰不對，或已經失效", true);
        if (code == 403) return new Refused("這把金鑰不能用這個模型，或你的地區不能用", true);
        if (code == 404) return new Refused("找不到這個模型，按「查模型」選一個", true);
        if (code == 429) return new Refused("問得太快了，等一下再試", false);
        if (code >= 500) return new Refused("對方的伺服器現在有問題", false);
        return new Refused(b.contains("model") ? "這個模型不能這樣用，換一個試試" : "對方不接受（代碼 " + code + "）", true);
    }

    // ------------------------------------------------------------ asking

    private static final class Resp { int code; String text; String retryAfter; }

    // ------------------------------------------------------------ reliability + telemetry

    private static final ThreadLocal<int[]> TRY = ThreadLocal.withInitial(() -> new int[]{0, 0});   // {retries, last HTTP code}
    private static final java.util.concurrent.atomic.AtomicLong reqs = new java.util.concurrent.atomic.AtomicLong(),
            fails = new java.util.concurrent.atomic.AtomicLong(), retried = new java.util.concurrent.atomic.AtomicLong(),
            parseFails = new java.util.concurrent.atomic.AtomicLong(), truncated = new java.util.concurrent.atomic.AtomicLong(),
            trimmedPairs = new java.util.concurrent.atomic.AtomicLong(), trimmedChars = new java.util.concurrent.atomic.AtomicLong();
    private static final Object LOG_LOCK = new Object();

    static void parseFailed() { parseFails.incrementAndGet(); }
    static void truncatedOnce() { truncated.incrementAndGet(); }
    static String stats() {
        return "requests=" + reqs.get() + " failures=" + fails.get() + " retries=" + retried.get()
                + " jsonParseFails=" + parseFails.get() + " truncations=" + truncated.get()
                + " trimmedPairs=" + trimmedPairs.get() + " trimmedChars=" + trimmedChars.get();
    }

    // ------------------------------------------------------------ request context layer (P1-3)

    /** Default budget (characters of history) sent with one API call; roughly 1200 CJK tokens. */
    static final int CTX_CHARS_DEFAULT = 2400;

    static int contextChars() {
        int v = NeuroCfg.i("ApiContextChars");
        return v <= 0 ? CTX_CHARS_DEFAULT : Math.max(600, Math.min(8000, v));
    }

    /** Keeps the newest conversation pairs that fit the budget, drops exact repeats. Newest lines are always kept. */
    static List<String[]> context(List<String[]> past) {
        if (past == null || past.isEmpty()) return new ArrayList<String[]>();
        int budget = contextChars(), used = 0, dropped = 0, dropChars = 0;
        java.util.LinkedList<String[]> out = new java.util.LinkedList<String[]>();
        for (int i = past.size() - 1; i >= 0; i--) {
            String[] p = past.get(i);
            if (p == null || p.length < 2) continue;
            String a = p[0] == null ? "" : p[0], b = p[1] == null ? "" : p[1];
            if (!out.isEmpty() && a.equals(out.getFirst()[0]) && b.equals(out.getFirst()[1])) { dropped++; dropChars += a.length() + b.length(); continue; }
            int cost = a.length() + b.length();
            if (used + cost > budget && !out.isEmpty()) {
                for (int j = i; j >= 0; j--) {
                    String[] q = past.get(j);
                    if (q != null && q.length >= 2) { dropped++; dropChars += (q[0] == null ? 0 : q[0].length()) + (q[1] == null ? 0 : q[1].length()); }
                }
                break;
            }
            out.addFirst(p); used += cost;
        }
        if (dropped > 0) { trimmedPairs.addAndGet(dropped); trimmedChars.addAndGet(dropChars); }
        return new ArrayList<String[]>(out);
    }

    private static boolean retryable(int code) { return code == 429 || code == 500 || code == 502 || code == 503 || code == 504; }
    private static long jitter() { return (long) (Math.random() * 250); }
    private static long retryAfter(Resp r) {
        if (r.retryAfter == null) return -1;
        try { long sec = Long.parseLong(r.retryAfter.trim()); return Math.max(0, Math.min(5000, sec * 1000)); }
        catch (NumberFormatException e) { return -1; }
    }
    private static void pause(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    /** Appends one privacy-free line per request: kind, model, ms, HTTP code, retries, tokens when the service reports them. */
    private static void usage(To t, boolean json, long ms, Resp r, int chars) {
        reqs.incrementAndGet();
        if (r.code >= 400) fails.incrementAndGet();
        int pin = number(r.text, "prompt_tokens", "input_tokens"), pout = number(r.text, "completion_tokens", "output_tokens");
        String line = String.format(java.util.Locale.ROOT, "%1$tF %1$tT	%2$s	%3$s	%4$dms	HTTP %5$d	retries=%6$d	in=%7$s	out=%8$s\tchars=%9$d%n",
                new java.util.Date(), json ? "json" : "chat", t.model, ms, r.code, TRY.get()[0],
                pin >= 0 ? String.valueOf(pin) : "?", pout >= 0 ? String.valueOf(pout) : "?", chars);
        synchronized (LOG_LOCK) {
            try {
                java.nio.file.Path p = java.nio.file.Paths.get("conf", "api_usage.log");
                if (p.getParent() != null) java.nio.file.Files.createDirectories(p.getParent());
                java.nio.file.Files.write(p, line.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                        java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
            } catch (Throwable ignored) { }
        }
    }
    private static int number(String body, String... keys) {
        if (body == null) return -1;
        for (String k : keys) {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"" + k + "\"\\s*:\\s*(\\d+)").matcher(body);
            if (m.find()) try { return Integer.parseInt(m.group(1)); } catch (NumberFormatException ignored) { }
        }
        return -1;
    }
    private static Resp send(To t, String path, String json, int limit) throws IOException {
        IOException first = null;
        long deadline = System.currentTimeMillis() + limit + 20000L;
        int attempt = 0;
        TRY.get()[0] = 0; TRY.get()[1] = 0;
        for (; ; ) {
            IOException err = null;
            boolean again = false;
            for (boolean windows : new boolean[]{true, false}) {
                java.net.HttpURLConnection c = Net.open(t.url + path, windows);
                try {
                    c.setInstanceFollowRedirects(false);                   // the key goes nowhere else
                    c.setConnectTimeout(8000); c.setReadTimeout(limit);
                    if (t.key != null) { if (t.claude) c.setRequestProperty("x-api-key", t.key); else c.setRequestProperty("Authorization", "Bearer " + t.key); }
                    if (t.claude) c.setRequestProperty("anthropic-version", "2026-10-21");
                    if (json != null) {
                        c.setRequestMethod("POST"); c.setDoOutput(true);
                        c.setRequestProperty("Content-Type", "application/json");
                        c.getOutputStream().write(json.getBytes(StandardCharsets.UTF_8));
                    }
                    Resp r = new Resp();
                    r.code = c.getResponseCode();
                    r.retryAfter = c.getHeaderField("Retry-After");
                    TRY.get()[1] = r.code;
                    InputStream in = r.code < 400 ? c.getInputStream() : c.getErrorStream();
                    ByteArrayOutputStream b = new ByteArrayOutputStream();
                    if (in != null) { byte[] p = new byte[8192]; for (int n; (n = in.read(p)) > 0 && b.size() < 8000000; ) b.write(p, 0, n); }
                    r.text = new String(b.toByteArray(), StandardCharsets.UTF_8);
                    if (retryable(r.code) && attempt < 2) {
                        long wait = retryAfter(r);
                        if (wait < 0) wait = 350L * (1L << attempt) + jitter();
                        if (System.currentTimeMillis() + wait < deadline) {
                            TRY.get()[0]++;
                            retried.incrementAndGet();
                            log.info("online model: HTTP " + r.code + ", retry " + TRY.get()[0] + " in " + wait + "ms");
                            pause(wait);
                            again = true;
                            break;                                          // next attempt
                        }
                    }
                    return r;
                } catch (javax.net.ssl.SSLException e) { if (first == null) first = e; err = e; }      // the other list of certificates may know it
                catch (IOException e) { err = e; }
                finally { c.disconnect(); }
            }
            if (again) { attempt++; continue; }
            if (err == null) { attempt++; continue; }
            String m = err.getMessage() == null ? "" : err.getMessage().toLowerCase(Locale.ROOT);
            boolean safeToRetry = (err instanceof java.net.SocketTimeoutException && m.contains("connect"))
                    || err instanceof java.net.ConnectException;                       // request never reached the service
            if (safeToRetry && attempt < 1 && System.currentTimeMillis() + 300 < deadline) {
                TRY.get()[0]++;
                retried.incrementAndGet();
                pause(300L + jitter());
                attempt++;
                continue;
            }
            throw err;
        }
    }

    /** What a model does not take: found out once, then left away. {temperature, max_tokens by its old name, the extra, JSON mode} */
    private static final Map<String, boolean[]> fits = Collections.synchronizedMap(new HashMap<String, boolean[]>());
    /** Models that spent a whole answer on thinking: they get room for it from the start next time. */
    private static final java.util.Set<String> thinkers = Collections.synchronizedSet(new java.util.HashSet<String>());
    /** Extra tokens for what a model thinks before it answers; how long the answer itself may be is said in the instructions. */
    private static final int ROOM = 1500;

    /** Builds the body of a request; cap is how many tokens the answer (including what it thought) may use. */
    private interface Body { String json(int cap, boolean[] fit); }

    private static boolean[] fit(To t) {
        boolean[] f = fits.get(t.id());
        if (f == null) fits.put(t.id(), f = new boolean[]{!t.claude, t.claude || !t.url.contains("api.openai.com"), !t.extra.isEmpty(), !t.claude});
        return f;
    }

    /** Sends the request. A model that spent all its tokens on thinking is asked once more with room for it; what the service refused is left out. */
    private static String call(To t, Body body, int maxTokens, boolean json, int readMs) throws IOException {
        boolean[] fit = fit(t);
        String id = t.id();
        boolean room = thinkers.contains(id);
        for (int i = 0; ; ) {
            long asked = System.currentTimeMillis();
            String payload = body.json(room ? maxTokens + ROOM : maxTokens, fit);
            Resp r = send(t, t.claude ? "/messages" : "/chat/completions", payload, readMs);
            usage(t, json, System.currentTimeMillis() - asked, r, payload.length());
            if (r.code == 200) {
                String a = answer(t, r.text);
                if (a.isEmpty() && !room) { room = true; thinkers.add(id); continue; }      // it thought instead of answering: room for both
                return a;
            }
            log.info("online model: answer " + r.code);                // never the text: some repeat a part of the key in it
            if ((r.code == 400 || r.code == 422) && i < 5) {
                String e = r.text.toLowerCase(Locale.ROOT);
                i++;
                if (fit[0] && e.contains("temperature")) { fit[0] = false; continue; }
                if (fit[1] && !t.claude && e.contains("max_completion_tokens")) { fit[1] = false; continue; }
                if (!fit[1] && e.contains("max_completion_tokens")) { fit[1] = true; continue; }
                if (json && fit[3] && (e.contains("response_format") || e.contains("response format") || e.contains("json_object") || e.contains("json mode"))) { fit[3] = false; continue; }
                if (fit[2]) { fit[2] = false; continue; }
            }
            throw refused(r.code, r.text);
        }
    }

    static String ask(To t, String system, List<String[]> past, String user, double temperature, int maxTokens) throws IOException {
        return ask(t, system, past, user, temperature, maxTokens, false, 25000);
    }
    /** One answer. {@code json}: ask for a JSON object where the service can do that; {@code readMs}: how long to wait for it. */
    static String ask(To t, String system, List<String[]> past, String user, double temperature, int maxTokens, boolean json, int readMs) throws IOException {
        String m = missing(t);
        if (m != null) throw new Refused(m, true);
        return call(t, (cap, fit) -> {
            StringBuilder b = new StringBuilder("{\"model\":").append(Http.q(t.model));
            if (t.claude) b.append(",\"system\":").append(Http.q(system));
            b.append(",\"messages\":[");
            if (!t.claude) b.append("{\"role\":\"system\",\"content\":").append(Http.q(system)).append("},");
            for (String[] p : past) b.append("{\"role\":\"user\",\"content\":").append(Http.q(p[0])).append("},{\"role\":\"assistant\",\"content\":").append(Http.q(p[1])).append("},");
            b.append("{\"role\":\"user\",\"content\":").append(Http.q(user)).append("}]");
            b.append(fit[1] ? ",\"max_tokens\":" : ",\"max_completion_tokens\":").append(cap);      // some think first, and that counts too; how long the answer gets is said in the instructions
            if (fit[0]) b.append(",\"temperature\":").append(temperature);
            if (json && fit[3]) b.append(",\"response_format\":{\"type\":\"json_object\"}");
            if (fit[2]) b.append(",").append(t.extra);
            return b.append("}").toString();
        }, maxTokens, json, readMs);
    }

    /** One answer about a picture (Base64 JPEG); null on any problem. */
    static String vision(String system, String prompt, String imageB64, int maxTokens) {
        if (!available()) return null;
        try {
            String s = visionAsk(eye(), system, prompt, imageB64, maxTokens);
            trouble = null;
            return s.isEmpty() ? null : s;
        } catch (Refused e) { failed(e.getMessage(), e.stays ? 10 * 60000L : 60000L); }
        catch (Throwable t) { failed("連不上，檢查一下網路", 30000L); }
        return null;
    }
    private static String visionAsk(To t, String system, String prompt, String imageB64, int maxTokens) throws IOException {
        String m = missing(t);
        if (m != null) throw new Refused(m, true);
        return call(t, (cap, fit) -> {
            StringBuilder b = new StringBuilder("{\"model\":").append(Http.q(t.model));
            if (t.claude) {
                b.append(",\"system\":").append(Http.q(system)).append(",\"messages\":[{\"role\":\"user\",\"content\":[{\"type\":\"image\",\"source\":{\"type\":\"base64\",\"media_type\":\"image/jpeg\",\"data\":\"").append(imageB64).append("\"}},{\"type\":\"text\",\"text\":").append(Http.q(prompt)).append("}]}]");
            } else {
                b.append(",\"messages\":[{\"role\":\"system\",\"content\":").append(Http.q(system))
                 .append("},{\"role\":\"user\",\"content\":[{\"type\":\"text\",\"text\":").append(Http.q(prompt))
                 .append("},{\"type\":\"image_url\",\"image_url\":{\"url\":\"data:image/jpeg;base64,").append(imageB64).append("\"}}]}]");
            }
            b.append(fit[1] ? ",\"max_tokens\":" : ",\"max_completion_tokens\":").append(cap);
            if (fit[0]) b.append(",\"temperature\":0.7");
            if (fit[2]) b.append(",").append(t.extra);
            return b.append("}").toString();
        }, maxTokens, false, 60000);
    }
    /** The picture model of the API (ApiVisionModel) at the same service. */
    private static To eye() {
        String s = NeuroCfg.get("ApiService"), o = NeuroCfg.get("ApiUrl");
        return new To(s, o, NeuroCfg.get("ApiVisionModel"), key(address(s, o)));
    }

    private static String answer(To t, String json) throws IOException {
        Map<String, Object> m = Json.map(Json.read(json));
        StringBuilder b = new StringBuilder();
        if (t.claude) { for (Object o : Json.list(m.get("content"))) { Map<String, Object> c = Json.map(o); if ("text".equals(c.get("type"))) b.append(c.get("text")); } }
        else {
            List<Object> l = Json.list(m.get("choices"));
            Object c = l.isEmpty() ? null : Json.map(Json.map(l.get(0)).get("message")).get("content");
            if (c instanceof String) b.append(c);
        }
        String s = Ollama.unthought(b.toString());
        if (s == null) return "";
        s = s.trim();
        boolean cut = t.claude ? "max_tokens".equals(m.get("stop_reason"))
            : !Json.list(m.get("choices")).isEmpty() && "length".equals(Json.map(Json.list(m.get("choices")).get(0)).get("finish_reason"));
        if (cut) truncatedOnce();
        return cut ? Ollama.shorten(s, s.length()) : s;      // cut in the middle of a sentence: say only the whole sentences, as the small model does
    }

    /** The models of this service that can chat (10 minute cache, concurrent calls share one fetch, last good list kept on failure). */
    private static final Map<String, Object[]> MODEL_CACHE = new java.util.concurrent.ConcurrentHashMap<String, Object[]>();
    private static final Map<String, Object> MODEL_LOCKS = new java.util.concurrent.ConcurrentHashMap<String, Object>();

    static List<String> models(To t) throws IOException { return models(t, false); }

    @SuppressWarnings("unchecked")
    static List<String> models(To t, boolean refresh) throws IOException {
        String ck = t.url + "|" + (t.key == null ? "" : Integer.toHexString(t.key.hashCode()));
        Object lock = MODEL_LOCKS.get(ck);
        if (lock == null) { Object fresh = new Object(); Object had = ((java.util.concurrent.ConcurrentHashMap<String, Object>) MODEL_LOCKS).putIfAbsent(ck, fresh); lock = had == null ? fresh : had; }
        synchronized (lock) {
            Object[] hit = MODEL_CACHE.get(ck);
            if (!refresh && hit != null && System.currentTimeMillis() - (Long) hit[0] < 600000L) return new ArrayList<String>((List<String>) hit[1]);
            try {
                To any = new To("other", t.url, "x", t.key);
                String no = missing(any);
                if (no != null) throw new Refused(no, true);
                Resp r = send(any, "/models" + (any.claude ? "?limit=100" : host(t.url).endsWith("siliconflow.cn") ? "?sub_type=chat" : ""), null, 15000);
                if (r.code != 200) throw refused(r.code, r.text);
                TreeSet<String> s = new TreeSet<String>();
                for (Object o : Json.list(Json.map(Json.read(r.text)).get("data"))) {
                    Object id = Json.map(o).get("id");
                    if (id instanceof String && !((String) id).toLowerCase(Locale.ROOT).matches(".*(embed|whisper|tts|audio|realtime|transcri|image|dall-e|moderation|rerank|sora|video|imagen|veo|speech|ocr|guard|aqa).*")) s.add(((String) id).replaceFirst("^models/", ""));
                }
                List<String> out = new ArrayList<String>(s);
                MODEL_CACHE.put(ck, new Object[]{System.currentTimeMillis(), out});
                return out;
            } catch (IOException e) {
                if (hit != null) return new ArrayList<String>((List<String>) hit[1]);   // keep the last good list
                throw e;
            }
        }
    }

    /** The same as Ollama.chat: null on any problem. */
    static String chat(String system, List<String[]> past, String user, double temperature, int maxTokens) {
        return chat(system, past, user, temperature, maxTokens, false, 25000);
    }
    /** {@code json}: also for JSON output (Intent). {@code readMs}: how long to wait (translating a song takes longer). */
    static String chat(String system, List<String[]> past, String user, double temperature, int maxTokens, boolean json, int readMs) {
        if (!titles()) {
            if (hidden(user) || hidden(system)) return null;
            List<String[]> ok = new ArrayList<String[]>();
            for (String[] p : past) if (!hidden(p[0]) && !hidden(p[1])) ok.add(p);
            past = ok;
        }
        past = context(past);                                         // request context layer: newest pairs within the budget
        if (!available()) return null;
        try {
            String s = ask(to(), system, past, user, temperature, maxTokens, json, readMs);
            trouble = null;
            return s.isEmpty() ? null : s;
        } catch (Refused e) { failed(e.getMessage(), e.stays ? 10 * 60000L : 60000L); }
        catch (Throwable t) { failed("連不上，檢查一下網路", 30000L); }
        return null;
    }
    private static void failed(String why, long pause) { trouble = why + "，先用台詞庫"; until = System.currentTimeMillis() + pause; log.info("online model: " + why); }

    // ------------------------------------------------------------ what must not be sent

    private static final List<String> kept = new ArrayList<String>();
    /** They have said something with the name of a window in it: not to be repeated to the model as "what was said before". */
    static void hide(String s) {
        if (s == null || s.trim().length() < 2) return;
        synchronized (kept) { kept.remove(s.trim()); kept.add(s.trim()); if (kept.size() > 60) kept.remove(0); }
    }
    private static boolean hidden(String s) { synchronized (kept) { for (String k : kept) if (s.contains(k)) return true; } return false; }
}
