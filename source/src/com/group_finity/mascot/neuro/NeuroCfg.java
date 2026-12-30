package com.group_finity.mascot.neuro;

import com.group_finity.mascot.Main;
import java.io.FileOutputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/** All chat / voice / life settings (stored in conf/settings.properties). */
public final class NeuroCfg {
    private static final Logger log = Logger.getLogger(NeuroCfg.class.getName());
    public static final Map<String, String> DEFAULTS = new LinkedHashMap<String, String>();
    static {
        // languages (see Lang): what they write, what they speak (en / zh), and the small translation under the words ("off" or a language)
        DEFAULTS.put("Language", "en");
        DEFAULTS.put("VoiceLanguage", "en");
        DEFAULTS.put("Subtitle", "off");
        DEFAULTS.put("MenuLanguage", "auto");            // auto = the language of Windows
        DEFAULTS.put("UpdateCheck", "true");             // asks twice a day whether there is a new version (see Updater); nothing is fetched without a click
        DEFAULTS.put("UpdateSkip", "");                  // the version the user does not want to hear about
        DEFAULTS.put("NewsSeen", "");                    // the version whose news the user has read (see News)
        DEFAULTS.put("LanguageChosen", "false");         // the first start asks once
        // behaviour logic
        DEFAULTS.put("Life", "true");
        DEFAULTS.put("LonelyMinutes", "10");
        DEFAULTS.put("SulkThrows", "3");
        DEFAULTS.put("SulkWindowSeconds", "120");
        DEFAULTS.put("SulkSeconds", "90");
        DEFAULTS.put("SquabblePerHour", "3");
        // speech bubbles
        DEFAULTS.put("Speech", "true");
        DEFAULTS.put("Bubble", "true");
        DEFAULTS.put("ChatIntervalSeconds", "150");
        DEFAULTS.put("BubbleSeconds", "5");
        DEFAULTS.put("BubbleLatinFont", "First Coffee");
        DEFAULTS.put("BubbleCjkFont", "GenSenRounded2 TW H");
        DEFAULTS.put("BubbleFontSize", "16");
        // caption = 直播字幕樣式（白字深色描邊、無底框）；bubble = 對話泡泡（底色可調）
        DEFAULTS.put("BubbleStyle", "caption");
        DEFAULTS.put("BubbleTypewriter", "true");
        DEFAULTS.put("BubbleGap", "2");
        DEFAULTS.put("BubbleMaxWidth", "260");
        DEFAULTS.put("CaptionTextColor", "#FFFFFF");
        DEFAULTS.put("CaptionOutlineColor", "#1B1024");
        DEFAULTS.put("CaptionOutlineWidth", "3");
        DEFAULTS.put("CaptionShadow", "true");
        // the outline in the colour of whoever speaks
        DEFAULTS.put("CaptionByRole", "true");
        DEFAULTS.put("CaptionColorNeuron", "#D8468C");
        DEFAULTS.put("CaptionColorEviling", "#B3122E");
        DEFAULTS.put("CaptionColorTuteling", "#2E8B57");
        DEFAULTS.put("BubbleBgColor", "#FFFFFF");
        DEFAULTS.put("BubbleBgAlpha", "94");
        DEFAULTS.put("BubbleBorderColor", "#E04AAE");
        DEFAULTS.put("BubbleTextColor", "#2A1E3C");
        // local small LLM (Ollama)
        DEFAULTS.put("Llm", "true");
        DEFAULTS.put("LlmSource", "local");              // local: the small model on this PC; api: a company on the internet, with the key of the user (see Online)
        DEFAULTS.put("ApiService", "deepseek");
        DEFAULTS.put("ApiUrl", "");                      // only for "other"
        DEFAULTS.put("ApiModel", "");
        DEFAULTS.put("ApiReasoning", "low");            // off, low, medium, high: how long the online model may think before it answers (see Online)
        DEFAULTS.put("ApiSelf", "false");                // also for what they say by themselves (it costs money)
        DEFAULTS.put("ApiTitles", "false");              // the names of windows may be sent
        DEFAULTS.put("Address", "master");               // what they call the user: master, swarm, boss, human, own (see Address)
        DEFAULTS.put("AddressOwn", "");
        for (String k : new String[]{"PersonaNeuron", "PersonaEviling", "TalkNeuron", "TalkEviling", "Facts"}) DEFAULTS.put(k, "");      // Persona.java
        DEFAULTS.put("LlmUrl", "http://127.0.0.1:11434");
        DEFAULTS.put("LlmModel", "qwen2.5:1.5b");
        DEFAULTS.put("LlmUseGpu", "false");
        DEFAULTS.put("LlmKeepAlive", "3m");
        DEFAULTS.put("LlmChance", "0.3");
        // desktop peek
        DEFAULTS.put("DesktopPeek", "true");
        DEFAULTS.put("DesktopPeekChance", "0.25");
        DEFAULTS.put("TitleBlacklist", "");
        // performance
        DEFAULTS.put("PerfDetect", "true");
        DEFAULTS.put("CpuBusyPercent", "85");
        DEFAULTS.put("GpuBusyPercent", "70");
        DEFAULTS.put("BusyProcesses", "Minecraft.Windows.exe,StarRail.exe,GenshinImpact.exe,ZenlessZoneZero.exe,VALORANT-Win64-Shipping.exe,League of Legends.exe,cs2.exe,RobloxPlayerBeta.exe,HD-Player.exe");
        DEFAULTS.put("BusyPorts", "8188");
        DEFAULTS.put("FullscreenSilent", "true");
        // which "busy" rules are in use (all on = follow the whole list); BusyProcessesOff = listed programs that are switched off
        DEFAULTS.put("PerfCpu", "true");
        DEFAULTS.put("PerfGpu", "true");
        DEFAULTS.put("PerfProcesses", "true");
        DEFAULTS.put("PerfPorts", "true");
        DEFAULTS.put("BusyProcessesOff", "");
        DEFAULTS.put("LlmNotice", "true");
        DEFAULTS.put("ScreenLook", "true");
        DEFAULTS.put("PokeReact", "true");
        DEFAULTS.put("PetHearts", "true");              // hearts rise from a stroked head
        DEFAULTS.put("SwitchReact", "true");
        DEFAULTS.put("SitOnUi", "true");
        DEFAULTS.put("SitInWindows", "true");           // also inside a smaller window in front
        DEFAULTS.put("StayOn", "any");                  // the screen they stay on: any, main, or x,y,width,height of another
        DEFAULTS.put("Smooth", "true");
        DEFAULTS.put("Tween", "true");                   // the drawn pictures in between
        DEFAULTS.put("TweenWhat", "all");                // all, or walk: only for walking and running
        DEFAULTS.put("TempClones", "true");
        DEFAULTS.put("TempCloneSeconds", "60");
        DEFAULTS.put("TempCloneMax", "3");
        DEFAULTS.put("Banter", "true");
        DEFAULTS.put("BanterChance", "0.4");
        DEFAULTS.put("Greetings", "true");
        DEFAULTS.put("AwayMinutes", "5");
        DEFAULTS.put("Reminders", "true");               // 「30 分鐘後叫我」 (conf/reminders.tsv)
        DEFAULTS.put("RemindSound", "true");
        DEFAULTS.put("Memory", "true");                  // what they know about the user (conf/memory.txt)
        DEFAULTS.put("MusicDance", "true");              // they dance when the PC plays music (only how loud it is is looked at)
        // talking to them instead of typing (Addon.EAR: only when it was installed)
        DEFAULTS.put("Ear", "true");
        DEFAULTS.put("EarKey", "F8");
        DEFAULTS.put("EarLanguage", "menu");             // menu = the language of the menus; or zh, en, ja, ko, auto
        DEFAULTS.put("EarFolder", "ear");
        DEFAULTS.put("Karaoke", "true");                 // songs from the site of the fans, only when one is asked for
        DEFAULTS.put("SongCounts", "true");              // which songs the user asks for most (conf/songcounts.tsv, only here)
        DEFAULTS.put("SongOffer", "true");               // now and then one of them offers to sing one of these
        DEFAULTS.put("SongEncore", "true");              // after a song: a small card to ask for one more
        DEFAULTS.put("SongGlow", "true");                // who listens gets up at the loud parts and waves a light stick
        DEFAULTS.put("ShellSlide", "true");              // the turtle in its shell slides away when it is pushed
        DEFAULTS.put("HeadHop", "true");                 // the turtle jumps on their heads now and then
        DEFAULTS.put("Cookies", "true");
        DEFAULTS.put("CookieBank", "true");              // who has won or stolen how many (conf/cookies.tsv, only here)
        DEFAULTS.put("FileDrop", "true");                // files can be dropped on them; only the name is looked at
        DEFAULTS.put("Replay", "true");                  // the last ten seconds as a GIF
        DEFAULTS.put("Wear", "auto");                    // a hat or a scarf: auto (the holidays), none, or its name (Wear.ALL)
        DEFAULTS.put("Diary", "true");                   // how often what happened today, and since when they are here (conf/diary.tsv, only here)
        DEFAULTS.put("BedUrge", "true");                 // late at night they yawn and tell the user to go to bed
        DEFAULTS.put("BedHour", "1");
        DEFAULTS.put("NewYear", "true");                 // they count down on New Year's Eve, with fireworks
        DEFAULTS.put("Lonely", "true");                 // now and then one of them dances all alone, until the other one comes
        DEFAULTS.put("Rps", "true");                    // now and then they play paper, scissors, stone by themselves
        DEFAULTS.put("KaraokeDelete", "false");          // a song from there is taken away again when it is over
        DEFAULTS.put("VisionModel", "qwen3-vl:2b");
        DEFAULTS.put("VisionUseGpu", "true");
        DEFAULTS.put("VisionKeepAlive", "1m");
        // engine keys (stored without the "Neuro." prefix)
        DEFAULTS.put("@Scaling", "1.0");
        DEFAULTS.put("@Filter", "nearest");
        DEFAULTS.put("@ActivityLevel", "normal");
        DEFAULTS.put("@Throwing", "true");
        DEFAULTS.put("@Breeding", "true");
        DEFAULTS.put("@Transients", "true");
        DEFAULTS.put("@Transformation", "true");
        DEFAULTS.put("@ThrowCollision", "true");
        DEFAULTS.put("@Sounds", "true");
        DEFAULTS.put("@Multiscreen", "true");
        DEFAULTS.put("@ClickThrough", "false");
        DEFAULTS.put("@RememberPositions", "true");
        DEFAULTS.put("@AlwaysShowShimejiChooser", "false");
        DEFAULTS.put("GameMode", "false");
        DEFAULTS.put("PerfMode", "false");              // no small model, no live voice, no pictures in between, no stage lights; the switches themselves stay as they are
        DEFAULTS.put("Weather", "false");               // asks open-meteo.com for the weather of WeatherTown
        DEFAULTS.put("WeatherTown", "");
        DEFAULTS.put("WeatherCold", "14");              // degrees Celsius: from here on scarves
        DEFAULTS.put("Birthday", "");                   // of the user: MM-DD or YYYY-MM-DD
        DEFAULTS.put("OwnQuotes", "");                  // sentences of the user, one in a line
        // voice
        DEFAULTS.put("Voice", "true");
        DEFAULTS.put("VoiceBackend", "cpu");             // for lines without a recording: cpu, neotts (that program itself), off
        DEFAULTS.put("NeoTtsFolder", "D:/NeoTTS");
        DEFAULTS.put("VoiceVolume", "80");
        DEFAULTS.put("SongLights", "true");              // stage lights while they sing
        DEFAULTS.put("SongLamps", "true");               // the lamps themselves; without them only the light
        DEFAULTS.put("SingAlone", "false");              // they begin to sing by themselves now and then
        DEFAULTS.put("SingAloneMinutes", "45");
        DEFAULTS.put("SingAloneFrom", "all");            // all, fav, list:<name>
        DEFAULTS.put("LockRest", "true");                // quiet and still while the screen is locked
        DEFAULTS.put("SongLightsMove", "true");          // ... that swing to the beat
        DEFAULTS.put("SongCaption", "true");             // the words of the song (.lrc)
        DEFAULTS.put("SongTranslation", "true");         // ... and what they mean
        DEFAULTS.put("SongSway", "true");                // whoever sings sways to the beat
        DEFAULTS.put("SongListen", "true");              // the others sit down beside her and listen
        DEFAULTS.put("SongRide", "true");                // Vedal's part: the turtle on her head
        DEFAULTS.put("SongPlace", "floor");              // where they stand for it: floor, low (the lower half of the screen will do), any (where they are)
        DEFAULTS.put("SongVolume", "60");                // how loud the songs are that they sing
        DEFAULTS.put("ClipVoice", "true");
        DEFAULTS.put("ClipsWhenBusy", "true");
        DEFAULTS.put("TutelSqueak", "true");
        DEFAULTS.put("NeoTtsUrl", "http://127.0.0.1:18600");
        DEFAULTS.put("NeoTtsVoiceNeuron", "neuro");
        DEFAULTS.put("NeoTtsVoiceEviling", "evil");
        DEFAULTS.put("NeoTtsTextLang", "zh");
        DEFAULTS.put("NeoTtsStartCommand", "");
        DEFAULTS.put("NeoTtsWorkDir", "");
        DEFAULTS.put("NeoTtsIdleMinutes", "10");
        // shut up
        DEFAULTS.put("ShutUpCooldownSeconds", "30");
        DEFAULTS.put("QuietDefaultMinutes", "30");
    }
    public static final String PREFIX = "Neuro.";

