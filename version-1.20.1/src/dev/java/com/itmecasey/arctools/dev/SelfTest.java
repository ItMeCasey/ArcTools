package com.itmecasey.arctools.dev;

import com.itmecasey.arcdriller.Augments;
import com.itmecasey.arcdriller.item.ArcDrillItem;
import com.itmecasey.arcdriller.item.ArcTool;
import com.itmecasey.arcdriller.menu.AssemblyTableMenu;
import com.itmecasey.arctools.Gear;
import com.itmecasey.arctools.Grapple;
import com.itmecasey.arctools.Kind;
import com.itmecasey.arctools.Lanterns;
import com.itmecasey.arctools.ModContent;
import com.itmecasey.arctools.ScriptReads;
import com.itmecasey.arctools.menu.ToolSettingsMenu;
import com.itmecasey.barelycore.api.compat.BarelyCoreTransfers;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Headless check of all seven tools on a real server, run once at start. Ends with {@code SELFTEST DONE failures=N} and stops the server. */
public final class SelfTest {
    private static int failures;
    private static ServerLevel level;
    private static ServerPlayer player;
    private static final BlockPos AT = new BlockPos(8, 120, 8);

    private SelfTest() {
    }

    public static void install() {
        int[] ticks = {0};
        if (Boolean.getBoolean("arctools.gametest")) {
            // 1.20.1's game test server refuses to start with no tests; this one never finishes, and the self test stops the server
            net.minecraft.gametest.framework.GameTestRegistry.getAllTestFunctions().add(new net.minecraft.gametest.framework.TestFunction(
                    "arctools", "arctools_selftest", "minecraft:igloo/top", 1_000_000, 0L, true, helper -> { }));
        }
        BarelyCoreEvents.serverStarted(server -> server.overworld().setChunkForced(AT.getX() >> 4, AT.getZ() >> 4, true));
        // a few seconds in, when the forced chunk's entities are loaded
        BarelyCoreEvents.serverTick(server -> {
            if (++ticks[0] != 100) {
                return;
            }
            failures = 0;
            try {
                run(server);
            } catch (Throwable t) {
                t.printStackTrace();
                check("self test threw " + t, false);
            }
            server.overworld().setChunkForced(AT.getX() >> 4, AT.getZ() >> 4, false);
            System.out.println("SELFTEST DONE failures=" + failures);
            server.halt(false);
        });
    }

    private static void check(String name, boolean ok) {
        if (!ok) {
            failures++;
        }
        System.out.println("SELFTEST " + (ok ? "PASS " : "FAIL ") + name);
    }

    private static ItemStack make(Kind kind, Map<String, Integer> chips) {
        ItemStack stack = new ItemStack(ModContent.item(kind));
        ((ArcTool) stack.getItem()).applyAugments(stack, chips, level.registryAccess());
        ArcDrillItem.setEnergy(stack, Integer.MAX_VALUE);
        player.getInventory().clearContent();
        player.getInventory().selected = 0;
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return player.getMainHandItem();
    }

