/**
 * Hooks GuiIngame.renderGameOverlay — session HUD on scoreboard layer via Java draw.
 */
public class FrenchifyIngameGui extends avo {
    private final ave mcInstance;

    public FrenchifyIngameGui(ave mc) {
        super(mc);
        this.mcInstance = mc;
    }

    @Override
    public void a(float partialTicks) {
        super.a(partialTicks);
        nativeSessionStatsTick();
        FrenchifySessionHud.draw(mcInstance);
    }

    private static native void nativeSessionStatsTick();
}
