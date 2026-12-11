package com.deadrailscore.module2_train;

import com.deadrailscore.registry.ModBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Universal Incinerator Block (Train Boiler):
 * - Consumes physical flammable items and monster corpses dropped/dragged into its hitbox.
 * - Right-clicking with fuel in hand feeds the boiler; right-clicking empty-handed toggles throttle.
 */
public class TrainBoilerBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public TrainBoilerBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof TrainBoilerBlockEntity boiler) {
            ItemStack held = player.getItemInHand(hand);
            double fuelVal = TrainBoilerBlockEntity.getFuelValue(held);

            if (fuelVal > 0.0 && !player.isShiftKeyDown()) {
                if (boiler.getFuelPercent() >= 100.0) {
                    player.displayClientMessage(
                            Component.translatable("message.deadrailscore.boiler_full")
                                    .withStyle(ChatFormatting.RED),
                            true);
                    return InteractionResult.CONSUME;
                }
                while (!held.isEmpty() && boiler.getFuelPercent() < 100.0) {
                    boiler.addFuelPercent(fuelVal);
                    if (!player.getAbilities().instabuild) {
                        held.shrink(1);
                    }
                }
                level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.8f, 1.05f);
                player.displayClientMessage(
                        Component.literal(String.format("Boiler Fuel: %.0f%%", boiler.getFuelPercent()))
                                .withStyle(ChatFormatting.GOLD),
                        true);
                return InteractionResult.CONSUME;
            }

            if (!boiler.isThrottleOn() && boiler.getFuelPercent() <= 0.0) {
                player.displayClientMessage(
                        Component.translatable("message.deadrailscore.boiler_no_fuel")
                                .withStyle(ChatFormatting.RED),
                        true);
                return InteractionResult.CONSUME;
            }

            boolean newThrottle = boiler.toggleThrottle();
            level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.8f,
                    newThrottle ? 1.15f : 0.85f);
            player.displayClientMessage(
                    Component.translatable(newThrottle
                                    ? "message.deadrailscore.boiler_throttle_on"
                                    : "message.deadrailscore.boiler_throttle_off")
                            .withStyle(newThrottle ? ChatFormatting.GREEN : ChatFormatting.YELLOW),
                    true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        if (level.getBlockEntity(pos) instanceof TrainBoilerBlockEntity boiler) {
            return boiler.getRedstoneOutput();
        }
        return 0;
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof TrainBoilerBlockEntity boiler) {
            return (int) Math.round((boiler.getFuelPercent() / 100.0) * 15.0);
        }
        return 0;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TrainBoilerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null :
                createTickerHelper(type, ModBlockEntities.TRAIN_BOILER.get(), TrainBoilerBlockEntity::serverTick);
    }
}