    private static void set(BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_ALL);
    }

    private static boolean air(BlockPos pos) {
        return level.getBlockState(pos).isAir();
    }

    /** Stands the player three blocks north of a block, looking south at it. */
    private static void face(BlockPos pos) {
        player.moveTo(pos.getX() + 0.5, pos.getY() + 0.5 - player.getEyeHeight(), pos.getZ() - 2.5, 0.0F, 0.0F);
    }

    private static int lying(Item item) {
        int n = 0;
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new AABB(AT).inflate(12))) {
            if (e.getItem().is(item)) {
                n += e.getItem().getCount();
            }
        }
        return n;
    }

    private static void sweep() {
        level.getEntitiesOfClass(ItemEntity.class, new AABB(AT).inflate(24)).forEach(ItemEntity::discard);
        for (BlockPos p : BlockPos.betweenClosed(AT.offset(-6, -3, -6), AT.offset(6, 10, 6))) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private static void run(MinecraftServer server) {
        level = server.overworld();
        level.getChunk(AT);
        var profile = new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("arctools-selftest".getBytes()), "ArcToolsTest");
        player = new ServerPlayer(server, level, profile);
        var wire = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        try {
            // other mods ask a player's connection which packets it takes, so it needs a channel to ask
            var field = net.minecraft.network.Connection.class.getDeclaredField("channel");
            field.setAccessible(true);
            field.set(wire, new io.netty.channel.embedded.EmbeddedChannel());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        player.connection = new net.minecraft.server.network.ServerGamePacketListenerImpl(server, wire, player);
        player.gameMode.changeGameModeForPlayer(net.minecraft.world.level.GameType.SURVIVAL);

        registry(server);
        sweep();
        power();
        sweep();
        pickaxe();
        sweep();
        axe();
        sweep();
        shovel();
        sweep();
        hoe();
        sweep();
        grapple();
        sweep();
        rod();
        sweep();
        lantern();
        sweep();
        settings();
        sweep();
        loaderHooks();
        sweep();
        thisVersion();
        integrations(server);
    }

    /** What each loader wires up in its own way: energy, drops, catches, hook heads on disk and the item hooks. */
    private static void loaderHooks() {
        for (Kind kind : Kind.values()) {
            ItemStack stack = make(kind, Map.of("capacity", 2));
            ArcDrillItem.setEnergy(stack, 0);
            var held = BarelyCoreTransfers.energy(player, InteractionHand.MAIN_HAND);
            check(kind.item + " shows other mods its energy, sized by its chips", held != null && held.capacity() == Gear.capacity(stack));
            check(kind.item + " can be charged by other mods", held != null && held.insert(1000, false) == 1000 && Gear.energy(player.getMainHandItem()) == 1000);
            check(kind.item + " cannot be drained by other mods", held != null && held.extract(500, false) == 0 && Gear.energy(player.getMainHandItem()) == 1000);

            ItemStack full = player.getMainHandItem().copy();
            ItemStack used = full.copy();
            ArcDrillItem.setEnergy(used, 500);
            Object restart = itemHook(full.getItem(), "shouldCauseReequipAnimation", full, used, false);
            if (restart == null) {
                restart = itemHook(full.getItem(), "allowNbtUpdateAnimation", player, InteractionHand.MAIN_HAND, full, used);
            }
            check(kind.item + " does not replay the equip animation when its charge changes", Boolean.FALSE.equals(restart));
            if (kind.digs()) {
                Object reset = itemHook(full.getItem(), "shouldCauseBlockBreakReset", full, used);
                Object go = itemHook(full.getItem(), "allowContinuingBlockBreaking", player, full, used);
                check(kind.item + " keeps digging when its charge changes", Boolean.FALSE.equals(reset) || reset == null && Boolean.TRUE.equals(go));
            }
        }

        sweep();
        make(Kind.PICKAXE, Map.of());
        set(AT, Blocks.IRON_ORE);
        face(AT);
        player.gameMode.destroyBlock(AT);
        check("a drop without the Magnet chip has the usual pickup delay", pickupDelay(Items.RAW_IRON) == 10);
        sweep();
        make(Kind.PICKAXE, Map.of("magnet", 1));
        set(AT, Blocks.IRON_ORE);
        face(AT);
        player.gameMode.destroyBlock(AT);
        check("a drop with the Magnet chip has the short pickup delay", pickupDelay(Items.RAW_IRON) == 4);

        sweep();
        face(AT);
        ItemStack rod = make(Kind.ROD, Map.of());
        rod.getItem().use(level, player, InteractionHand.MAIN_HAND);
        FishingHook bobber = player.fishing;
        for (int i = 0; bobber != null && i < 3; i++) {
            bobber.tick();
        }
        check("the bobber stays out while the Arc rod is held", bobber != null && !bobber.isRemoved());
        if (bobber != null) {
            bobber.discard();
        }
        int[] plain = catches(Map.of());
        check("without Auto-smelt fish are caught raw (" + plain[0] + " raw, " + plain[1] + " cooked)", plain[0] > 0 && plain[1] == 0);
        int[] smelted = catches(Map.of("auto_smelt", 1));
        check("Auto-smelt cooks the catch (" + smelted[0] + " raw, " + smelted[1] + " cooked)", smelted[0] == 0 && smelted[1] > 0);

        sweep();
        var head = EntityType.ITEM_DISPLAY.create(level);
        head.addTag(Grapple.TAG);
        head.setPos(AT.getX() + 0.5, AT.getY(), AT.getZ() + 0.5);
        level.addLegacyChunkEntities(java.util.stream.Stream.of(head));
        check("a hook head saved to disk is not loaded back", level.getEntity(head.getUUID()) == null);
        var other = EntityType.ITEM_DISPLAY.create(level);
        other.setPos(AT.getX() + 0.5, AT.getY(), AT.getZ() + 0.5);
        level.addLegacyChunkEntities(java.util.stream.Stream.of(other));
        check("any other item display still loads", level.getEntity(other.getUUID()) == other);
        other.discard();
    }

    /** What this version does in its own way: no durability by tier, no glint by override, and models put together in code. */
    private static void thisVersion() {
        for (Kind kind : Kind.values()) {
            ItemStack stack = make(kind, Map.of("capacity", 2));
            check(kind.item + " never wears out", !stack.isDamageableItem());
            stack.enchant(Enchantments.UNBREAKING, 1);
            check(kind.item + " has no glint over its model", !stack.getItem().isFoil(stack));
            ItemStack preview = ((ArcTool) stack.getItem()).previewStack(stack);
            check(kind.item + " marks its Assembly Table picture on a copy", preview != stack
                    && preview.getTag().getInt("CustomModelData") == 1 && !stack.getTag().contains("CustomModelData"));
            java.util.List<String> files = new java.util.ArrayList<>();
            files.add("models/item/" + kind.item + ".json");
            files.add("models/item/preview/" + kind.item + ".json");
            files.add("models/item/icon/" + kind.item + ".json");
            for (String chip : kind.slots) {
                int levels = java.util.Set.of("silk_touch", "auto_smelt", "harvest", "magnet").contains(chip) ? 1 : 5;
                for (int tier = 1; tier <= levels; tier++) {
                    String part = kind.item + "/" + chip + "_" + tier + ".json";
                    files.add("models/item/augment/" + part);
                    files.add("models/item/preview/augment/" + part);
                    files.add("models/item/icon/" + part);
                    files.add("textures/item/icon/" + kind.item + "/" + chip + "_" + tier + ".png");
                }
            }
            java.util.List<String> missing = files.stream().filter(f -> SelfTest.class.getResource("/assets/arctools/" + f) == null).toList();
            check(kind.item + " has all " + files.size() + " files its model is put together from " + missing, missing.isEmpty());
        }
        for (String f : java.util.List.of("arc_rotations.json", "models/item/arc_grapple_head.json", "models/item/arc_fishing_rod_bobber.json")) {
            check("asset is in the build: " + f, SelfTest.class.getResource("/assets/arctools/" + f) != null);
        }
        ItemStack hook = make(Kind.GRAPPLE, Map.of());
        face(AT);
        hook.getItem().use(level, player, InteractionHand.MAIN_HAND);
        var heads = level.getEntitiesOfClass(net.minecraft.world.entity.Display.ItemDisplay.class, new AABB(AT).inflate(12),
                e -> e.getTags().contains(Grapple.TAG));
        check("a cast hook's display is marked to draw as the hook's head", heads.size() == 1
                && heads.get(0).getSlot(0).get().getTag() != null && heads.get(0).getSlot(0).get().getTag().getBoolean(ModContent.HEAD_TAG));
        Grapple.clear();
    }

    /** Reels in 300 bites with a rod carrying these chips: how many raw and how many cooked cod and salmon came up. */
    private static int[] catches(Map<String, Integer> chips) {
        int[] out = new int[2];
        ItemStack rod = make(Kind.ROD, chips);
        face(AT);
        for (int i = 0; i < 300; i++) {
            FishingHook bobber = new FishingHook(player, level, 0, 0);
            try {
                var nibble = FishingHook.class.getDeclaredField("nibble");
                nibble.setAccessible(true);
                nibble.setInt(bobber, 10);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
            bobber.retrieve(rod);
            player.fishing = null;
            for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new AABB(AT).inflate(12))) {
                ItemStack item = e.getItem();
                if (item.is(Items.COD) || item.is(Items.SALMON)) {
                    out[0]++;
                } else if (item.is(Items.COOKED_COD) || item.is(Items.COOKED_SALMON)) {
                    out[1]++;
                }
                e.discard();
            }
        }
        return out;
    }

    private static int pickupDelay(Item item) {
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new AABB(AT).inflate(12))) {
            if (e.getItem().is(item)) {
                try {
                    var field = ItemEntity.class.getDeclaredField("pickupDelay");
                    field.setAccessible(true);
                    return field.getInt(e);
                } catch (ReflectiveOperationException ex) {
                    throw new IllegalStateException(ex);
                }
            }
        }
        return -1;
    }

    /**
     * Calls an item hook through the interface the loader declares it on, so an answer proves the tool overrides it.
     * Null if this loader has no hook of that name.
     */
    private static Object itemHook(Item item, String name, Object... args) {
        java.util.Deque<Class<?>> open = new java.util.ArrayDeque<>();
        for (Class<?> c = Item.class; c != null; c = c.getSuperclass()) {
            java.util.Collections.addAll(open, c.getInterfaces());
        }
        while (!open.isEmpty()) {
            Class<?> type = open.poll();
            for (var method : type.getDeclaredMethods()) {
                if (method.getName().equals(name) && method.getParameterCount() == args.length) {
                    try {
                        return method.invoke(item, args);
                    } catch (ReflectiveOperationException e) {
                        throw new IllegalStateException(e);
                    }
                }
            }
            java.util.Collections.addAll(open, type.getInterfaces());
        }
        return null;
    }

    /** Kitted and ModJS, when the run has them (-PkittedJar, -PmodjsJar). By reflection: neither is on the classpath otherwise. */
    private static void integrations(MinecraftServer server) {
        if (com.itmecasey.barelycore.api.compat.BarelyCoreMods.isLoaded("kitted")) {
            try {
                Object inventory = Class.forName("com.itmecasey.kitted.storage.KittedStore")
                        .getMethod("of", net.minecraft.world.entity.player.Player.class).invoke(null, player);
                java.lang.reflect.Method set = null;
                for (var method : inventory.getClass().getMethods()) {
                    if (method.getName().equals("set") && method.getParameterCount() == 3) {
                        set = method;
                    }
                }
                ItemStack lantern = new ItemStack(ModContent.item(Kind.LANTERN));
                ArcDrillItem.setEnergy(lantern, 100_000);
                ModContent.SETTINGS.set(lantern, Map.of("on", 1));
                player.getInventory().clearContent();
                set.invoke(inventory, ModContent.id("lantern"), 0, lantern);
                check("a lantern in the Kitted lantern slot is the carried lantern", Lanterns.carried(player).is(ModContent.item(Kind.LANTERN)));
            } catch (ReflectiveOperationException | RuntimeException e) {
                e.printStackTrace();
                check("Kitted lantern slot: " + e, false);
            }
        } else {
            System.out.println("SELFTEST SKIP Kitted is not loaded");
        }
        if (com.itmecasey.barelycore.api.compat.BarelyCoreMods.isLoaded("modjs")) {
            check("a ModJS script used the ArcTools global and added an assembly recipe", server.getRecipeManager()
                    .byKey(new ResourceLocation("arctest", "vein")).isPresent());
        } else {
            System.out.println("SELFTEST SKIP ModJS is not loaded");
        }
    }

    private static void registry(MinecraftServer server) {
        for (Kind kind : Kind.values()) {
            check(kind.item + " is registered", BuiltInRegistries.ITEM.containsKey(ModContent.id(kind.item)));
            check(kind.item + " is an Arc Driller tool", ModContent.item(kind) instanceof ArcTool);
            for (String chip : kind.slots) {
                check(kind.item + " finds the " + chip + " chip", Augments.chip(chip) != null && Augments.chip(chip) != Items.AIR);
            }
        }
        for (String name : java.util.List.of("arc_pickaxe", "arc_axe", "arc_shovel", "arc_hoe", "arc_grappling_hook", "arc_fishing_rod", "arc_lantern",
                "arc_tool_head", "arc_tool_haft", "timber_upgrade", "vein_upgrade", "harvest_upgrade", "magnet_upgrade")) {
            check("recipe loads: " + name, server.getRecipeManager().byKey(ModContent.id("assembly/" + name)).isPresent());
        }
        player.getInventory().clearContent();
        player.getInventory().add(new ItemStack(Items.IRON_INGOT, 3));
        player.getInventory().add(new ItemStack(Items.COPPER_INGOT, 2));
        player.getInventory().add(new ItemStack(Items.LEATHER, 2));
        check("the Assembly Table builds a haft", AssemblyTableMenu.build(player, ModContent.id("assembly/arc_tool_haft")));
    }

    private static void power() {
        ItemStack pick = make(Kind.PICKAXE, Map.of());
        check("a charged pickaxe digs stone fast", pick.getDestroySpeed(Blocks.STONE.defaultBlockState()) > 5);
        ItemStack fast = make(Kind.PICKAXE, Map.of("speed", 5));
        check("Speed makes it faster", fast.getDestroySpeed(Blocks.STONE.defaultBlockState()) > 25);
        pick = make(Kind.PICKAXE, Map.of());
        ArcDrillItem.setEnergy(pick, 0);
        set(AT, Blocks.STONE);
        face(AT);
        check("an empty pickaxe has no speed", pick.getDestroySpeed(Blocks.STONE.defaultBlockState()) == 0);
        player.gameMode.destroyBlock(AT);
        check("an empty pickaxe breaks nothing", !air(AT));
        ItemStack pack = new ItemStack(com.itmecasey.arcdriller.ModContent.items().get("battery_pack"));
        ArcDrillItem.setEnergy(pack, 1_000_000);
        player.getInventory().setItem(5, pack);
        player.gameMode.destroyBlock(AT);
        check("it draws from a battery pack and breaks the block", air(AT) && Gear.energy(player.getMainHandItem()) > 0);
    }

    private static void wall(Block block) {
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                set(AT.offset(x, y, 0), block);
            }
        }
    }

    private static void pickaxe() {
        ItemStack pick = make(Kind.PICKAXE, Map.of("width", 2, "height", 2));
        wall(Blocks.STONE);
        face(AT);
        int before = Gear.energy(pick);
        player.gameMode.destroyBlock(AT);
        int gone = 0;
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                if (air(AT.offset(x, y, 0))) {
                    gone++;
                }
            }
        }
        check("Width II and Height II cut a 3x3 (broke " + gone + ")", gone == 9);
        check("every block of the cut is paid for", before - Gear.energy(player.getMainHandItem()) == 9 * Gear.cost(player.getMainHandItem()));

        sweep();
        make(Kind.PICKAXE, Map.of());
        for (int i = 0; i < 6; i++) {
            set(AT.east(i), Blocks.IRON_ORE);
        }
        face(AT);
        player.gameMode.destroyBlock(AT);
        check("without Vein only one ore breaks", !air(AT.east(1)));
        sweep();
        make(Kind.PICKAXE, Map.of("vein", 1));
        for (int i = 0; i < 6; i++) {
            set(AT.east(i), Blocks.IRON_ORE);
        }
        face(AT);
        player.gameMode.destroyBlock(AT);
        check("Vein mines the connected ore", air(AT.east(5)));

        sweep();
        make(Kind.PICKAXE, Map.of("magnet", 1, "auto_smelt", 1));
        set(AT, Blocks.IRON_ORE);
        face(AT);
        player.gameMode.destroyBlock(AT);
        check("Auto-smelt and Magnet drop an iron ingot to glide over, not straight into the inventory",
                lying(Items.IRON_INGOT) == 1 && lying(Items.RAW_IRON) == 0 && player.getInventory().countItem(Items.IRON_INGOT) == 0);

        sweep();
        pick = make(Kind.PICKAXE, Map.of());
        ModContent.SETTINGS.set(pick, Map.of("filter", 1));
        ModContent.FILTER.set(pick, java.util.List.of("minecraft:cobblestone"));
        set(AT, Blocks.STONE);
        face(AT);
        player.gameMode.destroyBlock(AT);
        check("a voided item does not drop", air(AT) && lying(Items.COBBLESTONE) == 0);

        sweep();
        pick = make(Kind.PICKAXE, Map.of());
        set(AT, Blocks.CHEST);
        face(AT);
        player.gameMode.destroyBlock(AT);
        check("Safe Mining leaves a chest alone", !air(AT));
        ModContent.SETTINGS.set(pick, Map.of("safe", 0));
        player.gameMode.destroyBlock(AT);
        check("with Safe Mining off the chest breaks", air(AT));

        ItemStack lucky = make(Kind.PICKAXE, Map.of("fortune", 3));
        check("Fortune III is the vanilla enchantment", EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, lucky) == 3);
    }

    private static void axe() {
        make(Kind.AXE, Map.of("timber", 1));
        for (int y = 0; y < 8; y++) {
            set(AT.above(y), Blocks.OAK_LOG);
        }
        face(AT);
        player.gameMode.destroyBlock(AT);
        check("Timber fells the whole trunk", air(AT.above(7)));
        sweep();
        ItemStack axe = make(Kind.AXE, Map.of("timber", 1));
        ModContent.SETTINGS.set(axe, Map.of("timber", 0));
        for (int y = 0; y < 4; y++) {
            set(AT.above(y), Blocks.OAK_LOG);
        }
        face(AT);
        player.gameMode.destroyBlock(AT);
        check("Timber turned down to 0 breaks one log", air(AT) && !air(AT.above(1)));
        sweep();
        axe = make(Kind.AXE, Map.of());
        set(AT, Blocks.OAK_LOG);
        axe.useOn(use(AT, Direction.NORTH));
        check("the axe strips a log", level.getBlockState(AT).is(Blocks.STRIPPED_OAK_LOG));
        magnet();
    }

    private static void magnet() {
        sweep();
        ItemStack axe = make(Kind.AXE, Map.of());
        face(AT);
        Vec3 away = player.position().add(5, 0, 0);
        var drop = new net.minecraft.world.entity.item.ItemEntity(level, away.x, away.y, away.z, new ItemStack(Items.OAK_SAPLING));
        drop.setNoPickUpDelay();
        level.addFreshEntity(drop);
        var orb = new net.minecraft.world.entity.ExperienceOrb(level, away.x, away.y, away.z, 3);
        level.addFreshEntity(orb);
        drop.setDeltaMovement(Vec3.ZERO);
        orb.setDeltaMovement(Vec3.ZERO);
        com.itmecasey.arctools.Mining.pull(player, axe);
        check("without the Magnet chip nothing is pulled", drop.getDeltaMovement().lengthSqr() < 0.01 && orb.getDeltaMovement().lengthSqr() < 0.01);
        axe = make(Kind.AXE, Map.of("magnet", 1));
        drop.setDeltaMovement(Vec3.ZERO);
        orb.setDeltaMovement(Vec3.ZERO);
        com.itmecasey.arctools.Mining.pull(player, axe);
        check("Magnet pulls an item the axe did not knock loose", drop.position().distanceTo(away) < 0.1 && drop.getDeltaMovement().x < -0.2);
        check("Magnet pulls experience orbs", orb.position().distanceTo(away) < 0.1 && orb.getDeltaMovement().x < -0.2);
        drop.setDeltaMovement(Vec3.ZERO);
        drop.setThrower(player.getUUID());
        com.itmecasey.arctools.Mining.pull(player, axe);
        check("Magnet leaves what the player threw away", drop.getDeltaMovement().lengthSqr() < 0.01);
        drop.discard();
        orb.discard();
    }

    private static UseOnContext use(BlockPos pos, Direction side) {
        return new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), side, pos, false));
    }

    private static void shovel() {
        ItemStack shovel = make(Kind.SHOVEL, Map.of("width", 2, "height", 2));
        wall(Blocks.DIRT);
        face(AT);
        player.gameMode.destroyBlock(AT);
        check("the shovel digs a 3x3", air(AT.offset(1, 1, 0)) && air(AT.offset(-1, -1, 0)));
        sweep();
        shovel = make(Kind.SHOVEL, Map.of("width", 2, "height", 2));
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                set(AT.offset(x, 0, z), Blocks.GRASS_BLOCK);
            }
        }
        player.moveTo(AT.getX() + 0.5, AT.getY() + 1, AT.getZ() + 0.5, 0.0F, 90.0F);
        shovel.useOn(use(AT, Direction.UP));
        check("the shovel paths an area", level.getBlockState(AT).is(Blocks.DIRT_PATH) && level.getBlockState(AT.offset(1, 0, 1)).is(Blocks.DIRT_PATH));
    }

    private static void hoe() {
        ItemStack hoe = make(Kind.HOE, Map.of("width", 2, "height", 2));
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                set(AT.offset(x, 0, z), Blocks.DIRT);
            }
        }
        player.moveTo(AT.getX() + 0.5, AT.getY() + 1, AT.getZ() + 0.5, 0.0F, 90.0F);
        hoe.useOn(use(AT, Direction.UP));
        check("the hoe tills a 3x3", level.getBlockState(AT).is(Blocks.FARMLAND) && level.getBlockState(AT.offset(-1, 0, -1)).is(Blocks.FARMLAND));
        CropBlock wheat = (CropBlock) Blocks.WHEAT;
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                level.setBlock(AT.offset(x, 1, z), wheat.getStateForAge(wheat.getMaxAge()), Block.UPDATE_CLIENTS);
            }
        }
        hoe = make(Kind.HOE, Map.of("width", 2, "height", 2));
        hoe.useOn(use(AT.above(), Direction.UP));
        check("without the Harvest chip the crops stay", wheat.isMaxAge(level.getBlockState(AT.above())));
        hoe = make(Kind.HOE, Map.of("width", 2, "height", 2, "harvest", 1, "magnet", 1));
        hoe.useOn(use(AT.above(), Direction.UP));
        check("Harvest replants the area", level.getBlockState(AT.above()).is(Blocks.WHEAT) && !wheat.isMaxAge(level.getBlockState(AT.above()))
                && !wheat.isMaxAge(level.getBlockState(AT.offset(1, 1, 1))));
        check("Harvest with Magnet drops the wheat to glide over", lying(Items.WHEAT) == 9 && player.getInventory().countItem(Items.WHEAT) == 0);
    }

    private static void grapple() {
        ItemStack hook = make(Kind.GRAPPLE, Map.of());
        for (int x = -3; x <= 3; x++) {
            for (int y = -3; y <= 3; y++) {
                set(AT.offset(x, y, 5), Blocks.STONE);
            }
        }
        face(AT);
        int before = Gear.energy(hook);
        hook.getItem().use(level, player, InteractionHand.MAIN_HAND);
        check("using the grappling hook casts it", Grapple.out(player));
        check("a cast costs energy", before - Gear.energy(hook) == Gear.cost(hook));
        for (int i = 0; i < 20; i++) {
            Grapple.tick(player);
        }
        Vec3 stuck = Grapple.position(player);
        check("the hook sticks in the wall", stuck != null && stuck.z > AT.getZ() + 4);
        hook.getItem().use(level, player, InteractionHand.MAIN_HAND);
        player.setDeltaMovement(Vec3.ZERO);
        Grapple.tick(player);
        check("reeling pulls the player toward the hook", player.getDeltaMovement().z > 0.2);
        Grapple.clear();
        check("a cleared hook is gone", !Grapple.out(player));

        sweep();
        hook = make(Kind.GRAPPLE, Map.of());
        face(AT);
        var cow = EntityType.COW.create(level);
        cow.setNoAi(true);
        cow.setNoGravity(true);
        cow.setPos(AT.getX() + 0.5, player.getEyeY() - 0.7, AT.getZ() + 2.5);
        level.addFreshEntity(cow);
        hook.getItem().use(level, player, InteractionHand.MAIN_HAND);
        for (int i = 0; i < 12; i++) {
            Grapple.tick(player);
        }
        hook.getItem().use(level, player, InteractionHand.MAIN_HAND);
        check("reeling a hooked mob pulls the mob", cow.getDeltaMovement().z < -0.1);
        check("and the hook comes back", !Grapple.out(player));
        cow.discard();
    }

    private static void rod() {
        ItemStack rod = make(Kind.ROD, Map.of("speed", 3, "fortune", 2));
        check("Speed III is Lure III on the rod", EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FISHING_SPEED, rod) == 3);
        check("Fortune II is Luck of the Sea II on the rod", EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FISHING_LUCK, rod) == 2);
        int before = Gear.energy(rod);
        face(AT);
        rod.getItem().use(level, player, InteractionHand.MAIN_HAND);
        check("the rod casts a bobber", player.fishing != null);
        check("a cast costs the rod energy", before - Gear.energy(rod) == Gear.cost(rod));
        rod.getItem().use(level, player, InteractionHand.MAIN_HAND);
        check("using it again reels in", player.fishing == null || player.fishing.isRemoved());
        player.fishing = null;
        rod = make(Kind.ROD, Map.of());
        ArcDrillItem.setEnergy(rod, 0);
        rod.getItem().use(level, player, InteractionHand.MAIN_HAND);
        check("an empty rod does not cast", player.fishing == null);
    }

    private static void lantern() {
        ItemStack lantern = make(Kind.LANTERN, Map.of("range", 5));
        player.moveTo(AT.getX() + 0.5, AT.getY(), AT.getZ() + 0.5, 0.0F, 0.0F);
        Lanterns.tick(player);
        BlockPos eyes = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
        check("holding a lantern that is off gives no light", air(eyes));
        lantern.getItem().use(level, player, InteractionHand.MAIN_HAND);
        Lanterns.tick(player);
        check("right-click switches it on", level.getBlockState(eyes).is(ModContent.LIGHT));
        check("the light is full strength", level.getBlockState(eyes).getLightEmission() == 15);
        int lights = 0;
        double farthest = 0;
        for (BlockPos p : BlockPos.betweenClosed(eyes.offset(-32, -8, -32), eyes.offset(32, 10, 32))) {
            if (level.isLoaded(p) && level.getBlockState(p).is(ModContent.LIGHT)) {
                lights++;
                farthest = Math.max(farthest, Math.sqrt(p.distSqr(eyes)));
            }
        }
        check("full-strength lights reach past a torch's range (" + lights + " lights, farthest " + (int) farthest + ")", lights > 10 && farthest > 15);
        lantern.getItem().use(level, player, InteractionHand.MAIN_HAND);
        Lanterns.tick(player);
        int left = 0;
        for (BlockPos p : BlockPos.betweenClosed(eyes.offset(-32, -8, -32), eyes.offset(32, 10, 32))) {
            if (level.isLoaded(p) && level.getBlockState(p).is(ModContent.LIGHT)) {
                left++;
            }
        }
        check("right-click switches it off and every light goes (" + left + " left)", left == 0);
        lantern.getItem().use(level, player, InteractionHand.MAIN_HAND);
        Lanterns.tick(player);
        player.moveTo(AT.getX() + 4.5, AT.getY(), AT.getZ() + 0.5, 0.0F, 0.0F);
        Lanterns.tick(player);
        BlockPos moved = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
        check("the light follows", level.getBlockState(moved).is(ModContent.LIGHT));
        int before = Gear.energy(lantern);
        for (int i = 0; i < 20; i++) {
            Lanterns.tick(player);
        }
        check("a lit lantern burns energy", Gear.energy(lantern) < before);
        ArcDrillItem.setEnergy(lantern, 0);
        Lanterns.tick(player);
        check("an empty lantern goes out", air(moved));
        Lanterns.clear();
        sweep();

        java.util.List<String> lines = new java.util.ArrayList<>();
        ItemStack pick = make(Kind.PICKAXE, Map.of("vein", 3, "magnet", 1));
        com.itmecasey.arctools.item.ArcHandheld.tooltip(pick, line -> lines.add(line.getString()));
        check("the tooltip lists the installed chips " + lines, lines.stream().anyMatch(l -> l.contains("vein") || l.contains("Vein"))
                && lines.stream().anyMatch(l -> l.contains("magnet") || l.contains("Magnet")));
    }

    private static void settings() {
        ItemStack pick = make(Kind.PICKAXE, Map.of("width", 5, "vein", 3));
        ToolSettingsMenu menu = new ToolSettingsMenu(1, player.getInventory());
        menu.clickMenuButton(player, ToolSettingsMenu.button("width", 2));
        check("the width slider turns the cut down", Gear.upgrades(pick).width() == 2);
        menu.clickMenuButton(player, ToolSettingsMenu.button("volume", 30));
        check("the volume is stored", Math.round(Gear.volume(pick) * 100) == 30);
        menu.clickMenuButton(player, ToolSettingsMenu.button("color", 0xFF8800));
        check("the color is stored", Gear.color(pick) == 0xFF8800);
        menu.clickMenuButton(player, ToolSettingsMenu.button("color", ToolSettingsMenu.OWN_COLOR));
        check("Default brings the color back", Gear.color(pick) == Gear.DEFAULT_COLOR);
        menu.clickMenuButton(player, ToolSettingsMenu.button("safe", 0));
        check("the Safe Mining switch flips", !Gear.safe(pick));
        menu.clickMenuButton(player, ToolSettingsMenu.button("item3", BuiltInRegistries.ITEM.getId(Items.DIRT) + 1));
        menu.clickMenuButton(player, ToolSettingsMenu.button("filter", 0));
        check("a filter place is stored", Gear.filterItems(pick).get(3).equals("minecraft:dirt") && !Gear.keeps(pick, new ItemStack(Items.DIRT)));
        Map<String, Object> read = ScriptReads.read(player);
        check("scripts can read the held tool", read != null && "arctools:arc_pickaxe".equals(read.get("id")));
    }
}
