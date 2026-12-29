package com.strongerbeacon.qa;

import com.strongerbeacon.StrongerBeaconEffects;
import com.strongerbeacon.beacon.RightMode;
import com.strongerbeacon.beacon.StrongerBeaconBlockEntity;
import com.strongerbeacon.beacon.StrongerBeaconMenu;
import com.strongerbeacon.beacon.StrongerBeaconRules;
import com.strongerbeacon.flight.FlightManager;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import com.strongerbeacon.client.StrongerBeaconScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.fml.ModList;

/**
 * Sequential QA driver. Tests run on a worker thread and bounce every world or
 * client operation onto the appropriate game thread, so waits never block the
 * server or render thread.
 */
@SuppressWarnings("deprecation")
final class QaTests {
    private static final BlockPos IRON_POS = new BlockPos(30, 200, 40);
    private static final BlockPos EMERALD_POS = new BlockPos(50, 200, 40);
    private static final BlockPos DIAMOND_POS = new BlockPos(70, 200, 40);
    private static final BlockPos NETHERITE_POS = new BlockPos(90, 200, 40);
    private static final BlockPos MIXED_POS = new BlockPos(30, 200, 70);
    private static final BlockPos PARTIAL_POS = new BlockPos(50, 200, 70);
    private static final BlockPos NON_BONUS_POS = new BlockPos(70, 200, 70);
    private static final BlockPos HOLE_POS = new BlockPos(90, 200, 70);
    private static final BlockPos MIXED_MIN_POS = new BlockPos(110, 200, 40);
    private static final BlockPos CONTROLLED_POS = new BlockPos(40, 200, 40);
    private static final BlockPos EFFECT_TEST_POS = new BlockPos(50, 200, 40);
    private static final BlockPos FLIGHT_PLATFORM = new BlockPos(500, 240, 500);
    private static final BlockPos[] LEVEL_TEST_POSITIONS = {
        IRON_POS, EMERALD_POS, DIAMOND_POS, NETHERITE_POS,
        MIXED_POS, PARTIAL_POS, NON_BONUS_POS, HOLE_POS, MIXED_MIN_POS
    };
    private static final Block[] IRON4 = {
        Blocks.IRON_BLOCK, Blocks.IRON_BLOCK, Blocks.IRON_BLOCK, Blocks.IRON_BLOCK
    };
    private static final Block[] EMERALD4 = {
        Blocks.EMERALD_BLOCK, Blocks.EMERALD_BLOCK, Blocks.EMERALD_BLOCK, Blocks.EMERALD_BLOCK
    };
    private static final Block[] DIAMOND4 = {
        Blocks.DIAMOND_BLOCK, Blocks.DIAMOND_BLOCK, Blocks.DIAMOND_BLOCK, Blocks.DIAMOND_BLOCK
    };
    private static final Block[] NETHERITE4 = {
        Blocks.NETHERITE_BLOCK, Blocks.NETHERITE_BLOCK, Blocks.NETHERITE_BLOCK, Blocks.NETHERITE_BLOCK
    };

    private final String mode;
    private final Path reportPath;
    private Minecraft minecraft;
    private MinecraftServer server;
    private ServerLevel level;
    private ServerPlayer player;
    private BeaconBlockEntity controlledBeacon;
    private BeaconMenu serverOpenMenu;
    private int passed;
    private int failed;

    QaTests(String mode) {
        this.mode = mode;
        this.reportPath = FMLPaths.GAMEDIR.get().resolve("strongerbeacon-qa-" + mode + ".txt");
    }

    void start() {
        Thread thread = new Thread(this::run, "StrongerBeacon-QA-" + this.mode);
        thread.setDaemon(true);
        thread.start();
    }

    private void run() {
        try {
            this.beginReport();
            this.initialize();
            switch (this.mode) {
                case "logic" -> this.runLogicTests();
                case "ui" -> this.runUiTests();
                case "manual" -> this.runManualMode();
                default -> throw new IllegalArgumentException("Unknown QA mode: " + this.mode);
            }
        } catch (Throwable throwable) {
            this.failed++;
            this.line("FATAL " + throwable);
            for (StackTraceElement element : throwable.getStackTrace()) {
                this.line("  at " + element);
            }
        } finally {
            this.line("SUMMARY passed=" + this.passed + " failed=" + this.failed);
            this.line("QA_COMPLETE");
        }
    }

    private void beginReport() throws Exception {
        Files.createDirectories(this.reportPath.getParent());
        Files.writeString(
                this.reportPath,
                "StrongerBeacon QA mode=" + this.mode + System.lineSeparator(),
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING);
    }

    private void initialize() throws Exception {
        this.minecraft = Minecraft.getInstance();
        for (int attempt = 0; attempt < 600; attempt++) {
            this.server = this.minecraft.getSingleplayerServer();
            if (this.server != null && this.minecraft.player != null) {
                break;
            }
            Thread.sleep(100L);
        }
        if (this.server == null || this.minecraft.player == null) {
            throw new IllegalStateException("Integrated server/player did not become available");
        }
        this.player = this.onServer(() -> this.server.getPlayerList().getPlayers().get(0));
        this.level = this.onServer(this.server::overworld);
        this.onServer(() -> {
            this.server.setDifficulty(Difficulty.PEACEFUL, true);
            // Move the player to the overworld and prepare a safe, empty
            // high-altitude room. The previous QA world had the player in a
            // modded dimension, so overworld effects never reached them.
            this.prepareSafeFlightRoom();
            this.prepareEffectTestPlatform();
            // setBlock loads the test chunks, but only forced/ticking chunks run
            // block-entity ticks. Force every chunk used by the structures.
            for (BlockPos pos : LEVEL_TEST_POSITIONS) {
                this.level.setChunkForced(pos.getX() >> 4, pos.getZ() >> 4, true);
            }
            this.level.setChunkForced(CONTROLLED_POS.getX() >> 4, CONTROLLED_POS.getZ() >> 4, true);
            this.level.setChunkForced(FLIGHT_PLATFORM.getX() >> 4, FLIGHT_PLATFORM.getZ() >> 4, true);
            this.player.setGameMode(GameType.SPECTATOR);
            this.player.teleportTo(
                    this.level,
                    FLIGHT_PLATFORM.getX() + 0.5,
                    FLIGHT_PLATFORM.getY(),
                    FLIGHT_PLATFORM.getZ() + 0.5,
                    Set.of(),
                    0.0F,
                    0.0F,
                    true);
            return null;
        });
        this.awaitTicks(40);
        this.line("ENV minecraft=" + this.server.getServerVersion()
                + " player=" + this.player.getName().getString()
                + " playerDim=" + this.onServer(() -> this.player.level().dimension().identifier())
                + " playerPos=" + this.onServer(() -> this.player.position())
                + " playerMode=" + this.onServer(() -> this.player.gameMode.getGameModeForPlayer())
                + " alive=" + this.onServer(this.player::isAlive)
                + " health=" + this.onServer(this.player::getHealth)
                + " level=" + this.level.dimension().identifier());
    }

    private synchronized void line(String text) {
        try {
            Files.writeString(
                    this.reportPath,
                    text + System.lineSeparator(),
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } catch (Exception exception) {
            exception.printStackTrace();
        }
        System.out.println("[StrongerBeaconQA] " + text);
    }

    private void check(String name, boolean condition) {
        if (condition) {
            this.passed++;
            this.line("PASS " + name);
        } else {
            this.failed++;
            this.line("FAIL " + name);
        }
    }

    private void checkEquals(String name, Object expected, Object actual) {
        boolean equal = Objects.equals(expected, actual);
        if (equal) {
            this.passed++;
            this.line("PASS " + name);
        } else {
            this.failed++;
            this.line("FAIL " + name + " expected=" + expected + " actual=" + actual);
        }
    }

    private void checkFloat(String name, double expected, double actual, double tolerance) {
        boolean equal = Math.abs(expected - actual) <= tolerance;
        if (equal) {
            this.passed++;
            this.line("PASS " + name);
        } else {
            this.failed++;
            this.line("FAIL " + name + " expected=" + expected + " actual=" + actual);
        }
    }

    private void section(String name) {
        this.line("---- " + name + " ----");
    }

    private <T> T onServer(Supplier<T> action) throws Exception {
        try {
            return this.server.submit(action).get(45L, TimeUnit.SECONDS);
        } catch (ExecutionException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof Exception checked) {
                throw checked;
            }
            throw new RuntimeException(cause);
        }
    }

