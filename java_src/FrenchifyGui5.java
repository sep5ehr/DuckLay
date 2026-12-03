import org.lwjgl.input.Mouse;
import org.lwjgl.input.Keyboard;
import java.util.ArrayList;
import java.util.List;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * FrenchifyGui5 — modern minimal config UI (securing.guide inspired).
 * FrenchifyGui4 remains the production GUI until this is wired via DefineClass.
 *
 * Layout:
 *  [ Header: brand + version | horizontal tabs | search ]
 *  [ Sub-bar: category filters ]
 *  [ Module card grid — accordion when ON ]
 *
 * State: same public static fields as Gui4 (JNI-compatible). Fields below
 * are the ones needed for a first visual/test pass; full parity is next.
 */
public class FrenchifyGui5 extends axu {

    // ---- JNI / feature state (subset for V2 shell; expand to full Gui4 parity) ----
    public static boolean autoWho = false;
    public static boolean partyDetector = false;
    public static boolean partyQueueDetector = false;
    public static boolean bedDisconnectTimer = false;
    public static boolean holdRdEnabled = false;
    public static int holdRdKeyCode = Keyboard.KEY_LMENU;
    public static boolean quickbuyEnabled = false;
    public static int quickbuyDelayMs = 100;
    public static boolean numberDenicker = false;
    public static boolean autoGL = false;
    public static boolean fastBuy = false;
    public static boolean coloredHitboxes = false;
    public static boolean dragonHitboxes = false;
    public static boolean fireballHitboxes = false;
    public static String fireballHitboxColor = "c";
    public static int hitboxThickness = 1;
    public static boolean arrowDistance = false;
    public static boolean tradeIndicator = false;
    public static boolean tabOverlay = true;
    public static boolean anticheat = false;
    public static boolean ac_flagsound = true;
    public static boolean ac_autoblock = false;
    public static boolean ac_legitscaff = false;
    public static boolean ac_scaffold = false;
    public static boolean ac_scaffoldb = false;
    public static boolean ac_noslow = false;
    public static boolean chatOverlay = false;
    public static boolean ignoreTeammates = false;
    public static boolean sessionStats = false;
    public static String api_hypixel = "";
    public static String api_seraph = "";
    public static String api_aurora = "";
    public static boolean vegaProxy = false;
    public static String gl_message = "gg";
    public static String chatOverlayMinStars = "100";
    public static String chatOverlayMinFkdr = "5";
    public static String chatOverlayMinSwKdr = "1.5";
    public static int overlayOpacity = 60;
    public static String overlayThemeColor = "0F1316";
    public static String configThemeColor = "0D0D10";
    public static String configTextColor = "FFFFFF";
    public static String overlayGamemodeEdit = "bedwars";
    public static String overlayGamemodeActive = "unknown";
    public static String overlayResourceLocation = "tab";
    public static boolean overlayResourceHeader = true;
    public static boolean overlayResourceDiamonds = true;
    public static boolean overlayResourceEmeralds = true;
    public static boolean compactBlacklist = false;
    public static boolean sessionStatsGame = true;
    public static boolean sessionStatsFinalKills = true;
    public static boolean sessionStatsBeds = true;
    public static boolean sessionStatsKills = true;
    public static boolean sessionStatsWins = true;
    public static boolean sessionStatsWinstreak = true;
    public static boolean sessionStatsSessionGames = true;
    public static boolean sessionStatsGameTime = true;
    public static boolean sessionStatsAvgTime = true;
    public static boolean sessionStatsSessionTime = true;
    public static boolean sessionStatsSlumberTickets = true;
    public static boolean sessionStatsTextShadow = false;
    public static boolean sessionStatsResetPending = false;
    public static int sessionStatsBgOpacity = 100;
    public static int sessionStatsScale = 100;
    public static int sessionStatsPosX = 1000;
    public static int sessionStatsPosY = 1000;

