public class FrenchifyGuiNewChat extends avt {
    public final avt delegate;

    public FrenchifyGuiNewChat(ave mc, avt delegate) {
        super(mc);
        this.delegate = delegate;
    }

    @Override
    public void a(eu component) {
        if (component != null && nativeShouldSuppressIncomingChat(component)) {
            nativeOnIncomingChat(component);
            return;
        }
        delegate.a(component);
        if (component != null) {
            nativeOnIncomingChat(component);
        }
    }

    @Override
    public void a(int updateCounter) {
        delegate.a(updateCounter);
    }

    @Override
    public void a(eu component, int chatLineId) {
        delegate.a(component, chatLineId);
    }

    @Override
    public void a(String message) {
        delegate.a(message);
    }

    @Override
    public eu a(int mouseX, int mouseY) {
        return delegate.a(mouseX, mouseY);
    }

    @Override
    public void b() {
        delegate.b();
    }

    @Override
    public void b(int chatLineId) {
        delegate.b(chatLineId);
    }

    @Override
    public java.util.List c() {
        return delegate.c();
    }

    @Override
    public void d() {
        delegate.d();
    }

    @Override
    public boolean e() {
        return delegate.e();
    }

    @Override
    public int f() {
        return delegate.f();
    }

    @Override
    public int g() {
        return delegate.g();
    }

    @Override
    public float h() {
        return delegate.h();
    }

    @Override
    public void i() {
        delegate.i();
    }

    @Override
    public void j(int amount) {
        delegate.j(amount);
    }

    @Override
    public int k() {
        return delegate.k();
    }

    private static native void nativeOnIncomingChat(Object chatComponent);

    private static native boolean nativeShouldSuppressIncomingChat(Object chatComponent);
}
