package hmjn023.sgex.util;

/** Prevent optional mining integrations from recursively triggering one another. */
public final class AreaMiningGuard {
    private static final ThreadLocal<Boolean> ACTIVE = ThreadLocal.withInitial(() -> false);

    private AreaMiningGuard() {
    }

    public static boolean isActive() {
        return ACTIVE.get();
    }

    public static void enter() {
        ACTIVE.set(true);
    }

    public static void exit() {
        ACTIVE.remove();
    }
}
