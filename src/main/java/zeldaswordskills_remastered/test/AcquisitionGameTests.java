package zeldaswordskills_remastered.test;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.capability.ZSSCapabilities;
import zeldaswordskills_remastered.capability.ZSSPlayerData;
import zeldaswordskills_remastered.entity.FairyCreature;
import zeldaswordskills_remastered.entity.projectile.SwordBeam;
import zeldaswordskills_remastered.item.ProgressionItem;
import zeldaswordskills_remastered.progression.AcquisitionService;
import zeldaswordskills_remastered.quest.QuestService;
import zeldaswordskills_remastered.quest.QuestStates;
import zeldaswordskills_remastered.registry.ZSSContentIds;
import zeldaswordskills_remastered.registry.ZSSRegistries;

import java.util.List;
import java.util.UUID;

@GameTestHolder(ZeldaSwordSkills_Remastered.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AcquisitionGameTests {
    private AcquisitionGameTests() {
    }

    @GameTest(template = "zssgametests.dungeon_empty", templateNamespace = "minecraft")
    public static void startingHouseContainsFurnitureAndSupplies(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(new BlockPos(13, 12, 13));
        helper.startSequence().thenWaitUntil(() -> {
            // Chunk blocks can be ready before saved paintings have joined the level.
            for (int x = origin.getX() >> 4; x <= (origin.getX() + 6) >> 4; x++) {
                for (int z = origin.getZ() >> 4; z <= (origin.getZ() + 6) >> 4; z++) {
                    helper.assertTrue(helper.getLevel().areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(x, z)),
                            "House chunk entities are still loading");
                }
            }
        }).thenExecute(() -> verifyStartingHouse(helper, origin));
    }

    private static void verifyStartingHouse(GameTestHelper helper, BlockPos origin) {
        var level = helper.getLevel();
        var player = new FakePlayer(level, new GameProfile(UUID.fromString("665cdfb1-cd37-4e6f-9359-5717c8e0e7d0"), "[ZSS_House_Furniture]")) {
            // Forge's fake connection ignores teleport packets, including the position update.
            @Override public void teleportTo(ServerLevel destination, double x, double y, double z, float yaw, float pitch) {
                moveTo(x, y, z, yaw, pitch);
            }
        };
        level.getEntitiesOfClass(Painting.class, new AABB(origin, origin.offset(7, 5, 7)))
                .forEach(Painting::discard);
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-7, -10, -10), origin.offset(13, 14, 13))) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        BlockPos ground = origin.offset(3, -7, -4);
        player.setYRot(0);
        player.setPos(Vec3.atBottomCenterOf(ground.above().south()));
        level.setBlockAndUpdate(ground, Blocks.STONE.defaultBlockState());
        Item house = ZSSRegistries.getItem("links_house");
        player.getAbilities().instabuild = false;
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(house));
        var hit = new BlockHitResult(Vec3.atCenterOf(ground).add(0, .5D, 0), Direction.UP, ground, false);
        BlockPos obstruction = player.blockPosition().offset(4, 8, 4);
        level.setBlockAndUpdate(obstruction, Blocks.STONE.defaultBlockState());
        helper.assertTrue(house.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)) == InteractionResult.FAIL
                        && player.getMainHandItem().is(house) && level.getBlockState(ground.above()).isAir()
                        && level.getBlockState(obstruction).is(Blocks.STONE),
                "An obstruction at the edge of the player's clearing must prevent placement and consumption");
        level.removeBlock(obstruction, false);
        BlockPos canopy = origin.offset(6, 14, 4);
        BlockPos landing = origin.offset(3, 1, 2);
        BlockPos swordPos = ground.above().north(5);
        for (var pos : List.of(canopy, landing, swordPos, swordPos.above(), swordPos.south())) {
            level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }
        player.fallDistance = 12;
        player.setDeltaMovement(0, -1, 0);
        helper.assertTrue(house.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)) == InteractionResult.CONSUME
                && player.getMainHandItem().isEmpty(), "House placement failed or did not consume its item");
        helper.assertTrue(player.blockPosition().equals(landing) && level.noCollision(player)
                        && player.fallDistance == 0 && player.getDeltaMovement().equals(Vec3.ZERO),
                "Tree house must move its owner to a safe stop in the room");
        var placedPaintings = level.getEntitiesOfClass(Painting.class, new AABB(origin, origin.offset(7, 5, 7)));
        helper.assertTrue(placedPaintings.size() == 1, "House did not create exactly one painting: " + placedPaintings.size());
        Painting painting = placedPaintings.get(0);
        helper.assertTrue(painting.survives(), "Newly placed painting has no support");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(house));
        helper.assertTrue(house.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)) == InteractionResult.FAIL
                && player.getMainHandItem().getCount() == 1, "Occupied house placement duplicated supplies or consumed the item");

        helper.runAfterDelay(5, () -> {
            for (int i = 1; i <= 7; i++) {
                var ladder = level.getBlockState(ground.above(i));
                helper.assertTrue(ladder.is(Blocks.LADDER) && ladder.canSurvive(level, ground.above(i)),
                        "Missing or unsupported ladder rung " + i);
            }
            for (int z = -4; z < 0; z++) for (int y = 1; y <= 2; y++) {
                helper.assertTrue(level.getBlockState(origin.offset(3, y, z)).isAir(), "Blocked ladder landing or porch");
            }
            helper.assertTrue(level.getBlockState(canopy).getValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT),
                    "The canopy must replace obstacles outside the clearing and remain persistent");
            var lower = level.getBlockState(origin.offset(3, 1, 0));
            var upper = level.getBlockState(origin.offset(3, 2, 0));
            helper.assertTrue(lower.is(Blocks.OAK_DOOR) && upper.is(Blocks.OAK_DOOR)
                    && lower.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER
                    && upper.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER, "Door halves did not survive updates");
            for (int x = 2; x <= 4; x++) for (int y = 2; y <= 3; y++) {
                helper.assertTrue(level.getBlockState(origin.offset(x, y, 6)).is(Blocks.GLASS_PANE), "Rear window is not 3 wide by 2 high");
            }
            var foot = level.getBlockState(origin.offset(2, 1, 5));
            var head = level.getBlockState(origin.offset(3, 1, 5));
            helper.assertTrue(foot.is(Blocks.WHITE_BED) && head.is(Blocks.WHITE_BED)
                    && foot.getValue(BedBlock.PART) == BedPart.FOOT && head.getValue(BedBlock.PART) == BedPart.HEAD
                    && foot.getValue(BedBlock.FACING) == Direction.EAST && head.getValue(BedBlock.FACING) == Direction.EAST,
                    "White bed halves are missing or disconnected");
            checkChest(helper, origin.offset(5, 1, 4),
                    new ItemStack(ZSSRegistries.getItem("hero_tunic_helmet")),
                    new ItemStack(ZSSRegistries.getItem("hero_tunic_chestplate")),
                    new ItemStack(ZSSRegistries.getItem("hero_tunic_leggings")),
                    new ItemStack(ZSSRegistries.getItem("hero_tunic_boots")),
                    new ItemStack(ZSSRegistries.DEKU_SHIELD.get()), new ItemStack(ZSSRegistries.NAVI_BOTTLE.get()),
                    new ItemStack(Items.OAK_LOG, 8), new ItemStack(Items.STICK, 8),
                    new ItemStack(Items.APPLE, 6), new ItemStack(Items.TORCH, 12),
                    new ItemStack(ZSSRegistries.getItem("deku_nut"), 8), new ItemStack(ZSSRegistries.THROWING_ROCK.get(), 6));
            var swordChest = checkChest(helper, swordPos, new ItemStack(ZSSRegistries.KOKIRI_SWORD.get()));
            helper.assertTrue(swordChest.getItem(13).is(ZSSRegistries.KOKIRI_SWORD.get())
                            && level.isEmptyBlock(swordPos.above()) && level.isEmptyBlock(swordPos.south()),
                    "The sword must be centered in a visible, accessible chest five blocks from the ladder");
            BlockPos hatchPos = origin.offset(2, 0, 5);
            var hatch = level.getBlockState(hatchPos);
            helper.assertTrue(hatch.is(Blocks.OAK_TRAPDOOR) && !hatch.getValue(TrapDoorBlock.OPEN),
                    "The foot of the bed must hide the closed hatch");
            for (int i = 1; i <= 9; i++) {
                var rung = level.getBlockState(hatchPos.below(i));
                helper.assertTrue(rung.is(Blocks.LADDER) && rung.canSurvive(level, hatchPos.below(i))
                                && rung.getValue(LadderBlock.FACING) == hatch.getValue(TrapDoorBlock.FACING),
                        "Broken cellar ladder at depth " + i);
            }
            checkChest(helper, origin.offset(3, -9, 3), new ItemStack(Items.EMERALD, 20),
                    new ItemStack(Items.IRON_INGOT, 5), new ItemStack(Items.CHARCOAL, 7), new ItemStack(Items.ARROW, 10),
                    new ItemStack(ZSSRegistries.getItem("standard_bomb"), 3));
            helper.assertTrue(level.getBlockState(origin.offset(1, 1, 3)).is(Blocks.OAK_FENCE)
                    && level.getBlockState(origin.offset(1, 2, 3)).is(Blocks.OAK_PRESSURE_PLATE)
                    && level.getBlockState(origin.offset(2, 1, 3)).is(Blocks.OAK_STAIRS)
                    && level.getBlockState(origin.offset(1, 1, 1)).is(Blocks.CRAFTING_TABLE)
                    && level.getBlockState(origin.offset(1, 1, 2)).is(Blocks.FURNACE), "Basic furniture is missing");
            var paintings = level.getEntitiesOfClass(Painting.class, new AABB(origin, origin.offset(7, 5, 7)));
            helper.assertTrue(paintings.size() == 1 && paintings.get(0).survives(),
                    "Wall painting is missing or unsupported: count=" + paintings.size()
                            + ", removed=" + painting.getRemovalReason() + ", position=" + painting.blockPosition()
                            + ", support=" + level.getBlockState(origin.offset(0, 2, 4)));
            helper.assertTrue(level.getBlockState(origin.offset(3, 1, 1)).isAir()
                    && level.getBlockState(origin.offset(3, 1, 3)).isAir(), "Furniture blocks the entrance or central aisle");
            painting.discard();
            player.discard();
            helper.succeed();
        });
    }

    private static ChestBlockEntity checkChest(GameTestHelper helper, BlockPos pos, ItemStack... expected) {
        helper.assertTrue(helper.getLevel().getBlockEntity(pos) instanceof ChestBlockEntity, "Missing chest at " + pos);
        var chest = (ChestBlockEntity) helper.getLevel().getBlockEntity(pos);
        int expectedTotal = 0;
        for (var stack : expected) {
            helper.assertTrue(chest.countItem(stack.getItem()) == stack.getCount(), "Expected " + stack + " at " + pos);
            expectedTotal += stack.getCount();
        }
        int actualTotal = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            var stack = chest.getItem(i);
            actualTotal += stack.getCount();
            helper.assertTrue(stack.getCount() <= 1 || stack.getCount() < chest.countItem(stack.getItem()),
                    "Supplies must be split across slots: " + stack + " at " + pos);
        }
        helper.assertTrue(actualTotal == expectedTotal, "Unexpected items in chest at " + pos);
        return chest;
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void fairyBottleAndPoolUpgradesHaveRealInputs(GameTestHelper helper) {
        FakePlayer player = player(helper, "46903283-c230-48da-acb6-b263098e8ab2", "[ZSS_Acquisition_Fairy]");
        FairyCreature fairy = (FairyCreature) ZSSRegistries.FAIRY.get().create(helper.getLevel());
        helper.assertTrue(fairy != null, "Fairy factory failed");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE, 2));
        helper.assertTrue(AcquisitionService.interact(player, fairy, InteractionHand.MAIN_HAND)
                        && fairy.isRemoved() && count(player, ZSSRegistries.getItem("fairy_bottle")) == 1,
                "Glass Bottle did not capture a fairy");

        BlockPos corePos = helper.absolutePos(new BlockPos(2, 1, 2));
        player.setPos(corePos.getX() + 1.5D, corePos.getY(), corePos.getZ() + 1.5D);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZSSRegistries.getItem("slingshot")));
        player.getInventory().add(new ItemStack(Items.EMERALD, 64));
        player.getInventory().add(new ItemStack(Items.EMERALD, 64));
        helper.assertTrue(AcquisitionService.interact(player, poolFairy(helper), InteractionHand.MAIN_HAND)
                        && player.getMainHandItem().is(ZSSRegistries.getItem("scattershot"))
                        && count(player, Items.EMERALD) == 0,
                "Fairy pool did not consume 128 emeralds and upgrade the Slingshot");
        add(player, Items.EMERALD, 320);
        helper.assertTrue(AcquisitionService.interact(player, poolFairy(helper), InteractionHand.MAIN_HAND)
                        && player.getMainHandItem().is(ZSSRegistries.getItem("supershot"))
                        && count(player, Items.EMERALD) == 0,
                "Fairy pool did not consume 320 emeralds and upgrade the Scattershot");

        player.getInventory().add(new ItemStack(ZSSRegistries.TRUE_MASTER_SWORD.get()));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZSSRegistries.HYLIAN_SHIELD.get()));
        helper.assertTrue(AcquisitionService.interact(player, poolFairy(helper), InteractionHand.MAIN_HAND)
                        && player.getMainHandItem().is(ZSSRegistries.MIRROR_SHIELD.get()),
                "True Master Sword did not qualify the Hylian Shield for its fairy upgrade");
        ZSSPlayerData data = ZSSCapabilities.get(player).orElseThrow(() -> new AssertionError("Fairy test capability missing"));
        data.setSkillLevel(ZSSContentIds.BONUS_HEART, 10);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZSSRegistries.getItem("boomerang")));
        helper.assertTrue(AcquisitionService.interact(player, poolFairy(helper), InteractionHand.MAIN_HAND)
                        && player.getMainHandItem().is(ZSSRegistries.getItem("magic_boomerang")),
                "Ten Bonus Hearts did not qualify the Boomerang for its fairy upgrade");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZSSRegistries.TEMPERED_SWORD.get()));
        WitherSkeleton victim = EntityType.WITHER_SKELETON.create(helper.getLevel());
        helper.assertTrue(victim != null, "Hostile test entity factory failed");
        player.getMainHandItem().getOrCreateTag().putInt("zss_kills", 298);
        victim.setPos(player.position());
        victim.hurt(player.damageSources().playerAttack(player), 1000);
        helper.assertTrue(player.getMainHandItem().getOrCreateTag().getInt("zss_kills") == 299,
                "A vanilla enemy must count exactly once");
        helper.assertTrue(!AcquisitionService.interact(player, poolFairy(helper), InteractionHand.MAIN_HAND),
                "Tempered Sword upgraded before 300 kills");
        var chu = ZSSRegistries.CHU_GREEN.get().create(helper.getLevel());
        chu.setPos(player.position());
        var spin = ResourceKey.create(Registries.DAMAGE_TYPE, ZSSContentIds.SPIN_ATTACK);
        chu.hurt(new DamageSource(helper.getLevel().registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(spin), player), 1000);
        helper.assertTrue(player.getMainHandItem().getOrCreateTag().getInt("zss_kills") == 300,
                "A sword skill kill on a mod enemy must reach the 300 threshold");
        var tooltip = new java.util.ArrayList<net.minecraft.network.chat.Component>();
        player.getMainHandItem().getItem().appendHoverText(player.getMainHandItem(), helper.getLevel(), tooltip,
                net.minecraft.world.item.TooltipFlag.NORMAL);
        helper.assertTrue(tooltip.stream().anyMatch(line -> line.getString().contains("300 / 300")),
                "Tempered Sword tooltip omitted the kill count");
        helper.assertTrue(AcquisitionService.interact(player, poolFairy(helper), InteractionHand.MAIN_HAND)
                        && player.getMainHandItem().is(ZSSRegistries.GOLDEN_SWORD.get()),
                "Qualified Tempered Sword did not upgrade to the Golden Sword");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZSSRegistries.getItem("hero_bow")));
        add(player, Items.EMERALD, 63);
        AcquisitionService.interact(player, poolFairy(helper), InteractionHand.MAIN_HAND);
        helper.assertTrue(count(player, Items.EMERALD) == 63
                && zeldaswordskills_remastered.item.ZeldaCombatItems.HeroBow.upgradeLevel(player.getMainHandItem()) == 1,
                "An unaffordable upgrade must not charge emeralds or upgrade the bow");
        add(player, Items.EMERALD, 1);
        helper.assertTrue(AcquisitionService.interact(player, poolFairy(helper), InteractionHand.MAIN_HAND)
                        && zeldaswordskills_remastered.item.ZeldaCombatItems.HeroBow.upgradeLevel(player.getMainHandItem()) == 2
                        && count(player, Items.EMERALD) == 0, "First bow upgrade must consume 64 emeralds");
        add(player, Items.EMERALD, 128);
        helper.assertTrue(AcquisitionService.interact(player, poolFairy(helper), InteractionHand.MAIN_HAND)
                        && zeldaswordskills_remastered.item.ZeldaCombatItems.HeroBow.upgradeLevel(player.getMainHandItem()) == 3
                        && count(player, Items.EMERALD) == 0, "Final bow upgrade must consume 128 emeralds");
        helper.assertTrue(!AcquisitionService.interact(player, poolFairy(helper), InteractionHand.MAIN_HAND), "Max bow upgraded twice");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZSSRegistries.getItem("slingshot")));
        player.setShiftKeyDown(true);
        add(player, Items.EMERALD, 20);
        helper.assertTrue(AcquisitionService.interact(player, poolFairy(helper), InteractionHand.MAIN_HAND)
                        && player.getMainHandItem().getEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.POWER_ARROWS) == 2
                        && count(player, Items.EMERALD) == 0, "Fairy enchantment must use Bonus Hearts and emeralds");
        helper.assertTrue(!AcquisitionService.interact(player, poolFairy(helper), InteractionHand.MAIN_HAND), "Unchanged enchantment consumed more resources");
        player.setShiftKeyDown(false);
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void temperedSwordCreditsOnlyItsOwnHostileKills(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = player(helper, "a493b6a2-893b-4aad-981d-c5c8da70dff9", "TemperedKills");
        var sword = new ItemStack(ZSSRegistries.TEMPERED_SWORD.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        var melee = player.damageSources().playerAttack(player);
        var arrow = new net.minecraft.world.entity.projectile.Arrow(level, player);
        var arrowHit = player.damageSources().arrow(arrow, player);
        var beam = new SwordBeam(level, player, 10, 8, false);
        var beamHit = player.damageSources().thrown(beam, player);
        player.setItemInHand(InteractionHand.MAIN_HAND, sword.copy());
        helper.spawn(EntityType.COW, 2, 1, 1).die(melee);
        helper.spawn(ZSSRegistries.FAIRY.get(), 2, 1, 2).die(melee);
        helper.spawn(EntityType.ZOMBIE, 2, 1, 3).die(arrowHit);
        helper.spawn(EntityType.ZOMBIE, 2, 1, 4).die(beamHit);
        helper.assertTrue(player.getMainHandItem().getOrCreateTag().getInt("zss_kills") == 0,
                "Non-hostile victims, arrows and a different sword's beam must not count");
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        helper.spawn(ZSSRegistries.SKULLTULA.get(), 3, 1, 1).die(beamHit);
        helper.assertTrue(sword.getOrCreateTag().getInt("zss_kills") == 1,
                "A beam must count for the Tempered Sword which fired it");
        beam.discard();
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void milkJellyAndMobDropsAreObtainable(GameTestHelper helper) {
        FakePlayer player = player(helper, "9285f9ca-89dd-41d2-b340-38345fac5db8", "[ZSS_Acquisition_Loot]");
        Cow cow = EntityType.COW.create(helper.getLevel());
        helper.assertTrue(cow != null, "Cow factory failed");
        cow.setPos(player.getX() + 1, player.getY(), player.getZ());
        helper.getLevel().addFreshEntity(cow);
        AcquisitionService.markLonLonCows(player);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        helper.assertTrue(AcquisitionService.interact(player, cow, InteractionHand.MAIN_HAND)
                        && player.getMainHandItem().is(ZSSRegistries.getItem("lon_lon_milk"))
                        && cow.getPersistentData().getLong(AcquisitionService.LON_LON_COOLDOWN) > helper.getLevel().getGameTime(),
                "Epona-marked cow did not provide cooldown-bound Lon Lon Milk");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        helper.assertTrue(!AcquisitionService.interact(player, cow, InteractionHand.MAIN_HAND),
                "Lon Lon cow cooldown allowed a second bottle on the same day");

        String[] jellies = {"chu_jelly_red", "chu_jelly_green", "chu_jelly_blue", "chu_jelly_yellow"};
        String[] potions = {"red_potion", "green_potion", "blue_potion", "yellow_potion"};
        for (int index = 0; index < jellies.length; index++) {
            Villager cleric = EntityType.VILLAGER.create(helper.getLevel());
            helper.assertTrue(cleric != null, "Villager factory failed");
            cleric.setVillagerData(new VillagerData(VillagerType.PLAINS, VillagerProfession.CLERIC, 1));
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZSSRegistries.getItem(jellies[index])));
            int emeralds = (index + 1) * 8;
            int trade = index;
            helper.assertTrue(AcquisitionService.interact(player, cleric, InteractionHand.MAIN_HAND)
                            && player.getMainHandItem().isEmpty()
                            && cleric.getOffers().stream().anyMatch(offer -> offer.getBaseCostA().getCount() == 4
                            && offer.getCostB().getCount() == emeralds && offer.getResult().is(ZSSRegistries.getItem(potions[trade]))),
                    "Chu Jelly did not unlock its potion trade: " + jellies[index]);
        }

        ZSSPlayerData data = ZSSCapabilities.get(player).orElseThrow(() -> new AssertionError("Trade test capability missing"));
        data.setSkillLevel(ZSSContentIds.BONUS_HEART, 10);
        zeldaswordskills_remastered.entity.npc.QuestNpc biggoron = ZSSRegistries.GORON.get().create(helper.getLevel());
        helper.assertTrue(biggoron != null, "Biggoron factory failed");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        QuestService.interactNpc(player, biggoron, InteractionHand.MAIN_HAND);
        helper.assertTrue(biggoron.getOffers().stream().anyMatch(offer -> offer.getBaseCostA().is(Items.EMERALD)
                                && offer.getBaseCostA().getCount() == 20
                                && offer.getResult().is(ZSSRegistries.getItem("small_magic_jar")))
                        && biggoron.getOffers().stream().anyMatch(offer -> offer.getBaseCostA().is(Items.EMERALD)
                                && offer.getBaseCostA().getCount() == 40
                                && offer.getResult().is(ZSSRegistries.getItem("large_magic_jar"))),
                "Biggoron did not sell both Magic Jars at their configured prices");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZSSRegistries.BROKEN_SWORD.get()));
        player.getInventory().add(new ItemStack(Items.EMERALD, 5));
        helper.assertTrue(AcquisitionService.repairGiantSword(player, biggoron)
                        && count(player, ZSSRegistries.GIANT_SWORD.get()) == 1 && count(player, Items.EMERALD) == 0,
                "Qualified player could not repair a Broken Sword into the Giant Sword");

        zeldaswordskills_remastered.entity.npc.QuestNpc maskTrader = ZSSRegistries.MASK_TRADER.get().create(helper.getLevel());
        helper.assertTrue(maskTrader != null, "Mask Trader factory failed");
        data.setQuestProgress(ZSSContentIds.MASK_SHOP, QuestStates.COMPLETE, 1, helper.getLevel().getGameTime(), java.util.Map.of());
        data.setQuestProgress(ZSSContentIds.MASK_SALES, QuestStates.COMPLETE, 6, helper.getLevel().getGameTime(), java.util.Map.of());
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        QuestService.interactNpc(player, maskTrader, InteractionHand.MAIN_HAND);
        helper.assertTrue(maskTrader.getOffers().size() == 11
                        && maskTrader.getOffers().stream().anyMatch(offer -> offer.getResult().is(ZSSRegistries.getItem("deku_mask")))
                        && maskTrader.getOffers().stream().anyMatch(offer -> offer.getResult().is(ZSSRegistries.getItem("fierce_deity_mask"))),
                "Completed mask quest did not expose the full eleven-mask shop");

        Creeper creeper = EntityType.CREEPER.create(helper.getLevel());
        WitherSkeleton hostile = EntityType.WITHER_SKELETON.create(helper.getLevel());
        helper.assertTrue(creeper != null && hostile != null, "Drop test entity factory failed");
        hostile.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(50.0D);
        int bombs = 0;
        int largeJars = 0;
        int legalSkillOrbs = 0;
        int hearts = 0;
        RandomSource random = RandomSource.create(0x5A17C0DEL);
        for (int roll = 0; roll < 10_000; roll++) {
            List<ItemStack> creeperDrops = AcquisitionService.rollMobDrops(creeper, random);
            bombs += amount(creeperDrops, "standard_bomb");
            legalSkillOrbs += legalSkills(creeperDrops);
            List<ItemStack> hostileDrops = AcquisitionService.rollMobDrops(hostile, random);
            largeJars += amount(hostileDrops, "large_magic_jar");
            hearts += amount(hostileDrops, "small_heart");
        }
        helper.assertTrue(bombs == 0 && largeJars == 0 && legalSkillOrbs == 0,
                "Mob extra drops were not removed");
        helper.assertTrue(hearts > 350 && hearts < 650, "Heart-only mob drop rate changed: " + hearts);
        helper.succeed();
    }

    private static FairyCreature poolFairy(GameTestHelper helper) {
        var fairy = (FairyCreature) ZSSRegistries.FAIRY.get().create(helper.getLevel());
        helper.assertTrue(fairy != null, "Pool fairy factory failed");
        fairy.bindToHabitat(helper.absolutePos(new BlockPos(2, 1, 2)));
        return fairy;
    }

    private static int legalSkills(List<ItemStack> drops) {
        int result = 0;
        for (ItemStack stack : drops) {
            if (!stack.is(ZSSRegistries.getItem("skill_orb"))) continue;
            String value = stack.getOrCreateTag().getString(ProgressionItem.SKILL_TAG);
            helperSkill(value);
            result += stack.getCount();
        }
        return result;
    }

    private static void helperSkill(String value) {
        net.minecraft.resources.ResourceLocation id = net.minecraft.resources.ResourceLocation.tryParse(value);
        if (id == null || !ZSSContentIds.SKILLS.contains(id) || id.equals(ZSSContentIds.BONUS_HEART)) {
            throw new AssertionError("Mob drop produced an invalid random skill orb: " + value);
        }
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void fairyAndComponentToolUpgradesShareResults(GameTestHelper helper) {
        FakePlayer player = player(helper, "d151ce1d-e82f-4d12-a24d-0ec224986c22", "ToolUpgradeTest");
        var fairy = (FairyCreature) ZSSRegistries.FAIRY.get().create(helper.getLevel());
        var hook = zeldaswordskills_remastered.item.StageNineToolItem.upgradeHook(
                new ItemStack(ZSSRegistries.getItem("hookshot")), "hookshot_extender");
        hook.setHoverName(net.minecraft.network.chat.Component.literal("Named hook"));
        hook.enchant(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING, 2);
        var originalTag = hook.getTag().copy();
        player.setItemInHand(InteractionHand.OFF_HAND, hook);
        add(player, Items.EMERALD, 127);
        helper.assertTrue(!AcquisitionService.interact(player, fairy, InteractionHand.OFF_HAND)
                && count(player, Items.EMERALD) == 127, "Wild fairy upgraded outside a pool");
        fairy.bindToHabitat(helper.absolutePos(new BlockPos(2, 1, 2)));
        helper.assertTrue(AcquisitionService.interact(player, fairy, InteractionHand.OFF_HAND)
                && player.getOffhandItem() == hook && count(player, Items.EMERALD) == 127 && fairy.isAlive(),
                "Insufficient funds changed the hook or consumed emeralds");
        add(player, Items.EMERALD, 1);
        AcquisitionService.interact(player, fairy, InteractionHand.OFF_HAND);
        helper.assertTrue(fairy.isRemoved(), "Successful upgrade did not consume the fairy");
        helper.assertTrue(player.getOffhandItem().is(ZSSRegistries.getItem("stoneshot"))
                && originalTag.equals(player.getOffhandItem().getTag()) && count(player, Items.EMERALD) == 0,
                "Fairy stone upgrade lost extension/name/enchantments or charged the wrong amount");
        ItemStack component = new ItemStack(ZSSRegistries.getItem("multi_hook_upgrade"));
        player.setItemInHand(InteractionHand.MAIN_HAND, component);
        component.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(component.isEmpty() && player.getOffhandItem().is(ZSSRegistries.getItem("multishot"))
                && originalTag.equals(player.getOffhandItem().getTag()), "Component after fairy upgrade conflicted");
        helper.assertTrue(!AcquisitionService.interact(player, fairy, InteractionHand.OFF_HAND), "Final hook upgraded again");
        component = new ItemStack(ZSSRegistries.getItem("multi_hook_upgrade"));
        player.setItemInHand(InteractionHand.MAIN_HAND, component);
        player.getCooldowns().removeCooldown(component.getItem());
        helper.assertTrue(component.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getResult()
                == net.minecraft.world.InteractionResult.FAIL && component.getCount() == 1,
                "Redundant handheld component was consumed");

        player.getAbilities().instabuild = true;
        player.setItemInHand(InteractionHand.OFF_HAND, hook.copy());
        component = new ItemStack(ZSSRegistries.getItem("claw_upgrade"));
        player.setItemInHand(InteractionHand.MAIN_HAND, component);
        player.getCooldowns().removeCooldown(component.getItem());
        component.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(component.getCount() == 1 && player.getOffhandItem().is(ZSSRegistries.getItem("stoneshot")),
                "Creative handheld component was consumed or failed to upgrade");
        player.getAbilities().instabuild = false;
        player.getCooldowns().removeCooldown(component.getItem());

        player.setItemInHand(InteractionHand.OFF_HAND, hook.copy());
        component = new ItemStack(ZSSRegistries.getItem("claw_upgrade"));
        player.setItemInHand(InteractionHand.MAIN_HAND, component);
        component.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        add(player, Items.EMERALD, 320);
        fairy = poolFairy(helper);
        AcquisitionService.interact(player, fairy, InteractionHand.OFF_HAND);
        helper.assertTrue(player.getOffhandItem().is(ZSSRegistries.getItem("multishot"))
                && count(player, Items.EMERALD) == 0 && originalTag.equals(player.getOffhandItem().getTag()),
                "Fairy after component upgrade conflicted");
        ItemStack reloaded = ItemStack.of(player.getOffhandItem().save(new CompoundTag()));
        helper.assertTrue(reloaded.is(ZSSRegistries.getItem("multishot"))
                && originalTag.equals(reloaded.getTag()), "Upgraded hook did not survive saving");

        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ZSSRegistries.getItem("whip")));
        add(player, Items.EMERALD, 320);
        fairy = poolFairy(helper);
        AcquisitionService.interact(player, fairy, InteractionHand.OFF_HAND);
        helper.assertTrue(player.getOffhandItem().is(ZSSRegistries.getItem("magic_whip"))
                && count(player, Items.EMERALD) == 0
                && !AcquisitionService.interact(player, fairy, InteractionHand.OFF_HAND),
                "Magic whip cost or terminal state is incorrect");
        player.getAbilities().instabuild = true;
        player.setItemInHand(InteractionHand.MAIN_HAND, hook.copy());
        fairy = poolFairy(helper);
        AcquisitionService.interact(player, fairy, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().is(ZSSRegistries.getItem("stoneshot")),
                "Creative fairy upgrade incorrectly requires emeralds");
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void hookRecipesPreserveStateAndRejectRedundantComponents(GameTestHelper helper) {
        FakePlayer player = player(helper, "409661be-1129-4dc3-9040-6c6b83e330d5", "HookRecipeTest");
        for (String input : List.of("hookshot", "stoneshot", "multishot")) {
            for (String material : List.of("hookshot_extender", "claw_upgrade", "multi_hook_upgrade")) {
                var grid = new net.minecraft.world.inventory.TransientCraftingContainer(player.inventoryMenu, 2, 2);
                ItemStack source = new ItemStack(ZSSRegistries.getItem(input));
                source.setHoverName(net.minecraft.network.chat.Component.literal("Recipe hook"));
                grid.setItem(0, source);
                grid.setItem(1, new ItemStack(ZSSRegistries.getItem(material)));
                String recipeId = material.equals("claw_upgrade") ? "hookshot_claw_upgrade"
                        : material.equals("multi_hook_upgrade") ? "hookshot_multi_upgrade" : "hookshot_extender";
                var recipe = (zeldaswordskills_remastered.recipe.HookshotUpgradeRecipe) helper.getLevel().getRecipeManager()
                        .byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(ZeldaSwordSkills_Remastered.MOD_ID, recipeId)).orElseThrow();
                boolean accepted = material.equals("hookshot_extender") || material.equals("claw_upgrade") && input.equals("hookshot")
                        || material.equals("multi_hook_upgrade") && !input.equals("multishot");
                helper.assertTrue(recipe.matches(grid, helper.getLevel()) == accepted, "Wrong upgrade eligibility: " + input + material);
                if (!accepted) continue;
                var result = recipe.assemble(grid, helper.getLevel().registryAccess());
                String output = material.equals("claw_upgrade") ? "stoneshot" : material.equals("multi_hook_upgrade") ? "multishot" : input;
                helper.assertTrue(result.is(ZSSRegistries.getItem(output)) && result.getHoverName().equals(source.getHoverName())
                        && source.is(ZSSRegistries.getItem(input)), "Recipe preview mutated input or lost state");
                grid.setItem(0, result);
                helper.assertTrue(!recipe.matches(grid, helper.getLevel()), "Redundant component accepted");
                grid.setItem(0, source);
                grid.setItem(2, new ItemStack(Items.DIRT));
                helper.assertTrue(!recipe.matches(grid, helper.getLevel()), "Upgrade accepted unrelated ingredients");
            }
        }
        helper.succeed();
    }

    private static int amount(List<ItemStack> drops, String path) {
        return drops.stream().filter(stack -> stack.is(ZSSRegistries.getItem(path))).mapToInt(ItemStack::getCount).sum();
    }

    private static int count(ServerPlayer player, Item item) {
        int count = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(item)) count += stack.getCount();
        }
        return count;
    }

    private static FakePlayer player(GameTestHelper helper, String uuid, String name) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.fromString(uuid), name));
        BlockPos position = helper.absolutePos(new BlockPos(1, 1, 1));
        player.setPos(position.getX() + 0.5D, position.getY(), position.getZ() + 0.5D);
        return player;
    }

    private static void add(ServerPlayer player, Item item, int amount) {
        while (amount > 0) {
            int count = Math.min(amount, item.getMaxStackSize());
            player.getInventory().add(new ItemStack(item, count));
            amount -= count;
        }
    }
}
