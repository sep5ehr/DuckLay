
import java.lang.reflect.Field;

/**
 * Session HUD drawn with vanilla Gui/FontRenderer (scoreboard layer, no native GL).
 */
public final class FrenchifySessionHud {
    public static boolean enabled;
    public static int bgOpacity = 100;
    public static boolean textShadow;
    public static float scale = 1.0f;
    public static float startX;
    public static float startY;
    public static float endX;
    public static float endY;
    public static float baseWidth;
    public static float baseHeight;
    public static String[] rows = new String[0];

    private FrenchifySessionHud() {}

    public static void draw(ave mc) {
        if (!enabled || mc == null) return;

        avn fr = getFontRenderer(mc);

        if (fr == null || rows == null || rows.length == 0) return;
        if (baseWidth <= 0.0f || baseHeight <= 0.0f) return;

        nativePrepareDraw();

        float s = scale;
        if (s < 0.5f) s = 0.5f;
        if (s > 1.5f) s = 1.5f;

        int alpha = bgOpacity;
        if (alpha < 0) alpha = 0;
        if (alpha > 255) alpha = 255;

        bfl.E();
        bfl.b(endX, endY, 0.0f);
        bfl.a(s, s, 1.0f);
        bfl.b(-baseWidth, -baseHeight, 0.0f);

        avp.a(0, 0, (int) baseWidth, (int) baseHeight, alpha << 24);

        float pad = 2.0f;
        float lineH = 11.0f;
        float y = pad;

        for (int i = 0; i < rows.length; i++) {
            String row = rows[i];

            if (row == null || row.isEmpty()) {
                y += lineH;
                continue;
            }

            int w = fr.a(row);
            float x = baseWidth - w - pad;

            nativeDrawText(row, x, y, textShadow);
            y += lineH;
        }

        bfl.F();
    }

    /**
     * Finds the FontRenderer without depending on an obfuscated field name.
     */
    private static avn getFontRenderer(ave mc) {
        try {
            for (Class<?> type = mc.getClass();
                 type != null && type != Object.class;
                 type = type.getSuperclass()) {

                for (Field field : type.getDeclaredFields()) {
                    if (!avn.class.isAssignableFrom(field.getType())) {
                        continue;
                    }

                    field.setAccessible(true);

                    Object value = field.get(mc);

                    if (value != null) {
                        return (avn) value;
                    }
                }
            }
        } catch (Exception ignored) {
        }

        return null;
    }

    private static native void nativePrepareDraw();

    private static native void nativeDrawText(
        String row,
        float x,
        float y,
        boolean shadow
    );
}
