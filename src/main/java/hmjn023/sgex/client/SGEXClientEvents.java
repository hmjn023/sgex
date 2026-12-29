package hmjn023.sgex.client;

import hmjn023.sgex.menu.SGEXMenuTypes;
import hmjn023.sgex.client.screen.FluidTransmuterScreen;
import hmjn023.sgex.client.screen.GearWorkbenchScreen;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

public final class SGEXClientEvents {
    private SGEXClientEvents() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(SGEXClientEvents::registerMenuScreens);
    }

    public static void registerMenuScreens(RegisterMenuScreensEvent event) {
        event.register(SGEXMenuTypes.GEAR_WORKBENCH.get(), GearWorkbenchScreen::new);
        event.register(SGEXMenuTypes.FLUID_TRANSMUTER.get(), FluidTransmuterScreen::new);
    }
}