    private NeuroCfg() {}

    /** Standalone tools (ClipTool) set this instead of starting the app. */
    public static volatile Properties override = null;

    static Properties props() { return override != null ? override : Main.getInstance().getProperties(); }

    /** Writes missing keys so the user can see and edit them. */
    public static void ensureDefaults() {
        try {
            boolean changed = false;
            for (Map.Entry<String, String> e : DEFAULTS.entrySet()) {
                if (e.getKey().startsWith("@")) continue;
                if (props().getProperty(PREFIX + e.getKey()) == null) { props().setProperty(PREFIX + e.getKey(), e.getValue()); changed = true; }
            }
            if (changed) store();
        } catch (Throwable t) { log.log(Level.WARNING, "ensureDefaults", t); }
    }

    public static String get(String k) {
        try {
            String v = props().getProperty(prop(k));
            if (v != null) return v.trim();
        } catch (Throwable t) { }
        String d = DEFAULTS.get(k);
        return d == null ? "" : d;
    }
    public static boolean on(String k) { return "true".equalsIgnoreCase(get(k)); }
    public static int i(String k) {
        try { return (int) Math.round(Double.parseDouble(get(k))); } catch (Exception e) {
            try { return (int) Math.round(Double.parseDouble(DEFAULTS.get(k))); } catch (Exception e2) { return 0; } }
    }
    public static double d(String k) {
        try { return Double.parseDouble(get(k)); } catch (Exception e) {
            try { return Double.parseDouble(DEFAULTS.get(k)); } catch (Exception e2) { return 0; } }
    }
    /** Parses "#RRGGBB" (falls back to the default, then to {@code fb}). */
    public static java.awt.Color color(String k, java.awt.Color fb) {
        for (String v : new String[]{get(k), DEFAULTS.get(k)}) {
            try { if (v != null && !v.isEmpty()) return java.awt.Color.decode(v.startsWith("#") ? v : "#" + v); } catch (Exception e) { }
        }
        return fb;
    }
    public static String hex(java.awt.Color c) { return String.format("#%02X%02X%02X", c.getRed(), c.getGreen(), c.getBlue()); }

    public static void set(String k, String v) {
        try { props().setProperty(prop(k), v == null ? "" : v); } catch (Throwable t) { }
    }
    /** "@Key" means an engine setting stored as plain "Key". */
    static String prop(String k) { return k.startsWith("@") ? k.substring(1) : PREFIX + k; }
    public static void setAndStore(String k, String v) { set(k, v); store(); }

    public static synchronized void store() {
        try (FileOutputStream out = new FileOutputStream("./conf/settings.properties")) {
            props().store(out, "Shimeji-ee Configuration Options");
        } catch (Throwable e) {
            log.log(Level.WARNING, "Failed to save settings", e);
        }
    }
}