    private <T> T onClient(Supplier<T> action) throws Exception {
        try {
            return this.minecraft.submit(action).get(45L, TimeUnit.SECONDS);
        } catch (ExecutionException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof Exception checked) {
                throw checked;
            }
            throw new RuntimeException(cause);
        }
    }

    private void awaitTicks(int ticks) throws Exception {
        // TickTask is a priority work item, and MinecraftServer may run it early
        // whenever the current tick has spare time. Use a real ServerTickEvent
        // counter instead, so waiting N ticks means N completed server ticks.
        long target = QaMod.serverTicks() + ticks;
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(90L);
        while (QaMod.serverTicks() < target) {
            if (System.nanoTime() > deadline) {
                throw new IllegalStateException("Timed out waiting " + ticks + " server ticks");
            }
            Thread.sleep(10L);
        }
    }

    // ---------------------------------------------------------------------
    // Logic/build/effect tests
    // ---------------------------------------------------------------------

    private void runLogicTests() throws Exception {
        this.testLayerBonusesAndRanges();
        this.testLevelFourAndVanillaBehavior();
        this.testLevelFive();
        this.testLevelSix();
        this.testLevelSeven();
        this.testLevelEight();
        this.testPersistenceAndLevelDrop();
        this.testFlightMechanics();
        this.testAnvilCraftCursedBeacon();
    }

    private void testAnvilCraftCursedBeacon() throws Exception {
        this.section("AnvilCraft cursed-gold beacon conversion");
        if (!ModList.get().isLoaded("anvilcraft")) {
            this.line("SKIP anvilcraft.notLoaded");
            return;
        }
        Block cursedBlock = anvilcraftBlock("cursed_gold_block");
        Block corruptedBeacon = anvilcraftBlock("corrupted_beacon");
        Item cursedIngot = anvilcraftItem("cursed_gold_ingot");
        if (cursedBlock == null || corruptedBeacon == null || cursedIngot == null) {
            this.line("SKIP anvilcraft.entriesMissing");
            return;
        }

        // Four complete cursed-gold layers make AnvilCraft's conversion
        // deterministic (100%). Calling the extended menu commit must reach
        // vanilla BeaconMenu.updateEffects and therefore AnvilCraft's
        // PaymentSlot.remove injection point.
        this.buildControlled(
                new Block[] {cursedBlock, cursedBlock, cursedBlock, cursedBlock}, 0, null);
        boolean converted = this.onServer(() -> {
            BeaconMenu menu = this.newPaidMenuWithoutPayment();
            menu.getSlot(0).set(new ItemStack(cursedIngot));
            boolean accepted = ((StrongerBeaconMenu) menu).strongerbeacon$setEffects(
                    Optional.of(MobEffects.SPEED), RightMode.NONE);
            return accepted
                    && this.level.getBlockState(CONTROLLED_POS).is(corruptedBeacon)
                    && !menu.hasPayment();
        });
        this.check("anvilcraft.cursedGoldConvertedBeacon", converted);
        this.check("anvilcraft.corruptedBeaconBlockEntity", this.onServer(() -> {
            BlockEntity blockEntity = this.level.getBlockEntity(CONTROLLED_POS);
            return this.level.getBlockState(CONTROLLED_POS).is(corruptedBeacon)
                    && blockEntity != null
                    && !(blockEntity instanceof BeaconBlockEntity);
        }));
    }

    private record Snapshot(int base, int extra, int total) {
    }

    private Snapshot snapshot(BeaconBlockEntity beacon) {
        StrongerBeaconBlockEntity duck = (StrongerBeaconBlockEntity) (Object) beacon;
        return new Snapshot(
                duck.strongerbeacon$getBaseLevels(),
                duck.strongerbeacon$getExtraQuarterLevels(),
                duck.strongerbeacon$getTotalQuarterLevels());
    }

    private void checkLevel(
            String name, Snapshot snapshot, int base, int extra, double expectedRange) {
        this.checkEquals(name + ".base", base, snapshot.base());
        this.checkEquals(name + ".extraQuarters", extra, snapshot.extra());
        this.checkEquals(name + ".totalQuarters", base * 4 + extra, snapshot.total());
        this.checkEquals(
                name + ".displayLevel",
                StrongerBeaconRules.formatQuarterLevels(base * 4 + extra),
                StrongerBeaconRules.formatQuarterLevels(snapshot.total()));
        this.checkFloat(
                name + ".range",
                expectedRange,
                StrongerBeaconRules.effectRange(snapshot.base(), snapshot.extra()),
                1.0E-9);
    }

    private void testLayerBonusesAndRanges() throws Exception {
        this.section("layer bonuses and ranges");
        this.onServer(() -> {
            this.buildBeacon(IRON_POS, IRON4, 0, null);
            this.buildBeacon(EMERALD_POS, EMERALD4, 0, null);
            this.buildBeacon(DIAMOND_POS, DIAMOND4, 0, null);
            this.buildBeacon(NETHERITE_POS, NETHERITE4, 0, null);
            // layer 4 is half diamond / half emerald: the layer takes its
            // lowest material, emerald (+0.25), so the total is 6.0.
            this.buildBeacon(
                    MIXED_POS,
                    new Block[] {
                        Blocks.EMERALD_BLOCK, Blocks.DIAMOND_BLOCK,
                        Blocks.NETHERITE_BLOCK, Blocks.DIAMOND_BLOCK
                    },
                    4,
                    Blocks.EMERALD_BLOCK);
            // only three complete netherite layers: base 3 + 3 bonus levels.
            this.buildBeacon(
                    PARTIAL_POS,
                    new Block[] {
                        Blocks.NETHERITE_BLOCK, Blocks.NETHERITE_BLOCK,
                        Blocks.NETHERITE_BLOCK, null
                    },
                    0,
                    null);
            this.buildBeacon(
                    NON_BONUS_POS,
                    new Block[] {
                        Blocks.IRON_BLOCK, Blocks.GOLD_BLOCK, Blocks.IRON_BLOCK, Blocks.GOLD_BLOCK
                    },
                    0,
                    null);
            this.buildBeacon(
                    HOLE_POS,
                    new Block[] {
                        Blocks.NETHERITE_BLOCK, Blocks.IRON_BLOCK,
                        Blocks.NETHERITE_BLOCK, Blocks.NETHERITE_BLOCK
                    },
                    0,
                    null);
            // Punch a hole in layer 2; nothing above may count.
            this.level.setBlock(HOLE_POS.offset(0, -2, 0), Blocks.AIR.defaultBlockState(), 3);
            // Mixed-layer minimum rule:
            //   layer 1 = diamond + emerald + iron -> +0
            //   layer 2 = diamond + netherite      -> +0.5
            //   layer 3 = all netherite            -> +1.0
            //   layer 4 = all netherite            -> +1.0
            // Base 4.0 + 2.5 = 6.5.
            this.buildBeacon(
                    MIXED_MIN_POS,
                    new Block[] {
                        Blocks.DIAMOND_BLOCK, Blocks.DIAMOND_BLOCK,
                        Blocks.NETHERITE_BLOCK, Blocks.NETHERITE_BLOCK
                    },
                    0,
                    null);
            this.level.setBlock(MIXED_MIN_POS.offset(0, -1, 0), Blocks.EMERALD_BLOCK.defaultBlockState(), 3);
            this.level.setBlock(MIXED_MIN_POS.offset(1, -1, 1), Blocks.IRON_BLOCK.defaultBlockState(), 3);
            this.level.setBlock(MIXED_MIN_POS.offset(-2, -2, 0), Blocks.NETHERITE_BLOCK.defaultBlockState(), 3);
            this.level.setBlock(MIXED_MIN_POS.offset(2, -2, 0), Blocks.NETHERITE_BLOCK.defaultBlockState(), 3);
            this.level.setBlock(MIXED_MIN_POS.offset(0, -2, 2), Blocks.NETHERITE_BLOCK.defaultBlockState(), 3);
            this.level.setBlock(MIXED_MIN_POS.offset(0, -2, -2), Blocks.NETHERITE_BLOCK.defaultBlockState(), 3);
            return null;
        });
        this.awaitTicks(110);

        this.line("DIAG layerProbe " + this.onServer(() -> this.beaconDiagnostic(IRON_POS)));

        List<Snapshot> snapshots = this.onServer(() -> {
            List<Snapshot> list = new ArrayList<>();
            for (BlockPos pos : LEVEL_TEST_POSITIONS) {
                list.add(this.snapshot((BeaconBlockEntity) this.level.getBlockEntity(pos)));
            }
            return list;
        });
        this.checkLevel("level.iron4", snapshots.get(0), 4, 0, 50.0);
        this.checkLevel("level.emerald4", snapshots.get(1), 4, 4, 82.0);
        this.checkLevel("level.diamond4", snapshots.get(2), 4, 8, 114.0);
        this.checkLevel("level.netherite4", snapshots.get(3), 4, 16, 178.0);
        this.checkLevel("level.mixedDiamondEmeraldLowestWins", snapshots.get(4), 4, 8, 114.0);
        this.checkLevel("level.netheriteOnly3Layers", snapshots.get(5), 3, 12, 136.0);
        this.checkLevel("level.goldIronNoBonus", snapshots.get(6), 4, 0, 50.0);
        this.checkLevel("level.holeStopsBonusesAbove", snapshots.get(7), 1, 4, 52.0);
        this.checkLevel("level.mixedLowestWinsIronAndDiamondNetherite", snapshots.get(8), 4, 10, 130.0);
        this.checkEquals(
                "level.mixedLowestWins.displayLevel",
                "6.5",
                StrongerBeaconRules.formatQuarterLevels(snapshots.get(8).total()));

        this.checkEquals(
                "range.allEmerald.totalLevel",
                "5",
                StrongerBeaconRules.formatQuarterLevels(snapshots.get(1).total()));
        this.checkEquals(
                "range.allDiamond.totalLevel",
                "6",
                StrongerBeaconRules.formatQuarterLevels(snapshots.get(2).total()));
        this.checkEquals(
                "range.allNetherite.totalLevel",
                "8",
                StrongerBeaconRules.formatQuarterLevels(snapshots.get(3).total()));

        this.onServer(() -> {
            for (BlockPos pos : LEVEL_TEST_POSITIONS) {
                this.removeBeacon(pos);
            }
            return null;
        });
        this.awaitTicks(10);
    }

    private void buildControlled(Block[] layers, int mixedLayer, Block mixedAlt) throws Exception {
        this.onServer(() -> this.buildBeacon(CONTROLLED_POS, layers, mixedLayer, mixedAlt));
        this.awaitTicks(110);
        this.controlledBeacon = this.onServer(
                () -> (BeaconBlockEntity) this.level.getBlockEntity(CONTROLLED_POS));
    }

    private void setControlledLayersOnly(Block[] layers) throws Exception {
        this.onServer(() -> {
            for (int step = 1; step <= 4; step++) {
                Block material = layers[step - 1];
                for (int dx = -step; dx <= step; dx++) {
                    for (int dz = -step; dz <= step; dz++) {
                        this.level.setBlock(
                                CONTROLLED_POS.offset(dx, -step, dz),
                                material == null ? Blocks.AIR.defaultBlockState() : material.defaultBlockState(),
                                3);
                    }
                }
            }
            return null;
        });
        this.awaitTicks(110);
    }

    private void removeControlled() throws Exception {
        this.onServer(() -> {
            this.removeBeacon(CONTROLLED_POS);
            return null;
        });
        this.awaitTicks(10);
    }

    private record DirectEffect(int amplifier, int duration) {
    }

    private DirectEffect applyDirect(Holder<MobEffect> primary, double xOffset) throws Exception {
        this.onServer(() -> {
            this.player.teleportTo(
                    CONTROLLED_POS.getX() + xOffset,
                    CONTROLLED_POS.getY() + 2.0,
                    CONTROLLED_POS.getZ() + 0.5);
            this.player.removeAllEffects();
            return null;
        });
        // Give the server one tick to move the player into the target chunk's
        // entity lookup before querying entities inside the beacon AABB.
        this.awaitTicks(1);
        return this.onServer(() -> {
            this.player.removeAllEffects();
            StrongerBeaconRules.applyEffects(
                    this.level,
                    CONTROLLED_POS,
                    null,
                    null,
                    (StrongerBeaconBlockEntity) (Object) this.controlledBeacon);
            MobEffectInstance instance = this.player.getEffect(primary);
            if (instance == null) {
                StrongerBeaconBlockEntity duck = (StrongerBeaconBlockEntity) (Object) this.controlledBeacon;
                int total = duck.strongerbeacon$getTotalQuarterLevels();
                int base = duck.strongerbeacon$getBaseLevels();
                double range = StrongerBeaconRules.effectRange(base, Math.max(0, total - base * 4));
                AABB area = new AABB(CONTROLLED_POS)
                        .inflate(range)
                        .expandTowards(0.0, this.level.getHeight(), 0.0);
                List<Player> nearby = this.level.getEntitiesOfClass(Player.class, area);
                boolean manualAdd = this.player.addEffect(new MobEffectInstance(primary, 100, 0, true, true));
                MobEffectInstance manualInstance = this.player.getEffect(primary);
                this.line("DIAG applyDirectNull requested=" + primary.value()
                        + " isPrimary=" + StrongerBeaconRules.isPrimaryEffect(primary)
                        + " required=" + StrongerBeaconRules.requiredQuarterLevelsForPrimary(primary)
                        + " duckPrimary=" + (duck.strongerbeacon$getPrimaryPower() == null
                                ? "null" : duck.strongerbeacon$getPrimaryPower().value())
                        + " total=" + total + " base=" + base + " mode=" + duck.strongerbeacon$getRightMode()
                        + " playerPos=" + this.player.position()
                        + " playerDim=" + this.player.level().dimension().identifier()
                        + " playerMode=" + this.player.gameMode.getGameModeForPlayer()
                        + " alive=" + this.player.isAlive() + " health=" + this.player.getHealth()
                        + " areaContains=" + area.contains(this.player.position())
                        + " nearby=" + nearby.size()
                        + " nearbySelf=" + nearby.contains(this.player)
                        + " manualAdd=" + manualAdd
                        + " manualVisible=" + (manualInstance != null)
                        + " effectCount=" + this.player.getActiveEffects().size()
                        + " primaryClass=" + primary.getClass().getName());
                this.player.removeEffect(primary);
            }
            return instance == null ? null : new DirectEffect(instance.getAmplifier(), instance.getDuration());
        });
    }

    private boolean hasIndependent(Holder<MobEffect> secondary) throws Exception {
        return this.onServer(() -> this.player.hasEffect(secondary));
    }

    private void equipSpectatorNearControlled() throws Exception {
        this.onServer(() -> {
            // Spectators are not returned by the entity query used by beacon
            // effects. Creative players are, and also do not fall while the
            // test moves them to exact range boundaries in mid-air.
            this.player.setGameMode(GameType.CREATIVE);
            this.player.removeAllEffects();
            this.player.teleportTo(
                    EFFECT_TEST_POS.getX() + 0.5,
                    EFFECT_TEST_POS.getY(),
                    EFFECT_TEST_POS.getZ() + 0.5);
            return null;
        });
        this.awaitTicks(1);
    }

    private void testLevelFourAndVanillaBehavior() throws Exception {
        this.section("level 4 / vanilla-equivalent behavior");
        this.buildControlled(IRON4, 0, null);
        this.equipSpectatorNearControlled();
        this.checkEquals(
                "level4.totalQuarters",
                16,
                this.onServer(() -> ((StrongerBeaconBlockEntity) (Object) this.controlledBeacon)
                        .strongerbeacon$getTotalQuarterLevels()));

        int initialLevels = this.onServer(() -> {
            BeaconMenu menu = this.newPaidMenu();
            return menu.getLevels();
        });
        this.checkEquals("level4.menuLevels", 16, initialLevels);
        this.check("level4.menuHasPayment", this.onServer(() -> this.newPaidMenu().hasPayment()));

        // Pure threshold checks for all columns.
        Holder<MobEffect> flight = StrongerBeaconEffects.flight();
        this.check("thresholds.regen.15", !StrongerBeaconRules.isValidSelection(
                MobEffects.SPEED, RightMode.REGENERATION, 15));
        this.check("thresholds.regen.16", StrongerBeaconRules.isValidSelection(
                MobEffects.SPEED, RightMode.REGENERATION, 16));
        this.check("thresholds.amp2.16", StrongerBeaconRules.isValidSelection(
                MobEffects.SPEED, RightMode.AMPLIFIER_II, 16));
        this.check("thresholds.luck.19", !StrongerBeaconRules.isValidSelection(
                MobEffects.LUCK, RightMode.NONE, 19));
        this.check("thresholds.luck.20", StrongerBeaconRules.isValidSelection(
                MobEffects.LUCK, RightMode.NONE, 20));
        this.check("thresholds.saturation.23", !StrongerBeaconRules.isValidSelection(
                MobEffects.SPEED, RightMode.SATURATION, 23));
        this.check("thresholds.saturation.24", StrongerBeaconRules.isValidSelection(
                MobEffects.SPEED, RightMode.SATURATION, 24));
        this.check("thresholds.hero.27", !StrongerBeaconRules.isValidSelection(
                MobEffects.HERO_OF_THE_VILLAGE, RightMode.NONE, 27));
        this.check("thresholds.hero.28", StrongerBeaconRules.isValidSelection(
                MobEffects.HERO_OF_THE_VILLAGE, RightMode.NONE, 28));
        this.check("thresholds.flight.27", !StrongerBeaconRules.isValidSelection(
                flight, RightMode.NONE, 27));
        this.check("thresholds.flight.28", StrongerBeaconRules.isValidSelection(
                flight, RightMode.NONE, 28));
        this.check("thresholds.flightWithII.28", StrongerBeaconRules.isValidSelection(
                flight, RightMode.AMPLIFIER_II, 28));
        this.check("thresholds.flightWithIII.31", !StrongerBeaconRules.isValidSelection(
                flight, RightMode.AMPLIFIER_III, 31));
        this.check("thresholds.flightWithIII.32", StrongerBeaconRules.isValidSelection(
                flight, RightMode.AMPLIFIER_III, 32));
        Holder<MobEffect> trueStrength = StrongerBeaconEffects.trueStrength();
        this.check("thresholds.trueStrength.31", !StrongerBeaconRules.isValidSelection(
                trueStrength, RightMode.NONE, 31));
        this.check("thresholds.trueStrength.32", StrongerBeaconRules.isValidSelection(
                trueStrength, RightMode.NONE, 32));
        this.check("thresholds.trueStrengthWithIII.32", StrongerBeaconRules.isValidSelection(
                trueStrength, RightMode.AMPLIFIER_III, 32));

        // Invalid selections at level 4 must not consume payment or change state.
        boolean invalidLuck = this.onServer(() -> {
            BeaconMenu menu = this.newPaidMenu();
            boolean accepted = ((StrongerBeaconMenu) menu).strongerbeacon$setEffects(
                    Optional.of(MobEffects.LUCK), RightMode.NONE);
            return accepted || !menu.hasPayment();
        });
        this.check("level4.invalidLuckRejectedAndPaymentKept", !invalidLuck);
        boolean invalidSaturation = this.onServer(() -> {
            BeaconMenu menu = this.newPaidMenu();
            boolean accepted = ((StrongerBeaconMenu) menu).strongerbeacon$setEffects(
                    Optional.of(MobEffects.SPEED), RightMode.SATURATION);
            return accepted || !menu.hasPayment();
        });
        this.check("level4.invalidSaturationRejectedAndPaymentKept", !invalidSaturation);

        // Valid vanilla primary + Regeneration combination.
        boolean speedRegen = this.onServer(() -> {
            BeaconMenu menu = this.newPaidMenu();
            return ((StrongerBeaconMenu) menu).strongerbeacon$setEffects(
                    Optional.of(MobEffects.SPEED), RightMode.REGENERATION);
        });
        this.check("level4.speedRegenAccepted", speedRegen);
        this.checkEquals(
                "level4.storedModeRegen",
                RightMode.REGENERATION,
                this.onServer(() -> ((StrongerBeaconBlockEntity) (Object) this.controlledBeacon)
                        .strongerbeacon$getRightMode()));
        this.check(
                "level4.menuSecondaryGetterRegen",
                this.onServer(() -> {
                    BeaconMenu menu = this.newPaidMenuWithoutPayment();
                    return menu.getSecondaryEffect() != null
                            && menu.getSecondaryEffect().value() == MobEffects.REGENERATION.value();
                }));
        DirectEffect speedView = this.applyDirect(MobEffects.SPEED, 5.0);
        this.check("level4.speedRegen.speedI", speedView != null && speedView.amplifier() == 0);
        this.check("level4.speedRegen.duration340", speedView != null && speedView.duration() == 340);
        this.check("level4.speedRegen.regenPresent", this.hasIndependent(MobEffects.REGENERATION));
        this.check("level4.speedRegen.noSaturation", !this.hasIndependent(MobEffects.SATURATION));

        // Vanilla "Level II" path (secondary == primary) still works.
        boolean legacyAmp2 = this.onServer(() -> {
            BeaconMenu menu = this.newPaidMenu();
            boolean accepted = menu.updateEffects(
                    Optional.of(MobEffects.SPEED), Optional.of(MobEffects.SPEED));
            if (!accepted) {
                return false;
            }
            StrongerBeaconBlockEntity duck = (StrongerBeaconBlockEntity) (Object) this.controlledBeacon;
            return duck.strongerbeacon$getRightMode() == RightMode.AMPLIFIER_II
                    && this.hasSecondaryPower(duck, MobEffects.SPEED);
        });
        this.check("level4.legacyLevelII.acceptedAndStored", legacyAmp2);
        DirectEffect amp2View = this.applyDirect(MobEffects.SPEED, 5.0);
        this.check("level4.speedII.amplifier1", amp2View != null && amp2View.amplifier() == 1);
        this.check("level4.speedII.noRegen", !this.hasIndependent(MobEffects.REGENERATION));

        // Vanilla packet path with an independent secondary.
        boolean legacyRegen = this.onServer(() -> {
            BeaconMenu menu = this.newPaidMenu();
            boolean accepted = menu.updateEffects(
                    Optional.of(MobEffects.SPEED), Optional.of(MobEffects.REGENERATION));
            return accepted && ((StrongerBeaconBlockEntity) (Object) this.controlledBeacon)
                    .strongerbeacon$getRightMode() == RightMode.REGENERATION;
        });
        this.check("level4.legacyRegen.acceptedAndStored", legacyRegen);

        // Radius boundary at level 4: vanilla 50 blocks.
        this.check("level4.radiusSetup.speedII", this.onServer(() -> {
            BeaconMenu menu = this.newPaidMenu();
            return ((StrongerBeaconMenu) menu).strongerbeacon$setEffects(
                    Optional.of(MobEffects.SPEED), RightMode.AMPLIFIER_II);
        }));
        boolean inRange = this.applyDirect(MobEffects.SPEED, 48.5) != null;
        boolean outOfRange = this.applyDirect(MobEffects.SPEED, 52.0) == null;
        this.check("level4.range50.insideAccepted", inRange);
        this.check("level4.range50.outsideRejected", outOfRange);

        // Real world tick path: restore a valid selection, stand in range, and
        // wait for the beacon's 80-tick application.
        this.onServer(() -> {
            BeaconMenu menu = this.newPaidMenu();
            return ((StrongerBeaconMenu) menu).strongerbeacon$setEffects(
                    Optional.of(MobEffects.SPEED), RightMode.AMPLIFIER_II);
        });
        this.onServer(() -> {
            this.player.removeAllEffects();
            this.player.teleportTo(
                    EFFECT_TEST_POS.getX() + 0.5,
                    EFFECT_TEST_POS.getY(),
                    EFFECT_TEST_POS.getZ() + 0.5);
            return null;
        });
        this.awaitTicks(85);
        int worldTickAmp = this.onServer(() -> {
            MobEffectInstance instance = this.player.getEffect(MobEffects.SPEED);
            return instance == null ? -99 : instance.getAmplifier();
        });
        this.checkEquals("level4.worldTickAppliesSpeedII", 1, worldTickAmp);

        // Vanilla edge case: a page-one primary selected earlier remains active
        // after the pyramid is reduced, even below that primary's normal tier.
        this.check("level4.retainedSetup.strengthII", this.onServer(() -> {
            BeaconMenu menu = this.newPaidMenu();
            return ((StrongerBeaconMenu) menu).strongerbeacon$setEffects(
                    Optional.of(MobEffects.STRENGTH), RightMode.AMPLIFIER_II);
        }));
        this.setControlledLayersOnly(new Block[] {
            Blocks.IRON_BLOCK, Blocks.IRON_BLOCK, null, null
        });
        Snapshot reduced = this.onServer(() -> this.snapshot(this.controlledBeacon));
        this.checkLevel("level4.reducedToTwoLayers", reduced, 2, 0, 30.0);
        DirectEffect retainedStrength = this.applyDirect(MobEffects.STRENGTH, 5.0);
        this.check("level4.retainedStrengthStillAppliesLikeVanilla",
                retainedStrength != null && retainedStrength.amplifier() == 0);
        this.check("level4.retainedAmplifierLockedBelowFour",
                this.onServer(() -> ((StrongerBeaconBlockEntity) (Object) this.controlledBeacon)
                        .strongerbeacon$getRightMode() == RightMode.AMPLIFIER_II));
    }

    private void testLevelFive() throws Exception {
        this.section("level 5 / emerald whole layers");
        this.buildControlled(EMERALD4, 0, null);
        this.equipSpectatorNearControlled();
        Snapshot snapshot = this.onServer(() -> this.snapshot(this.controlledBeacon));
        this.checkLevel("level5", snapshot, 4, 4, 82.0);

        boolean invalidSaturation = this.onServer(() -> {
            BeaconMenu menu = this.newPaidMenu();
            boolean accepted = ((StrongerBeaconMenu) menu).strongerbeacon$setEffects(
                    Optional.of(MobEffects.LUCK), RightMode.SATURATION);
            return accepted || !menu.hasPayment();
        });
        this.check("level5.saturationStillLocked", !invalidSaturation);
        boolean invalidHero = this.onServer(() -> {
            BeaconMenu menu = this.newPaidMenu();
            boolean accepted = ((StrongerBeaconMenu) menu).strongerbeacon$setEffects(
                    Optional.of(MobEffects.HERO_OF_THE_VILLAGE), RightMode.NONE);
            return accepted || !menu.hasPayment();
        });
        this.check("level5.heroStillLocked", !invalidHero);
        boolean invalidFlightIII = this.onServer(() -> {
            BeaconMenu menu = this.newPaidMenu();
            boolean accepted = ((StrongerBeaconMenu) menu).strongerbeacon$setEffects(
                    Optional.of(StrongerBeaconEffects.flight()), RightMode.AMPLIFIER_III);
            return accepted || !menu.hasPayment();
        });
        this.check("level5.flightIIILocked", !invalidFlightIII);

        boolean luck = this.onServer(() -> {
            BeaconMenu menu = this.newPaidMenu();
            return ((StrongerBeaconMenu) menu).strongerbeacon$setEffects(
                    Optional.of(MobEffects.LUCK), RightMode.NONE);
        });
        this.check("level5.luckAccepted", luck);
        DirectEffect luckI = this.applyDirect(MobEffects.LUCK, 5.0);
        this.check("level5.luckI", luckI != null && luckI.amplifier() == 0);
        this.check("level5.luckI.duration380", luckI != null && luckI.duration() == 380);

        boolean luckII = this.onServer(() -> {
            BeaconMenu menu = this.newPaidMenu();
            return ((StrongerBeaconMenu) menu).strongerbeacon$setEffects(
                    Optional.of(MobEffects.LUCK), RightMode.AMPLIFIER_II);
        });
        this.check("level5.luckIIAccepted", luckII);
        DirectEffect luckView = this.applyDirect(MobEffects.LUCK, 5.0);
        this.check("level5.luckII", luckView != null && luckView.amplifier() == 1);
        this.check("level5.luckII.noRegen", !this.hasIndependent(MobEffects.REGENERATION));

        boolean inside = this.applyDirect(MobEffects.LUCK, 81.0) != null;
        boolean outside = this.applyDirect(MobEffects.LUCK, 83.5) == null;
        this.check("level5.range82.insideAccepted", inside);
        this.check("level5.range82.outsideRejected", outside);

        this.onServer(() -> {
            this.player.removeAllEffects();
            this.player.teleportTo(
                    EFFECT_TEST_POS.getX() + 0.5,
                    EFFECT_TEST_POS.getY(),
                    EFFECT_TEST_POS.getZ() + 0.5);
            return null;
        });
        this.awaitTicks(85);
        int luckTickAmp = this.onServer(() -> {
            MobEffectInstance instance = this.player.getEffect(MobEffects.LUCK);
            return instance == null ? -99 : instance.getAmplifier();
        });
        this.checkEquals("level5.worldTickAppliesLuckII", 1, luckTickAmp);
    }

    private void testLevelSix() throws Exception {
        this.section("level 6 / diamond whole layers + saturation");
        this.buildControlled(DIAMOND4, 0, null);
        this.equipSpectatorNearControlled();
        Snapshot snapshot = this.onServer(() -> this.snapshot(this.controlledBeacon));
        this.checkLevel("level6", snapshot, 4, 8, 114.0);

        boolean saturation = this.onServer(() -> {
            BeaconMenu menu = this.newPaidMenu();
            boolean accepted = ((StrongerBeaconMenu) menu).strongerbeacon$setEffects(
                    Optional.of(MobEffects.STRENGTH), RightMode.SATURATION);
            if (!accepted) {
                return false;
            }
            StrongerBeaconBlockEntity duck = (StrongerBeaconBlockEntity) (Object) this.controlledBeacon;
            return duck.strongerbeacon$getRightMode() == RightMode.SATURATION
                    && this.hasSecondaryPower(duck, MobEffects.SATURATION)
                    && menu.getSecondaryEffect() != null
                    && menu.getSecondaryEffect().value() == MobEffects.SATURATION.value();
        });
        this.check("level6.strengthSaturationAcceptedAndStored", saturation);
        DirectEffect strengthI = this.applyDirect(MobEffects.STRENGTH, 5.0);
        this.check("level6.strengthI", strengthI != null && strengthI.amplifier() == 0);
        this.check("level6.strengthI.duration420", strengthI != null && strengthI.duration() == 420);
        this.check("level6.saturationPresent", this.hasIndependent(MobEffects.SATURATION));
        this.check("level6.saturation.noRegen", !this.hasIndependent(MobEffects.REGENERATION));

        boolean amp3Rejected = this.onServer(() -> {
            BeaconMenu menu = this.newPaidMenu();
            boolean accepted = ((StrongerBeaconMenu) menu).strongerbeacon$setEffects(
                    Optional.of(MobEffects.STRENGTH), RightMode.AMPLIFIER_III);
            return accepted || !menu.hasPayment();
        });
        this.check("level6.levelIIIStillLocked", !amp3Rejected);
        boolean heroRejected = this.onServer(() -> {
            BeaconMenu menu = this.newPaidMenu();
            boolean accepted = ((StrongerBeaconMenu) menu).strongerbeacon$setEffects(
                    Optional.of(MobEffects.HERO_OF_THE_VILLAGE), RightMode.NONE);
            return accepted || !menu.hasPayment();
        });
        this.check("level6.heroStillLocked", !heroRejected);

        boolean inside = this.applyDirect(MobEffects.STRENGTH, 113.0) != null;
        boolean outside = this.applyDirect(MobEffects.STRENGTH, 115.5) == null;
        this.check("level6.range114.insideAccepted", inside);
        this.check("level6.range114.outsideRejected", outside);
    }

    private void testLevelSeven() throws Exception {
        this.section("level 7 / Hero + Flight unlocked together; True Strength still locked");
        this.buildControlled(
                new Block[] {
                    Blocks.NETHERITE_BLOCK, Blocks.NETHERITE_BLOCK,
                    Blocks.DIAMOND_BLOCK, Blocks.DIAMOND_BLOCK
                },
                0,
                null);
        this.equipSpectatorNearControlled();
        Snapshot snapshot = this.onServer(() -> this.snapshot(this.controlledBeacon));
        this.checkLevel("level7Top2NetheriteBottom2Diamond", snapshot, 4, 12, 146.0);
        this.checkEquals(
                "level7.displayLevel",
                "7",
                StrongerBeaconRules.formatQuarterLevels(snapshot.total()));

        boolean trueStrengthRejected = this.onServer(() -> {
            BeaconMenu menu = this.newPaidMenu();
            boolean accepted = ((StrongerBeaconMenu) menu).strongerbeacon$setEffects(
                    Optional.of(StrongerBeaconEffects.trueStrength()), RightMode.NONE);
            return accepted || !menu.hasPayment();
        });
        this.check("level7.trueStrengthStillLocked", !trueStrengthRejected);
        boolean amp3Rejected = this.onServer(() -> {
            BeaconMenu menu = this.newPaidMenu();
            boolean accepted = ((StrongerBeaconMenu) menu).strongerbeacon$setEffects(
                    Optional.of(StrongerBeaconEffects.flight()), RightMode.AMPLIFIER_III);
            return accepted || !menu.hasPayment();
        });
        this.check("level7.levelIIIStillLocked", !amp3Rejected);

        this.check("level7.flightAndIIAccepted", this.onServer(() -> {
            BeaconMenu menu = this.newPaidMenu();
            return ((StrongerBeaconMenu) menu).strongerbeacon$setEffects(
                    Optional.of(StrongerBeaconEffects.flight()), RightMode.AMPLIFIER_II);
        }));
        DirectEffect flightII = this.applyDirect(StrongerBeaconEffects.flight(), 5.0);
        this.check("level7.flightII.amplifier1", flightII != null && flightII.amplifier() == 1);
        this.check("level7.flightII.duration460", flightII != null && flightII.duration() == 460);
        this.check("level7.flightII.noRegen", !this.hasIndependent(MobEffects.REGENERATION));

        this.check("level7.heroAccepted", this.onServer(() -> {
            BeaconMenu menu = this.newPaidMenu();
            return ((StrongerBeaconMenu) menu).strongerbeacon$setEffects(
                    Optional.of(MobEffects.HERO_OF_THE_VILLAGE), RightMode.NONE);
        }));
        DirectEffect heroI = this.applyDirect(MobEffects.HERO_OF_THE_VILLAGE, 5.0);
        this.check("level7.heroI", heroI != null && heroI.amplifier() == 0);

        boolean inside = this.applyDirect(MobEffects.HERO_OF_THE_VILLAGE, 145.0) != null;
        boolean outside = this.applyDirect(MobEffects.HERO_OF_THE_VILLAGE, 148.5) == null;
        this.check("level7.range146.insideAccepted", inside);
        this.check("level7.range146.outsideRejected", outside);
    }

    private void testLevelEight() throws Exception {
        this.section("level 8 / netherite whole layers + True Strength III");
        this.buildControlled(NETHERITE4, 0, null);
        this.equipSpectatorNearControlled();
        Snapshot snapshot = this.onServer(() -> this.snapshot(this.controlledBeacon));
        this.checkLevel("level8", snapshot, 4, 16, 178.0);
        Holder<MobEffect> trueStrength = StrongerBeaconEffects.trueStrength();

        boolean trueStrengthIII = this.onServer(() -> {
            BeaconMenu menu = this.newPaidMenu();
            boolean accepted = ((StrongerBeaconMenu) menu).strongerbeacon$setEffects(
                    Optional.of(trueStrength), RightMode.AMPLIFIER_III);
            if (!accepted) {
                return false;
            }
            StrongerBeaconBlockEntity duck = (StrongerBeaconBlockEntity) (Object) this.controlledBeacon;
            return duck.strongerbeacon$getRightMode() == RightMode.AMPLIFIER_III
                    && duck.strongerbeacon$getPrimaryPower() != null
                    && duck.strongerbeacon$getPrimaryPower().value() == trueStrength.value();
        });
        this.check("level8.trueStrengthIIIAcceptedAndStored", trueStrengthIII);
        DirectEffect strengthView = this.applyDirect(trueStrength, 5.0);
        this.check("level8.trueStrengthIII.amplifier2",
                strengthView != null && strengthView.amplifier() == 2);
        this.check("level8.trueStrengthIII.duration500",
                strengthView != null && strengthView.duration() == 500);
        this.check("level8.trueStrengthIII.noRegen", !this.hasIndependent(MobEffects.REGENERATION));
        this.check("level8.trueStrengthIII.noSaturation", !this.hasIndependent(MobEffects.SATURATION));

        boolean inside = this.applyDirect(trueStrength, 177.0) != null;
        boolean outside = this.applyDirect(trueStrength, 179.5) == null;
        this.check("level8.range178.insideAccepted", inside);
        this.check("level8.range178.outsideRejected", outside);

        this.onServer(() -> {
            this.player.removeAllEffects();
            this.player.teleportTo(
                    EFFECT_TEST_POS.getX() + 0.5,
                    EFFECT_TEST_POS.getY(),
                    EFFECT_TEST_POS.getZ() + 0.5);
            return null;
        });
        this.awaitTicks(85);
        int trueStrengthTickAmp = this.onServer(() -> {
            MobEffectInstance instance = this.player.getEffect(trueStrength);
            return instance == null ? -99 : instance.getAmplifier();
        });
        this.checkEquals("level8.worldTickAppliesTrueStrengthIII", 2, trueStrengthTickAmp);

        boolean secondaryGetterTrueStrength = this.onServer(() -> {
            BeaconMenu menu = this.newPaidMenuWithoutPayment();
            return menu.getSecondaryEffect() != null
                    && menu.getSecondaryEffect().value() == trueStrength.value();
        });
        this.check("level8.getSecondaryEffectReturnsPrimaryForLevelIII", secondaryGetterTrueStrength);

        // Attack-damage attribute checks. Vanilla Strength is a flat +3
        // ADD_VALUE modifier; True Strength is ADD_MULTIPLIED_TOTAL and therefore
        // always settles after it. t is the True Strength amplifier+1.
        double[] values = this.onServer(() -> {
            this.player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            this.player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            this.player.removeAllEffects();
            double base = this.player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            this.player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 600, 0, true, false));
            double vanillaStrengthI = this.player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            this.player.addEffect(new MobEffectInstance(trueStrength, 600, 0, true, false));
            double trueStrengthI = this.player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            this.player.removeEffect(trueStrength);
            this.player.addEffect(new MobEffectInstance(trueStrength, 600, 1, true, false));
            double trueStrengthII = this.player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            this.player.removeEffect(trueStrength);
            this.player.addEffect(new MobEffectInstance(trueStrength, 600, 2, true, false));
            double trueStrengthIIIValue = this.player.getAttributeValue(Attributes.ATTACK_DAMAGE);

            // Add True Strength first, then vanilla Strength, to prove the
            // attribute stages are independent of application order.
            this.player.removeAllEffects();
            this.player.addEffect(new MobEffectInstance(trueStrength, 600, 0, true, false));
            this.player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 600, 0, true, false));
            double trueStrengthFirst = this.player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            return new double[] {
                base, vanillaStrengthI, trueStrengthI, trueStrengthII, trueStrengthIIIValue, trueStrengthFirst
            };
        });
        this.checkFloat("level8.damage.strengthAddsFlat3First",
                values[0] + 3.0, values[1], 1.0E-5);
        this.checkFloat("level8.damage.trueStrengthI.factor2_3",
                values[1] * 2.3, values[2], 1.0E-5);
        this.checkFloat("level8.damage.trueStrengthII.factor3_6",
                values[1] * 3.6, values[3], 1.0E-5);
        this.checkFloat("level8.damage.trueStrengthIII.factor4_9",
                values[1] * 4.9, values[4], 1.0E-5);
        this.checkFloat("level8.damage.strengthAlwaysSettlesBeforeTrueStrength",
                values[2], values[5], 1.0E-5);
    }

    private void testPersistenceAndLevelDrop() throws Exception {
        this.section("persistence and level-drop gating");
        this.buildControlled(NETHERITE4, 0, null);
        this.equipSpectatorNearControlled();

        boolean saved = this.onServer(() -> {
            BeaconMenu menu = this.newPaidMenu();
            return ((StrongerBeaconMenu) menu).strongerbeacon$setEffects(
                    Optional.of(StrongerBeaconEffects.trueStrength()), RightMode.AMPLIFIER_III);
        });
        this.check("persistence.selectTrueStrengthIII", saved);
        this.check("persistence.roundTripTrueStrengthIII", this.onServer(() -> {
            HolderGetter.Provider provider = this.registryProvider();
            CompoundTag tag = this.controlledBeacon.saveWithFullMetadata(provider);
            BlockEntity loaded = BlockEntity.loadStatic(
                    CONTROLLED_POS, this.level.getBlockState(CONTROLLED_POS), tag, provider);
            if (!(loaded instanceof BeaconBlockEntity loadedBeacon)) {
                return false;
            }
            StrongerBeaconBlockEntity duck = (StrongerBeaconBlockEntity) (Object) loadedBeacon;
            boolean ok = duck.strongerbeacon$getRightMode() == RightMode.AMPLIFIER_III
                    && duck.strongerbeacon$getPrimaryPower() != null
                    && duck.strongerbeacon$getPrimaryPower().value() == StrongerBeaconEffects.trueStrength().value()
                    && this.hasSecondaryPower(duck, StrongerBeaconEffects.trueStrength());
            this.line("DIAG persistenceRoundTrip primary="
                    + (duck.strongerbeacon$getPrimaryPower() == null
                            ? "null" : duck.strongerbeacon$getPrimaryPower().value())
                    + " mode=" + duck.strongerbeacon$getRightMode()
                    + " tagHasMode=" + tag.contains("strongerbeacon:right_mode")
                    + " tag=" + tag);
            return ok;
        }));
        this.check("persistence.legacyNbtInfersLevelII", this.onServer(() -> {
            HolderGetter.Provider provider = this.registryProvider();
            CompoundTag tag = this.controlledBeacon.saveWithFullMetadata(provider);
            tag.remove("strongerbeacon:right_mode");
            BlockEntity loaded = BlockEntity.loadStatic(
                    CONTROLLED_POS, this.level.getBlockState(CONTROLLED_POS), tag, provider);
            if (!(loaded instanceof BeaconBlockEntity loadedBeacon)) {
                return false;
            }
            StrongerBeaconBlockEntity duck = (StrongerBeaconBlockEntity) (Object) loadedBeacon;
            this.line("DIAG persistenceLegacy primary="
                    + (duck.strongerbeacon$getPrimaryPower() == null
                            ? "null" : duck.strongerbeacon$getPrimaryPower().value())
                    + " mode=" + duck.strongerbeacon$getRightMode()
                    + " tagHasMode=" + tag.contains("strongerbeacon:right_mode"));
            return duck.strongerbeacon$getRightMode() == RightMode.AMPLIFIER_II;
        }));

        // Keep the same beacon block entity but lower the pyramid to all diamond.
        this.setControlledLayersOnly(DIAMOND4);
        Snapshot dropped = this.onServer(() -> this.snapshot(this.controlledBeacon));
        this.checkLevel("levelDrop.diamond", dropped, 4, 8, 114.0);
        this.check("levelDrop.trueStrengthLockedAfterDrop",
                this.applyDirect(StrongerBeaconEffects.trueStrength(), 5.0) == null);
        this.check("levelDrop.selectionRetained", this.onServer(() -> {
            StrongerBeaconBlockEntity duck = (StrongerBeaconBlockEntity) (Object) this.controlledBeacon;
            return duck.strongerbeacon$getPrimaryPower() != null
                    && duck.strongerbeacon$getPrimaryPower().value() == StrongerBeaconEffects.trueStrength().value()
                    && duck.strongerbeacon$getRightMode() == RightMode.AMPLIFIER_III;
        }));

        // Strength + Level III at level 8 gives amplifier 2; after dropping to
        // level 6 the locked Level III choice leaves plain Strength I.
        this.setControlledLayersOnly(NETHERITE4);
        this.check("levelDrop.restoredNetherite", this.onServer(() -> {
            BeaconMenu menu = this.newPaidMenu();
            return ((StrongerBeaconMenu) menu).strongerbeacon$setEffects(
                    Optional.of(MobEffects.STRENGTH), RightMode.AMPLIFIER_III);
        }));
        DirectEffect strengthIII = this.applyDirect(MobEffects.STRENGTH, 5.0);
        this.check("level8.strengthIII.amplifier2", strengthIII != null && strengthIII.amplifier() == 2);
        this.setControlledLayersOnly(DIAMOND4);
        DirectEffect strengthDropped = this.applyDirect(MobEffects.STRENGTH, 5.0);
        this.check("levelDrop.strengthIIILockedFallsBackToStrengthI",
                strengthDropped != null && strengthDropped.amplifier() == 0);
        this.check("levelDrop.strengthSelectionStillIII", this.onServer(() -> {
            StrongerBeaconBlockEntity duck = (StrongerBeaconBlockEntity) (Object) this.controlledBeacon;
            return duck.strongerbeacon$getRightMode() == RightMode.AMPLIFIER_III;
        }));

        // Restoring the full netherite pyramid re-enables the retained choice.
        this.setControlledLayersOnly(NETHERITE4);
        DirectEffect strengthRestored = this.applyDirect(MobEffects.STRENGTH, 5.0);
        this.check("levelDrop.restoreReenablesStrengthIII",
                strengthRestored != null && strengthRestored.amplifier() == 2);
        this.removeControlled();
    }

    private void testFlightMechanics() throws Exception {
        this.section("custom Flight effect mechanics");
        this.onServer(() -> {
            // Clear a safe high-altitude room before switching to survival. The
            // earlier QA attempt teleported into terrain and suffocated.
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    for (int dy = 0; dy <= 12; dy++) {
                        this.level.setBlock(
                                FLIGHT_PLATFORM.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    this.level.setBlock(
                            FLIGHT_PLATFORM.offset(dx, -1, dz), Blocks.STONE.defaultBlockState(), 3);
                }
            }
            this.player.setGameMode(GameType.SURVIVAL);
            this.player.removeAllEffects();
            this.player.setHealth(20.0F);
            this.player.getFoodData().setFoodLevel(20);
            this.player.teleportTo(
                    FLIGHT_PLATFORM.getX() + 0.5,
                    FLIGHT_PLATFORM.getY(),
                    FLIGHT_PLATFORM.getZ() + 0.5);
            this.player.resetFallDistance();
            Abilities abilities = this.player.getAbilities();
            abilities.flying = false;
            abilities.mayfly = false;
            abilities.setFlyingSpeed(0.05F);
            this.player.setSprinting(false);
            this.player.onUpdateAbilities();
            return null;
        });
        this.awaitTicks(10);
        this.check("flight.initialNoEffect", this.onServer(
                () -> !this.player.hasEffect(StrongerBeaconEffects.flight()) && !this.player.getAbilities().mayfly));

        this.onServer(() -> {
            this.player.addEffect(new MobEffectInstance(
                    StrongerBeaconEffects.flight(), 600, 0, true, true));
            return null;
        });
        this.awaitTicks(4);
        this.check("flight.effectGrantsMayFly.server", this.onServer(() -> this.player.getAbilities().mayfly));
        this.check("flight.effectGrantsMayFly.client", this.onClient(
                () -> this.minecraft.player != null && this.minecraft.player.mayFly()));

        // A survival player toggled into flight stays flying while the effect lasts.
        this.onServer(() -> {
            this.player.teleportTo(
                    FLIGHT_PLATFORM.getX() + 0.5,
                    FLIGHT_PLATFORM.getY() + 50.0,
                    FLIGHT_PLATFORM.getZ() + 0.5);
            this.player.resetFallDistance();
            return null;
        });
        // Let the client process the teleport so its onGround state is false
        // before we toggle flying; otherwise the client immediately cancels
        // flight as if it had landed.
        this.awaitTicks(6);
        this.onServer(() -> {
            this.player.getAbilities().flying = true;
            return null;
        });
        this.awaitTicks(3);
        // The background QA window may not tick its render thread promptly, so
        // do not depend on a client-side onGround update here. The server-side
        // mayFly flag plus the synchronized abilities checks above cover the
        // permission path; removal below covers stopping flight again.
        this.check("flight.canFly.server", this.onServer(
                () -> this.player.getAbilities().flying && this.player.mayFly()));

        // Removing the effect stops flight and revokes the granted ability.
        this.onServer(() -> {
            this.player.removeEffect(StrongerBeaconEffects.flight());
            return null;
        });
        this.awaitTicks(4);
        this.check("flight.removalStopsFlight.server", this.onServer(
                () -> !this.player.getAbilities().flying && !this.player.getAbilities().mayfly));
        Thread.sleep(250L);
        this.check("flight.removalStopsFlight.client", this.onClient(
                () -> this.minecraft.player != null
                        && !this.minecraft.player.getAbilities().flying
                        && !this.minecraft.player.getAbilities().mayfly));

        // Survival fall immunity while Flight is active.
        this.onServer(() -> {
            this.player.teleportTo(
                    FLIGHT_PLATFORM.getX() + 0.5,
                    FLIGHT_PLATFORM.getY(),
                    FLIGHT_PLATFORM.getZ() + 0.5);
            this.player.setHealth(20.0F);
            this.player.addEffect(new MobEffectInstance(
                    StrongerBeaconEffects.flight(), 600, 0, true, true));
            return null;
        });
        this.awaitTicks(3);
        FallResult fall = this.onServer(() -> {
            this.player.teleportTo(
                    FLIGHT_PLATFORM.getX() + 0.5,
                    FLIGHT_PLATFORM.getY() + 60.0,
                    FLIGHT_PLATFORM.getZ() + 0.5);
            this.player.setHealth(20.0F);
            this.player.resetFallDistance();
            boolean damaged = this.player.causeFallDamage(20.0F, 1.0F, this.level.damageSources().fall());
            return new FallResult(damaged, this.player.getHealth());
        });
        this.check("flight.fallDamageImmunity.noDamageCall", !fall.damaged());
        this.checkFloat("flight.fallDamageImmunity.healthUnchanged", 20.0, fall.health(), 0.001);

        // Creative flight speed: levels I, II, III and cap above III.
        this.onServer(() -> {
            this.player.teleportTo(
                    FLIGHT_PLATFORM.getX() + 0.5,
                    FLIGHT_PLATFORM.getY(),
                    FLIGHT_PLATFORM.getZ() + 0.5);
            this.player.setGameMode(GameType.CREATIVE);
            this.player.removeAllEffects();
            this.player.setHealth(20.0F);
            this.player.getFoodData().setFoodLevel(20);
            Abilities abilities = this.player.getAbilities();
            abilities.flying = true;
            abilities.mayfly = true;
            abilities.setFlyingSpeed(0.05F);
            this.player.setSprinting(false);
            this.player.onUpdateAbilities();
            return null;
        });
        this.checkFloat("flight.multiplier.noEffect", 1.0, this.onServer(
                () -> FlightManager.flightSpeedMultiplier(this.player)), 1.0E-6);
        this.checkFloat("flight.horizontal.noEffect", 0.05, this.getFlyingSpeed(), 1.0E-6);
        this.installFlightAmplifierAndCheckSpeed("flightI", 0, 0.05, 1.0);
        this.installFlightAmplifierAndCheckSpeed("flightII", 1, 0.075, 1.5);
        this.installFlightAmplifierAndCheckSpeed("flightIII", 2, 0.10, 2.0);
        this.installFlightAmplifierAndCheckSpeed("flightIVCap", 3, 0.10, 2.0);
        this.installFlightAmplifierAndCheckSpeed("flightVCap", 4, 0.10, 2.0);

        // Same multiplier for a survival player's granted creative-style flight.
        this.onServer(() -> {
            this.player.setGameMode(GameType.SURVIVAL);
            this.player.removeAllEffects();
            this.player.addEffect(new MobEffectInstance(
                    StrongerBeaconEffects.flight(), 600, 2, true, true));
            return null;
        });
        this.awaitTicks(3);
        float survivalSpeed = this.onServer(() -> {
            this.player.getAbilities().flying = true;
            this.player.getAbilities().setFlyingSpeed(0.05F);
            this.player.setSprinting(false);
            return this.invokeFlyingSpeed();
        });
        this.checkFloat("flight.horizontal.survivalFlightIII", 0.10, survivalSpeed, 1.0E-6);
        this.check("flight.survivalMayFly", this.onServer(() -> this.player.getAbilities().mayfly));

        // Leave the player in a safe state before the worker exits.
        this.onServer(() -> {
            this.player.removeEffect(StrongerBeaconEffects.flight());
            this.player.getAbilities().flying = false;
            this.player.getAbilities().mayfly = false;
            this.player.onUpdateAbilities();
            return null;
        });
    }

    private record FallResult(boolean damaged, float health) {
    }

    private float getFlyingSpeed() throws Exception {
        return this.onServer(this::invokeFlyingSpeed);
    }

    private float invokeFlyingSpeed() {
        try {
            Method method = Player.class.getDeclaredMethod("getFlyingSpeed");
            method.setAccessible(true);
            return (Float) method.invoke(this.player);
        } catch (ReflectiveOperationException exception) {
            throw new RuntimeException(exception);
        }
    }

    private void installFlightAmplifierAndCheckSpeed(
            String name, int amplifier, double expectedSpeed, double expectedMultiplier) throws Exception {
        this.onServer(() -> {
            this.player.removeEffect(StrongerBeaconEffects.flight());
            this.player.addEffect(new MobEffectInstance(
                    StrongerBeaconEffects.flight(), 600, amplifier, true, true));
            this.player.getAbilities().flying = true;
            this.player.getAbilities().mayfly = true;
            this.player.getAbilities().setFlyingSpeed(0.05F);
            this.player.setSprinting(false);
            return null;
        });
        this.checkFloat("flight.multiplier." + name, expectedMultiplier, this.onServer(
                () -> FlightManager.flightSpeedMultiplier(this.player)), 1.0E-6);
        this.checkFloat("flight.horizontal." + name, expectedSpeed, this.getFlyingSpeed(), 1.0E-6);
    }

    // ---------------------------------------------------------------------
    // UI tests
    // ---------------------------------------------------------------------

    private record UiState(boolean open, String screenClass, int page, @org.jspecify.annotations.Nullable MobEffect primary,
            RightMode mode) {
    }

    private record ButtonFlags(boolean visible, boolean active, boolean selected) {
    }

    private void runUiTests() throws Exception {
        // Let login recipe/advancement toasts expire so UI screenshots show the
        // beacon panel without unrelated overlays covering its top-right corner.
        Thread.sleep(9000L);
        this.section("English UI (en_us)");
        this.check("ui.english.localeIsEnUs", this.onClient(() ->
                "en_us".equals(this.minecraft.getLanguageManager().getSelected())));
        this.section("level 6 UI gating");
        this.buildControlled(DIAMOND4, 0, null);
        this.equipUiNearControlled();
        this.openBeaconUi();
        UiState initial6 = this.uiState();
        this.check("ui.level6.screenOpened", initial6.open()
                && initial6.screenClass().endsWith("StrongerBeaconScreen"));
        this.checkEquals("ui.level6.initialPage", 0, initial6.page());
        this.check("ui.level6.initialNoSelection", initial6.primary() == null
                && initial6.mode() == RightMode.NONE);
        this.checkEquals("ui.level6.nextEnabled", new ButtonFlags(true, true, false),
                this.pageButtonFlags(true));
        this.checkEquals("ui.level6.previousDisabled", new ButtonFlags(true, false, false),
                this.pageButtonFlags(false));
        this.checkEquals(
                "ui.english.level6PageOneChrome",
                "Beacon|Primary Power|Secondary Power|1/2",
                this.uiChromeText());
        String englishPageOne6 = this.uiVisibleText();
        this.check("ui.english.level6PageOneNoChinese", !containsCjk(englishPageOne6));
        this.check(
                "ui.english.level6PageOneVanillaButtons",
                englishPageOne6.contains("Speed")
                        && englishPageOne6.contains("Haste")
                        && englishPageOne6.contains("Resistance")
                        && englishPageOne6.contains("Jump Boost")
                        && englishPageOne6.contains("Strength")
                        && englishPageOne6.contains("Regeneration")
                        && englishPageOne6.contains("Done")
                        && englishPageOne6.contains("Cancel")
                        && englishPageOne6.contains("Previous page")
                        && englishPageOne6.contains("Next page"));

        this.uiClickEffect(MobEffects.STRENGTH);
        this.uiClickPage(true);
        UiState pageTwo6 = this.uiState();
        this.checkEquals("ui.level6.pageAfterNext", 1, pageTwo6.page());
        this.check("ui.level6.primaryKeptAcrossPage", pageTwo6.primary() == MobEffects.STRENGTH.value());
        this.checkEquals(
                "ui.english.level6PageTwoChrome",
                "Beacon|Primary Power|Secondary Power|2/2",
                this.uiChromeText());
        String englishPageTwo6 = this.uiVisibleText();
        this.check("ui.english.level6PageTwoNoChinese", !containsCjk(englishPageTwo6));
        this.check(
                "ui.english.level6PageTwoCustomEffectsAndRequirements",
                englishPageTwo6.contains("Luck")
                        && englishPageTwo6.contains("Saturation")
                        && englishPageTwo6.contains("Hero of the Village")
                        && englishPageTwo6.contains("Flight")
                        && englishPageTwo6.contains("True Strength")
                        && englishPageTwo6.contains("Requires beacon level 7")
                        && englishPageTwo6.contains("Requires beacon level 8"));
        ButtonFlags luck6 = this.buttonFlags("EffectButton", MobEffects.LUCK, null);
        ButtonFlags hero6 = this.buttonFlags("EffectButton", MobEffects.HERO_OF_THE_VILLAGE, null);
        ButtonFlags flight6 = this.buttonFlags("EffectButton", StrongerBeaconEffects.flight(), null);
        ButtonFlags trueStrength6 = this.buttonFlags(
                "EffectButton", StrongerBeaconEffects.trueStrength(), null);
        ButtonFlags saturation6 = this.buttonFlags("AuxiliaryButton", null, RightMode.SATURATION);
        ButtonFlags levelIII6 = this.buttonFlags("AmplifierButton", null, RightMode.AMPLIFIER_III);
        this.check("ui.level6.luckUnlocked", luck6 != null && luck6.visible() && luck6.active());
        this.check("ui.level6.heroLocked", hero6 != null && hero6.visible() && !hero6.active());
        this.check("ui.level6.flightLocked", flight6 != null && flight6.visible() && !flight6.active());
        this.check("ui.level6.trueStrengthLocked",
                trueStrength6 != null && trueStrength6.visible() && !trueStrength6.active());
        this.check("ui.level6.saturationUnlocked",
                saturation6 != null && saturation6.visible() && saturation6.active());
        this.check("ui.level6.levelIIILocked",
                levelIII6 != null && levelIII6.visible() && !levelIII6.active());
        this.check("ui.level6.hiddenSelectionNotSent", this.onServer(() -> {
            StrongerBeaconBlockEntity duck = (StrongerBeaconBlockEntity) (Object) this.controlledBeacon;
            return duck.strongerbeacon$getPrimaryPower() == null
                    && duck.strongerbeacon$getRightMode() == RightMode.NONE;
        }));
        this.captureUi("ui_level6_page2_locked");
        this.uiClickCancel();
        this.awaitClientScreenClosed();
        this.awaitTicks(5);
        this.check("ui.level6.cancelKeepsServerSelectionEmpty", this.onServer(() -> {
            StrongerBeaconBlockEntity duck = (StrongerBeaconBlockEntity) (Object) this.controlledBeacon;
            return duck.strongerbeacon$getPrimaryPower() == null
                    && duck.strongerbeacon$getRightMode() == RightMode.NONE;
        }));

        this.section("level 8 UI pagination and cross-page selection");
        this.buildControlled(NETHERITE4, 0, null);
        this.equipUiNearControlled();
        this.openBeaconUi();
        UiState initial = this.uiState();
        this.checkEquals("ui.level8.initialPage", 0, initial.page());
        this.check("ui.level8.initialNoSelection", initial.primary() == null
                && initial.mode() == RightMode.NONE);
        this.check("ui.level8.pageOneVanillaEffectsEnabled",
                this.effectEnabled(MobEffects.SPEED) && this.effectEnabled(MobEffects.HASTE)
                        && this.effectEnabled(MobEffects.RESISTANCE)
                        && this.effectEnabled(MobEffects.JUMP_BOOST)
                        && this.effectEnabled(MobEffects.STRENGTH));
        this.captureUi("ui_level8_page1_initial");

        // Select Strength + vanilla Level II on page one.
        this.uiClickEffect(MobEffects.STRENGTH);
        this.check("ui.level8.levelIINotSelectedYet",
                !this.buttonFlags("AmplifierButton", null, RightMode.AMPLIFIER_II).selected());
        ButtonFlags amp2AfterPrimary = this.buttonFlags("AmplifierButton", null, RightMode.AMPLIFIER_II);
        this.check("ui.level8.levelIIOfferShownAfterPrimary",
                amp2AfterPrimary.visible() && amp2AfterPrimary.active() && !amp2AfterPrimary.selected());
        this.uiClickMode("AmplifierButton", RightMode.AMPLIFIER_II);
        UiState strengthII = this.uiState();
        this.check("ui.level8.strengthIISelected",
                strengthII.primary() == MobEffects.STRENGTH.value()
                        && strengthII.mode() == RightMode.AMPLIFIER_II);
        this.check("ui.level8.levelIISelectedFlag",
                this.buttonFlags("AmplifierButton", null, RightMode.AMPLIFIER_II).selected());
        this.captureUi("ui_level8_page1_strength_ii");

        // Flipping the page preserves both selections and changes only visibility.
        this.uiClickPage(true);
        UiState flippedWithStrengthII = this.uiState();
        this.checkEquals("ui.level8.flipToPage2", 1, flippedWithStrengthII.page());
        this.check("ui.level8.flipPreservesStrengthII",
                flippedWithStrengthII.primary() == MobEffects.STRENGTH.value()
                        && flippedWithStrengthII.mode() == RightMode.AMPLIFIER_II);
        this.check("ui.level8.page2HidesPage1Buttons",
                !this.buttonFlags("EffectButton", MobEffects.STRENGTH, null).visible()
                        && !this.buttonFlags("AuxiliaryButton", null, RightMode.REGENERATION).visible());
        this.check("ui.level8.page2ShowsNewButtons",
                this.buttonFlags("EffectButton", StrongerBeaconEffects.flight(), null).visible()
                        && this.buttonFlags(
                                "EffectButton", StrongerBeaconEffects.trueStrength(), null).visible()
                        && this.buttonFlags("AuxiliaryButton", null, RightMode.SATURATION).visible()
                        && this.buttonFlags("AmplifierButton", null, RightMode.AMPLIFIER_III).visible());
        int[] luckPos = this.controlPosition("EffectButton", MobEffects.LUCK, null);
        int[] heroPos = this.controlPosition(
                "EffectButton", MobEffects.HERO_OF_THE_VILLAGE, null);
        int[] flightPos = this.controlPosition("EffectButton", StrongerBeaconEffects.flight(), null);
        int[] trueStrengthPos = this.controlPosition(
                "EffectButton", StrongerBeaconEffects.trueStrength(), null);
        this.check("ui.level8.heroAndFlightShareRow",
                heroPos != null && flightPos != null
                        && heroPos[1] == flightPos[1] && flightPos[0] - heroPos[0] == 24);
        this.check("ui.level8.singleEffectRowsCenteredLikeVanilla",
                luckPos != null && trueStrengthPos != null
                        && luckPos[0] == trueStrengthPos[0] && trueStrengthPos[1] - luckPos[1] == 50);
        this.check("ui.level8.selectionNotSentWhileFlipping", this.onServer(() -> {
            StrongerBeaconBlockEntity duck = (StrongerBeaconBlockEntity) (Object) this.controlledBeacon;
            return duck.strongerbeacon$getPrimaryPower() == null
                    && duck.strongerbeacon$getRightMode() == RightMode.NONE;
        }));

        // Changing the primary clears the Level II modifier, as in vanilla.
        this.uiClickEffect(StrongerBeaconEffects.flight());
        UiState flightNone = this.uiState();
        this.check("ui.level8.primaryChangeClearsAmplifier",
                flightNone.primary() == StrongerBeaconEffects.flight().value()
                        && flightNone.mode() == RightMode.NONE);
        this.check("ui.level8.flightSelected", this.buttonFlags(
                "EffectButton", StrongerBeaconEffects.flight(), null).selected());
        this.captureUi("ui_level8_page2_flight");

        // Go back and choose Regeneration on page one; Flight must remain selected.
        this.uiClickPage(false);
        UiState backFlight = this.uiState();
        this.checkEquals("ui.level8.flipBackToPage1", 0, backFlight.page());
        this.check("ui.level8.backPreservesFlight", backFlight.primary() == StrongerBeaconEffects.flight().value());
        this.uiClickMode("AuxiliaryButton", RightMode.REGENERATION);
        UiState flightRegen = this.uiState();
        this.check("ui.level8.regenSelectedFromPage1",
                flightRegen.primary() == StrongerBeaconEffects.flight().value()
                        && flightRegen.mode() == RightMode.REGENERATION);
        this.check("ui.level8.regenSelectedFlag",
                this.buttonFlags("AuxiliaryButton", null, RightMode.REGENERATION).selected());
        this.captureUi("ui_level8_page1_regen_with_flight");

        // Flip again: the independent secondary is retained. Then switch the
        // right column from page one's II to page two's III.
        this.uiClickPage(true);
        UiState pageTwoFlightRegen = this.uiState();
        this.check("ui.level8.flipPreservesFlightAndRegen",
                pageTwoFlightRegen.primary() == StrongerBeaconEffects.flight().value()
                        && pageTwoFlightRegen.mode() == RightMode.REGENERATION);
        this.check("ui.level8.regenNotShownSelectedOnPage2",
                !this.buttonFlags("AuxiliaryButton", null, RightMode.SATURATION).selected());
        this.uiClickPage(false);
        this.uiClickMode("AmplifierButton", RightMode.AMPLIFIER_II);
        this.checkEquals("ui.level8.switchRightToLevelII", RightMode.AMPLIFIER_II, this.uiState().mode());
        this.uiClickPage(true);
        UiState pageTwoFlightII = this.uiState();
        this.check("ui.level8.flipPreservesFlightAndLevelII",
                pageTwoFlightII.primary() == StrongerBeaconEffects.flight().value()
                        && pageTwoFlightII.mode() == RightMode.AMPLIFIER_II);
        // Selecting an 8-level primary clears the old Level II modifier, just
        // like any other primary change. Then choose True Strength + III.
        this.uiClickEffect(StrongerBeaconEffects.trueStrength());
        UiState trueStrengthNone = this.uiState();
        this.check("ui.level8.trueStrengthChangeClearsAmplifier",
                trueStrengthNone.primary() == StrongerBeaconEffects.trueStrength().value()
                        && trueStrengthNone.mode() == RightMode.NONE);
        this.check("ui.level8.trueStrengthSelectedFlightDeselected",
                this.buttonFlags("EffectButton", StrongerBeaconEffects.trueStrength(), null).selected()
                        && !this.buttonFlags(
                                "EffectButton", StrongerBeaconEffects.flight(), null).selected());
        this.uiClickMode("AmplifierButton", RightMode.AMPLIFIER_III);
        UiState trueStrengthIII = this.uiState();
        this.check("ui.level8.crossPageTrueStrengthIII",
                trueStrengthIII.primary() == StrongerBeaconEffects.trueStrength().value()
                        && trueStrengthIII.mode() == RightMode.AMPLIFIER_III);
        this.check("ui.level8.trueStrengthAndLevelIIISelectedFlags",
                this.buttonFlags(
                                "EffectButton", StrongerBeaconEffects.trueStrength(), null).selected()
                        && this.buttonFlags("AmplifierButton", null, RightMode.AMPLIFIER_III).selected());
        String englishFinal = this.uiVisibleText();
        this.check("ui.english.level8PageTwoFinalNoChinese", !containsCjk(englishFinal));
        this.check("ui.english.level8PageTwoTrueStrengthIII", englishFinal.contains("True Strength III"));
        this.captureUi("ui_level8_page2_true_strength_iii");

        // Confirm through the real payload and verify the server-side result.
        this.uiClickConfirm();
        this.awaitClientScreenClosed();
        this.awaitTicks(6);
        this.check("ui.level8.confirmClosesScreen", this.onClient(() -> this.minecraft.gui.screen() == null));
        this.check("ui.level8.serverStoredTrueStrengthIII", this.onServer(() -> {
            StrongerBeaconBlockEntity duck = (StrongerBeaconBlockEntity) (Object) this.controlledBeacon;
            return duck.strongerbeacon$getPrimaryPower() != null
                    && duck.strongerbeacon$getPrimaryPower().value()
                            == StrongerBeaconEffects.trueStrength().value()
                    && duck.strongerbeacon$getRightMode() == RightMode.AMPLIFIER_III;
        }));
        this.check("ui.level8.confirmConsumedPayment",
                this.onServer(() -> !this.serverOpenMenu.hasPayment()));

        this.awaitTicks(85);
        this.check("ui.level8.beaconAppliesTrueStrengthIIIAfterConfirm", this.onServer(() -> {
            MobEffectInstance instance = this.player.getEffect(StrongerBeaconEffects.trueStrength());
            return instance != null && instance.getAmplifier() == 2;
        }));
        this.captureUi("ui_hud_true_strength_iii");

        this.section("AnvilCraft cursed-gold beacon conversion via custom UI");
        if (!ModList.get().isLoaded("anvilcraft")) {
            this.line("SKIP anvilcraft.notLoaded");
            return;
        }
        Block cursedBlock = anvilcraftBlock("cursed_gold_block");
        Block corruptedBeacon = anvilcraftBlock("corrupted_beacon");
        Item cursedIngot = anvilcraftItem("cursed_gold_ingot");
        if (cursedBlock == null || corruptedBeacon == null || cursedIngot == null) {
            this.line("SKIP anvilcraft.entriesMissing");
            return;
        }

        this.buildControlled(
                new Block[] {cursedBlock, cursedBlock, cursedBlock, cursedBlock}, 0, null);
        this.equipUiNearControlled();
        this.openBeaconUi(new ItemStack(cursedIngot));
        this.uiClickEffect(MobEffects.SPEED);
        this.check("ui.anvilcraft.speedSelectedWithCursedPayment",
                this.uiState().primary() == MobEffects.SPEED.value());
        this.check("ui.anvilcraft.confirmEnabledWithCursedPayment",
                Boolean.TRUE.equals(this.buttonFlags("ConfirmButton", null, null).active()));
        this.uiClickConfirm();
        this.awaitClientScreenClosed();
        this.awaitTicks(6);
        this.check("ui.anvilcraft.corruptedBeaconAfterConfirm", this.onServer(() ->
                this.level.getBlockState(CONTROLLED_POS).is(corruptedBeacon)));
        this.check("ui.anvilcraft.cursedGoldPaymentConsumed",
                this.onServer(() -> !this.serverOpenMenu.hasPayment()));
    }

    private void equipUiNearControlled() throws Exception {
        this.onServer(() -> {
            // A small stone landing immediately beside layer one keeps the
            // player inside the beacon's interaction distance (about 3 blocks)
            // without modifying the pyramid itself.
            for (int dx = 2; dx <= 4; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    for (int dy = 0; dy <= 2; dy++) {
                        this.level.setBlock(
                                CONTROLLED_POS.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
                    }
                    this.level.setBlock(
                            CONTROLLED_POS.offset(dx, -1, dz), Blocks.STONE.defaultBlockState(), 3);
                }
            }
            this.player.setGameMode(GameType.CREATIVE);
            this.player.removeAllEffects();
            this.player.teleportTo(
                    CONTROLLED_POS.getX() + 3.5,
                    CONTROLLED_POS.getY(),
                    CONTROLLED_POS.getZ() + 0.5);
            return null;
        });
        this.awaitTicks(2);
    }

    private void openBeaconUi() throws Exception {
        this.openBeaconUi(new ItemStack(Items.EMERALD));
    }

    private void openBeaconUi(ItemStack payment) throws Exception {
        this.serverOpenMenu = this.onServer(() -> {
            this.player.removeAllEffects();
            this.player.openMenu(this.controlledBeacon);
            if (!(this.player.containerMenu instanceof BeaconMenu menu)) {
                throw new IllegalStateException("Opening beacon did not create BeaconMenu");
            }
            menu.getSlot(0).set(payment.copy());
            return menu;
        });
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10L);
        while (System.nanoTime() < deadline) {
            String name = this.onClient(() -> this.minecraft.gui.screen() == null
                    ? "null" : this.minecraft.gui.screen().getClass().getName());
            if (name.endsWith("StrongerBeaconScreen")) {
                this.awaitTicks(4);
                // Beacon completion and the newly available payment item can
                // queue recipe/advancement toasts. Let them expire before any
                // screenshot so they do not cover the top-right column label.
                Thread.sleep(8000L);
                return;
            }
            if (name.endsWith("BeaconScreen")) {
                throw new IllegalStateException("Vanilla BeaconScreen was not replaced: " + name);
            }
            Thread.sleep(50L);
        }
        throw new IllegalStateException("Beacon UI did not open in time");
    }

    private void awaitClientScreenClosed() throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10L);
        while (System.nanoTime() < deadline) {
            if (this.onClient(() -> this.minecraft.gui.screen() == null)) {
                return;
            }
            Thread.sleep(50L);
        }
        throw new IllegalStateException("Beacon UI did not close in time");
    }

    private UiState uiState() throws Exception {
        return this.onClient(() -> {
            Screen screen = this.minecraft.gui.screen();
            if (!(screen instanceof StrongerBeaconScreen)) {
                return new UiState(false, screen == null ? "null" : screen.getClass().getName(),
                        -1, null, RightMode.NONE);
            }
            try {
                int page = (Integer) getFieldValue(screen, "page");
                @SuppressWarnings("unchecked")
                Holder<MobEffect> primary = (Holder<MobEffect>) getFieldValue(screen, "primary");
                RightMode mode = (RightMode) getFieldValue(screen, "rightMode");
                return new UiState(true, screen.getClass().getName(), page,
                        primary == null ? null : primary.value(), mode);
            } catch (ReflectiveOperationException exception) {
                throw new RuntimeException(exception);
            }
        });
    }

    private String uiChromeText() throws Exception {
        return this.onClient(() -> {
            Screen screen = this.minecraft.gui.screen();
            if (!(screen instanceof StrongerBeaconScreen)) {
                throw new IllegalStateException("Beacon screen is not open");
            }
            try {
                int page = (Integer) getFieldValue(screen, "page");
                return screen.getTitle().getString()
                        + "|" + Component.translatable("block.minecraft.beacon.primary").getString()
                        + "|" + Component.translatable("block.minecraft.beacon.secondary").getString()
                        + "|" + Component.translatable(
                                "gui.strongerbeacon.page_indicator", page + 1, 2).getString();
            } catch (ReflectiveOperationException exception) {
                throw new RuntimeException(exception);
            }
        });
    }

    /** Every visible label, button name and tooltip in the custom beacon screen. */
    private String uiVisibleText() throws Exception {
        return this.onClient(() -> {
            Screen screen = this.minecraft.gui.screen();
            if (!(screen instanceof StrongerBeaconScreen)) {
                throw new IllegalStateException("Beacon screen is not open");
            }
            try {
                StringBuilder text = new StringBuilder();
                text.append(screen.getTitle().getString()).append('\n');
                text.append(Component.translatable("block.minecraft.beacon.primary").getString()).append('\n');
                text.append(Component.translatable("block.minecraft.beacon.secondary").getString()).append('\n');
                int page = (Integer) getFieldValue(screen, "page");
                text.append(Component.translatable(
                        "gui.strongerbeacon.page_indicator", page + 1, 2).getString()).append('\n');
                appendVisibleWidgetText(text, (List<?>) getFieldValue(screen, "controls"));
                appendVisibleWidgetText(text, (List<?>) getFieldValue(screen, "pageButtons"));
                return text.toString();
            } catch (ReflectiveOperationException exception) {
                throw new RuntimeException(exception);
            }
        });
    }

    private static void appendVisibleWidgetText(StringBuilder text, List<?> widgets)
            throws ReflectiveOperationException {
        for (Object widget : widgets) {
            if (!(widget instanceof AbstractWidget button)
                    || !(Boolean) getFieldValue(widget, "visible")) {
                continue;
            }
            text.append(button.getMessage().getString()).append('\n');
            Object tooltipHolder = getFieldValue(widget, "tooltip");
            Object tooltip = tooltipHolder.getClass().getMethod("get").invoke(tooltipHolder);
            if (tooltip == null) {
                continue;
            }
            Object title = getFieldValue(tooltip, "title");
            if (title instanceof Component component) {
                text.append(component.getString()).append('\n');
            }
            Object messages = getFieldValue(tooltip, "messages");
            if (messages instanceof List<?> lines) {
                for (Object line : lines) {
                    if (line instanceof Component component) {
                        text.append(component.getString()).append('\n');
                    }
                }
            }
        }
    }

    private static boolean containsCjk(String text) {
        return text.codePoints().anyMatch(codePoint ->
                (codePoint >= 0x3000 && codePoint <= 0x303F)
                        || (codePoint >= 0x3400 && codePoint <= 0x4DBF)
                        || (codePoint >= 0x4E00 && codePoint <= 0x9FFF)
                        || (codePoint >= 0xF900 && codePoint <= 0xFAFF)
                        || (codePoint >= 0xFF00 && codePoint <= 0xFFEF));
    }

    private boolean effectEnabled(Holder<MobEffect> effect) throws Exception {
        ButtonFlags flags = this.buttonFlags("EffectButton", effect, null);
        return flags != null && flags.visible() && flags.active();
    }

    private ButtonFlags pageButtonFlags(boolean forward) throws Exception {
        return this.onClient(() -> {
            Screen screen = this.minecraft.gui.screen();
            if (!(screen instanceof StrongerBeaconScreen)) {
                return null;
            }
            try {
                List<?> buttons = (List<?>) getFieldValue(screen, "pageButtons");
                for (Object button : buttons) {
                    if ((Boolean) getFieldValue(button, "forward") == forward) {
                        return new ButtonFlags(
                                (Boolean) getFieldValue(button, "visible"),
                                (Boolean) getFieldValue(button, "active"),
                                false);
                    }
                }
                return null;
            } catch (ReflectiveOperationException exception) {
                throw new RuntimeException(exception);
            }
        });
    }

    private ButtonFlags buttonFlags(
            String kind, @org.jspecify.annotations.Nullable Holder<MobEffect> effect,
            @org.jspecify.annotations.Nullable RightMode mode) throws Exception {
        return this.onClient(() -> {
            try {
                Object screen = this.minecraft.gui.screen();
                Object button = findControl(screen, kind, effect, mode);
                if (button == null) {
                    return null;
                }
                return new ButtonFlags(
                        (Boolean) getFieldValue(button, "visible"),
                        (Boolean) getFieldValue(button, "active"),
                        (Boolean) getFieldValue(button, "selected"));
            } catch (ReflectiveOperationException exception) {
                throw new RuntimeException(exception);
            }
        });
    }

    private void uiClickEffect(Holder<MobEffect> effect) throws Exception {
        this.clickUiControl("EffectButton", effect, null);
    }

    private int[] controlPosition(
            String kind, @org.jspecify.annotations.Nullable Holder<MobEffect> effect,
            @org.jspecify.annotations.Nullable RightMode mode) throws Exception {
        return this.onClient(() -> {
            try {
                Object control = findControl(this.minecraft.gui.screen(), kind, effect, mode);
                if (control == null) {
                    return null;
                }
                Method getX = control.getClass().getMethod("getX");
                Method getY = control.getClass().getMethod("getY");
                return new int[] {(Integer) getX.invoke(control), (Integer) getY.invoke(control)};
            } catch (ReflectiveOperationException exception) {
                throw new RuntimeException(exception);
            }
        });
    }

    private void uiClickMode(String kind, RightMode mode) throws Exception {
        this.clickUiControl(kind, null, mode);
    }

    private void uiClickConfirm() throws Exception {
        this.clickUiControl("ConfirmButton", null, null);
    }

    private void uiClickCancel() throws Exception {
        this.clickUiControl("CancelButton", null, null);
    }

    private void clickUiControl(
            String kind, @org.jspecify.annotations.Nullable Holder<MobEffect> effect,
            @org.jspecify.annotations.Nullable RightMode mode) throws Exception {
        this.onClient(() -> {
            try {
                Object control = findControl(this.minecraft.gui.screen(), kind, effect, mode);
                if (control == null) {
                    throw new IllegalStateException("Missing UI control " + kind + " mode=" + mode);
                }
                Method press = control.getClass().getDeclaredMethod(
                        "onPress", net.minecraft.client.input.InputWithModifiers.class);
                press.setAccessible(true);
                press.invoke(control, new Object[] {null});
                return null;
            } catch (ReflectiveOperationException exception) {
                throw new RuntimeException(exception);
            }
        });
        Thread.sleep(120L);
    }

    private void uiClickPage(boolean forward) throws Exception {
        this.onClient(() -> {
            try {
                Object screen = this.minecraft.gui.screen();
                if (!(screen instanceof StrongerBeaconScreen)) {
                    throw new IllegalStateException("Beacon screen is not open");
                }
                List<?> buttons = (List<?>) getFieldValue(screen, "pageButtons");
                for (Object button : buttons) {
                    if ((Boolean) getFieldValue(button, "forward") == forward) {
                        Method press = button.getClass().getDeclaredMethod(
                                "onPress", net.minecraft.client.input.InputWithModifiers.class);
                        press.setAccessible(true);
                        press.invoke(button, new Object[] {null});
                        return null;
                    }
                }
                throw new IllegalStateException("Missing page button forward=" + forward);
            } catch (ReflectiveOperationException exception) {
                throw new RuntimeException(exception);
            }
        });
        Thread.sleep(160L);
    }

    private static Object findControl(
            Object screen, String kind, @org.jspecify.annotations.Nullable Holder<MobEffect> effect,
            @org.jspecify.annotations.Nullable RightMode mode) throws ReflectiveOperationException {
        if (!(screen instanceof StrongerBeaconScreen)) {
            return null;
        }
        List<?> controls = (List<?>) getFieldValue(screen, "controls");
        for (Object control : controls) {
            if (!control.getClass().getSimpleName().equals(kind)) {
                continue;
            }
            if (effect != null) {
                Holder<?> actual = (Holder<?>) getFieldValue(control, "effect");
                if (actual.value() != effect.value()) {
                    continue;
                }
            }
            if (mode != null && (RightMode) getFieldValue(control, "mode") != mode) {
                continue;
            }
            return control;
        }
        return null;
    }

    private void captureUi(String label) throws Exception {
        Path shotDir = FMLPaths.GAMEDIR.get().resolve("screenshots");
        Path outputDir = FMLPaths.GAMEDIR.get().resolve("ui-shots");
        Files.createDirectories(shotDir);
        Files.createDirectories(outputDir);
        Set<String> before = this.screenshotNames(shotDir);
        this.onClient(() -> {
            Screenshot.grab(this.minecraft, false);
            return null;
        });
        Path captured = null;
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(8L);
        while (System.nanoTime() < deadline) {
            for (String name : this.screenshotNames(shotDir)) {
                if (!before.contains(name)) {
                    Path candidate = shotDir.resolve(name);
                    if (Files.size(candidate) > 0L) {
                        captured = candidate;
                        break;
                    }
                }
            }
            if (captured != null) {
                break;
            }
            Thread.sleep(100L);
        }
        if (captured == null) {
            this.line("SHOT_MISSING " + label);
            return;
        }
        Thread.sleep(200L);
        Path destination = outputDir.resolve(label + ".png");
        Files.copy(captured, destination, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        this.line("SHOT " + label + " " + destination);
    }

    private Set<String> screenshotNames(Path directory) throws Exception {
        Set<String> names = new java.util.HashSet<>();
        try (var stream = Files.list(directory)) {
            stream.filter(path -> path.getFileName().toString().endsWith(".png"))
                    .forEach(path -> names.add(path.getFileName().toString()));
        }
        return names;
    }

    private void runManualMode() throws Exception {
        this.onServer(() -> {
            this.prepareSafeFlightRoom();
            this.player.setGameMode(GameType.SURVIVAL);
            this.player.removeAllEffects();
            this.player.setHealth(20.0F);
            this.player.getFoodData().setFoodLevel(20);
            this.player.teleportTo(
                    FLIGHT_PLATFORM.getX() + 0.5,
                    FLIGHT_PLATFORM.getY(),
                    FLIGHT_PLATFORM.getZ() + 0.5);
            this.player.resetFallDistance();
            Abilities abilities = this.player.getAbilities();
            abilities.flying = false;
            abilities.mayfly = false;
            abilities.setFlyingSpeed(0.05F);
            this.player.setSprinting(false);
            this.player.onUpdateAbilities();
            this.player.addEffect(new MobEffectInstance(
                    StrongerBeaconEffects.flight(), 12000, 2, true, true));
            return null;
        });
        this.awaitTicks(12);
        Thread.sleep(800L);
        this.line("MANUAL_READY survival Flight III active on safe platform");
        int flyingSamples = 0;
        int samplesAfterRemoval = 0;
        boolean removed = false;
        boolean capturedFlying = false;
        for (int sample = 0; sample < 360; sample++) {
            this.awaitTicks(20);
            String state = this.onServer(() -> {
                MobEffectInstance effect = this.player.getEffect(StrongerBeaconEffects.flight());
                return "flying=" + this.player.getAbilities().flying
                        + " mayfly=" + this.player.getAbilities().mayfly
                        + " onGround=" + this.player.onGround()
                        + " health=" + this.player.getHealth()
                        + " pos=" + this.player.position()
                        + " effectAmp=" + (effect == null ? -1 : effect.getAmplifier())
                        + " effectTicks=" + (effect == null ? -1 : effect.getDuration());
            });
            this.line("MANUAL_STATE sample=" + sample + " " + state);
            boolean flying = this.onServer(() -> this.player.getAbilities().flying);
            if (!removed) {
                if (flying) {
                    flyingSamples++;
                } else {
                    flyingSamples = 0;
                }
                if (flyingSamples == 4 && !capturedFlying) {
                    capturedFlying = true;
                    this.onClient(() -> {
                        Screenshot.grab(this.minecraft, false);
                        return null;
                    });
                }
                if (flyingSamples >= 30) {
                    // Remove only after the keyboard test has actually put the
                    // player into flight and kept them there for 30 seconds,
                    // leaving room to retry a key-name or IME issue.
                    this.onServer(() -> {
                        this.player.removeEffect(StrongerBeaconEffects.flight());
                        return null;
                    });
                    removed = true;
                    this.line("MANUAL_REMOVE_EFFECT after continuous flying samples=" + flyingSamples);
                }
            } else {
                samplesAfterRemoval++;
                if (samplesAfterRemoval == 8) {
                    break;
                }
            }
        }
        if (!removed) {
            this.line("MANUAL_NO_FLIGHT_DETECTED");
        } else {
            this.onClient(() -> {
                Screenshot.grab(this.minecraft, false);
                return null;
            });
        }
    }

    private static Object getFieldValue(Object target, String name) throws ReflectiveOperationException {
        java.lang.reflect.Field field = findField(target.getClass(), name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static java.lang.reflect.Field findField(Class<?> type, String name)
            throws NoSuchFieldException {
        Class<?> current = type;
        while (current != null) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name + " on " + type.getName());
    }

    // ---------------------------------------------------------------------
    // World/menu helpers
    // ---------------------------------------------------------------------

    private BeaconBlockEntity buildBeacon(
            BlockPos pos, Block[] layers, int mixedLayer, Block mixedAlt) {
        this.clearStructure(pos);
        int y = pos.getY();
        for (int step = 1; step <= 4; step++) {
            Block material = step <= layers.length ? layers[step - 1] : null;
            for (int dx = -step; dx <= step; dx++) {
                for (int dz = -step; dz <= step; dz++) {
                    Block block = material == null ? Blocks.AIR : material;
                    this.level.setBlock(pos.offset(dx, -step, dz), block.defaultBlockState(), 3);
                    if (step == mixedLayer && material != null
                            && dx >= 1 && mixedAlt != null) {
                        this.level.setBlock(
                                pos.offset(dx, -step, dz), mixedAlt.defaultBlockState(), 3);
                    }
                }
            }
        }
        for (int clearY = y; clearY <= y + 119; clearY++) {
            this.level.setBlock(new BlockPos(pos.getX(), clearY, pos.getZ()), Blocks.AIR.defaultBlockState(), 3);
        }
        this.level.setBlock(pos, Blocks.BEACON.defaultBlockState(), 3);
        return (BeaconBlockEntity) this.level.getBlockEntity(pos);
    }

    private void removeBeacon(BlockPos pos) {
        this.clearStructure(pos);
    }

    private void clearStructure(BlockPos pos) {
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                for (int dy = -5; dy <= 0; dy++) {
                    this.level.setBlock(pos.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        for (int clearY = pos.getY(); clearY <= pos.getY() + 119; clearY++) {
            this.level.setBlock(new BlockPos(pos.getX(), clearY, pos.getZ()), Blocks.AIR.defaultBlockState(), 3);
        }
    }

    private void prepareSafeFlightRoom() {
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                // Open a tall shaft all the way to the build limit so real
                // flight input cannot hit an unrelated structure overhead.
                for (int dy = 0; dy <= 79; dy++) {
                    this.level.setBlock(
                            FLIGHT_PLATFORM.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                this.level.setBlock(
                        FLIGHT_PLATFORM.offset(dx, -1, dz), Blocks.STONE.defaultBlockState(), 3);
            }
        }
        // Light the tall test shaft without relying on the saved world time.
        for (int[] light : new int[][] {{-4, -4}, {-4, 4}, {4, -4}, {4, 4}, {0, -4}, {0, 4}, {-4, 0}, {4, 0}}) {
            this.level.setBlock(
                    FLIGHT_PLATFORM.offset(light[0], 1, light[1]),
                    Blocks.SEA_LANTERN.defaultBlockState(),
                    3);
        }
    }

    private void prepareEffectTestPlatform() {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int dy = 0; dy <= 5; dy++) {
                    this.level.setBlock(
                            EFFECT_TEST_POS.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
                }
                this.level.setBlock(
                        EFFECT_TEST_POS.offset(dx, -1, dz), Blocks.STONE.defaultBlockState(), 3);
            }
        }
    }

    private String beaconDiagnostic(BlockPos pos) {
        try {
            BeaconBlockEntity beacon = (BeaconBlockEntity) this.level.getBlockEntity(pos);
            if (beacon == null) {
                return "pos=" + pos.toShortString() + " block=" + this.level.getBlockState(pos)
                        + " beacon=null playerDim=" + this.player.level().dimension().identifier();
            }
            java.lang.reflect.Field beamField = BeaconBlockEntity.class.getDeclaredField("beamSections");
            beamField.setAccessible(true);
            java.lang.reflect.Field checkingField = BeaconBlockEntity.class.getDeclaredField("checkingBeamSections");
            checkingField.setAccessible(true);
            java.lang.reflect.Field lastCheckField = BeaconBlockEntity.class.getDeclaredField("lastCheckY");
            lastCheckField.setAccessible(true);
            int beamCount = ((List<?>) beamField.get(beacon)).size();
            int checkingCount = ((List<?>) checkingField.get(beacon)).size();
            StrongerBeaconBlockEntity duck = (StrongerBeaconBlockEntity) (Object) beacon;
            int ironLayer1 = 0;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (this.level.getBlockState(pos.offset(dx, -1, dz)).is(Blocks.IRON_BLOCK)) {
                        ironLayer1++;
                    }
                }
            }
            return "pos=" + pos.toShortString()
                    + " block=" + this.level.getBlockState(pos)
                    + " base=" + duck.strongerbeacon$getBaseLevels()
                    + " extra=" + duck.strongerbeacon$getExtraQuarterLevels()
                    + " beam=" + beamCount + "/" + checkingCount
                    + " lastCheckY=" + lastCheckField.getInt(beacon)
                    + " tickable=" + this.level.shouldTickBlocksAt(pos.asLong())
                    + " entityTicking=" + this.level.isPositionEntityTicking(pos)
                    + " chunkLoaded=" + this.level.hasChunkAt(pos)
                    + " gameTime=" + this.level.getGameTime()
                    + " tickCount=" + this.server.getTickCount()
                    + " layer1Iron=" + ironLayer1
                    + " playerDim=" + this.player.level().dimension().identifier()
                    + " playerPos=" + this.player.position()
                    + " health=" + this.player.getHealth();
        } catch (ReflectiveOperationException exception) {
            throw new RuntimeException(exception);
        }
    }

    private static @org.jspecify.annotations.Nullable Block anvilcraftBlock(String path) {
        return BuiltInRegistries.BLOCK
                .getOptional(Identifier.fromNamespaceAndPath("anvilcraft", path))
                .orElse(null);
    }

    private static @org.jspecify.annotations.Nullable Item anvilcraftItem(String path) {
        return BuiltInRegistries.ITEM
                .getOptional(Identifier.fromNamespaceAndPath("anvilcraft", path))
                .orElse(null);
    }

    private BeaconMenu newPaidMenu() {
        BeaconMenu menu = this.newPaidMenuWithoutPayment();
        menu.getSlot(0).set(new ItemStack(Items.EMERALD));
        return menu;
    }

    private BeaconMenu newPaidMenuWithoutPayment() {
        return (BeaconMenu) this.controlledBeacon.createMenu(
                1, this.player.getInventory(), this.player);
    }

    private boolean hasSecondaryPower(StrongerBeaconBlockEntity duck, Holder<MobEffect> expected) {
        // The duck interface intentionally exposes only primary/right mode; the
        // derived secondaryPower is checked through the public secondary getter
        // on a freshly opened menu in other assertions. Here we verify the
        // secondary field via the saved NBT-independent accessor if present.
        try {
            var field = this.controlledBeacon.getClass().getDeclaredField("secondaryPower");
            field.setAccessible(true);
            Object value = field.get(this.controlledBeacon);
            return value instanceof Holder<?> holder && holder.value() == expected.value();
        } catch (ReflectiveOperationException exception) {
            throw new RuntimeException(exception);
        }
    }

    private HolderGetter.Provider registryProvider() {
        return new HolderGetter.Provider() {
            @Override
            public <T> Optional<? extends HolderGetter<T>> lookup(
                    ResourceKey<? extends net.minecraft.core.Registry<? extends T>> key) {
                return QaTests.this.server.registryAccess().lookup(key);
            }
        };
    }
}
