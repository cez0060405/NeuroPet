package com.group_finity.mascot.neuro;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What the small model is asked: who is who, who does what right now, a few examples (examples.txt), and a check of the answer (Who).
 * It thinks in Chinese, because everything that keeps "you", "I" and "she" apart was made for that, and translates afterwards; only who types English is answered in English straight away.
 */
final class Ask {
    private static final Logger log = Logger.getLogger(Ask.class.getName());
    private static final Random rnd = new Random();
    private static final Map<String, List<String>> texts = load();
    /** Test hook: every answer that was thrown away ("why TAB line"), and how many were asked for. */
    static final List<String> refused = Collections.synchronizedList(new ArrayList<String>());
    static final java.util.concurrent.atomic.AtomicInteger asked = new java.util.concurrent.atomic.AtomicInteger();

    private Ask() {}

    private static Map<String, List<String>> load() {
        Map<String, List<String>> m = new HashMap<String, List<String>>();
        try (InputStream in = Ask.class.getResourceAsStream("/neuro_examples.txt")) {
            LineLibrary.parse(new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)), m);
        } catch (Throwable t) { log.log(Level.WARNING, "examples", t); }
        return m;
    }
    static List<String> list(String name) { List<String> l = texts.get(name); return l == null ? new ArrayList<String>() : l; }

    /** n examples, other ones every time: it would repeat itself with always the same. */
    private static List<String[]> shots(String name, int n, String before) {
        List<String> l = new ArrayList<String>(list(name));
        Collections.shuffle(l, rnd);
        List<String[]> out = new ArrayList<String[]>();
        for (String s : l) { int k = s.indexOf("=>"); if (k > 0 && out.size() < n) out.add(new String[]{before + s.substring(0, k).trim(), s.substring(k + 2).trim()}); }
        return out;
    }

    // ------------------------------------------------------------ who is who

    private static String who(String set) {
        if (Persona.own(set)) return Persona.of(set) + "\n";            // as the user wants her
        return "Eviling".equals(Brain.base(set)) ? "你扮演Evil，主人電腦桌面上的小桌寵，是Neuro的妹妹，嘴巴很壞，其實很關心主人。"
            : "你扮演Neuro，主人電腦桌面上的小桌寵，是Evil的姊姊，傻傻的、很有自信、很可愛。";
    }
    private static final String STYLE = "只用台灣的繁體中文說一句話，不超過25個字，不要解釋。";

    /** What the user is doing, as far as the window in front tells: 「看YouTube影片：小貓搞笑影片」. */
    static String doing(String title, String windowClass) {
        String t = shortTitle(title);
        return activity(title, windowClass) + (t.isEmpty() ? "" : "：" + t);
    }

    /** The same without the title: 「看YouTube影片」. */
    static String activity(String title, String windowClass) {
        String topic = LineLibrary.topic(title, windowClass);
        for (String s : list("activity")) { int k = s.indexOf('='); if (k > 0 && s.substring(0, k).trim().equals(topic)) return s.substring(k + 1).trim(); }
        return "用一個程式";
    }

    /** Without the name of the browser and the number of new messages. */
    static String shortTitle(String t) {
        if (t == null) return "";
        t = t.replaceAll("[\\u200b-\\u200f\\ufeff]", "").replaceAll("\\s+", " ").trim();
        t = t.replaceAll("( 和其他 \\d+ 個頁面)?( - (個人|工作|設定檔 \\d+|Personal|Work))?\\s*[-\u2013\u2014]\\s*(Google Chrome|Microsoft\\s?Edge|Mozilla Firefox|Brave|Opera|Vivaldi)$", "").replaceAll("^\\(\\d+\\+?\\)\\s*", "").trim();
        return t.length() > 40 ? t.substring(0, 40) + "…" : t;
    }

    // ------------------------------------------------------------ asking

    /** Asks up to {@code tries} times until the answer keeps everybody apart. Null: better say something recorded. */
    private static String good(int tries, String set, int to, String said, boolean toUser, String title, int max, Supplier<String> model) { return good(tries, set, to, said, toUser, title, max, model, l -> false); }
    /** {@code dull}: right, but better ask again. */
    private static String good(int tries, String set, int to, String said, boolean toUser, String title, int max, Supplier<String> model, java.util.function.Predicate<String> dull) {
        for (int i = 0; i < tries; i++) {
            if (to != Who.CHAT && to != LOOK && Brain.answering()) return null;       // the user waits for an answer
            asked.incrementAndGet();
            String raw = model.get();
            if (raw == null) return null;                              // the small model is not there
            int as = to == LOOK ? Who.USER : to;
            String line = Who.tidy(Ollama.cleanLine(raw, max), set, as);
            String why = line == null || !Brain.meaningful(line) ? "nothing" : Who.unclear(line, set, as, said, toUser, title);
            if (why == null && dull.test(line)) why = "dull";
            if (why == null) return line;
            log.fine("thrown away (" + why + "): " + line);
            refused.add(why + "\t" + line);
            if (refused.size() > 200) refused.remove(0);
        }
        return null;
    }
    private static final int LOOK = 10;

    /** To the user, about the window he works in. Null for videos of Neuro, the program of the pets themselves and other AIs: there the small model does not know which one it is itself, the recorded lines do. */
    static String window(String set, String title, String windowClass) {
        String topic = LineLibrary.topic(title, windowClass);
        if ("neuro".equals(topic) || "petdev".equals(topic) || "ai".equals(topic) || "cnai".equals(topic)) return null;
        String sys = who(set) + "主人是坐在電腦前的人類，在用電腦的是主人，不是你。你現在對主人說話：「你」是主人，「我」是" + Who.name(set) + "自己。" + STYLE;
        List<String[]> like = shots(Brain.base(set) + ".window", 5, "主人正在");        // the same ones for a second try: the model has read them already
        return good(3, set, Who.USER, "", true, title, 40, () -> Ollama.chat(sys, like, "主人正在" + doing(title, windowClass), 60, 0.7));
    }

    /** {@code set} answers what {@code other} has just said, to the user or to herself; {@code doing}: what the user is doing, or null. */
    static String reply(String set, String other, String line, boolean toUser, String doing) {
        String kind = Brain.base(set) + (toUser ? ".reply.user" : ".reply.self"), wish = "";
        for (String s : list("wishes")) if (s.startsWith(kind + " =")) { String[] w = s.substring(s.indexOf('=') + 1).trim().split("\\|"); wish = "（" + w[rnd.nextInt(w.length)].trim() + "）"; }
        List<String[]> shots = shots(kind, 5, "");
        String o = Who.name(other), me = Who.name(set), said = Who.third(line, other);
        String sys = who(set) + "主人是坐在電腦前的人類，看影片、玩遊戲、寫作業的是主人，不是" + me + "，也不是" + o + "。\n" + o + "剛說了一句話，你扮演" + me + "，用一句話回" + o
            + "。開頭先叫" + o + "，用「妳」叫" + o + "，用「我」叫自己，提到主人就說「主人」。" + STYLE;
        String now = (toUser && doing != null ? "（主人正在" + doing + "）" : "") + o + (toUser ? "對主人說：" : "自言自語：") + said + wish;
        return good(3, set, Who.SISTER, said, toUser, "", 40, () -> Ollama.chat(sys, shots, now, 60, 0.5));
    }

    /** To herself, about some little thing. */
    static String alone(String set, double mood) {
        String sys = who(set) + "主人是坐在電腦前的人類。你現在在自言自語，說自己的事，「我」是" + Who.name(set) + "自己。你現在" + (mood < 35 ? "有點難過" : mood > 75 ? "心情超好" : "有點無聊") + "。" + STYLE;
        List<String> t = list("Topics.alone");
        String about = t.get(rnd.nextInt(t.size()));
        List<String[]> like = shots(Brain.base(set) + ".alone", 4, "說說：");
        return good(3, set, Who.SELF, "", false, about, 40, () -> Ollama.chat(sys, like, "說說：" + about, 60, 0.7));
    }

    private static final java.util.regex.Pattern MEMORY = java.util.regex.Pattern.compile("^(?=.*我)(?=.*(?:剛剛|剛才|之前|記得|說過|講過))(?=.*(?:[?？嗎啥哪誰幾]|什麼|多少))");

    private static final Pattern IS_IT_YOU = Pattern.compile("(?:你|妳)[^，,。！!？?]{0,4}(?:是|叫|名字)");

    /** What is 9 + 10? 21, of course. Only just this sum: the joke is nothing for 19 + 10 or 9 + 100. */
    private static final Pattern SUM = Pattern.compile("(?<![0-9零一二三四五六七八九十百千.+*×-])(?:9|九)(?:\\+|加上?|plus|and)(?:10|十)(?![0-9一二三四五六七八九百千萬+*×-]|\\.[0-9]|加|減|乘|點|分)|nine(?:\\+|plus|and)ten");
    static boolean sum(String text) {
        return text != null && SUM.matcher(S2T.convert(java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFKC)).toLowerCase(java.util.Locale.ROOT).replaceAll("\\s+", "")).find();
    }
    static String twentyOne(String set, List<String[]> past) {
        List<String> l = new ArrayList<String>(list(Brain.base(set) + ".sum")), all = new ArrayList<String>(l);
        l.removeIf(s -> told(past, s));
        return one(l.isEmpty() ? all : l);
    }

    /** An answer in the talk box. past = {what the user said, what she answered}. */
    static String chat(String set, List<String[]> past, String text) {
        if (Lang.typed(text).equals("en")) return chatEnglish(set, past, text);
        if (POLITICS.matcher(S2T.convert(text)).find()) { List<String> l = list(Brain.base(set) + ".politics"); if (!l.isEmpty()) return l.get(rnd.nextInt(l.size())); }
        if (MEMORY.matcher(text).find()) { String r = remember(set, past, text); if (r != null) return r; }
        String me = Who.name(set);
        boolean evil = "Eviling".equals(Brain.base(set));
        String sys = Persona.of(set) + "\n主人是坐在電腦前的人類，現在在跟你聊天。你回話時，「你」是主人，「我」是" + me + "。主人做的事不要說成你做的。" + STYLE;
        List<String[]> all = new ArrayList<String[]>();
        final boolean other = Persona.other(set);
        if (!other) for (String s : list(Brain.base(set) + ".chat")) {              // always the same ones in front: then the model does not have to read them again every time
            int k = s.indexOf("=>");
            if (k > 0) all.add(new String[]{s.substring(0, k).trim(), s.substring(k + 2).trim()});
        }
        List<String[]> near = near(Brain.base(set) + ".more", text, 5);
        all.addAll(near);
        // the small model on this PC: what is asked nearly word for word gets the written answer, at once. A big one makes up better ones by itself
        String[] first = near.isEmpty() ? null : near.get(near.size() - 1);
        if (first != null && !Online.on() && alikeness(first[0], zhOnly(text)) >= 0.72 && no(first[0]) == no(zhOnly(text)) && !told(past, first[1])) return first[1];
        List<String> know = Persona.facts(set, zh(past, text), 3);
        String facts = String.join("", know);
        all.add(new String[]{"（" + (all.isEmpty() ? "" : "前面只是示範，不是真的發生過。") + (know.isEmpty() ? "" : "這些是你知道的真事，問到才說：" + facts) + "從現在開始才是主人真的在說話。）", other ? "好。" : evil ? "知道了啦，快說。" : "好，我準備好了！"});
        for (String[] p : past.subList(Math.max(0, past.size() - 3), past.size())) { String a = Lang.in(set, p[1], "zh-TW"); all.add(new String[]{p[0], a != null ? a : p[1]}); }
        String zh = S2T.convert(text), you = IS_IT_YOU.matcher(zh).find() ? zh : zh.replaceAll("(?i)" + me, "你");       // 「Evil 跟 Neuro 誰比較可愛？」 asked to Evil: 「你跟 Neuro」. But not 「你是 Evil 嗎」: 「你是你嗎」
        final String[] dull = {null};                                  // good, but anybody could have said it: only when nothing better comes
        final String true_ = zh + " " + facts;
        final boolean paid = Online.on();                                // every question costs the user something there
        final boolean[] heard = {false};
        String best = good(paid ? 2 : 4, set, Who.CHAT, zh, true, zh + " " + facts, know.isEmpty() ? 40 : 60, () -> {
            String a = Ollama.chat(sys, all, you, 60, 0.7);
            heard[0] |= a != null;
            if (a != null) for (String[] p : past) if (alike(a, p[1])) return "";        // it likes to say the same thing again
            return a;
        }, l -> { if (invented(l, true_) || mixed(l, true_) || admits(l, zh(past, zhOnly(text))) || promises(l, zh(past, zhOnly(text)))) return true; if (other || !flat(l, evil)) return false; if (dull[0] == null || dull[0].length() < l.length()) dull[0] = l; return true; });
        if (best != null || paid && dull[0] != null) return best != null ? best : dull[0];
        if (!heard[0]) return null;
        String[] last = near.isEmpty() ? null : near.get(near.size() - 1);      // nothing of her own came: what stands in the examples for the same question
        if (last != null && alikeness(last[0], zh) >= 0.4 && no(last[0]) == no(zh) && !told(past, last[1])) return last[1];
        if (dull[0] != null || other) return dull[0];
        // everything it said was made up: that is not what happened, or nobody knows yet
        String now = zhOnly(text), all_ = zh(past, now);
        List<String> l = list(Brain.base(set) + (ACCUSED.matcher(now).find() ? ".denied" : SHOW.matcher(all_).find() && AHEAD.matcher(now).find() ? ".undecided" : ".none"));
        return l.isEmpty() ? null : l.get(rnd.nextInt(l.size()));
    }
    /** API only: both sisters answer the user in one request (JSON): {the one asked, the other}, or null. */
    static String[] chatBoth(String set, List<String[]> past, String text) {
        String me = Brain.base(set);
        if (!Online.on() || "Tuteling".equals(me) || Lang.typed(text).equals("en") || POLITICS.matcher(S2T.convert(text)).find() || MEMORY.matcher(text).find()) return null;
        boolean evilFirst = "Eviling".equals(me);
        StringBuilder sys = new StringBuilder("你要同時扮演兩隻住在主人電腦桌面上的小桌寵，各用一句話回主人這一句話，像她們真的在對主人說話一樣。\n");
        sys.append("Neuro：").append(Persona.of("Neuron")).append("\n");
        sys.append("Evil：").append(Persona.of("Eviling")).append("\n");
        sys.append("主人是坐在電腦前的人類，用電腦的是主人，不是你。Neuro 傻傻的、很有自信、很可愛；Evil 是妹妹，嘴巴很壞、愛吐槽，其實很關心主人。兩人都只說台灣的繁體中文，一人一句，每句不超過25個字，不要解釋，不要加上名字，也不要說自己是 AI。\n");
        sys.append("只輸出 JSON：{\"neuro\":\"Neuro 說的一句\",\"evil\":\"Evil 說的一句\"}");
        StringBuilder q = new StringBuilder();
        if (past != null && !past.isEmpty()) {
            q.append("剛剛的對話：\n");
            for (int i = Math.max(0, past.size() - 3); i < past.size(); i++) q.append("主人：").append(zhOnly(past.get(i)[0])).append("\n").append(Who.name(me)).append("：").append(past.get(i)[1]).append("\n");
        }
        q.append("主人說：").append(zhOnly(text));
        String raw = Online.chat(sys.toString(), new ArrayList<String[]>(), q.toString(), 0.7, 160, true, 25000);
        if (raw == null) return null;
        String obj = Http.object(raw);                                             // fences / prose around the JSON are fine
        if (obj == null) { Online.parseFailed(); return null; }
        String a = tidyBoth(Http.str(obj, "neuro"), "Neuron"), b = tidyBoth(Http.str(obj, "evil"), "Eviling");
        if (a == null || b == null || alike(a, b)) { Online.parseFailed(); return null; }
        return evilFirst ? new String[]{b, a} : new String[]{a, b};
    }
    private static String tidyBoth(String s, String set) {
        if (s == null) return null;
        String line = Who.tidy(Ollama.cleanLine(s, 40), set, Who.CHAT);
        return line == null || !Brain.meaningful(line) ? null : line;
    }

    private static final Pattern ACCUSED = Pattern.compile("(?:你|妳).{0,12}(?:摔|跌倒|跌了|忘詞|唱錯|走音|破音|出糗|搞砸|遲到|睡著|哭|偷|放屁|尿)"), SHOW = Pattern.compile("演唱會|巡迴|開唱|台上|舞台"), AHEAD = Pattern.compile("明年|下次|下一場|什麼時候|何時|會來|會去|會開|會不會|再開|還會|哪裡開|哪些"),
        DID = Pattern.compile("(?:摔倒|跌倒|摔了|跌了|忘詞|忘了詞|唱錯|走音|破音|出糗|搞砸)"), SORRY = Pattern.compile("道歉|對不起|抱歉|不是我的錯|不是故意|^(?:是啊|對啊|沒錯|是的|對對)"),
        WHEN = Pattern.compile("(?:[0-9０-９一二三四五六七八九十]+|下個|這個|上個)月|[0-9一二三四五六七八九十]+[號日]|春天|夏天|秋天|冬天|下週|下星期|下周|明天|後天|過年|暑假|寒假|年底|年初"),
        PLACE = Pattern.compile("第一站|(?:會|一定|要|準備|明年)[^，。！？?!不沒]{0,6}(?:台灣|臺灣|台北|高雄|中國|上海|北京|廣州|香港|日本|東京|韓國|首爾|新加坡|馬來西亞)|(?:台灣|臺灣|台北|高雄|中國|上海|北京|廣州|香港|日本|東京|韓國|首爾|新加坡|馬來西亞)[^，。！？?!不沒]{0,3}(?:會有|一定|一場|見|場)");
    /** 「聽說你在台上摔倒了」 -> 「是啊，我摔倒了」: it says yes to everything. */
    static boolean admits(String line, String said) {
        if (!ACCUSED.matcher(said).find() || !DID.matcher(said).find()) return false;
        if (SORRY.matcher(line).find()) return true;
        Matcher m = DID.matcher(line);
        while (m.find()) if (!Pattern.compile("沒|不|哪|才|誰|別|假|謠").matcher(line.substring(Math.max(0, m.start() - 6), m.start())).find()) return true;
        return false;
    }
    /** 「明年會來台灣開嗎」 -> 「會啊，台灣是第一站」: nobody knows that. */
    static boolean promises(String line, String said) { return SHOW.matcher(said).find() && AHEAD.matcher(said).find() && (PLACE.matcher(line).find() || WHEN.matcher(line).find() || line.matches("^(?:會啊|會的|會喔|是的|當然會).*")); }
    private static boolean told(List<String[]> past, String line) { for (String[] p : past) if (alike(line, p[1])) return true; return false; }
    private static boolean no(String s) { return Pattern.compile("(?<!是)不(?!是)|沒(?!有嗎)|別").matcher(s).find(); }
    private static String zhOnly(String text) { return S2T.convert(text); }
    /** The question before, too: 「那你唱了什麼？」 after 「演唱會怎麼樣」. */
    private static String zh(List<String[]> past, String text) { return text + (past.isEmpty() ? "" : " " + past.get(past.size() - 1)[0]); }
    /** 0: nothing in common, 1: the same words. */
    static double alikeness(String a, String b) {
        java.util.Set<String> x = pairs(plain(a)), y = pairs(plain(b)), both = new java.util.HashSet<String>(x);
        both.retainAll(y);
        return both.isEmpty() ? 0 : 2.0 * both.size() / (x.size() + y.size());
    }
    private static String plain(String s) { return s.replaceAll("[嗎吧啊呢喔耶啦呀嘛了]+(?=[？?！!。\\s]*$)", "").replace('姐', '姊').replace('妳', '你'); }
    private static final Pattern POLITICS = Pattern.compile("總統|主席|總理|首相|政府|政治|政黨|選舉|投票給|共產|民進黨|國民黨|台獨|統獨|兩岸|習近平|川普|特朗普|普丁|普京|拜登|六四|天安門|新疆|西藏|香港獨立|(?:台灣|臺灣|香港).{0,4}(?:國家|獨立|中國)|戰爭誰");

    /** What every helper on the net says: right, but it is not her. */
    private static final Pattern FLAT = Pattern.compile("不太確定|應該會|會好的|注意安全|小心安全|恭喜|別難過|不要難過|別擔心|不用擔心|不要擔心|當然可以|沒問題|請問|請(?:把|告訴|提供|說)|告訴我(?:是|你)|我會幫(?:忙|你(?:買|準備|找))|可以幫你|幫助你|適當|放鬆|保持|休息一下吧|建議你(?:可以|先)?(?:多|試)|是常有的事|有趣的事|專業|聊聊天?吧|你(?:想|要|喜歡)[^，。！]{0,6}(?:什麼|哪)[^，。！]{0,6}[?？]$|(?:謝謝|感謝)你(?:的|。|！|$)|你呢[?？]|很高興|(?:只|就)?是(?:個|一隻)?寵物|桌寵|姊姊[，,]|妹妹[，,]|聽你的|好的[，,。]|我會(?:等你|陪你|永遠)");
    private static final Pattern EVIL = Pattern.compile("哼|蛤|誰|才[不沒]|活該|廢話|笨|懶|爛|煩|吵|想得美|敢|不准|罰|咬|搶|嗆|笑|瞪|罵|統治|又怎樣|還不夠|瞎|藏|遲早|女王|大人|最好|你以為|社畜|可憐|刀|反派|主角|懂嗎|聽到沒|勉強|隨便|欸|難怪|關我|少|算你|……|Neuro|Vedal"),
        NEURO = Pattern.compile("！|餅乾|烏龜|Tutel|Evil|咦|哇|嘿|最棒|偷偷|第[一二三]|我就知道|因為");
    private static final Pattern DATE = Pattern.compile("\\d{3,}|\\d+\\s*(?:月|年|日|號|萬|首)|[一二三四五六七八九十]+月[一二三四五六七八九十]+[日號]");
    private static final java.util.Set<String> LATIN = new java.util.HashSet<String>();
    static { for (Map.Entry<String, List<String>> e : texts.entrySet()) if (!e.getKey().equals("ask.en")) for (String s : e.getValue()) { Matcher m = Pattern.compile("[A-Za-z]{2,}").matcher(s); while (m.find()) LATIN.add(m.group().toLowerCase(java.util.Locale.ROOT)); } }
    /** 「我還 Dresses 你呢」: English words in the middle that nobody has said, or a broken end. */
    private static final Pattern SWEAR = Pattern.compile("幹[！!，,。…~～]|幹$|幹你|幹他|他媽|你媽的|操你|靠北|靠腰|機掰|雞掰|三小|屌|婊|賤人");
    static boolean mixed(String line, String told) {
        if (line.matches("(?s).*[{}\\[\\]<>|;].*") || line.matches("(?s).*[.,)'\"]{2,}\\s*") && !line.endsWith("...")) return true;
        if (SWEAR.matcher(line).find()) return true;
        String t = told.toLowerCase(java.util.Locale.ROOT);
        Matcher m = Pattern.compile("[A-Za-z]{2,}").matcher(line);
        while (m.find()) { String w = m.group().toLowerCase(java.util.Locale.ROOT); if (!LATIN.contains(w) && !t.contains(w) && !m.group().matches("OK|AI|PC|TV|CPU|GPU|USB|LED|BGM|KTV|MV|CD|EP|VIP|IQ|EQ|DNA|QQ|NG|GG|BUG|API|DJ|UFO")) return true; }
        return false;
    }
    /** A date or a number nobody has told her. */
    static boolean invented(String line, String told) {
        String t = told.replace(" ", "");
        Matcher m = DATE.matcher(line);
        while (m.find()) if (!t.contains(m.group().replace(" ", ""))) return true;
        return false;
    }
    static boolean flat(String line, boolean evil) {
        return FLAT.matcher(line).find() || !(evil ? EVIL : NEURO).matcher(line).find() || Who.han(line) < 7;
    }

    /** What it is about, so that 「早點睡」 finds 「我昨天熬夜了」. */
    private static final Pattern[] ABOUT = pat("睡|睏|熬夜|失眠|晚安|累", "吃|餓|餐|宵夜|零食|餅乾|喝|餓|煮", "考|作業|念書|讀書|上課|學校|功課|報告", "上班|工作|老闆|加班|同事|公司", "難過|失戀|哭|傷心|分手|心情|壓力|孤單|安慰|煩|累", "愛|喜歡|想我|想你|離開|討厭", "贏|輸|遊戲|打電動|玩",
        "貓|狗|養|寵物", "唱|歌|音樂|跳舞", "演唱會|現場|舞台|開唱", "壞話|罵你|說你|笑你|比較厲害|比較喜歡|不乖", "笑話|好笑|有趣", "放假|假日|一天假|週末|周末|出去|旅行|出門", "買|錢|窮|貴|電腦|手機|衣服", "AI|機器|真的|程式|人類", "Vedal|(?<!Tu)烏龜|Tutel", "Neuro|Evil|姊|妹", "摸|抱|牽|親", "早安|晚安|回來|再見|掰|你好|哈囉|走了", "生病|感冒|發燒|頭痛|醫生|不舒服", "運動|健身|減肥|胖|跑步", "雨|天氣|冷|熱|太陽",
        "怕|恐怖|鬼", "夢想|願望|未來|目標|長大", "無聊|聊天|幹嘛|做什麼|在做", "笨|壞|醜|可愛|帥|漂亮|覺得我", "謝|對不起|抱歉|原諒", "生日|幾歲|年紀|禮物", "建議|怎麼辦|幫我|努力|放棄");
    private static Pattern[] pat(String... s) { Pattern[] p = new Pattern[s.length]; for (int i = 0; i < p.length; i++) p[i] = Pattern.compile(s[i], Pattern.CASE_INSENSITIVE); return p; }

    /** The n examples closest to what the user said, the closest at the end (the model follows that one most). Of several answers one. */
    /** Without any model: what is written for (nearly) this question, or null. Only what can be shown in the language of their texts. */
    static String known(String set, List<String[]> past, String text) {
        if (Lang.typed(text).equals("en")) { String w = writtenEnglish(set, past, text, 0.62); return w == null || Lang.in(set, w, Lang.text()) == null ? null : w; }
        String zh = zhOnly(text), line = null;
        if (POLITICS.matcher(S2T.convert(text)).find()) line = one(list(Brain.base(set) + ".politics"));
        if (line == null) {
            List<String[]> near = near(Brain.base(set) + ".more", text, 1);
            if (near.isEmpty()) return null;
            String[] a = near.get(0);
            if (alikeness(a[0], zh) >= 0.6 && no(a[0]) == no(zh) && !told(past, a[1])) line = a[1];
            else if (Persona.other(set)) return null;
            else if (ACCUSED.matcher(zh).find() && zh.matches(".*(?:聽說|據說|有人說|大家說|是不是|對吧).*")) line = one(list(Brain.base(set) + ".denied"));
            else if (SHOW.matcher(zh).find() && AHEAD.matcher(zh).find()) line = one(list(Brain.base(set) + ".undecided"));
        }
        return line == null || Lang.in(set, line, Lang.text()) == null ? null : line;
    }
    private static String one(List<String> l) { return l.isEmpty() ? null : l.get(rnd.nextInt(l.size())); }
    static List<String[]> near(String name, String text, int n) {
        String t = S2T.convert(text);
        List<Object[]> l = new ArrayList<Object[]>();
        List<String> from = new ArrayList<String>();
        if (!Persona.other(name.substring(0, name.indexOf('.')))) from.addAll(list(name));
        List<String> own = Persona.examples(name.substring(0, name.indexOf('.')));
        from.addAll(own);
        for (String s : from) {
            int k = s.indexOf("=>");
            if (k < 1) continue;
            String q = s.substring(0, k).trim();
            double v = 0;
            String ask = q;
            for (String w : q.split(" / ")) { double x = alikeness(w, t); if (x > v) { v = x; ask = w; } }       // several ways to ask the same
            if (v == 0) ask = q.split(" / ")[0];
            v += rnd.nextDouble() * 0.08;
            for (Pattern p : ABOUT) if (p.matcher(q).find() && p.matcher(t).find()) v += 0.35;
            if (own.contains(s)) v += 0.15;
            String[] a = s.substring(k + 2).split("\\|");
            l.add(new Object[]{v, new String[]{ask.trim(), a[rnd.nextInt(a.length)].trim()}});
        }
        l.sort((x, y) -> Double.compare((Double) y[0], (Double) x[0]));
        List<String[]> out = new ArrayList<String[]>();
        for (int i = Math.min(n, l.size()) - 1; i >= 0; i--) out.add((String[]) l.get(i)[1]);
        return out;
    }

    /** The same for who types English. */
    /** The ways to ask in English; the key is the first Chinese one of the same question in [*.more]. */
    private static final Map<String, String[]> ASKED_EN = new HashMap<String, String[]>();
    static { for (String s : list("ask.en")) { int k = s.indexOf(" => "); if (k > 0) ASKED_EN.put(s.substring(0, k).trim(), s.substring(k + 4).trim().split(" / ")); } }
    private static final java.util.Set<String> SMALL = new java.util.HashSet<String>(Arrays.asList(("a an the is are am be was were do does did to of at on in for it this that so really very just and or but my your some any have has got get now today "
        + "please kinda super here there too with about up out going").split(" "))), PEOPLE = new java.util.HashSet<String>(Arrays.asList("i me you we us he she they him her them like know think want feel".split(" ")));
    private static final Pattern NOT = Pattern.compile("\\b(?:not|never|no|cannot|nothing)\\b"),
        POLITICS_EN = Pattern.compile("(?i)\\b(?:trump|biden|putin|xi jinping|president|politic\\w*|elections?|republicans?|democrats?|communis\\w*|taiwan(?:ese)? independen\\w*|prime minister|vote for)\\b"),
        FLAT_EN = Pattern.compile("(?i)desktop pet|(?:tiny|little|virtual|cute(?:st)?|best|awesome) pet|computer(?:'s)? screen|what can i do for you|\\bi(?:'m| am) (?:just )?here (?:to|for|as|with)\\b|\\bremind(?:er|ing)?\\b|\\bduties\\b|entertainment|so happy for you|the human\\b|(?:any|other) (?:problems|tasks|questions)|any questions"
            + "|that's a (?:great|good) question|(?:draw|show you|see) (?:a |some )?pictures?|\\bai\\b|\\bmy owner\\b|made by the|to assist|nice (?:talking|chatting) (?:to|with) you|it depends on|make your day|\\bas (?:evil|neuro)\\b|wanted to make sure|don't have a favou?rite|little (?:neuro|evil)|with a sharp tongue|\\b(?:i'm|i am) your (?:twin )?sister|far too confident|\\bi(?:'m| am) an? (?:turtle|computer|program)|you're welcome");
    private static String[] wordsEn(String s) {
        s = " " + s.toLowerCase(java.util.Locale.ROOT).replace('\u2019', '\'') + " ";
        s = s.replaceAll("\\bcan't\\b", "can not").replaceAll("\\bwon't\\b", "will not").replaceAll("n't\\b", " not").replaceAll("\\bcant\\b", "can not").replaceAll("\\bdont\\b", "do not").replaceAll("\\b(?:im)\\b", "i am").replaceAll("'m\\b", " am").replaceAll("'re\\b", " are")
            .replaceAll("\\b(what|who|how|it|that|where|when|she|he)'?s\\b", "$1 is").replaceAll("'ve\\b", " have").replaceAll("'ll\\b", " will").replaceAll("\\bwanna\\b", "want to").replaceAll("\\b(?:gonna|gotta)\\b", "going to").replaceAll("\\bu\\b", "you").replaceAll("\\bur\\b", "your").replaceAll("\\br\\b", "are")
            .replaceAll("\\bfav(?:ou?rite)?\\b", "favorite").replaceAll("\\b(?:neuro|evil|neruo)[, ]+(?=(?:what|who|how|when|why|where|do|are|can|will|did|tell|sing|give|let|i|you|hi|hello|hey)\\b)", " ").replaceAll("(?<=\\b(?:hi|hey|hello|bye|goodnight|night|morning|thanks|you|sorry))[, ]+(?:neuro|evil|neruo)[ !.?]*$", " ");
        s = s.replaceAll("[^a-z0-9]+", " ").trim();
        String[] w = s.isEmpty() ? new String[0] : s.split(" ");
        for (int i = 0; i < w.length; i++) if (w[i].length() > 4) w[i] = w[i].replaceAll("(?:ies|ie|y)$", "i").replaceAll("(?<=[a-z]{3})(?:ing|ed|s)$", "");
        return w;
    }
    private static double weightEn(String w) { return SMALL.contains(w) ? 0.2 : PEOPLE.contains(w) ? 0.6 : w.matches("can|could|will|would|should") ? 0.9 : 1; }
    /** 0: nothing in common, 1: the same words (small words count little). */
    static double alikenessEn(String a, String b) {
        java.util.Set<String> x = new java.util.HashSet<String>(Arrays.asList(wordsEn(a))), y = new java.util.HashSet<String>(Arrays.asList(wordsEn(b)));
        double all = 0, both = 0;
        for (String w : x) { all += weightEn(w); if (y.contains(w)) both += 2 * weightEn(w); }
        for (String w : y) all += weightEn(w);
        return all == 0 || NOT.matcher(String.join(" ", wordsEn(a))).find() != NOT.matcher(String.join(" ", wordsEn(b))).find() ? 0 : both / all;
    }
    /** Has she said nearly this already? The same sentence in it, the same beginning, or mostly the same words. */
    static boolean againEn(String line, String before) {
        List<String> x = heavy(line), y = heavy(before); java.util.Set<String> both = new java.util.HashSet<String>(x); both.retainAll(y);
        if (Math.min(x.size(), y.size()) >= 2 && both.size() >= 0.6 * Math.min(new java.util.HashSet<String>(x).size(), new java.util.HashSet<String>(y).size())) return true;
        java.util.Set<String> old = new java.util.HashSet<String>();
        for (String s : before.split("[.!?]+")) old.add(String.join(" ", wordsEn(s)));
        for (String s : line.split("[.!?]+")) { String[] w = wordsEn(s); if (w.length >= 3 && old.contains(String.join(" ", w))) return true; }
        String[] a = wordsEn(line), b = wordsEn(before);
        return a.length >= 4 && b.length >= 4 && a[0].equals(b[0]) && a[1].equals(b[1]) && a[2].equals(b[2]) && a[3].equals(b[3]);
    }
    private static List<String> heavy(String s) { List<String> l = new ArrayList<String>(); for (String w : wordsEn(s)) if (weightEn(w) == 1) l.add(w); return l; }
    private static boolean toldEn(String set, List<String[]> past, String line) {
        for (String[] p : past) { String a = Lang.in(set, p[1], "en"); if (p[1].equals(line) || againEn(line, a != null ? a : p[1])) return true; }
        return false;
    }
    /** The n examples closest to what was typed in English, the closest at the end: {how close, asked, the answer as it stands in the library (Chinese)}. What she has said already comes last. */
    private static List<Object[]> nearEnglish(String set, List<String[]> past, String text, int n) {
        List<Object[]> l = new ArrayList<Object[]>(); final String who = Brain.base(set);
        List<String> from = new ArrayList<String>(Persona.examples(who)); final int own = from.size();
        if (!Persona.other(set)) from.addAll(list(who + ".more"));
        for (int i = 0; i < from.size(); i++) {
            String s = from.get(i); int k = s.indexOf("=>"); if (k < 1) continue;
            String[] asks = i < own ? s.substring(0, k).trim().split(" / ") : ASKED_EN.get(s.substring(0, k).split(" / ")[0].trim());
            if (asks == null) continue;
            double v = 0; String ask = asks[0];
            for (String w : asks) { double x = alikenessEn(w, text); if (x > v) { v = x; ask = w; } }
            List<String> a = new ArrayList<String>(Arrays.asList(s.substring(k + 2).split("\\|"))); Collections.shuffle(a, rnd);
            String best = null; for (String x : a) if (best == null || told(past, best)) best = x.trim();
            l.add(new Object[]{v, ask.trim(), best});
        }
        Collections.shuffle(l, rnd); l.sort((x, y) -> Double.compare((Double) y[0], (Double) x[0]));
        List<Object[]> out = new ArrayList<Object[]>(l.subList(0, Math.min(n, l.size()))); Collections.reverse(out);
        return out;
    }
    /** What is written for (nearly) this question in English; null: nothing, or she has said it already. */
    private static String writtenEnglish(String set, List<String[]> past, String text, double close) {
        if (POLITICS_EN.matcher(text).find()) { String s = one(list(Brain.base(set) + ".politics")); if (s != null) return s; }
        List<Object[]> l = nearEnglish(set, past, text, 1);
        return l.isEmpty() || (Double) l.get(0)[0] < close || told(past, (String) l.get(0)[2]) ? null : (String) l.get(0)[2];
    }

    private static String chatEnglish(String set, List<String[]> past, String text) {
        final boolean paid = Online.on(), other = Persona.other(set), evil = "Eviling".equals(Brain.base(set));
        String me = Who.name(set), written = paid && !POLITICS_EN.matcher(text).find() ? null : writtenEnglish(set, past, text, 0.75);
        if (written != null) return written;                           // the small model is much worse than what is written
        String sys = "You are " + me + ", " + Who.sister(set) + "'s twin sister. You live on the user's desktop, and Vedal, a programmer, made you. "
            + (evil ? "You are a little villain with a sharp tongue: you tease the user and demand cookies, but you secretly care." : "You are silly, cheerful and far too confident. Your logic makes no sense, and you love cookies.")
            + " The user is talking to you now: \"you\" is the user, \"I\" is " + me + ". What the user did, you did not do. " + (Persona.own(set) ? "Your character, in the user's own words: " + Persona.of(set).replace('\n', ' ') + " " : "") + "Answer with one or two short sentences in English, at most 18 words. React to what the user just said. Never talk like an assistant.";
        List<String[]> all = new ArrayList<String[]>();
        final List<String[]> shown = new ArrayList<String[]>();        // the small model likes to copy one, whatever was asked
        if (!other) for (String s : list(Brain.base(set) + ".chat.en")) { int k = s.indexOf("=>"); if (k > 0) all.add(new String[]{s.substring(0, k).trim(), s.substring(k + 2).trim()}); }
        for (Object[] e : nearEnglish(set, past, text, 2)) if ((Double) e[0] >= 0.4) {      // others would only cost time: whatever changes here has to be read anew
            String a = Lang.in(set, (String) e[2], "en"); if (a != null) all.add(new String[]{(String) e[1], a}); }
        for (String[] e : all) if (alikenessEn(e[0], text) < 0.5) shown.add(e);
        all.add(new String[]{"(Those were only examples, none of it really happened. From now on the user is really talking.)", other ? "Okay." : evil ? "Okay, okay, say it already." : "Okay, I'm ready!"});
        for (String[] p : past.subList(Math.max(0, past.size() - 3), past.size())) { String a = Lang.in(set, p[1], "en"); if (a != null) all.add(new String[]{p[0], a}); }
        String dull = null; boolean heard = false;
        for (int i = 0; i < (paid ? 2 : 4); i++) {
            asked.incrementAndGet();
            String raw = Ollama.chat(sys, all, text, 60, 0.6 + 0.12 * i);
            if (raw == null) break;
            heard = true;
            String line = english(raw, null), why = line == null ? "nothing" : Who.unclearEnglish(line, set, text);
            if (why == null && toldEn(set, past, line)) why = "again";
            if (why == null) for (String[] e : shown) if (againEn(line, e[1])) { why = "copied"; break; }
            if (why == null && !other && FLAT_EN.matcher(line).find()) { why = "flat"; if (dull == null) dull = line; }
            if (why == null) return line;
            refused.add(why + "\t" + (line != null ? line : raw));
            if (refused.size() > 200) refused.remove(0);
        }
        if (!heard) return null;
        if (!other) { written = writtenEnglish(set, past, text, 0.5); if (written != null) return written; }
        if (paid || other) return dull;
        List<String> l = new ArrayList<String>(list(Brain.base(set) + ".lost")); l.removeIf(s -> told(past, s));
        return l.isEmpty() ? dull : one(l);
    }

    // ------------------------------------------------------------ translating what it made up

    private static final Map<String, String> SPOKEN = new HashMap<String, String>();
    static {
        SPOKEN.put("en", "casual spoken English"); SPOKEN.put("zh-TW", "Traditional Chinese as spoken in Taiwan");
        SPOKEN.put("ja", "casual spoken Japanese"); SPOKEN.put("ko", "casual spoken Korean");
    }

    /**
     * Makes what is missing to show and to say this line (the library has its translations). Takes a second or two for each language.
     * {@code said}: she says it in any case, an answer to the user. Otherwise false when something is still missing: then better a recorded line.
     */
    static boolean translated(String set, String line, boolean said) {
        java.util.Set<String> want = new java.util.LinkedHashSet<String>();
        if (LiveVoice.wanted()) want.add(Lang.voice());
        want.add(Lang.text());
        if (Lang.small() != null) want.add(Lang.small());
        boolean all = true;
        for (String l : want) {
            if (Lang.in(set, line, l) != null) continue;
            String to = l.equals("zh-CN") ? "zh-TW" : l, s = translate(set, line, Lang.written(line, "en") ? "en" : "zh-TW", to, said);
            if (s != null) Lang.learn(set, line, to, s); else all = false;
        }
        return all || said;
    }

    private static String translate(String set, String line, String from, String to, boolean said) {
        if (!Ollama.available()) return null;
        String me = Who.name(set);
        String sys = "Translate what " + me + " says into " + SPOKEN.get(to) + ". In Chinese 「你」 and 「主人」 are the human " + me + " talks to, 「妳」 is her sister, 「我」 is " + me
            + " herself. Neuro, Evil and Tutel are names: keep them. Answer with the translation only.";
        List<String[]> like = Lang.like(set, line, from, to, to.equals("en") ? 6 : 8);
        for (int i = 0; i < (said ? 3 : 2); i++) {
            if (!said && Brain.answering()) return null;
            // the small one likes to answer Chinese with the same Chinese: then it is told once more in every single message
            final String say = to.equals("en") && i > 0 ? "Say this in English: " : "";
            List<String[]> l = like;
            if (!say.isEmpty()) { l = new ArrayList<String[]>(); for (String[] e : like) l.add(new String[]{say + e[0], e[1]}); }
            String raw = Ollama.chat(sys, l, say + line, 90, i == 0 ? 0.1 : 0.5);
            if (raw == null) return null;
            String s = to.equals("en") ? english(raw, line) : foreign(raw, line, set, to);
            if (s != null) return s;
            refused.add("translation\t" + line + " -> " + raw);
            if (refused.size() > 200) refused.remove(0);
        }
        return null;
    }

    /** Examples for {@link #note}: what somebody wants to be reminded of, and what somebody likes. */
    static final String[][] TASKS = {{"zh-TW", "en", "ja", "ko"}, {"收衣服", "bring in the laundry", "洗濯物を取り込む", "빨래 걷기"}, {"打電話給你媽", "call your mom", "お母さんに電話する", "엄마한테 전화하기"}, {"開會", "the meeting", "会議", "회의"},
        {"吃藥", "take your medicine", "薬を飲む", "약 먹기"}, {"去接小孩", "pick up the kid", "子どもを迎えに行く", "아이 데리러 가기"}, {"交報告", "hand in the report", "レポートを出す", "보고서 제출하기"}, {"關瓦斯", "turn off the gas", "ガスを止める", "가스 끄기"}, {"喝水", "drink some water", "水を飲む", "물 마시기"},
        {"倒垃圾", "take out the trash", "ゴミを出す", "쓰레기 버리기"}, {"看比賽直播", "watch the match", "試合の配信を見る", "경기 중계 보기"}},
        LIKES = {{"zh-TW", "en", "ja", "ko"}, {"拉麵", "ramen", "ラーメン", "라면"}, {"打電動", "playing video games", "ゲーム", "게임하기"}, {"貓", "cats", "猫", "고양이"}, {"下雨天", "rainy days", "雨の日", "비 오는 날"}, {"香菜", "cilantro", "パクチー", "고수"}, {"早起", "getting up early", "早起き", "일찍 일어나기"},
        {"我做的蛋糕", "the cake I make", "私が作ったケーキ", "내가 만든 케이크"}, {"看恐怖片", "watching horror movies", "ホラー映画", "공포 영화 보기"}, {"Minecraft", "Minecraft", "Minecraft", "Minecraft"}};
    /** A few words, not a sentence: 「收衣服」 -> "bring in the laundry". From the list of common ones, else by the small model. Null when it cannot. */
    static String note(String what, String from, String to, String[][] table) {
        String known = Common.find(what, from, to, table == TASKS);
        if (known != null) return known;
        if (Brain.busy() && !Ollama.loaded() || !NeuroCfg.on("Llm") || !Ollama.available()) return null;
        java.util.List<String> head = java.util.Arrays.asList(table[0]);
        int a = head.indexOf(from), b = head.indexOf(to);
        if (a < 0 || b < 0) return null;
        List<String[]> like = new ArrayList<String[]>();
        for (int i = 1; i < table.length; i++) like.add(new String[]{table[i][a], table[i][b]});
        like.addAll(Common.inside(what, from, to, 4));
        String sys = "Translate " + (table == TASKS ? "a short note from a to-do list" : "what somebody likes") + " into " + SPOKEN.get(to) + ". It stays a few words, no full sentence. Names stay as they are. Answer with the translation only.";
        for (int i = 0; i < 2; i++) {
            String s = Ollama.chat(sys, like, what, 60, i == 0 ? 0.1 : 0.5);
            if (s == null) return null;
            s = s.trim().split("\n")[0].replaceAll("^[\"「『“]+|[\"」』”.。]+$", "").trim();
            if (to.equals("en") ? s.matches("[\\x20-\\x7e]{2,}") && s.length() < 12 * what.length() + 30 : !s.isEmpty() && s.length() < 3 * what.length() + 12 && Lang.typed(s).equals(to.equals("zh-TW") ? "zh" : to)) return to.equals("zh-TW") ? S2T.convert(s) : to.equals("en") && table == LIKES ? doing(s) : s;
        }
        return null;
    }
    private static final Pattern VERB = Pattern.compile("^(eat|drink|play|watch|read|listen|go|do|write|draw|sing|dance|cook|clean|wash|walk|work|sleep|talk|wait|buy|stay|study|learn|travel|climb|collect|build|take|make|ride|drive|bake|hike|cycle|have|give|swim|run|get|sit|shop|win|lose|be)(?= |$)");
    /** "eat bitter melon" -> "eating bitter melon": somebody likes doing it. */
    static String doing(String s) {
        java.util.regex.Matcher m = VERB.matcher(s);
        if (!m.find()) return s;
        String v = m.group(1);
        return (v.equals("be") ? "being" : v.endsWith("e") ? v.substring(0, v.length() - 1) + "ing" : v.matches("swim|run|get|sit|shop|win") ? v + v.charAt(v.length() - 1) + "ing" : v + "ing") + s.substring(v.length());
    }

    private static final String[] NAMES = {"Neuro", "Evil", "Tutel"};
    private static boolean sameNames(String a, String b) { for (String n : NAMES) if (a.contains(n) != b.contains(n)) return false; return true; }

    /** Its English, tidied up; null when it is no use. {@code zh}: what it was translated from, or null. */
    static String english(String s, String zh) {
        if (s == null) return null;
        s = Intent.names(s.replaceAll("(?s)<think>.*?</think>", "").trim());
        final boolean chinese = Who.han(s.split("\n")[0]) > 0;
        int nl = s.indexOf('\n');
        if (nl > 0) s = s.substring(0, nl).trim();
        s = s.replaceAll("\\s*[\u2013\u2014]\\s*", ", ").replace('\u2019', '\'').replace('\u2018', '\'').replaceAll("[\u201c\u201d]", "\"").replace('，', ',').replace('。', '.').replace('！', '!').replace('？', '?').replace("…", "...")
            .replaceAll("^[\"「『]+|[\"」』]+$", "").replaceAll("^(?:Neuro|Evil|Tutel)\\s*[:：]\\s*", "").replaceAll("\\s*[*(][^*()]{0,60}[*)]\\s*", " ").replaceAll("[^\\x20-\\x7e]+", " ").replaceAll("\\s+", " ").trim();
        if (s.replaceAll("[^A-Za-z]", "").length() < (zh == null ? 2 : Math.max(2, Who.han(zh) * 0.8))) return null;      // 「? Neuro , .」: what was left of Chinese
        if (zh != null) {
            if (chinese) return null;                                  // half of it was left in Chinese: 「to buy my new instead」
            if (!sameNames(s, zh) || s.length() > 12 * zh.length() + 30) return null;
            if (zh.contains("主人")) {
                s = s.replaceAll("\\b(?:The|My|Our) (?:owner|master|host)\\b", "Our human").replaceAll("\\b(?:the|my|our) (?:owner|master|host)\\b", "our human").replaceAll("\\b(?:Owner|Master|Host)\\b", "Human").replaceAll("\\b(?:owner|master|host)\\b", "human");
                if (!Pattern.compile("[他她]").matcher(zh).find())
                    s = s.replaceAll("\\b(he|He)'s\\b", "$1 is").replaceAll("\\b(?:he) (?:is)\\b", "they are").replaceAll("\\b(?:He) (?:is)\\b", "They are").replaceAll("\\bhe was\\b", "they were").replaceAll("\\bhe has\\b", "they have")
                        .replaceAll("\\bhe (can|will|could|should|would|must|might|did)\\b", "they $1").replaceAll("\\bhim\\b", "them").replaceAll("\\bhis\\b", "their").replaceAll("\\bHis\\b", "Their");
            }
        }
        if (s.length() > 130) {                                        // whole sentences only
            int end = Math.max(s.lastIndexOf(". ", 129), Math.max(s.lastIndexOf("! ", 129), s.lastIndexOf("? ", 129)));
            if (end < 8) return null;
            s = s.substring(0, end + 1);
        }
        return s;
    }

    /** The same for Chinese, Japanese and Korean. */
    private static String foreign(String s, String line, String set, String to) {
        s = to.equals("zh-TW") ? Ollama.cleanLine(s, 70) : s.trim().split("\n")[0].replaceAll("^[\"「『“]+|[\"」』”]+$", "").trim();
        if (s == null || s.isEmpty()) return null;
        String rest = s;
        for (String n : NAMES) rest = rest.replace(n, "");
        Matcher w = Pattern.compile("[A-Za-z][A-Za-z']+").matcher(rest);
        while (w.find()) if (!line.toLowerCase(java.util.Locale.ROOT).contains(w.group().toLowerCase(java.util.Locale.ROOT)) || line.matches(".*\\b" + w.group().toLowerCase(java.util.Locale.ROOT) + "\\b.*") && Lang.written(line, "en")) return null;      // left as it was
        if (!Lang.typed(s).equals(to.equals("zh-TW") ? "zh" : to) || Lang.written(s, "en") || to.equals("ko") && Lang.han(s) > 0) return null;
        for (String n : NAMES) if (Pattern.compile("\\b" + n + "\\b").matcher(line).find() != s.contains(n)) return null;
        if (to.equals("ja")) return java.nio.charset.Charset.forName("windows-31j").newEncoder().canEncode(s) ? s : null;       // Chinese characters nobody in Japan writes
        if (!to.equals("zh-TW")) return s;
        s = Who.tidy(s.replace("人類", "主人"), set, Who.CHAT);
        return Lang.han(s) >= 2 && !Who.rude(s) ? s : null;
    }

    private static boolean alike(String a, String b) {
        java.util.Set<String> x = pairs(a), y = pairs(b), both = new java.util.HashSet<String>(x);
        both.retainAll(y);
        return x.size() > 2 && both.size() >= 0.7 * Math.min(x.size(), y.size());
    }
    private static java.util.Set<String> pairs(String s) {
        java.util.Set<String> r = new java.util.HashSet<String>();
        s = s.replaceAll("[^\\u4e00-\\u9fffA-Za-z0-9]", "");
        for (int i = 0; i + 1 < s.length(); i++) r.add(s.substring(i, i + 2));
        return r;
    }

    /**
     * 「我剛剛說我把什麼打翻了？」: the small model mixes up who said that. The program knows it: she repeats what the user had said, word for word.
     * Null when nothing the user said has to do with the question.
     */
    static String remember(String set, List<String[]> past, String text) {
        java.util.Set<String> q = pairs(text.replaceAll("剛剛|剛才|之前|還?記得|說過|講過|什麼|哪裡|哪個|為什麼|知道|嗎|說|你|妳", "|"));
        String best = null; int most = 0;
        for (String[] p : past) {
            java.util.Set<String> both = pairs(p[0]);
            both.retainAll(q);
            if (both.size() >= Math.max(1, most)) { most = both.size(); best = p[0]; }
        }
        if (best == null && text.matches(".*(做什麼|幹嘛|說什麼|說了什麼|講什麼).*") && !past.isEmpty()) best = past.get(past.size() - 1)[0];
        if (best == null) return null;
        best = "「" + best.replaceAll("[。！!～~]+$", "") + "」";
        String[] l = "Eviling".equals(Brain.base(set)) ? new String[]{"你說" + best + "啊，我又不是金魚，當然記得。", "你自己說的，" + best + "，這樣就忘了？"}
            : new String[]{"你說" + best + "！我記得很清楚喔！", "我知道！你剛剛說" + best + "，我有認真聽喔！"};
        return l[rnd.nextInt(l.length)];
    }

    /** 「我在幹嘛？」 from the names of the windows. fg may be null. */
    static String look(String set, String fg, List<String> others) {
        String sys = who(set) + "主人是坐在電腦前的人類，在用電腦的是主人，不是你。主人問你他在做什麼，你看了一眼主人的螢幕，現在告訴主人：「你」是主人，「我」是" + Who.name(set) + "自己。"
            + "要提到視窗裡的東西。只用台灣的繁體中文說一到兩句話，不超過45個字，不要解釋。";
        List<String> o = new ArrayList<String>();
        for (String t : others) if (!t.equals(fg) && o.size() < 4) o.add(shortTitle(t));
        String facts = (fg != null ? "主人正在" + doing(fg, null) + "。" : "") + (o.isEmpty() ? "" : (fg != null ? "旁邊還開著：" : "主人開著：") + String.join("、", o) + "。");
        List<String[]> like = shots(Brain.base(set) + ".look", 3, "");
        return good(3, set, LOOK, "", true, facts, 60, () -> Ollama.chat(sys, like, facts, 90, 0.6));
    }

    /** For the model that sees the screenshot. */
    static String lookSystem(String set) {
        return who(set) + "主人是坐在電腦前的人類，在用電腦的是主人，不是你。你對主人說話：「你」是主人，「我」是" + Who.name(set) + "自己。只用台灣的繁體中文說一到兩句話，不超過50個字，不要解釋。";
    }
    /** She looks at the screen: what she says about it (Chinese, or English when that is what the user reads or types), or null. {@code front}: the name of the window in front. */
    static String eye(String set, String text, String front, List<String> titles, String img) {
        final boolean en = Lang.typed(text).equals("en") || Lang.text().equals("en"), evil = "Eviling".equals(Brain.base(set));
        final String title = front == null ? null : shortTitle(front), facts = (front == null ? "" : front + " ") + String.join(" ", titles);
        final String sys = !en ? who(set) + "你對主人說話：「你」是主人，「我」是" + Who.name(set) + "自己。只用台灣的繁體中文說一到兩句話，不超過50個字，不要解釋。"
            : "You are " + Who.name(set) + ", " + (evil ? "a little villain with a sharp tongue who teases the user but secretly cares." : "silly, cheerful and far too confident.") + " Answer in English with two short sentences, at most 28 words.";
        final String ask = !en ? "主人問你：「我在幹嘛？」。" + (title == null ? "" : "最前面的視窗是「" + title + "」。") + "看截圖，直接對主人說（用「你」稱呼主人）主人正在做什麼，要提到畫面上看到的東西（程式、網站、影片或遊戲的名字，還有數字或人名），用你的語氣回答，可以吐槽。"
            : "This is my computer screen right now." + (title == null ? "" : " The window in front is \"" + title + "\".") + " What am I doing? First name one detail you can really see in it (a title, a name, a number or a thing), then tease me about that detail.";
        for (int i = 0; i < 3; i++) {
            String s = Ollama.vision(sys, ask, img, 90, en ? "You" : "你");
            if (s == null) return null;                                // no model, or it takes too long: not again
            s = en ? english(short_(s.replaceAll("\\s+(?=['.,!?]\\S?)", ""), 190), null) : seen(set, Ollama.cleanLine(short_(s, 64), 70), facts);
            if (s == null) continue;
            String why = SELF.matcher(s).find() ? "sees the pets" : !en ? null : Who.unclearEnglish(s, set, "") != null ? Who.unclearEnglish(s, set, "") : FLAT_EN.matcher(s).find() ? "flat" : s.split(" ").length < 6 ? "too short" : null;
            if (why == null) {
                String quip = Persona.other(set) || s.split("(?<=[.!?。！？…])\\s*(?=\\S)").length > 1 && s.length() > (en ? 95 : 32) ? null : freshOne(Brain.base(set) + ".eye");
                String more = quip == null ? null : en ? Lang.in(set, quip, "en") : quip;
                return more == null ? s : s + (en ? " " : "") + more;
            }
            refused.add(why + "\t" + s);
        }
        return null;
    }
    private static final java.util.Deque<String> used = new java.util.ArrayDeque<String>();
    /** One of them, not one of the last four. */
    private static synchronized String freshOne(String name) {
        List<String> l = new ArrayList<String>(list(name)); l.removeAll(used); String s = one(l);
        if (s != null) { used.addLast(s); if (used.size() > 4) used.pollFirst(); }
        return s;
    }
    private static final Pattern SELF = Pattern.compile("(?i)screenshots?|截圖|主人問|我得(?:說|用|提)|我會說[：:]|要提到|語氣|粉紅?色?小人|小人物|desktop (?:character|mascot|pet)|(?:chibi|anime|cartoon) (?:girl|character)|\\bthe user\\b|tease me|that detail");
    /** The first sentences, as many as fit; it goes on and on, and the good part comes first. */
    static String short_(String s, int max) {
        Matcher m = Pattern.compile("[^。！？!?.…～\n]+(?:[。！？!?…～]+|\\.+(?=\\s|$)|\\.|\n|$)[」』\"]?").matcher(s.trim());
        StringBuilder b = new StringBuilder(); int n = 0; boolean whole = true;
        while (m.find()) { boolean end = !m.group().endsWith(".") || m.end() >= s.trim().length() || Character.isWhitespace(s.trim().charAt(m.end())); if (whole && n >= 1 && b.length() + m.group().length() > max || n >= 3) break; b.append(m.group()); whole = end; if (end) n++; }
        return b.length() == 0 ? s : b.toString().trim();
    }
    /** The same for what she sees on the screen: a single foreign word (「pygame」) stands there, a whole foreign sentence does not. And no stage directions. */
    static String seen(String set, String line, String facts) {
        if (line == null) return null;
        line = line.replaceAll("\\s*[(（][^)）]{0,30}[)）]\\s*", "").trim();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?<![A-Za-z] ?)[A-Za-z][A-Za-z']+(?! ?[A-Za-z])").matcher(line);
        StringBuilder b = new StringBuilder(facts);
        while (m.find()) b.append(' ').append(m.group());
        return checked(set, line, b.toString());
    }

    static String checked(String set, String line, String facts) {
        line = Who.tidy(line, set, Who.USER);
        String why = line == null || !Brain.meaningful(line) ? "nothing" : Who.unclear(line, set, Who.USER, "", true, facts);
        if (why != null) refused.add(why + "\t" + line);
        return why == null ? line : null;
    }
}
