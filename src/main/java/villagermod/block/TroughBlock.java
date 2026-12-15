package villagermod.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

public class TroughBlock extends Block implements BlockEntityProvider {
    // Trạng thái từ 0 (Trống) đến 3 (Đầy)
    public static final IntProperty LEVEL = IntProperty.of("level", 0, 3);
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
    public TroughBlock(Settings settings) {
        super(settings);
        // 2. Cập nhật trạng thái mặc định: Level 0 và xoay về hướng Bắc
        this.setDefaultState(this.stateManager.getDefaultState().with(LEVEL, 0).with(FACING, Direction.NORTH));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        // 3. Khai báo thuộc tính FACING cho game biết
        builder.add(LEVEL, FACING);
    }
    // BẮT SÓNG LÚC ĐẶT KHỐI: Xoay 90 độ theo chiều kim đồng hồ
    @Nullable
    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        // ctx.getHorizontalPlayerFacing().getOpposite() -> Lấy hướng đối diện người chơi
        // .rotateYClockwise() -> Xoay nó đi 90 độ theo chiều kim đồng hồ
        return this.getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite().rotateYClockwise());
    }

    @Nullable
    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new TroughBlockEntity(pos, state);
    }

    // Tương tác trực tiếp bằng tay (Cho đồ vào / Lấy đồ ra)
    @Override
    protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (world.isClient) return ItemActionResult.SUCCESS;

        BlockEntity be = world.getBlockEntity(pos);
        if (be instanceof TroughBlockEntity trough) {
            ItemStack heldItem = player.getStackInHand(hand);

            // Bỏ đồ ăn vào máng
            if (!heldItem.isEmpty()) {
                if (trough.addFood(heldItem)) {
                    return ItemActionResult.SUCCESS;
                }
            }
            // Cầm tay không lấy đồ ra
            else if (player.isSneaking()) {
                ItemStack taken = trough.takeAllFood();
                if (!taken.isEmpty()) {
                    player.setStackInHand(hand, taken);
                    return ItemActionResult.SUCCESS;
                }
            }
        }
        return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (world.isClient) return null; // Chỉ tính giờ trên Server

        return (world1, pos1, state1, blockEntity) -> {
            if (blockEntity instanceof TroughBlockEntity trough) {
                trough.serverTick(world1, pos1, state1);
            }
        };
    }
}