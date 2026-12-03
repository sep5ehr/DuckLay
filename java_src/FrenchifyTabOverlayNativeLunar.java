import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.gui.GuiPlayerTabOverlay;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreObjective;

public class FrenchifyTabOverlayNative extends GuiPlayerTabOverlay {
    public static boolean enabled = true;

    public FrenchifyTabOverlayNative(Minecraft mc, GuiIngame guiIngame) {
        super(mc, guiIngame);
    }

    @Override
    public void renderPlayerlist(int width, Scoreboard scoreboard, ScoreObjective objective) {
        if (!enabled) {
            super.renderPlayerlist(width, scoreboard, objective);
            return;
        }
        nativeRenderCustomTab();
    }

    private static native void nativeRenderCustomTab();
}
