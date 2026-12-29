package hmjn023.sgex.trait;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Supplier;

/** The base value at the start of one Silent Gear attack-trait calculation. */
public final class TraitAttackDamageContext {
    private static final ThreadLocal<Deque<Attack>> ATTACKS = ThreadLocal.withInitial(ArrayDeque::new);

    private TraitAttackDamageContext() {
    }

    public static <T> T withAttack(float baseDamage, boolean melee, Supplier<T> action) {
        Deque<Attack> attacks = ATTACKS.get();
        attacks.push(new Attack(baseDamage, melee));
        try {
            return action.get();
        } finally {
            attacks.pop();
            if (attacks.isEmpty()) {
                ATTACKS.remove();
            }
        }
    }

    public static float baseDamageOr(float fallback) {
        Deque<Attack> attacks = ATTACKS.get();
        return attacks.isEmpty() ? fallback : attacks.peek().baseDamage();
    }

    public static boolean isMeleeOrUnspecified() {
        Deque<Attack> attacks = ATTACKS.get();
        return attacks.isEmpty() || attacks.peek().melee();
    }

    private record Attack(float baseDamage, boolean melee) {
    }
}
