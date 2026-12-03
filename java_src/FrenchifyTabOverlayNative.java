public class FrenchifyTabOverlayNative extends awh {
    public static boolean enabled = true;

    public FrenchifyTabOverlayNative(ave mc, avo guiIngame) {
        super(mc, guiIngame);
    }

    @Override
    public void a(int width, auo scoreboard, auk objective) {
        if (!enabled) {
            super.a(width, scoreboard, objective);
            return;
        }
        nativeRenderCustomTab();
    }

    private static native void nativeRenderCustomTab();
}
