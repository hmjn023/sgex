package hmjn023.sgex.client;

import hmjn023.sgex.SGEX;
import hmjn023.sgex.module.compat.jei.JeiVisualCheck;
import hmjn023.sgex.block.SGEXBlocks;
import hmjn023.sgex.data.CoreAttachment;
import hmjn023.sgex.data.CoreInstallMode;
import hmjn023.sgex.data.InstalledCores;
import hmjn023.sgex.module.compat.slashblade.SlashBladeVisualCheck;
import hmjn023.sgex.module.compat.tacz.TaCZVisualCheck;
import hmjn023.sgex.registry.SGEXCreativeTabs;
import hmjn023.sgex.registry.SGEXDataComponents;
import hmjn023.sgex.util.CoreHelper;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.armortrim.ArmorTrim;
import net.minecraft.world.item.armortrim.TrimMaterial;
import net.minecraft.world.item.armortrim.TrimPattern;
import net.minecraft.world.item.armortrim.TrimPatterns;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.silentchaos512.gear.api.util.DataResource;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.gear.part.PartInstance;
import net.silentchaos512.gear.item.GearItemSet;
import net.silentchaos512.gear.setup.GearItemSets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.List;
import java.util.Optional;

/**
 * Automated client-side visual verification harness (including all compat modules when forced).
 * Only active when launched with {@code -Dsgex.visualVerify=true}.
 */
