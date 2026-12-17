package com.itmecasey.arctools.neoforge.dev;

import com.itmecasey.arcdriller.item.ArcDrillItem;
import com.itmecasey.arcdriller.item.ArcTool;
import com.itmecasey.arctools.Kind;
import com.itmecasey.arctools.Lanterns;
import com.itmecasey.arctools.Menus;
import com.itmecasey.arctools.ModContent;
import com.itmecasey.arctools.menu.ToolSettingsMenu;
import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;

/**
 * A development-only camera tour of the tools. Frames go to {@code run/screenshots}, then the game quits. Runs only when
 * {@code ARCTOOLS_SHOTS} is set; it drives the game from inside and never touches the real mouse or keyboard.
 */
public final class ToolTour {
    private static final boolean PLAY = System.getenv("ARCTOOLS_PLAY") != null;
    private static final String WORLD = PLAY ? "arctools_play" : "arctools_shots";

    private record Step(int delay, Runnable action) {
    }

    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static boolean loading;
    private static boolean planned;
    private static int idle;
    private static int wait;
    private static int g;

    private ToolTour() {
    }

    public static void install() {
        BarelyCoreClient.tick(minecraft -> tick());
    }

    private static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (PLAY && planned && STEPS.isEmpty()) {
            return;
        }
        if (!PLAY && minecraft.mouseHandler.isMouseGrabbed()) {
            minecraft.mouseHandler.releaseMouse();
        }
        if (!loading) {
            createWorld(minecraft);
        } else if (!planned) {
            if (minecraft.level != null && minecraft.player != null && minecraft.gui.screen() == null && ++idle > 60) {
                planned = true;
                g = minecraft.level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
                plan();
                wait = 5;
            }
        } else {
            if (wait > 0) {
                wait--;
                return;
            }
            Step step = STEPS.poll();
            if (step != null) {
                step.action().run();
                wait = STEPS.isEmpty() ? 0 : STEPS.peek().delay();
            }
        }
    }

    private static void createWorld(Minecraft minecraft) {
        if (minecraft.gui.overlay() != null || minecraft.level != null || minecraft.gui.screen() == null || ++idle < 20) {
            return;
        }
        if (!PLAY) {
            minecraft.options.pauseOnLostFocus = false;
            minecraft.options.chatVisibility().set(ChatVisiblity.HIDDEN);
        }
        LevelStorageSource source = minecraft.getLevelSource();
        if (source.levelExists(WORLD)) {
            try (LevelStorageSource.LevelStorageAccess access = source.createAccess(WORLD)) {
                access.deleteLevel();
            } catch (IOException e) {
                System.out.println("ARCTOOLS-SHOTS could not delete the old world: " + e);
            }
        }
        LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE,
                new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT);
        loading = true;
        idle = 0;
        minecraft.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(0L, false, false),
                registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                new TitleScreen());
    }

    private static void then(int delay, Runnable action) {
        STEPS.add(new Step(delay, action));
    }

    private static void shot(int delay, String name) {
        then(delay, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            Screenshot.grab(minecraft.gameDirectory, "arctools_" + name + ".png", minecraft.gameRenderer.mainRenderTarget(), 1, message -> {
            });
        });
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().get(0)));
    }

    private static void command(String text) {
        onServer(player -> {
            MinecraftServer server = player.level().getServer();
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput().withEntity(player), text);
        });
    }

    private static ItemStack make(ServerPlayer player, Kind kind, boolean full) {
        ItemStack stack = new ItemStack(ModContent.item(kind));
        Map<String, Integer> chips = new HashMap<>();
        if (full) {
            for (String chip : kind.slots) {
                if (chip.equals("silk_touch")) {
                    continue;
                }
                chips.put(chip, java.util.Set.of("auto_smelt", "harvest", "magnet").contains(chip) ? 1 : 5);
            }
        }
        ((ArcTool) stack.getItem()).applyAugments(stack, chips, player.level().registryAccess());
        ArcDrillItem.setEnergy(stack, Integer.MAX_VALUE);
        return stack;
    }

    private static void hold(Kind kind, boolean full) {
        then(5, () -> onServer(player -> player.setItemInHand(InteractionHand.MAIN_HAND, make(player, kind, full))));
    }

    private static void camera(CameraType type) {
        then(3, () -> Minecraft.getInstance().options.setCameraType(type));
    }

    private static void useItem() {
        then(10, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.gameMode.useItem(minecraft.player, InteractionHand.MAIN_HAND);
        });
    }

    /** With a recipe viewer installed: the tools' recipes must be in the Assembly Table category the viewer is given. */
    private static void viewerPlan(String viewer) {
        then(100, () -> Minecraft.getInstance().gui.setScreen(
                new net.minecraft.client.gui.screens.inventory.InventoryScreen(Minecraft.getInstance().player)));
        then(30, () -> {
            long ours = com.itmecasey.arcdriller.compat.AssemblyPages.pages().stream()
                    .filter(page -> page.id().getNamespace().equals(ModContent.MODID)).count();
            String opened = "yes";
            try {
                if (viewer.equals("bei")) {
                    Class.forName("com.itmecasey.bei.client.RecipePopup").getMethod("openType", String.class).invoke(null, "arcdriller:assembly");
                } else {
                    String plugin = viewer.equals("jei") ? "jei.ArcJeiPlugin" : "rei.ArcReiPlugin";
                    Class.forName("com.itmecasey.arcdriller.compat." + plugin).getMethod("show").invoke(null);
                }
            } catch (ReflectiveOperationException e) {
                opened = e.toString();
            }
            System.out.println("ARCTOOLS-SHOTS viewer " + viewer + " opened=" + opened + " arctools_recipes=" + ours + " of 13");
        });
        shot(60, "viewer_" + viewer);
        then(40, () -> {
            System.out.println("ARCTOOLS-SHOTS done");
            Minecraft.getInstance().stop();
        });
    }

    /**
     * A world to try the tools in, built fresh each time: survival (vanilla does not tell a tool about blocks broken in
     * creative), every tool with every chip in the hotbar, the bare ones in the inventory, and something to use each on.
     */
    private static void playPlan() {
        then(1, () -> {
            command("time set noon");
            command("weather clear");
            command("difficulty peaceful");
            command("tp @s 0.5 " + g + " 0.5 0 5");
            onServer(player -> {
                var inventory = player.getInventory();
                inventory.clearContent();
                for (Kind kind : Kind.values()) {
                    inventory.setItem(kind.ordinal(), make(player, kind, true));
                    inventory.setItem(9 + kind.ordinal(), make(player, kind, false));
                }
                ItemStack pack = new ItemStack(com.itmecasey.arcdriller.ModContent.items().get("battery_pack"));
                ArcDrillItem.setEnergy(pack, Integer.MAX_VALUE);
                inventory.setItem(8, pack);
                int slot = 18;
                for (String part : ModContent.PARTS) {
                    inventory.setItem(slot++, new ItemStack(ModContent.items().get(part), 16));
                }
                for (String chip : ModContent.CHIPS.keySet()) {
                    inventory.setItem(slot++, new ItemStack(ModContent.items().get(chip + "_upgrade"), ModContent.CHIPS.get(chip)));
                }
            });
            // the showcase: every tool with its chips on a pedestal, in front of the player
            for (Kind kind : Kind.values()) {
                int x = 6 - kind.ordinal() * 2;
                command("setblock " + x + " " + g + " 8 minecraft:polished_blackstone");
                command("summon minecraft:item_display " + (x + 0.5) + " " + (g + 1.9) + " 8.5 {Tags:[\"show" + kind.ordinal()
                        + "\"],item_display:\"fixed\",billboard:\"vertical\",brightness:{sky:15,block:15},"
                        + "transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[1.4f,1.4f,1.4f]}}");
                command("item replace entity @e[type=minecraft:item_display,tag=show" + kind.ordinal()
                        + ",limit=1] contents from entity @s hotbar." + kind.ordinal());
            }
            // Assembly Table and Charging Station
            command("setblock 2" + g + " 3 arcdriller:assembly_table[facing=north]");
            command("setblock 4 " + g + " 3 arcdriller:charging_station[facing=north]");
            // trees to the east
            for (int i = 0; i < 4; i++) {
                int z = 2 + i * 6;
                command("fill 12 " + (g + 5) + " " + (z - 2) + " 16 " + (g + 8) + " " + (z + 2) + " minecraft:oak_leaves[persistent=true]");
                command("fill 14 " + g + " " + z + " 14 " + (g + 7) + " " + z + " minecraft:oak_log");
            }
            // a hill of stone with ore veins, and dirt for the shovel, to the west
            command("fill -24 " + g + " 2 -10 " + (g + 9) + " 16 minecraft:stone");
            command("fill -12 " + (g + 1) + " 5 -10 " + (g + 3) + " 7 minecraft:iron_ore");
            command("fill -12 " + (g + 1) + " 10 -10 " + (g + 3) + " 12 minecraft:diamond_ore");
            command("fill -9 " + g + " -12 -3 " + (g + 4) + " -6 minecraft:dirt");
            // grown wheat, and dirt to till beside it
            command("fill 3 " + (g - 1) + " -14 11 " + (g - 1) + " -6 minecraft:farmland[moisture=7]");
            command("fill 3 " + g + " -14 11 " + g + " -6 minecraft:wheat[age=7]");
            command("fill 13 " + (g - 1) + " -14 19 " + (g - 1) + " -6 minecraft:dirt");
            // water for the rod
            command("fill -6 " + (g - 1) + " 20 8 " + (g - 1) + " 34 minecraft:water");
            // a tower to grapple up
            command("fill -3 " + g + " 42 5 " + (g + 28) + " 50 minecraft:stone_bricks");
        });
    }

    private static boolean walking;
    private static final java.util.List<java.util.UUID> OTHERS = new java.util.ArrayList<>();
    private static int walked;
    private static long frames;
    private static long since;
    private static long lastFrame;
    private static final java.util.List<Long> TIMES = new java.util.ArrayList<>();

    /** One phase of the benchmark: set it up, let it settle, then count real frames for ten seconds. */
    private static void phase(String name, int lantern, boolean glow, boolean lights, boolean walk) {
        phase(name, lantern < 0 ? null : Kind.LANTERN, true, lantern, glow, lights, walk);
    }

    private static void phase(String name, Kind held, boolean full, int lantern, boolean glow, boolean lights, boolean walk) {
        then(5, () -> {
            walking = false;
            onServer(player -> {
                player.getInventory().clearContent();
                Lanterns.clear();
                OTHERS.forEach(id -> com.itmecasey.arceffects.api.ArcEffects.stop(player.level(), player.position(), id));
                OTHERS.clear();
            });
        });
        then(30, () -> {
            Lanterns.benchLights = lights;
            command("tp @s 0.5 " + g + " 0.5 0 12");
            onServer(player -> {
                if (held != null) {
                    ItemStack stack = make(player, held, full);
                    stack.set(ModContent.SETTINGS, Map.of("on", Math.max(0, lantern), "glow", glow ? 1 : 0));
                    player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                }
            });
            walked = 0;
            walking = walk;
        });
        then(160, () -> {
            frames = 0;
            TIMES.clear();
            since = lastFrame = System.nanoTime();
        });
        then(200, () -> {
            double seconds = (System.nanoTime() - since) / 1e9;
            java.util.List<Long> sorted = new java.util.ArrayList<>(TIMES);
            java.util.Collections.sort(sorted);
            double p99 = sorted.isEmpty() ? 0 : sorted.get(sorted.size() * 99 / 100) / 1e6;
            System.out.printf("ARCTOOLS-SHOTS bench %-28s fps %6.0f   p99 frame %6.1f ms%n", name, frames / seconds, p99);
        });
    }

    /** The glows of {@code count} other players' lit lanterns, standing in view. */
    private static void crowd(int count) {
        then(1, () -> onServer(player -> {
            for (int i = 0; i < count; i++) {
                var at = com.itmecasey.arceffects.api.Anchor.at(new net.minecraft.world.phys.Vec3(-6 + 4 * i, g + 1.3, 10));
                OTHERS.add(com.itmecasey.arceffects.api.ArcEffects.beam("straight", "motes").color(0x35D6FF).intensity(0.8F).width(0.01F)
                        .light(6).silent().from(at).to(at).life(0).play(player.level()));
            }
        }));
    }

    private static void benchPlan() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.RenderFrameEvent.Post.class, event -> {
            long now = System.nanoTime();
            TIMES.add(now - lastFrame);
            lastFrame = now;
            frames++;
        });
        BarelyCoreClient.tick(minecraft -> {
            if (walking && minecraft.player != null) {
                // back and forth over 24 blocks at sprinting speed
                int t = walked++ % 160;
                double z = 0.5 + 0.3 * (t < 80 ? t : 160 - t);
                minecraft.player.setPos(0.5, g, z);
            }
        });
        then(1, () -> {
            Minecraft.getInstance().options.framerateLimit().set(260);
            Minecraft.getInstance().options.enableVsync().set(false);
            Minecraft.getInstance().options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED);
            command("time set midnight");
            command("gamerule doDaylightCycle false");
            command("fill -4 " + g + " 20 4 " + (g + 6) + " 20 minecraft:stone_bricks");
        });
        phase("empty hand", -1, true, true, false);
        phase("lantern off", 0, true, true, false);
        phase("lantern on, glow off", 1, false, true, false);
        phase("lantern on, glow on", 1, true, true, false);
        phase("4 lanterns, glow off", 1, false, true, false);
        phase("4 lanterns, glow on", 1, true, true, false);
        // the crowd's glows go in once the phase has set itself up, ahead of its settling time
        Step measure = STEPS.pollLast();
        Step settle = STEPS.pollLast();
        crowd(3);
        STEPS.add(settle);
        STEPS.add(measure);
        phase("walk, empty hand", -1, true, true, true);
        phase("walk, lantern on, glow off", 1, false, true, true);
        phase("walk, lantern on, glow on", 1, true, true, true);
        then(10, () -> {
            System.out.println("ARCTOOLS-SHOTS done");
            Minecraft.getInstance().stop();
        });
    }

    /** One phase of the play-world benchmark: what is in the hotbar, which slot is held, and whether the pedestals are there. */
    private static void showPhase(String name, String hotbar, int slot) {
        then(5, () -> {
            onServer(player -> {
                var inventory = player.getInventory();
                inventory.clearContent();
                if (hotbar.equals("tools")) {
                    for (Kind kind : Kind.values()) {
                        inventory.setItem(kind.ordinal(), make(player, kind, true));
                    }
                } else if (hotbar.equals("bare")) {
                    for (Kind kind : Kind.values()) {
                        inventory.setItem(kind.ordinal(), make(player, kind, false));
                    }
                } else if (hotbar.equals("vanilla")) {
                    for (int i = 0; i < 7; i++) {
                        inventory.setItem(i, new ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE));
                    }
                }
            });
            command("tp @s 0.5 " + g + " 0.5 0 5");
            Minecraft.getInstance().player.getInventory().setSelectedSlot(slot);
        });
        then(120, () -> {
            frames = 0;
            TIMES.clear();
            since = lastFrame = System.nanoTime();
        });
        then(160, () -> {
            double seconds = (System.nanoTime() - since) / 1e9;
            var window = Minecraft.getInstance().getWindow();
            System.out.printf("ARCTOOLS-SHOTS bench %-34s fps %6.0f   frame %6.2f ms   %dx%d%n", name, frames / seconds,
                    1000 * seconds / Math.max(1, frames), window.getWidth(), window.getHeight());
        });
    }

    private static void showPlan() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.RenderFrameEvent.Post.class,
                event -> frames++);
        then(1, () -> {
            Minecraft.getInstance().options.framerateLimit().set(260);
            Minecraft.getInstance().options.enableVsync().set(false);
            Minecraft.getInstance().options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED);
        });
        playPlan();
        then(200, () -> { });
        int lantern = Kind.LANTERN.ordinal();
        showPhase("tools hotbar, lantern off held", "tools", lantern);
        showPhase("tools hotbar, pickaxe held", "tools", Kind.PICKAXE.ordinal());
        showPhase("tools hotbar, empty hand", "tools", 7);
        shot(1, "showcase");
        showPhase("bare tools hotbar, empty hand", "bare", 7);
        showPhase("vanilla hotbar, empty hand", "vanilla", 7);
        showPhase("empty hotbar, empty hand", "none", 7);
        then(1, () -> {
            for (int i = 0; i < Kind.values().length; i++) {
                command("item replace entity @e[type=minecraft:item_display,tag=show" + i + ",limit=1] contents with minecraft:iron_pickaxe");
            }
        });
        showPhase("7 vanilla pickaxes on pedestals", "none", 7);
        then(1, () -> command("kill @e[type=minecraft:item_display]"));
        showPhase("no pedestals, empty hotbar", "none", 7);
        showPhase("no pedestals, tools, lantern off", "tools", lantern);
        then(10, () -> {
            System.out.println("ARCTOOLS-SHOTS done");
            Minecraft.getInstance().stop();
        });
    }

    private static void plan() {
        if ("show".equals(System.getenv("ARCTOOLS_BENCH"))) {
            showPlan();
            return;
        }
        if (System.getenv("ARCTOOLS_BENCH") != null) {
            benchPlan();
            return;
        }
        if (PLAY) {
            playPlan();
            return;
        }
        String viewer = System.getenv("ARCTOOLS_VIEWER");
        if (viewer != null) {
            viewerPlan(viewer);
            return;
        }
        then(1, () -> {
            command("time set noon");
            command("weather clear");
            command("tp @s 0.5 " + g + " 0.5 0 8");
            Minecraft.getInstance().player.getInventory().setSelectedSlot(0);
        });
        for (Kind kind : Kind.values()) {
            hold(kind, false);
            shot(kind.ordinal() == 0 ? 120 : 45, kind.item + "_fp");
            hold(kind, true);
            shot(45, kind.item + "_fp_chips");
        }
        then(5, () -> onServer(player -> {
            player.getInventory().clearContent();
            for (Kind kind : Kind.values()) {
                player.getInventory().setItem(kind.ordinal(), make(player, kind, false));
            }
        }));
        then(10, () -> Minecraft.getInstance().gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(Minecraft.getInstance().player)));
        shot(45, "icons");
        then(5, () -> Minecraft.getInstance().gui.setScreen(null));
        then(5, () -> onServer(player -> player.getInventory().clearContent()));
        camera(CameraType.THIRD_PERSON_FRONT);
        for (Kind kind : Kind.values()) {
            hold(kind, true);
            shot(45, kind.item + "_third");
        }
        camera(CameraType.FIRST_PERSON);
        hold(Kind.PICKAXE, true);
        then(10, () -> onServer(player -> Menus.SETTINGS.open(player, Component.translatable("gui.arctools.settings"), true,
                (id, inventory, who) -> new ToolSettingsMenu(id, inventory))));
        shot(60, "settings_pickaxe");
        then(5, () -> onServer(ServerPlayer::closeContainer));
        hold(Kind.LANTERN, false);
        then(10, () -> onServer(player -> Menus.SETTINGS.open(player, Component.translatable("gui.arctools.settings"), true,
                (id, inventory, who) -> new ToolSettingsMenu(id, inventory))));
        shot(60, "settings_lantern");
        then(5, () -> onServer(ServerPlayer::closeContainer));
        then(10, () -> onServer(player -> {
            player.getInventory().clearContent();
            BlockPos pos = player.blockPosition().east(2);
            player.level().setBlockAndUpdate(pos, BuiltInRegistries.BLOCK.getValue(com.itmecasey.arcdriller.ModContent.id("assembly_table")).defaultBlockState());
            com.itmecasey.arcdriller.ArcDriller.openTable(player, Component.literal("Assembly Table"), pos);
        }));
        then(40, () -> {
            if (Minecraft.getInstance().gui.screen() instanceof com.itmecasey.arcdriller.client.AssemblyTableScreen table) {
                table.show(true);
            }
            onServer(player -> {
                if (player.containerMenu instanceof com.itmecasey.arcdriller.menu.AssemblyTableMenu menu) {
                    menu.getSlot(0).set(make(player, Kind.PICKAXE, true));
                    menu.broadcastChanges();
                }
            });
        });
        shot(60, "table");
        then(5, () -> onServer(player -> {
            if (player.containerMenu instanceof com.itmecasey.arcdriller.menu.AssemblyTableMenu menu) {
                menu.getSlot(0).set(ItemStack.EMPTY);
            }
            player.closeContainer();
        }));
        // the grappling hook out, stuck in a wall
        then(5, () -> {
            command("fill -5 " + g + " 12 5 " + (g + 9) + " 12 minecraft:stone_bricks");
            command("tp @s 0.5 " + g + " 0.5 0 -18");
        });
        hold(Kind.GRAPPLE, false);
        useItem();
        shot(25, "grapple_out");
        useItem();
        shot(6, "grapple_reel");
        then(60, () -> command("tp @s 0.5 " + g + " 0.5 0 25"));
        // the rod with its plasma line
        then(5, () -> command("fill -4 " + (g - 1) + " 3 4 " + (g - 1) + " 10 minecraft:water"));
        hold(Kind.ROD, false);
        useItem();
        shot(55, "rod_cast");
        useItem();
        // the lantern at night
        then(10, () -> {
            command("fill -5 " + g + " 12 5 " + (g + 9) + " 12 minecraft:air");
            command("fill -4 " + (g - 1) + " 3 4 " + (g - 1) + " 10 minecraft:grass_block");
            command("fill -4 " + g + " 9 4 " + (g + 3) + " 9 minecraft:stone_bricks");
            command("time set midnight");
            command("tp @s 0.5 " + g + " 0.5 0 12");
            onServer(player -> player.getInventory().clearContent());
        });
        shot(80, "night_dark");
        then(5, () -> onServer(player -> {
            ItemStack lantern = make(player, Kind.LANTERN, true);
            lantern.set(ModContent.SETTINGS, Map.of("on", 1, "glow", 1));
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, lantern);
        }));
        shot(100, "night_lantern");
        then(1, () -> {
            Minecraft.getInstance().options.framerateLimit().set(260);
            Minecraft.getInstance().options.enableVsync().set(false);
        });
        then(200, () -> System.out.println("ARCTOOLS-SHOTS fps lit " + Minecraft.getInstance().getFps()));
        then(5, () -> onServer(player -> player.getInventory().clearContent()));
        then(200, () -> System.out.println("ARCTOOLS-SHOTS fps unlit " + Minecraft.getInstance().getFps()));
        then(2, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            BlockPos eyes = BlockPos.containing(minecraft.player.getEyePosition());
            System.out.println("ARCTOOLS-SHOTS light at eyes " + minecraft.level.getBlockState(eyes) + " block light "
                    + minecraft.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, eyes));
        });
        then(40, () -> {
            System.out.println("ARCTOOLS-SHOTS done");
            Minecraft.getInstance().stop();
        });
    }
}
