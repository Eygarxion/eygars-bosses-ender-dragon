package com.eygarxion.eygarsbosses.enderdragon.block;

import com.eygarxion.eygarsbosses.enderdragon.DragonConfig;
import com.eygarxion.eygarsbosses.enderdragon.entity.CrystalGuardian;
import com.eygarxion.eygarsbosses.enderdragon.registry.ModRegistry;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.joml.Vector3f;

public class EnderFireBlock extends Block {
    public static final MapCodec<EnderFireBlock> CODEC = simpleCodec(EnderFireBlock::new);
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 1, 16);
    public static final Vector3f PURPLE = new Vector3f(0.72f, 0.28f, 1.0f);

    public static final BooleanProperty LONG = BooleanProperty.create("long");

    public EnderFireBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(LONG, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(LONG);
    }

    public static boolean tryPlaceLong(Level level, BlockPos pos) {
        return place(level, pos, true);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    public static boolean tryPlace(Level level, BlockPos pos) {
        return place(level, pos, false);
    }

    private static boolean place(Level level, BlockPos pos, boolean longFire) {
        BlockState here = level.getBlockState(pos);
        if (!(here.isAir() || here.is(ModRegistry.ENDER_FIRE.get()))) return false;
        BlockPos below = pos.below();
        if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) return false;
        if (level.getBlockState(below).is(Blocks.BEDROCK)) return false;
        if (!longFire && here.is(ModRegistry.ENDER_FIRE.get()) && here.getValue(LONG)) return false;
        return level.setBlock(
                pos, ModRegistry.ENDER_FIRE.get().defaultBlockState().setValue(LONG, longFire), 3);
    }

    @Override
    protected VoxelShape getShape(
            BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected void onPlace(
            BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!level.isClientSide) {
            int min = DragonConfig.i(DragonConfig.FIRE_LIFETIME_MIN, 300);
            int max = Math.max(min, DragonConfig.i(DragonConfig.FIRE_LIFETIME_MAX, 400));
            if (state.getValue(LONG)) {
                min = DragonConfig.i(DragonConfig.ULT_FIRE_LIFETIME, 600);
                max = min + min / 4;
            }
            // Fire of the ultimate over normal fire: the pending tick would win and end it early.
            if (old.is(this)) ((ServerLevel) level).getBlockTicks().clearArea(new BoundingBox(pos));
            level.scheduleTick(pos, this, min + level.random.nextInt(max - min + 1));
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.removeBlock(pos, false);
    }

    // Only the fire of the ultimate dies out early here and there, normal fire burns its full time.
    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(LONG);
    }

    @Override
    protected void randomTick(
            BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) == 0) level.removeBlock(pos, false);
    }

    /** One empty bottle takes one flame and becomes dragon's breath. */
    @Override
    protected ItemInteractionResult useItemOn(
            ItemStack stack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hit) {
        if (!stack.is(Items.GLASS_BOTTLE))
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (!level.isClientSide) {
            level.removeBlock(pos, false);
            level.playSound(
                    null,
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    SoundEvents.BOTTLE_FILL_DRAGONBREATH,
                    SoundSource.NEUTRAL,
                    1.0f,
                    1.0f);
            level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
            player.awardStat(Stats.ITEM_USED.get(Items.GLASS_BOTTLE));
            player.setItemInHand(
                    hand,
                    ItemUtils.createFilledResult(
                            stack, player, new ItemStack(Items.DRAGON_BREATH)));
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    protected BlockState updateShape(
            BlockState state,
            Direction dir,
            BlockState neighbor,
            LevelAccessor level,
            BlockPos pos,
            BlockPos npos) {
        return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide) return;
        if (entity instanceof ItemEntity item) {
            // Same as vanilla fire. ItemEntity.hurt already skips fire-resistant items and
            // keeps the nether star's own rules.
            if (!item.fireImmune()) {
                item.setRemainingFireTicks(item.getRemainingFireTicks() + 1);
                if (item.getRemainingFireTicks() == 0) item.igniteForSeconds(8.0f);
            }
            item.hurt(level.damageSources().inFire(), 1.0f);
            return;
        }
        if (!(entity instanceof LivingEntity le)
                || entity instanceof EnderDragon
                || entity instanceof CrystalGuardian) return;
        if (entity.tickCount % 10 == 0) {
            le.hurt(
                    level.damageSources().dragonBreath(),
                    (float) DragonConfig.d(DragonConfig.FIRE_DAMAGE, 3.0));
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (r.nextInt(24) == 0) {
            level.playLocalSound(
                    pos.getX() + 0.5,
                    pos.getY() + 0.5,
                    pos.getZ() + 0.5,
                    SoundEvents.FIRE_AMBIENT,
                    SoundSource.BLOCKS,
                    0.6f + r.nextFloat() * 0.4f,
                    0.55f + r.nextFloat() * 0.3f,
                    false);
        }
        if (r.nextInt(2) == 0) {
            double x = pos.getX() + 0.2 + r.nextDouble() * 0.6,
                    y = pos.getY() + 0.2 + r.nextDouble() * 0.5,
                    z = pos.getZ() + 0.2 + r.nextDouble() * 0.6;
            level.addParticle(
                    ModRegistry.ENDER_FLAME.get(), x, y, z, 0, 0.02 + r.nextDouble() * 0.03, 0);
        }
        if (r.nextInt(4) == 0) {
            level.addParticle(
                    ParticleTypes.SMOKE,
                    pos.getX() + r.nextDouble(),
                    pos.getY() + 0.8,
                    pos.getZ() + r.nextDouble(),
                    0,
                    0.03,
                    0);
        }
        if (r.nextInt(8) == 0) {
            level.addParticle(
                    new DustParticleOptions(PURPLE, 1.2f),
                    pos.getX() + r.nextDouble(),
                    pos.getY() + 0.3 + r.nextDouble() * 0.7,
                    pos.getZ() + r.nextDouble(),
                    0,
                    0.05,
                    0);
        }
        if (r.nextInt(6) == 0) {
            level.addParticle(
                    ParticleTypes.PORTAL,
                    pos.getX() + r.nextDouble(),
                    pos.getY() + 0.2,
                    pos.getZ() + r.nextDouble(),
                    0,
                    0.2,
                    0);
        }
    }
}