@EventBusSubscriber(modid = SGEX.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class SGEXVisualVerifier {
    private static final Logger LOGGER = LoggerFactory.getLogger("sgex");
    private static final boolean ENABLED = Boolean.getBoolean("sgex.visualVerify");

    private static int tickCounter = 0;
    private static int stage = 0;
    private static boolean done = false;

    private SGEXVisualVerifier() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!ENABLED || done) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        mc.options.pauseOnLostFocus = false;
        if (mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) {
            mc.setScreen(null);
        }

        tickCounter++;
        try {
            if (Boolean.getBoolean("sgex.verifyWorkbench")) {
                verifyWorkbench(mc);
                return;
            }
            if (Boolean.getBoolean("sgex.verifyJei") && tickCounter >= 78) {
                int elapsed = tickCounter - 78;
                int interval = Boolean.getBoolean("sgex.verifyCores") ? 7 : 14;
                int index = elapsed / interval;
                if (index >= JeiVisualCheck.STEPS.size()) {
                    finish(mc);
                    return;
                }
                String path = JeiVisualCheck.STEPS.get(index);
                if (elapsed % interval == 0) {
                    try {
                        JeiVisualCheck.show(path);
                    } catch (RuntimeException failure) {
                        org.slf4j.LoggerFactory.getLogger("sgex").error("JEI route failed: " + path, failure);
                        mc.setScreen(null);
                    }
                }
                if (elapsed % interval == interval - 3) takeShot(mc, "jei_" + path + ".png");
                return;
            }
            if (stage == 0 && tickCounter == 40) {
                CreativeModeInventoryScreen screen = new CreativeModeInventoryScreen(
                        mc.player,
                        mc.player.connection.enabledFeatures(),
                        mc.options.operatorItemsTab().get()
                );
                mc.setScreen(screen);
                selectSgexTab(screen);
                stage = 1;
            } else if (stage == 1 && tickCounter == 55) {
                takeShot(mc, "01_compat_creative_tab_top.png");
                if (mc.screen instanceof CreativeModeInventoryScreen screen) {
                    scrollCreativeTab(screen, 1.0F);
                }
                stage = 2;
            } else if (stage == 2 && tickCounter == 70) {
                takeShot(mc, "02_compat_creative_tab_scrolled.png");
                mc.setScreen(null);
                stage = 3;
            } else if (stage == 3 && tickCounter == 78) {
                LOGGER.info("SGEX shader readiness: cosmic={}, trace={}",
                        SGEXShaders.isCosmicReady(), SGEXShaders.isTraceReady());
                mc.player.setXRot(0);
                mc.player.getInventory().selected = 0;
                equipCelestialWingsScene(mc);
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                stage = 4;
            } else if (stage == 4 && tickCounter == 100) {
                LOGGER.info("SGEX visual check: celestial boots={}",
                        SGEXShaders.hasCosmicVisual(mc.player.getItemBySlot(EquipmentSlot.FEET)));
                takeShot(mc, "03_celestial_wings_back.png");
                equipMekaSuitScene(mc);
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                stage = 5;
            } else if (stage == 5 && tickCounter == 125) {
                takeShot(mc, "04_mekasuit_3d_and_hud.png");
                mc.player.getInventory().selected = 0;
                equipDeTraceAndRebuiltScene(mc, SGEXShaders.isCosmicReady() && SGEXShaders.isTraceReady());
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                stage = 6;
            } else if (stage == 6 && tickCounter == 145) {
                if (ModList.get().isLoaded("slashblade")) {
                    takeShot(mc, "05a_original_slashblade.png");
                    mc.options.setCameraType(CameraType.FIRST_PERSON);
                }
            } else if (stage == 6 && tickCounter == 165 && ModList.get().isLoaded("slashblade")) {
                takeShot(mc, "05a_original_first_person.png");
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                mc.player.getInventory().selected = 1;
                // Slot zero otherwise renders as a second sheathed sword on the player's waist.
                var server = mc.getSingleplayerServer();
                var uuid = mc.player.getUUID();
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(uuid);
                    if (player != null) {
                        player.getInventory().setItem(0, ItemStack.EMPTY);
                        player.inventoryMenu.broadcastFullState();
                    }
                });
            } else if (stage == 6 && tickCounter == 185) {
                LOGGER.info("SGEX visual check: trace chest tier={}",
                        SGEXShaders.getTraceTier(mc.player.getItemBySlot(EquipmentSlot.CHEST)));
                takeShot(mc, "05_de_trace_and_rebuilt_gears.png");
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                stage = 7;
            } else if (stage == 7 && tickCounter == 205) {
                if (ModList.get().isLoaded("slashblade")) {
                    takeShot(mc, "05b_slashblade_first_person.png");
                }
                openFluidTransmuter(mc);
                stage = 8;
            } else if (stage == 8 && tickCounter == 225) {
                takeShot(mc, "06_fluid_transmuter_gui.png");
                if (ModList.get().isLoaded("tacz")) {
                    mc.player.closeContainer();
                    mc.player.getInventory().selected = 0;
                    var server = mc.getSingleplayerServer();
                    var uuid = mc.player.getUUID();
                    server.execute(() -> TaCZVisualCheck.equipPair(server.getPlayerList().getPlayer(uuid)));
                    stage = 9;
                } else {
                    finish(mc);
                }
            } else if (stage == 9 && tickCounter == 285) {
                takeShot(mc, "07a_original_gun_first.png");
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                stage = 10;
            } else if (stage == 10 && tickCounter == 310) {
                takeShot(mc, "07b_original_gun_third.png");
                mc.player.getInventory().selected = 1;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                stage = 11;
            } else if (stage == 11 && tickCounter == 370) {
                takeShot(mc, "08a_blitz_gun_first.png");
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                stage = 12;
            } else if (stage == 12 && tickCounter == 395) {
                takeShot(mc, "08b_blitz_gun_third.png");
                finish(mc);
            }
        } catch (Throwable t) {
            LOGGER.error("SGEX Visual Verification error at stage {}", stage, t);
            done = true;
            mc.stop();
        }
    }

    private static int bootsBefore;
    private static int coatingBefore;

    private static void verifyWorkbench(Minecraft mc) {
        if (tickCounter == 40) {
            mc.options.hideGui = true;
            mc.player.setXRot(29);
            mc.player.setYRot(mc.player.getDirection().toYRot());
            mc.getSingleplayerServer().execute(() -> {
                var player = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
                var level = player.serverLevel();
                var pos = player.blockPosition().relative(player.getDirection(), 3);
                var near = player.blockPosition().relative(player.getDirection(), 2);
                if (level.getBlockState(near).is(SGEXBlocks.GEAR_WORKBENCH.get())) level.removeBlock(near, false);
                level.setBlockAndUpdate(pos, SGEXBlocks.GEAR_WORKBENCH.get().defaultBlockState());
                player.getInventory().setItem(0, new ItemStack(SGEXBlocks.GEAR_WORKBENCH.get()));
            });
        } else if (tickCounter == 70) {
            takeShot(mc, "workbench_block.png");
        } else if (tickCounter == 80) {
            mc.options.hideGui = false;
            mc.getSingleplayerServer().execute(() -> {
                var player = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
                var level = player.serverLevel();
                var pos = player.blockPosition().relative(player.getDirection(), 3);
                player.openMenu(level.getBlockState(pos).getMenuProvider(level, pos));
                var boots = visualArmor(GearItemSets.BOOTS, "celestial_core", "eternity_core", "draconium_evolved_core");
                var coating = net.silentchaos512.gear.setup.SgItems.COATING.get().create(
                        MaterialInstance.of(DataResource.material("gold")));
                net.silentchaos512.gear.util.GearData.addUpgradePart(boots, PartInstance.from(coating));
                player.containerMenu.getSlot(0).set(boots);
                player.containerMenu.broadcastChanges();
            });
        } else if (tickCounter == 105 || tickCounter == 135) {
            if (!(mc.player.containerMenu instanceof hmjn023.sgex.menu.GearWorkbenchMenu menu)) {
                throw new IllegalStateException("Missing workbench menu");
            }
            mc.gameMode.handleInventoryButtonClick(menu.containerId, tickCounter == 105
                    ? menu.entries().size() - 1 : hmjn023.sgex.menu.GearWorkbenchMenu.EXTRACT);
        } else if (tickCounter == 125) {
            takeShot(mc, "workbench_select.png");
        } else if (tickCounter == 155) {
            takeShot(mc, "workbench_result.png");
        } else if (tickCounter == 170) {
            if (!mc.player.containerMenu.getSlot(1).hasItem()) throw new IllegalStateException("No recovered item");
            var inventory = mc.player.getInventory();
            bootsBefore = inventory.countItem(mc.player.containerMenu.getSlot(0).getItem().getItem());
            coatingBefore = inventory.countItem(mc.player.containerMenu.getSlot(1).getItem().getItem());
            mc.player.closeContainer();
        } else if (tickCounter == 195) {
            var inventory = mc.player.getInventory();
            if (inventory.countItem(GearItemSets.BOOTS.gearItem()) != bootsBefore + 1
                    || inventory.countItem(net.silentchaos512.gear.setup.SgItems.COATING.get()) != coatingBefore + 1) {
                throw new IllegalStateException("Incorrect return on close");
            }
            LOGGER.info("Workbench close returned one pair of boots and one coating");
            takeShot(mc, "workbench_return.png");
        } else if (tickCounter == 210) {
            finish(mc);
        }
    }

    private static void finish(Minecraft mc) {
        done = true;
        LOGGER.info("SGEX Compat Visual Verification complete. Stopping client.");
        mc.stop();
    }

    private static void selectSgexTab(CreativeModeInventoryScreen screen) {
        try {
            var method = CreativeModeInventoryScreen.class.getDeclaredMethod(
                    "selectTab", net.minecraft.world.item.CreativeModeTab.class);
            method.setAccessible(true);
            method.invoke(screen, SGEXCreativeTabs.SGEX_TAB.get());
        } catch (Throwable t) {
            LOGGER.warn("Could not switch creative tab: {}", t.toString());
        }
    }

    private static void scrollCreativeTab(CreativeModeInventoryScreen screen, float scrollPos) {
        try {
            var scrollField = CreativeModeInventoryScreen.class.getDeclaredField("scrollOffs");
            scrollField.setAccessible(true);
            scrollField.setFloat(screen, scrollPos);
            screen.getMenu().scrollTo(scrollPos);
        } catch (Throwable t) {
            LOGGER.warn("Could not scroll creative tab: {}", t.toString());
        }
    }

    private static ItemStack sgexItem(String path) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(SGEX.MODID, path);
        Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(Items.BARRIER);
        return new ItemStack(item);
    }

    private static ItemStack visualArmor(GearItemSet<?> set, String... corePaths) {
        MaterialInstance material = MaterialInstance.of(DataResource.material(
                ResourceLocation.fromNamespaceAndPath("silentgear", "iron")));
        PartInstance part = PartInstance.from(set.mainPart().create(material));
        ItemStack armor = set.gearItem().construct(List.of(part));
        for (String path : corePaths) {
            ItemStack installed = sgexItem(path);
            if (!installed.is(Items.BARRIER)) {
                armor = CoreHelper.installCore(armor, installed, CoreInstallMode.PROGRESSION).orElse(armor);
            }
        }
        return armor;
    }

    private static CoreAttachment core(String corePath, String familyPath, int level) {
        return new CoreAttachment(
                ResourceLocation.fromNamespaceAndPath(SGEX.MODID, corePath),
                ResourceLocation.fromNamespaceAndPath(SGEX.MODID, familyPath),
                level,
                true,
                true,
                false,
                DataComponentPatch.EMPTY
        );
    }

    private static void equipCelestialWingsScene(Minecraft mc) {
        MinecraftServer server = mc.getSingleplayerServer();
        if (server == null) {
            return;
        }
        server.execute(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayers().stream().findFirst().orElse(null);
            if (sp == null) {
                return;
            }
            sp.setGameMode(GameType.CREATIVE);
            ServerLevel level = sp.serverLevel();
            level.setDayTime(6000L);
            // Move slightly higher in open air so wings & full body are clearly visible
            sp.teleportTo(sp.getX(), Math.max(sp.getY(), 125.0), sp.getZ());
            sp.getAbilities().mayfly = true;
            sp.getAbilities().flying = true;
            sp.onUpdateAbilities();

            var registries = level.registryAccess();
            var trimMaterials = registries.registryOrThrow(Registries.TRIM_MATERIAL);
            var trimPatterns = registries.registryOrThrow(Registries.TRIM_PATTERN);
            Optional<Holder.Reference<TrimMaterial>> infinityTrim = trimMaterials.getHolder(
                    ResourceKey.create(Registries.TRIM_MATERIAL, ResourceLocation.fromNamespaceAndPath(SGEX.MODID, "infinity"))
            );
            Optional<Holder.Reference<TrimPattern>> silencePattern = trimPatterns.getHolder(TrimPatterns.SILENCE);

            CoreAttachment celestial = core("celestial_core", "celestial", 1);

            ItemStack helm = new ItemStack(Items.NETHERITE_HELMET);
            ItemStack chest = new ItemStack(Items.NETHERITE_CHESTPLATE);
            ItemStack legs = new ItemStack(Items.NETHERITE_LEGGINGS);
            ItemStack boots = visualArmor(GearItemSets.BOOTS);
            if (infinityTrim.isPresent() && silencePattern.isPresent()) {
                ArmorTrim trim = new ArmorTrim(infinityTrim.get(), silencePattern.get());
                helm.set(DataComponents.TRIM, trim);
                chest.set(DataComponents.TRIM, trim);
                legs.set(DataComponents.TRIM, trim);
                boots.set(DataComponents.TRIM, trim);
            }
            boots.set(SGEXDataComponents.CORES.get(), new InstalledCores(List.of(celestial)));

            sp.setItemSlot(EquipmentSlot.HEAD, helm);
            sp.setItemSlot(EquipmentSlot.CHEST, chest);
            sp.setItemSlot(EquipmentSlot.LEGS, legs);
            sp.setItemSlot(EquipmentSlot.FEET, boots);
            sp.inventoryMenu.broadcastFullState();

            ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
            sword.set(SGEXDataComponents.CORES.get(), new InstalledCores(List.of(celestial)));
            if (ModList.get().isLoaded("slashblade")) {
                SlashBladeVisualCheck.equipPair(sp);
            } else {
                sp.getInventory().setItem(0, sword);
            }
            sp.getInventory().setItem(2, sgexItem("blitz_gun"));
            sp.getInventory().setItem(3, sgexItem("revival_spellbook"));
            sp.getInventory().setItem(4, sgexItem("meka_edge"));
            sp.getInventory().setItem(5, sgexItem("resonance_gauntlet"));
            sp.getInventory().setItem(6,
                    visualArmor(GearItemSets.HELMET, "catalyst_mekaplate_helmet", "abyssal_core"));
            sp.getInventory().setItem(7, sgexItem("catalyst_mekaplate_helmet"));
            sp.getInventory().setItem(8, sgexItem("eternity_core"));

            // Clear any old block in front so 3rd-person camera is unobstructed, place transmuter at y - 1
            BlockPos front = sp.blockPosition().relative(sp.getDirection(), 2);
            level.removeBlock(front, false);
            BlockPos target = sp.blockPosition().relative(sp.getDirection(), 2).below(1);
            level.setBlockAndUpdate(target, SGEXBlocks.FLUID_TRANSMUTER.get().defaultBlockState());
        });
    }

    private static void equipMekaSuitScene(Minecraft mc) {
        MinecraftServer server = mc.getSingleplayerServer();
        if (server == null) {
            return;
        }
        server.execute(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayers().stream().findFirst().orElse(null);
            if (sp == null) {
                return;
            }
            sp.setItemSlot(EquipmentSlot.HEAD,
                    visualArmor(GearItemSets.HELMET, "catalyst_mekaplate_helmet", "abyssal_core"));
            sp.setItemSlot(EquipmentSlot.CHEST,
                    visualArmor(GearItemSets.CHESTPLATE, "catalyst_mekaplate_chestplate", "infernal_core"));
            sp.setItemSlot(EquipmentSlot.LEGS,
                    visualArmor(GearItemSets.LEGGINGS, "catalyst_mekaplate_leggings", "gravity_core"));
            sp.setItemSlot(EquipmentSlot.FEET,
                    visualArmor(GearItemSets.BOOTS, "catalyst_mekaplate_boots", "hurricane_core"));
            sp.getInventory().selected = 4; // meka_edge
            sp.inventoryMenu.broadcastFullState();
        });
    }

    private static void equipDeTraceAndRebuiltScene(Minecraft mc, boolean shaderItems) {
        MinecraftServer server = mc.getSingleplayerServer();
        if (server == null) {
            return;
        }
        server.execute(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayers().stream().findFirst().orElse(null);
            if (sp == null) {
                return;
            }
            ItemStack helm = visualArmor(GearItemSets.HELMET, "catalyst_mekaplate_helmet", "abyssal_core");
            ItemStack chest = visualArmor(GearItemSets.CHESTPLATE);
            chest.set(SGEXDataComponents.CORES.get(),
                    new InstalledCores(List.of(core("chaotic_evolved_core", "evolved", 4))));
            if (shaderItems) {
                String[] materials = {"infinity", "draconium", "wyvern", "draconic", "chaotic"};
                for (int i = 0; i < materials.length; i++) {
                    var id = ResourceLocation.fromNamespaceAndPath(SGEX.MODID, materials[i]);
                    var material = MaterialInstance.of(DataResource.material(id));
                    var part = PartInstance.from(GearItemSets.SWORD.mainPart().create(material));
                    sp.getInventory().setItem(i + 4, GearItemSets.SWORD.gearItem().construct(List.of(part)));
                }
            }
            ItemStack legs = visualArmor(GearItemSets.LEGGINGS, "catalyst_mekaplate_leggings", "gravity_core");
            ItemStack boots = visualArmor(GearItemSets.BOOTS, "catalyst_mekaplate_boots", "hurricane_core");

            sp.setItemSlot(EquipmentSlot.HEAD, helm);
            sp.setItemSlot(EquipmentSlot.CHEST, chest);
            sp.setItemSlot(EquipmentSlot.LEGS, legs);
            sp.setItemSlot(EquipmentSlot.FEET, boots);
            sp.inventoryMenu.broadcastFullState();
        });
    }

    private static void openFluidTransmuter(Minecraft mc) {
        if (mc.player == null || mc.gameMode == null) {
            return;
        }
        BlockPos target = mc.player.blockPosition().relative(mc.player.getDirection(), 2).below(1);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(target), mc.player.getDirection().getOpposite(), target, false);
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
    }

    private static void takeShot(Minecraft mc, String fileName) {
        File dir = new File(mc.gameDirectory, "screenshots");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        Screenshot.grab(mc.gameDirectory, fileName, mc.getMainRenderTarget(), msg ->
                LOGGER.info("SGEX Visual Verification saved {}: {}", fileName, msg.getString()));
    }
}
