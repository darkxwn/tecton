package io.github.darkxwn.tecton.item;

import io.github.darkxwn.tecton.item.component.GreeneryPouchData;
import io.github.darkxwn.tecton.item.component.GreeneryPouchData.Mode;
import io.github.darkxwn.tecton.item.component.GreeneryPouchData.Radius;
import io.github.darkxwn.tecton.platform.Services;
import io.github.darkxwn.tecton.registry.ModDataComponents;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * Rechargeable terraforming greenery pouch holding up to 64 charges (enchantable with Unbreaking,
 * never destroyed at 0 charges). Cycles between Create (grass/nylium), Sow (grass/flowers, nether
 * flora, mushrooms on stone), and Clear modes via Shift + Right-Click, and toggles 1x1 / 3x3
 * area via Shift + Mouse Wheel.
 */
public class GreeneryPouchItem extends Item {
    public static final int MAX_CHARGES = GreeneryPouchData.MAX_CHARGES;
    private static final int ENCHANTMENT_VALUE = 15;

    private static final List<Block> SMALL_FLOWERS = List.of(
            Blocks.DANDELION,
            Blocks.POPPY,
            Blocks.AZURE_BLUET,
            Blocks.OXEYE_DAISY,
            Blocks.CORNFLOWER,
            Blocks.ALLIUM,
            Blocks.BLUE_ORCHID,
            Blocks.WILDFLOWERS
    );

    public GreeneryPouchItem(Properties properties) {
        super(properties.stacksTo(1).enchantable(ENCHANTMENT_VALUE));
    }

