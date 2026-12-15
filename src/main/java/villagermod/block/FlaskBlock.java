package villagermod.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class FlaskBlock extends Block implements BlockEntityProvider {

    // Khung hitbox nhỏ ở giữa block (Tránh block to đùng bằng cục đá)
    private static final VoxelShape SHAPE = Block.createCuboidShape(5.0, 0.0, 5.0, 11.0, 7.0, 11.0);

    public FlaskBlock(Settings settings) {
        super(settings);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new FlaskBlockEntity(pos, state);
    }

    // Hành vi: Hủy Model mặc định của Block, bắt game dùng model BlockEntity (nếu cần thiết sau này)
    // Nhưng với bình thuốc, mình vẫn dùng RenderType.MODEL bình thường
    @Override
    public net.minecraft.block.BlockRenderType getRenderType(BlockState state) {
        return net.minecraft.block.BlockRenderType.MODEL;
    }

    // Hành vi: Khi đập block, nó văng ra chính cái ItemStack đang lưu bên trong
    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (state.getBlock() != newState.getBlock()) {
            BlockEntity blockEntity = world.getBlockEntity(pos);
            if (blockEntity instanceof FlaskBlockEntity flaskEntity) {
                // Nhả đồ ra
                ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), flaskEntity.getStoredFlask());
            }
            super.onStateReplaced(state, world, pos, newState, moved);
        }
    }
    @Override
    public void onSteppedOn(World world, BlockPos pos, BlockState state, Entity entity) {
        // Chỉ kích hoạt trên Server và người dẫm phải là sinh vật (người chơi, quái vật, động vật...)
        if (!world.isClient && entity instanceof LivingEntity) {
            BlockEntity blockEntity = world.getBlockEntity(pos);

            if (blockEntity instanceof FlaskBlockEntity flaskEntity) {
                ItemStack flaskStack = flaskEntity.getStoredFlask();

                // Nếu bình đang chứa thuốc
                if (!flaskStack.isEmpty()) {

                    // 1. Hút dữ liệu thuốc bên trong NBT của Minecraft 1.21+
                    PotionContentsComponent potionContents = flaskStack.getOrDefault(DataComponentTypes.POTION_CONTENTS, PotionContentsComponent.DEFAULT);

                    // 2. Tạo hiệu ứng hình ảnh (Particle) văng nước thuốc chuẩn Vanilla
                    world.syncWorldEvent(2002, pos, potionContents.getColor());

                    // 3. Quét các sinh vật xung quanh để truyền hiệu ứng (bán kính 3x2x3 block)
                    Box box = new Box(pos).expand(3.0, 1.0, 3.0);
                    List<LivingEntity> entities = world.getNonSpectatingEntities(LivingEntity.class, box);

                    for (LivingEntity target : entities) {
                        double distance = pos.getSquaredDistance(target.getPos());
                        if (distance < 9.0) {
                            // Càng đứng gần block bị vỡ, sức mạnh/thời gian hiệu ứng nhận được càng cao
                            double multiplier = 1.0 - Math.sqrt(distance) / 3.0;

                            for (StatusEffectInstance effect : potionContents.getEffects()) {
                                if (effect.getEffectType().value().isInstant()) {
                                    // Xử lý Thuốc tức thời (Hồi máu, Sát thương...)
                                    effect.getEffectType().value().applyInstantEffect(null, null, target, effect.getAmplifier(), multiplier);
                                } else {
                                    // Xử lý Thuốc kéo dài (Kháng lửa, Tốc độ...)
                                    int duration = (int) (multiplier * (double) effect.getDuration() + 0.5);
                                    if (duration > 20) {
                                        target.addStatusEffect(new StatusEffectInstance(
                                                effect.getEffectType(), duration, effect.getAmplifier(),
                                                effect.isAmbient(), effect.shouldShowParticles(), effect.shouldShowIcon()
                                        ));
                                    }
                                }
                            }
                        }
                    }

                    // 4. Phát âm thanh thủy tinh vỡ leng keng
                    world.playSound(null, pos, SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.BLOCKS, 1.0f, 1.0f);

                    // 5. [QUAN TRỌNG] Xóa item thuốc trong BlockEntity TRƯỚC KHI phá khối
                    // Việc này chặn hàm onStateReplaced ở bên dưới nhả ra một cái bình rớt xuống đất
                    flaskEntity.setStoredFlask(ItemStack.EMPTY);

                    // 6. Tiêu hủy block khỏi thế giới
                    world.breakBlock(pos, false);
                }
            }
        }
}}