    // ---- Design tokens ----
    private static final int COL_BG = 0xFF000000;
    private static final int COL_SURFACE = 0xFF0D0D10;
    private static final int COL_BORDER = 0xFF1F1F24;
    private static final int COL_TEXT = 0xFFFFFFFF;
    private static final int COL_MUTED = 0xFF8E8E93;
    private static final int COL_ON = 0xFF10B981;
    private static final int COL_OFF = 0xFFEF4444;
    private static final int COL_TRACK = 0xFF222226;
    private static final int COL_HEADER = 0xFF08080A;
    private static final int RADIUS = 4; // visual: drawn as soft rects (MC has no real radius)

    private static final String VERSION = "v1.8";
    private static final String[] TABS = {"ANTICHEAT", "UTILS", "OVERLAY", "CHAT", "SESSION", "SETTINGS", "BLACKCHIFY"};
    private static final String[][] SUBTABS = {
        {"All", "Checks", "Sound"},          // Anticheat
        {"All", "Automation", "World", "HUD"}, // Utils
        {"All", "Columns", "Style"},         // Overlay
        {"All", "Thresholds"},               // Chat
        {"All", "Rows", "Display"},          // Session
        {"All", "API", "Theme"},             // Settings
        {"All", "Hold RD", "Quickbuy"}       // Blackchify
    };

    private int selectedTab = 1; // Utils
    private int selectedSub = 0;
    private String searchQuery = "";
    private boolean searchFocused = false;
    private int contentScroll = 0;
    private int winX, winY, winW, winH;
    private static avn cachedFontRenderer = null;

    // Expanded module ids (accordion)
    private final java.util.HashSet expanded = new java.util.HashSet();

    // Hit rects rebuilt each frame
    private final List hitTabs = new ArrayList();
    private final List hitSubs = new ArrayList();
    private final List hitCards = new ArrayList();
    private int searchX, searchY, searchW, searchH;
    private int contentTop, contentBottom, contentLeft, contentRight;

    private static class Hit {
        int x, y, w, h, id;
        Hit(int x, int y, int w, int h, int id) { this.x = x; this.y = y; this.w = w; this.h = h; this.id = id; }
        boolean contains(int mx, int my) { return mx >= x && my >= y && mx < x + w && my < y + h; }
    }

    private static class Module {
        final String id;
        final String name;
        final String desc;
        final String tab;      // ANTICHEAT / UTILS / ...
        final String sub;      // Automation / World / ...
        final String field;    // static boolean field name on this class
        Module(String id, String name, String desc, String tab, String sub, String field) {
            this.id = id; this.name = name; this.desc = desc;
            this.tab = tab; this.sub = sub; this.field = field;
        }
    }

