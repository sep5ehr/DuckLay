/**
 * Hooks RenderGlobal.renderEntities — called while the world is still being drawn (correct GL state).
 * Obfuscated names: 1.8.9 MCP
 */
public class FrenchifyRenderGlobal extends bfr {
    public FrenchifyRenderGlobal(ave mc) {
        super(mc);
    }

    @Override
    public void a(pk entity, bia camera, float partialTicks) {
        super.a(entity, camera, partialTicks);
        nativeAfterRenderEntities();
    }

    private static native void nativeAfterRenderEntities();
}
