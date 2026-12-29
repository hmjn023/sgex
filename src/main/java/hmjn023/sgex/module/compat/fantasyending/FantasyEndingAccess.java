package hmjn023.sgex.module.compat.fantasyending;

import net.minecraft.core.Holder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.function.Supplier;

/** Resolve the optional Fantasy Ending API once, after the mod presence check. */
public final class FantasyEndingAccess {
    private static final Class<?> ATTRIBUTES = type("common.attribute.ModAttributes");
    private static final Class<?> DELTA = type("util.entity.EntityASMUtil");
    private static final Class<?> DAMAGE = type("common.damagesource.ModDamageSources");
    private static final Class<?> HURT = type("util.entity.EntityActuallyHurt");
    private static final Class<?> ARMOR = type("common.items.armor.FantasyEndingArmorItem");
    private static final Class<?> CAPS = type("common.capability.ModCapabilities");
    private static final Class<?> SHIELD = type("common.capability.entity.runic.IRunicShieldCapability");

    public static final Holder<Attribute> FE_DAMAGE = attribute("FANTASY_ENDING_DAMAGE");
    public static final Holder<Attribute> DS_DAMAGE = attribute("DREAM_SHADOW_DAMAGE");
    public static final Holder<Attribute> FE_RESISTANCE = attribute("FANTASY_ENDING_DAMAGE_RESISTANCE");
    static final Holder<Attribute> DS_RESISTANCE = attribute("DREAM_SHADOW_DAMAGE_RESISTANCE");
    static final Holder<Attribute> MAGIC_RESISTANCE = attribute("MAGIC_DAMAGE_RESISTANCE");
    static final Holder<Attribute> VOID_RESISTANCE = attribute("VOID_DAMAGE_RESISTANCE");
    public static final Holder<Attribute> EVASION = attribute("EVASION");
    public static final Holder<Attribute> FANTASY_SPELL_POWER = attribute("FANTASY_SPELL_POWER");

    private static final Method GET_DELTA = method(DELTA, "getHealthDelta", LivingEntity.class);
    private static final Method SET_DELTA = method(DELTA, "setHealthDelta", LivingEntity.class, float.class);
    private static final Method ADD_DELTA = method(DELTA, "addDelta", LivingEntity.class, float.class);
    private static final Method RESPAWN_XP = method(ARMOR, "getRespawnXP", Player.class);
    private static final Method FE_SOURCE = method(DAMAGE, "causeDeathFeDamage", Entity.class);
    private static final Method DS_SOURCE = method(DAMAGE, "causeDeathDsDamage", Entity.class);
    private static final Method APPLY = method(HURT, "actuallyHurt", DamageSource.class, float.class, boolean.class);
    private static final Constructor<?> HURT_TARGET;
    private static final Object SHIELD_TYPE = field(CAPS, "FE_SHIELD_EC");
    private static final Method CAPABILITY = method(CAPS, "getCapability", Entity.class, Supplier.class);

    static {
        try {
            HURT_TARGET = HURT.getConstructor(LivingEntity.class);
        } catch (NoSuchMethodException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private FantasyEndingAccess() {}

    private static Class<?> type(String name) {
        try {
            return Class.forName("com.mega.uom." + name, false, FantasyEndingAccess.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private static Method method(Class<?> owner, String name, Class<?>... parameters) {
        try {
            return owner.getMethod(name, parameters);
        } catch (NoSuchMethodException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private static Object field(Class<?> owner, String name) {
        try {
            return owner.getField(name).get(null);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    @SuppressWarnings("unchecked")
    private static Holder<Attribute> attribute(String name) {
        return (Holder<Attribute>) field(ATTRIBUTES, name);
    }

    private static Object invoke(Method method, Object receiver, Object... args) {
        try {
            return method.invoke(receiver, args);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException runtime) throw runtime;
            if (e.getCause() instanceof Error error) throw error;
            throw new IllegalStateException(method.toString(), e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(method.toString(), e);
        }
    }

    static boolean isArmor(Object item) {
        return ARMOR.isInstance(item);
    }

    static float getRespawnXP(Player player) {
        return (float) invoke(RESPAWN_XP, null, player);
    }

    public static float getHealthDelta(LivingEntity entity) {
        return (float) invoke(GET_DELTA, null, entity);
    }

    public static void setHealthDelta(LivingEntity entity, float value) {
        invoke(SET_DELTA, null, entity, value);
    }

    static void addDelta(LivingEntity entity, float value) {
        invoke(ADD_DELTA, null, entity, value);
    }

    static DamageSource dreamShadowSource(Entity attacker) {
        return (DamageSource) invoke(DS_SOURCE, null, attacker);
    }

    static void hurt(LivingEntity target, Entity attacker, float amount) {
        try {
            var source = (DamageSource) invoke(FE_SOURCE, null, attacker);
            invoke(APPLY, HURT_TARGET.newInstance(target), source, amount, true);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot create Fantasy Ending damage handler", e);
        }
    }

    public static Shield shield(Player player) {
        Object value = invoke(CAPABILITY, null, player, SHIELD_TYPE);
        return value == null ? null : new Shield(value);
    }

    public record Shield(Object value) {
        private static final Method RESISTANCE = method(SHIELD, "getDamageResistance");
        private static final Method COOLDOWN = method(SHIELD, "getPerCooldowns");
        private static final Method LEVEL = method(SHIELD, "getLevel");
        private static final Method SET_LIFETIME = method(SHIELD, "setMaxLifeTime", long.class);
        private static final Method SET_COOLDOWN = method(SHIELD, "setPerCooldowns", int.class);
        private static final Method SET_RESISTANCE = method(SHIELD, "setDamageResistance", float.class);
        private static final Method SET_OUT = method(SHIELD, "setOutResistance", float.class);
        private static final Method SET_SPAWN = method(SHIELD, "setSpawnRunic", boolean.class);
        private static final Method SET_LEVEL = method(SHIELD, "setLevel", short.class);

        public float getDamageResistance() {
            return (float) invoke(RESISTANCE, value);
        }

        public int getPerCooldowns() {
            return (int) invoke(COOLDOWN, value);
        }

        void configure(int cooldown, float resistance, float outResistance, int pieces) {
            invoke(SET_LIFETIME, value, 1L + 1024 * 20);
            invoke(SET_COOLDOWN, value, cooldown);
            invoke(SET_RESISTANCE, value, resistance);
            invoke(SET_OUT, value, outResistance);
            invoke(SET_SPAWN, value, false);
            invoke(SET_LEVEL, value, (short) Math.max((short) invoke(LEVEL, value), 1000 * pieces));
        }
    }
}