    public static GreeneryPouchData getData(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.GREENERY_POUCH_DATA.get(), GreeneryPouchData.DEFAULT);
    }

    public static int getRemainingCharges(ItemStack stack) {
        return getData(stack).charges();
    }

    public static void addCharges(ItemStack stack, int amount) {
        if (amount <= 0 || !(stack.getItem() instanceof GreeneryPouchItem)) {
            return;
        }
        GreeneryPouchData data = getData(stack);
        stack.set(ModDataComponents.GREENERY_POUCH_DATA.get(), data.withCharges(data.charges() + amount));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        return cycleMode(level, player, player.getItemInHand(hand));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }

        Level level = context.getLevel();
        ItemStack stack = context.getItemInHand();
        if (player.isShiftKeyDown()) {
            return cycleMode(level, player, stack);
        }

        BlockPos pos = context.getClickedPos();
        if (!player.mayBuild() || !level.mayInteract(player, pos)) {
            return InteractionResult.FAIL;
        }

        if (!player.hasInfiniteMaterials() && getRemainingCharges(stack) <= 0) {
            if (!level.isClientSide()) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.COMPARATOR_CLICK, SoundSource.PLAYERS, 0.45F, 0.55F);
                player.sendOverlayMessage(
                        Component.translatable("message.tecton.greenery_pouch.empty").withStyle(ChatFormatting.RED)
                );
            }
            return InteractionResult.FAIL;
        }

        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.PASS;
        }

        GreeneryPouchData data = getData(stack);
        BlockPos centerGround = resolveGroundCenter(serverLevel, pos, data.mode());
        List<BlockPos> patch = collectPatch(centerGround, data.radius());

        return switch (data.mode()) {
            case CREATE -> handleCreate(serverLevel, serverPlayer, stack, patch);
            case SOW -> handleSow(serverLevel, serverPlayer, stack, patch, data.radius());
            case CLEAR -> handleClear(serverLevel, serverPlayer, stack, patch);
        };
    }

    public static void toggleRadius(Player player) {
        ItemStack stack = findHeldPouch(player);
        if (stack.isEmpty()) {
            return;
        }

        GreeneryPouchData updated = getData(stack).toggleRadius();
        stack.set(ModDataComponents.GREENERY_POUCH_DATA.get(), updated);

        player.level().playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                SoundEvents.COMPARATOR_CLICK,
                SoundSource.PLAYERS,
                0.5F,
                updated.radius() == Radius.AREA_3X3 ? 1.25F : 0.9F
        );
        player.sendOverlayMessage(
                Component.translatable(
                        "message.tecton.greenery_pouch.radius_changed",
                        Component.translatable(updated.radius().translationKey()).withStyle(ChatFormatting.GREEN)
                ).withStyle(ChatFormatting.WHITE)
        );
    }

    public static ItemStack findHeldPouch(Player player) {
        ItemStack main = player.getMainHandItem();
        if (main.getItem() instanceof GreeneryPouchItem) {
            return main;
        }
        ItemStack offhand = player.getOffhandItem();
        if (offhand.getItem() instanceof GreeneryPouchItem) {
            return offhand;
        }
        return ItemStack.EMPTY;
    }

    public static boolean shouldSuppressPlantDrops(Player player, BlockState brokenState) {
        if (player == null || player.isSpectator()) {
            return false;
        }
        return player.getMainHandItem().getItem() instanceof GreeneryPouchItem && isRechargePlant(brokenState);
    }

    public static void handlePlantBroken(Level level, Player player, BlockState brokenState) {
        if (level.isClientSide() || !shouldSuppressPlantDrops(player, brokenState)) {
            return;
        }
        ItemStack mainHand = player.getMainHandItem();
        if (getRemainingCharges(mainHand) >= MAX_CHARGES) {
            return;
        }

        addCharges(mainHand, 1);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.2F, 1.55F);
        player.sendOverlayMessage(
                Component.translatable(
                        "message.tecton.greenery_pouch.charges",
                        getRemainingCharges(mainHand),
                        MAX_CHARGES
                ).withStyle(ChatFormatting.GREEN)
        );
    }

    private static InteractionResult cycleMode(Level level, Player player, ItemStack stack) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        GreeneryPouchData updated = getData(stack).cycleMode();
        stack.set(ModDataComponents.GREENERY_POUCH_DATA.get(), updated);

        float pitch = switch (updated.mode()) {
            case CREATE -> 1.15F;
            case SOW -> 1.0F;
            case CLEAR -> 0.8F;
        };
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.COMPARATOR_CLICK, SoundSource.PLAYERS, 0.5F, pitch);

        player.sendOverlayMessage(
                Component.translatable(
                        "message.tecton.greenery_pouch.mode_changed",
                        Component.translatable(updated.mode().translationKey()).withStyle(ChatFormatting.GREEN)
                ).withStyle(ChatFormatting.WHITE)
        );
        return InteractionResult.SUCCESS;
    }

    private static BlockPos resolveGroundCenter(ServerLevel level, BlockPos clicked, Mode mode) {
        if ((mode == Mode.SOW || mode == Mode.CLEAR) && isClearablePlant(level.getBlockState(clicked))) {
            return clicked.below();
        }
        return clicked;
    }

    private static List<BlockPos> collectPatch(BlockPos center, Radius radius) {
        int r = radius.blockRadius();
        if (r == 0) {
            return List.of(center);
        }
        List<BlockPos> positions = new ArrayList<>((2 * r + 1) * (2 * r + 1));
        positions.add(center);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx != 0 || dz != 0) {
                    positions.add(center.offset(dx, 0, dz));
                }
            }
        }
        return positions;
    }

    private static InteractionResult handleCreate(
            ServerLevel level,
            ServerPlayer player,
            ItemStack stack,
            List<BlockPos> patch
    ) {
        int transformed = 0;
        for (BlockPos pos : patch) {
            if (!player.mayBuild() || !level.mayInteract(player, pos)) {
                continue;
            }
            BlockState current = level.getBlockState(pos);
            BlockState replacement = resolveCreateTarget(level, pos, current);
            if (replacement == null) {
                continue;
            }
            if (!Services.PLATFORM.canBreakBlock(level, player, pos, current, null)) {
                continue;
            }
            if (!consumeCharge(level, player, stack)) {
                break;
            }

            level.setBlock(pos, replacement, Block.UPDATE_ALL);
            spawnGreeneryParticles(level, pos);
            transformed++;
        }

        if (transformed == 0) {
            return InteractionResult.PASS;
        }
        level.playSound(null, patch.getFirst(), SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 0.7F, 1.0F);
        return InteractionResult.SUCCESS;
    }

    private static BlockState resolveCreateTarget(ServerLevel level, BlockPos pos, BlockState state) {
        BlockState above = level.getBlockState(pos.above());
        if (above.isSolidRender()) {
            return null;
        }
        if (isConvertibleDirt(state)) {
            return Blocks.GRASS_BLOCK.defaultBlockState();
        }
        if (state.is(Blocks.NETHERRACK)) {
            return pickNyliumVariant(level, pos);
        }
        return null;
    }

    private static BlockState pickNyliumVariant(ServerLevel level, BlockPos pos) {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockState neighbor = level.getBlockState(pos.relative(dir));
            if (neighbor.is(Blocks.WARPED_NYLIUM)) {
                return Blocks.WARPED_NYLIUM.defaultBlockState();
            }
            if (neighbor.is(Blocks.CRIMSON_NYLIUM)) {
                return Blocks.CRIMSON_NYLIUM.defaultBlockState();
            }
        }
        if (level.getBiome(pos).is(Biomes.WARPED_FOREST)) {
            return Blocks.WARPED_NYLIUM.defaultBlockState();
        }
        return Blocks.CRIMSON_NYLIUM.defaultBlockState();
    }

    private static InteractionResult handleSow(
            ServerLevel level,
            ServerPlayer player,
            ItemStack stack,
            List<BlockPos> patch,
            Radius radius
    ) {
        RandomSource random = level.getRandom();
        boolean sawBareNetherrack = false;
        boolean sawBrightStone = false;
        int placed = 0;

        for (int i = 0; i < patch.size(); i++) {
            BlockPos groundPos = patch.get(i);
            BlockPos plantPos = groundPos.above();
            if (!player.mayBuild()
                    || !level.mayInteract(player, groundPos)
                    || !level.mayInteract(player, plantPos)) {
                continue;
            }
            if (!level.getBlockState(plantPos).isAir()) {
                continue;
            }

            if (radius == Radius.AREA_3X3 && i > 0 && placed > 0 && random.nextFloat() > 0.65F) {
                continue;
            }

            BlockState ground = level.getBlockState(groundPos);
            BlockState flora = pickFloraForGround(level, groundPos, plantPos, ground, random);
            if (flora == null) {
                if (ground.is(Blocks.NETHERRACK)) {
                    sawBareNetherrack = true;
                } else if (isMushroomStone(ground) && level.getRawBrightness(plantPos, 0) >= 13) {
                    sawBrightStone = true;
                }
                continue;
            }

            if (!consumeCharge(level, player, stack)) {
                break;
            }

            level.setBlock(plantPos, flora, Block.UPDATE_ALL);
            spawnGreeneryParticles(level, plantPos);
            placed++;
        }

        if (placed == 0) {
            if (sawBareNetherrack) {
                player.sendOverlayMessage(
                        Component.translatable("message.tecton.greenery_pouch.needs_nylium")
                                .withStyle(ChatFormatting.YELLOW)
                );
                return InteractionResult.FAIL;
            }
            if (sawBrightStone) {
                player.sendOverlayMessage(
                        Component.translatable("message.tecton.greenery_pouch.too_bright_mushroom")
                                .withStyle(ChatFormatting.YELLOW)
                );
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        }

        level.playSound(null, patch.getFirst().above(), SoundEvents.BONE_MEAL_USE, SoundSource.PLAYERS, 0.7F, 1.05F);
        return InteractionResult.SUCCESS;
    }

    private static BlockState pickFloraForGround(
            ServerLevel level,
            BlockPos groundPos,
            BlockPos plantPos,
            BlockState ground,
            RandomSource random
    ) {
        if (isOverworldSowable(ground)) {
            BlockState candidate = rollOverworldFlora(random);
            if (candidate.canSurvive(level, plantPos)) {
                return candidate;
            }
            BlockState fallback = Blocks.SHORT_GRASS.defaultBlockState();
            return fallback.canSurvive(level, plantPos) ? fallback : null;
        }

        if (ground.is(BlockTags.NYLIUM) || ground.is(Blocks.SOUL_SOIL)) {
            BlockState candidate = rollNetherFlora(ground, random);
            return candidate.canSurvive(level, plantPos) ? candidate : null;
        }

        if (isMushroomStone(ground)) {
            BlockState mushroom = (random.nextBoolean() ? Blocks.BROWN_MUSHROOM : Blocks.RED_MUSHROOM)
                    .defaultBlockState();
            return mushroom.canSurvive(level, plantPos) ? mushroom : null;
        }

        return null;
    }

    private static BlockState rollOverworldFlora(RandomSource random) {
        float roll = random.nextFloat();
        if (roll < 0.60F) {
            return Blocks.SHORT_GRASS.defaultBlockState();
        }
        if (roll < 0.75F) {
            return Blocks.FERN.defaultBlockState();
        }
        return SMALL_FLOWERS.get(random.nextInt(SMALL_FLOWERS.size())).defaultBlockState();
    }

    private static BlockState rollNetherFlora(BlockState ground, RandomSource random) {
        if (ground.is(Blocks.WARPED_NYLIUM)) {
            float roll = random.nextFloat();
            if (roll < 0.45F) {
                return Blocks.WARPED_ROOTS.defaultBlockState();
            }
            if (roll < 0.80F) {
                return Blocks.NETHER_SPROUTS.defaultBlockState();
            }
            return Blocks.WARPED_FUNGUS.defaultBlockState();
        }
        if (ground.is(Blocks.CRIMSON_NYLIUM)) {
            return (random.nextFloat() < 0.70F ? Blocks.CRIMSON_ROOTS : Blocks.CRIMSON_FUNGUS).defaultBlockState();
        }
        return (random.nextBoolean() ? Blocks.NETHER_SPROUTS : Blocks.CRIMSON_ROOTS).defaultBlockState();
    }

    private static InteractionResult handleClear(
            ServerLevel level,
            ServerPlayer player,
            ItemStack stack,
            List<BlockPos> patch
    ) {
        int clearedPlants = clearFoliagePass(level, player, stack, patch);
        if (clearedPlants > 0) {
            level.playSound(null, patch.getFirst(), SoundEvents.GRASS_BREAK, SoundSource.BLOCKS, 0.7F, 1.0F);
            return InteractionResult.SUCCESS;
        }

        int strippedGround = stripGrassAndNyliumPass(level, player, stack, patch);
        if (strippedGround > 0) {
            level.playSound(null, patch.getFirst(), SoundEvents.GRASS_BREAK, SoundSource.BLOCKS, 0.7F, 0.9F);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    private static int clearFoliagePass(
            ServerLevel level,
            ServerPlayer player,
            ItemStack stack,
            List<BlockPos> patch
    ) {
        int cleared = 0;
        for (BlockPos groundPos : patch) {
            BlockPos plantPos = groundPos.above();
            if (!player.mayBuild() || !level.mayInteract(player, plantPos)) {
                continue;
            }
            BlockState plantState = level.getBlockState(plantPos);
            if (!isClearablePlant(plantState)) {
                continue;
            }

            BlockPos breakPos = plantPos;
            if (plantState.hasProperty(DoublePlantBlock.HALF)
                    && plantState.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER) {
                breakPos = plantPos.below();
            }

            if (!Services.PLATFORM.canBreakBlock(level, player, breakPos, level.getBlockState(breakPos), null)) {
                continue;
            }
            if (!consumeCharge(level, player, stack)) {
                break;
            }

            level.destroyBlock(breakPos, !player.hasInfiniteMaterials(), player);
            cleared++;
        }
        return cleared;
    }

    private static int stripGrassAndNyliumPass(
            ServerLevel level,
            ServerPlayer player,
            ItemStack stack,
            List<BlockPos> patch
    ) {
        int stripped = 0;
        for (BlockPos pos : patch) {
            if (!player.mayBuild() || !level.mayInteract(player, pos)) {
                continue;
            }
            BlockState current = level.getBlockState(pos);
            BlockState target = null;
            if (current.is(Blocks.GRASS_BLOCK)) {
                target = Blocks.DIRT.defaultBlockState();
            } else if (current.is(Blocks.CRIMSON_NYLIUM) || current.is(Blocks.WARPED_NYLIUM)) {
                target = Blocks.NETHERRACK.defaultBlockState();
            }
            if (target == null) {
                continue;
            }
            if (!Services.PLATFORM.canBreakBlock(level, player, pos, current, null)) {
                continue;
            }
            if (!consumeCharge(level, player, stack)) {
                break;
            }

            level.setBlock(pos, target, Block.UPDATE_ALL);
            clearedParticles(level, pos);
            stripped++;
        }
        return stripped;
    }

    private static boolean consumeCharge(ServerLevel level, ServerPlayer player, ItemStack stack) {
        if (player.hasInfiniteMaterials()) {
            return true;
        }
        GreeneryPouchData data = getData(stack);
        if (data.charges() <= 0) {
            return false;
        }
        int spent = EnchantmentHelper.processDurabilityChange(level, stack, 1);
        if (spent > 0) {
            stack.set(ModDataComponents.GREENERY_POUCH_DATA.get(), data.withCharges(data.charges() - spent));
        }
        return true;
    }

    private static boolean isConvertibleDirt(BlockState state) {
        return state.is(Blocks.DIRT)
                || state.is(Blocks.COARSE_DIRT)
                || state.is(Blocks.ROOTED_DIRT)
                || state.is(Blocks.PODZOL)
                || state.is(Blocks.DIRT_PATH)
                || state.is(Blocks.FARMLAND);
    }

    private static boolean isOverworldSowable(BlockState state) {
        return state.is(BlockTags.DIRT)
                || state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.PODZOL)
                || state.is(Blocks.MYCELIUM)
                || state.is(Blocks.MOSS_BLOCK)
                || state.is(Blocks.PALE_MOSS_BLOCK)
                || state.is(Blocks.MUD);
    }

    private static boolean isMushroomStone(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD)
                || state.is(Blocks.COBBLESTONE)
                || state.is(Blocks.MOSSY_COBBLESTONE)
                || state.is(Blocks.COBBLED_DEEPSLATE)
                || state.is(Blocks.BLACKSTONE);
    }

    private static boolean isClearablePlant(BlockState state) {
        return isRechargePlant(state);
    }

    public static boolean isRechargePlant(BlockState state) {
        return state.is(BlockTags.FLOWERS)
                || state.is(Blocks.SHORT_GRASS)
                || state.is(Blocks.TALL_GRASS)
                || state.is(Blocks.FERN)
                || state.is(Blocks.LARGE_FERN)
                || state.is(Blocks.WILDFLOWERS)
                || state.is(Blocks.LEAF_LITTER)
                || state.is(Blocks.MOSS_CARPET)
                || state.is(Blocks.PALE_MOSS_CARPET)
                || state.is(Blocks.CRIMSON_ROOTS)
                || state.is(Blocks.WARPED_ROOTS)
                || state.is(Blocks.NETHER_SPROUTS)
                || state.is(Blocks.CRIMSON_FUNGUS)
                || state.is(Blocks.WARPED_FUNGUS)
                || state.is(Blocks.RED_MUSHROOM)
                || state.is(Blocks.BROWN_MUSHROOM)
                || state.is(Blocks.PINK_PETALS)
                || state.is(Blocks.DEAD_BUSH);
    }

    private static void spawnGreeneryParticles(ServerLevel level, BlockPos pos) {
        level.sendParticles(
                ParticleTypes.HAPPY_VILLAGER,
                pos.getX() + 0.5,
                pos.getY() + 1.05,
                pos.getZ() + 0.5,
                5,
                0.35,
                0.15,
                0.35,
                0.02
        );
    }

    private static void clearedParticles(ServerLevel level, BlockPos pos) {
        level.sendParticles(
                ParticleTypes.COMPOSTER,
                pos.getX() + 0.5,
                pos.getY() + 1.05,
                pos.getZ() + 0.5,
                4,
                0.3,
                0.1,
                0.3,
                0.01
        );
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return getRemainingCharges(stack) < MAX_CHARGES;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Mth.clamp(Math.round(13.0F * getRemainingCharges(stack) / (float) MAX_CHARGES), 0, 13);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        float ratio = Math.max(0.0F, getRemainingCharges(stack) / (float) MAX_CHARGES);
        return Mth.hsvToRgb(ratio / 3.0F, 1.0F, 1.0F);
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            TooltipContext context,
            TooltipDisplay tooltipDisplay,
            Consumer<Component> tooltipAdder,
            TooltipFlag flag
    ) {
        GreeneryPouchData data = getData(stack);
        int charges = getRemainingCharges(stack);
        ChatFormatting chargeColor = charges <= 0
                ? ChatFormatting.RED
                : (charges <= 16 ? ChatFormatting.YELLOW : ChatFormatting.GREEN);

        tooltipAdder.accept(
                Component.translatable(
                        "tooltip.tecton.mode",
                        Component.translatable(data.mode().translationKey()).withStyle(ChatFormatting.GREEN)
                ).withStyle(ChatFormatting.GRAY)
        );
        tooltipAdder.accept(
                Component.translatable(
                        "tooltip.tecton.greenery_pouch.radius",
                        Component.translatable(data.radius().translationKey()).withStyle(ChatFormatting.AQUA)
                ).withStyle(ChatFormatting.GRAY)
        );
        tooltipAdder.accept(
                Component.translatable(
                        "tooltip.tecton.greenery_pouch.charges",
                        Component.literal(charges + " / " + MAX_CHARGES).withStyle(chargeColor)
                ).withStyle(ChatFormatting.GRAY)
        );
        tooltipAdder.accept(Component.translatable("item.tecton.greenery_pouch.desc").withStyle(ChatFormatting.GRAY));
    }
}
