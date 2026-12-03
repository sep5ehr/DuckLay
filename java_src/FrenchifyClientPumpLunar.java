/**
 * Runs Frenchify JNI logic on the Minecraft client thread (Lunar/MCP).
 */
public class FrenchifyClientPump implements Runnable {
    @Override
    public void run() {
        nativeClientPump();
    }

    private static native void nativeClientPump();
}