    private static final Module[] MODULES = {
        new Module("ac", "Anticheat", "Flag suspicious movement / combat patterns", "ANTICHEAT", "Checks", "anticheat"),
        new Module("ac_sound", "Flag Sound", "Play a sound when a check flags", "ANTICHEAT", "Sound", "ac_flagsound"),
        new Module("ac_ab", "AutoBlock Check", "Detect autoblock patterns", "ANTICHEAT", "Checks", "ac_autoblock"),
        new Module("ac_ls", "Legit Scaffold", "Detect legit scaffold patterns", "ANTICHEAT", "Checks", "ac_legitscaff"),
        new Module("ac_sc", "Scaffold A", "Detect keep-y / scaffold A", "ANTICHEAT", "Checks", "ac_scaffold"),
        new Module("ac_scb", "Scaffold B", "Detect flat scaffold", "ANTICHEAT", "Checks", "ac_scaffoldb"),
        new Module("ac_ns", "NoSlow", "Detect noslow", "ANTICHEAT", "Checks", "ac_noslow"),

        new Module("autowho", "AutoWho", "Run /who automatically on game start", "UTILS", "Automation", "autoWho"),
        new Module("party", "Party Detector", "Detect party join / leave cues", "UTILS", "Automation", "partyDetector"),
        new Module("pq", "Party Queue", "Detect party queue messages", "UTILS", "Automation", "partyQueueDetector"),
        new Module("ndenick", "Number Denicker", "Resolve number nicks via Vega", "UTILS", "Automation", "numberDenicker"),
        new Module("autogl", "Auto GL", "Send GL message at game start", "UTILS", "Automation", "autoGL"),
        new Module("fastbuy", "Fast Buy", "Speed up shop interactions", "UTILS", "Automation", "fastBuy"),
        new Module("chb", "Colored Hitboxes", "Team-colored player hitboxes", "UTILS", "World", "coloredHitboxes"),
        new Module("dhb", "Dragon Hitbox", "Ender dragon hitbox + health bar", "UTILS", "World", "dragonHitboxes"),
        new Module("fhb", "Fireball Hitbox", "Fireball outline with MC color", "UTILS", "World", "fireballHitboxes"),
        new Module("shot", "Shot Distance", "Show bow shot distance in chat", "UTILS", "HUD", "arrowDistance"),
        new Module("beddc", "Bed DC Timer", "Bedwars disconnect timers", "UTILS", "HUD", "bedDisconnectTimer"),
        new Module("trade", "Trade Indicator", "Target HP trade HUD", "UTILS", "HUD", "tradeIndicator"),

        new Module("tab", "Tab Overlay", "Custom tab stats overlay", "OVERLAY", "All", "tabOverlay"),
        new Module("chato", "Chat Overlay", "Announce strong players in chat", "CHAT", "All", "chatOverlay"),
        new Module("igteam", "Ignore Teammates", "Skip teammate chat / nick lines", "CHAT", "All", "ignoreTeammates"),
        new Module("sess", "Session Stats", "Session HUD for Bedwars", "SESSION", "All", "sessionStats"),
        new Module("holdrd", "Hold RD", "Hold right-click dig helper", "BLACKCHIFY", "Hold RD", "holdRdEnabled"),
        new Module("qb", "Quickbuy", "Hotkey bedwars quick buy", "BLACKCHIFY", "Quickbuy", "quickbuyEnabled"),
    };

    // ---- State helpers (reflection for toggles) ----
    private static boolean getBool(String field) {
        try {
            Field f = FrenchifyGui5.class.getField(field);
            return f.getBoolean(null);
        } catch (Throwable t) { return false; }
    }
    private static void setBool(String field, boolean v) {
        try {
            Field f = FrenchifyGui5.class.getField(field);
            f.setBoolean(null, v);
        } catch (Throwable t) {}
    }
    private static void toggleBool(String field) { setBool(field, !getBool(field)); }

    // Stubs required by JNI when this class becomes the active GUI
    public static void setOverlayGamemodeActive(String mode) {
        if (mode != null && mode.length() > 0) overlayGamemodeActive = mode;
    }
    public static void setOverlayGamemodeEdit(String mode) {
        if (mode != null && mode.length() > 0) overlayGamemodeEdit = mode;
    }
    public static void loadOverlayColumnsForEditMode() {}
    public static void snapshotOverlayColumnsEditMode() {}
    public static String getOverlayColumnsConfig() { return ""; }
    public static String getOverlayColumnsBedwars() { return ""; }
    public static String getOverlayColumnsSkywars() { return ""; }
    public static String getOverlayColumnsDuel() { return ""; }
    public static String getOverlayColumnsBedwarsduels() { return ""; }
    public static String getOverlayColumnsMurdermystery() { return ""; }
    public static void loadAllOverlayColumnsFromToggles(String a, String b, String c, String d, String e) {}
    public static void setOverlayColumnsFromConfig(String cfg) {}
    public static String serializeQuickbuyBinds() { return ""; }
    public static void applyQuickbuyBinds(String raw) {}
    public static void setQuickbuyBinds(String s) {}
    public static void applyQuickbuyBindsFromField() {}
    public static boolean isHoldRdHotkeyDown() { return holdRdEnabled && Keyboard.isKeyDown(holdRdKeyCode); }
    public static boolean isQuickbuyKeyDown(int index) { return false; }

