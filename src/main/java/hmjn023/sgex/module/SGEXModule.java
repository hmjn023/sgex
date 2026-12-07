package hmjn023.sgex.module;

import net.neoforged.bus.api.IEventBus;

public interface SGEXModule {
    void initialize(IEventBus modEventBus, IEventBus neoForgeEventBus);

    default void initializeClient(IEventBus modEventBus) {
    }
}