    private avn resolveFontRenderer() {
        if (cachedFontRenderer != null) return cachedFontRenderer;
        try {
            Class mcCls = Class.forName("ave");
            Method getMc = mcCls.getMethod("A");
            Object mc = getMc.invoke(null);
            if (mc != null) {
                Field[] fields = mcCls.getDeclaredFields();
                for (int i = 0; i < fields.length; i++) {
                    Field f = fields[i];
                    if (f.getType() != null && "avn".equals(f.getType().getName())) {
                        f.setAccessible(true);
                        Object v = f.get(mc);
                        if (v instanceof avn) {
                            cachedFontRenderer = (avn) v;
                            return cachedFontRenderer;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private void drawText(String text, int x, int y, int color) {
        avn fr = resolveFontRenderer();
        if (fr != null && text != null) this.c(fr, text, x, y, color);
    }

    private void fill(int x1, int y1, int x2, int y2, int color) {
        avp.a(x1, y1, x2, y2, color);
    }

    private void stroke(int x, int y, int w, int h, int color) {
        fill(x, y, x + w, y + 1, color);
        fill(x, y + h - 1, x + w, y + h, color);
        fill(x, y, x + 1, y + h, color);
        fill(x + w - 1, y, x + w, y + h, color);
    }

    private void card(int x, int y, int w, int h) {
        fill(x, y, x + w, y + h, COL_SURFACE);
        stroke(x, y, w, h, COL_BORDER);
    }

    private void drawToggle(int x, int y, int w, int h, boolean on, int mouseX, int mouseY) {
        int bg = on ? COL_ON : COL_OFF;
        fill(x, y, x + w, y + h, bg);
        String label = on ? "ON" : "OFF";
        avn fr = resolveFontRenderer();
        int tw = fr != null ? fr.a(label) : 16;
        drawText(label, x + (w - tw) / 2, y + (h - 8) / 2, COL_TEXT);
    }

    private boolean matchesSearch(Module m) {
        if (searchQuery == null || searchQuery.length() == 0) return true;
        String q = searchQuery.toLowerCase();
        return m.name.toLowerCase().indexOf(q) >= 0
            || m.desc.toLowerCase().indexOf(q) >= 0
            || m.id.toLowerCase().indexOf(q) >= 0;
    }

    private boolean matchesTab(Module m) {
        if (selectedTab < 0 || selectedTab >= TABS.length) return false;
        if (!m.tab.equals(TABS[selectedTab])) return false;
        String[] subs = SUBTABS[selectedTab];
        if (selectedSub <= 0) return true; // All
        if (selectedSub >= subs.length) return true;
        return m.sub.equals(subs[selectedSub]);
    }

    private List visibleModules() {
        List out = new ArrayList();
        for (int i = 0; i < MODULES.length; i++) {
            Module m = MODULES[i];
            if (matchesTab(m) && matchesSearch(m)) out.add(m);
        }
        return out;
    }

    private int cardHeight(Module m) {
        boolean on = getBool(m.field);
        boolean open = on && expanded.contains(m.id);
        if (!open) return 52;
        // Extra space for advanced controls (hitbox thickness, fireball color, etc.)
        if ("chb".equals(m.id) || "fhb".equals(m.id) || "qb".equals(m.id)) return 110;
        return 78;
    }

    public void b() {
        super.b();
        this.winW = 520;
        this.winH = 320;
        this.winX = (this.l - winW) / 2;
        this.winY = (this.m - winH) / 2;
        contentScroll = 0;
        searchFocused = false;
    }

    public void a(int mouseX, int mouseY, float f) {
        this.c(); // darken background
        hitTabs.clear();
        hitSubs.clear();
        hitCards.clear();

        // Shell
        fill(winX, winY, winX + winW, winY + winH, COL_BG);
        stroke(winX, winY, winW, winH, COL_BORDER);

        int headerH = 28;
        int subH = 22;
        fill(winX, winY, winX + winW, winY + headerH, COL_HEADER);
        fill(winX, winY + headerH, winX + winW, winY + headerH + 1, COL_BORDER);

        // Brand
        drawText("Frenchify", winX + 10, winY + 10, COL_TEXT);
        drawText(VERSION, winX + 72, winY + 10, COL_MUTED);

        // Tabs (center-left)
        int tabX = winX + 110;
        int tabY = winY + 6;
        for (int i = 0; i < TABS.length; i++) {
            String t = TABS[i];
            avn fr = resolveFontRenderer();
            int tw = fr != null ? fr.a(t) + 10 : 40;
            boolean sel = i == selectedTab;
            if (sel) fill(tabX, tabY, tabX + tw, tabY + 16, COL_SURFACE);
            drawText(t, tabX + 5, tabY + 4, sel ? COL_TEXT : COL_MUTED);
            hitTabs.add(new Hit(tabX, tabY, tw, 16, i));
            tabX += tw + 2;
        }

        // Search
        searchW = 110;
        searchH = 16;
        searchX = winX + winW - searchW - 10;
        searchY = winY + 6;
        fill(searchX, searchY, searchX + searchW, searchY + searchH, COL_SURFACE);
        stroke(searchX, searchY, searchW, searchH, searchFocused ? COL_TEXT : COL_BORDER);
        String sq = (searchQuery == null || searchQuery.length() == 0)
            ? (searchFocused ? "" : "Search  /")
            : searchQuery;
        drawText(sq, searchX + 5, searchY + 4, (searchQuery == null || searchQuery.length() == 0) ? COL_MUTED : COL_TEXT);

        // Sub-bar
        int subY = winY + headerH + 4;
        fill(winX, winY + headerH + 1, winX + winW, winY + headerH + 1 + subH, COL_BG);
        int sx = winX + 10;
        String[] subs = SUBTABS[selectedTab];
        for (int i = 0; i < subs.length; i++) {
            String s = subs[i];
            avn fr = resolveFontRenderer();
            int tw = fr != null ? fr.a(s) + 12 : 36;
            boolean sel = i == selectedSub;
            drawText(s, sx + 4, subY + 5, sel ? COL_TEXT : COL_MUTED);
            if (sel) fill(sx, subY + subH - 2, sx + tw, subY + subH - 1, COL_ON);
            hitSubs.add(new Hit(sx, subY, tw, subH, i));
            sx += tw + 6;
        }
        fill(winX, winY + headerH + 1 + subH, winX + winW, winY + headerH + 2 + subH, COL_BORDER);

        // Content grid
        contentLeft = winX + 8;
        contentRight = winX + winW - 8;
        contentTop = winY + headerH + subH + 6;
        contentBottom = winY + winH - 8;
        int contentW = contentRight - contentLeft;
        int colGap = 8;
        int cols = 2;
        int cardW = (contentW - colGap) / cols;

        List mods = visibleModules();
        int cursorY = contentTop - contentScroll;
        int col = 0;
        int rowMaxH = 0;

        for (int i = 0; i < mods.size(); i++) {
            Module m = (Module) mods.get(i);
            int ch = cardHeight(m);
            int cx = contentLeft + col * (cardW + colGap);
            int cy = cursorY;

            if (cy + ch >= contentTop && cy <= contentBottom) {
                drawModuleCard(m, cx, cy, cardW, ch, mouseX, mouseY);
                hitCards.add(new Hit(cx, cy, cardW, ch, i));
            }

            if (ch > rowMaxH) rowMaxH = ch;
            col++;
            if (col >= cols) {
                col = 0;
                cursorY += rowMaxH + colGap;
                rowMaxH = 0;
            }
        }

        super.a(mouseX, mouseY, f);
    }

    private void drawModuleCard(Module m, int x, int y, int w, int h, int mouseX, int mouseY) {
        boolean on = getBool(m.field);
        boolean open = on && expanded.contains(m.id);
        card(x, y, w, h);

        drawText(m.name, x + 8, y + 8, COL_TEXT);
        drawText(m.desc, x + 8, y + 20, COL_MUTED);

        int tw = 34;
        int th = 14;
        int tx = x + w - tw - 8;
        int ty = y + 10;
        drawToggle(tx, ty, tw, th, on, mouseX, mouseY);

        if (open) {
            fill(x + 8, y + 38, x + w - 8, y + 39, COL_BORDER);
            drawText("Options", x + 8, y + 44, COL_MUTED);
            if ("chb".equals(m.id)) {
                drawText("Thickness: " + hitboxThickness + "px", x + 8, y + 58, COL_TEXT);
                drawText("[use Utils settings for full controls in V2]", x + 8, y + 72, COL_MUTED);
            } else if ("fhb".equals(m.id)) {
                drawText("Color: §" + fireballHitboxColor + "■■■", x + 8, y + 58, COL_TEXT);
            } else if ("qb".equals(m.id)) {
                drawText("Delay: " + quickbuyDelayMs + "ms", x + 8, y + 58, COL_TEXT);
            } else {
                drawText("Enabled", x + 8, y + 58, COL_ON);
            }
        }
    }

    protected void a(int mouseX, int mouseY, int btn) {
        if (btn != 0) { super.a(mouseX, mouseY, btn); return; }

        if (mouseX >= searchX && mouseY >= searchY && mouseX < searchX + searchW && mouseY < searchY + searchH) {
            searchFocused = true;
                    return;
                }
        searchFocused = false;

        for (int i = 0; i < hitTabs.size(); i++) {
            Hit h = (Hit) hitTabs.get(i);
            if (h.contains(mouseX, mouseY)) {
                selectedTab = h.id;
                selectedSub = 0;
                contentScroll = 0;
                return;
            }
        }
        for (int i = 0; i < hitSubs.size(); i++) {
            Hit h = (Hit) hitSubs.get(i);
            if (h.contains(mouseX, mouseY)) {
                selectedSub = h.id;
                contentScroll = 0;
                return;
            }
        }

        List mods = visibleModules();
        for (int i = 0; i < hitCards.size(); i++) {
            Hit h = (Hit) hitCards.get(i);
            if (!h.contains(mouseX, mouseY)) continue;
            if (h.id < 0 || h.id >= mods.size()) continue;
            Module m = (Module) mods.get(h.id);

            int tw = 34, th = 14;
            int tx = h.x + h.w - tw - 8;
            int ty = h.y + 10;
            if (mouseX >= tx && mouseY >= ty && mouseX < tx + tw && mouseY < ty + th) {
                toggleBool(m.field);
                if (getBool(m.field)) expanded.add(m.id);
                else expanded.remove(m.id);
            return;
        }
            // Click body toggles accordion if already on
            if (getBool(m.field)) {
                if (expanded.contains(m.id)) expanded.remove(m.id);
                else expanded.add(m.id);
            } else {
                setBool(m.field, true);
                expanded.add(m.id);
            }
                return;
        }

        super.a(mouseX, mouseY, btn);
    }

    protected void a(char typed, int key) {
        if (searchFocused) {
            if (key == Keyboard.KEY_ESCAPE) { searchFocused = false; return; }
            if (key == Keyboard.KEY_BACK && searchQuery.length() > 0) {
                searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
                return;
            }
            if (typed >= 32 && typed < 127 && searchQuery.length() < 32) {
                searchQuery = searchQuery + typed;
            return;
        }
        }
        if (key == Keyboard.KEY_SLASH && !searchFocused) {
            searchFocused = true;
            return;
        }
        if (key == Keyboard.KEY_ESCAPE) {
            try {
                Class mcCls = Class.forName("ave");
                Object mc = mcCls.getMethod("A").invoke(null);
                Field f = null;
                Field[] fields = mcCls.getDeclaredFields();
                for (int i = 0; i < fields.length; i++) {
                    if (fields[i].getType() != null && "axu".equals(fields[i].getType().getName())) {
                        f = fields[i]; break;
                    }
                }
                if (f != null) { f.setAccessible(true); f.set(mc, null); }
            } catch (Throwable ignored) {}
            return;
        }
        super.a(typed, key);
    }

    public void k() {
        super.k();
        int wheel = Mouse.getDWheel();
        if (wheel != 0) {
            contentScroll -= (wheel > 0 ? 24 : -24);
            if (contentScroll < 0) contentScroll = 0;
        }
    }
}
