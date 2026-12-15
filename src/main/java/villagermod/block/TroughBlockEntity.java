package villagermod.block;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import villagermod.block.ModBlocks;

public class TroughBlockEntity extends BlockEntity {
    private ItemStack storedFood = ItemStack.EMPTY;

    public TroughBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.TROUGH_BE, pos, state); // Thay TROUGH_BE bằng BlockEntityType của ông
    }

    public static boolean isAnimalFood(ItemStack stack) {
        // Kiểm tra bằng Tags của Vanilla
        if (stack.isIn(net.minecraft.registry.tag.ItemTags.COW_FOOD) ||
                stack.isIn(net.minecraft.registry.tag.ItemTags.PIG_FOOD) ||
                stack.isIn(net.minecraft.registry.tag.ItemTags.CHICKEN_FOOD) ||
                stack.isIn(net.minecraft.registry.tag.ItemTags.SHEEP_FOOD) ||
                stack.isIn(net.minecraft.registry.tag.ItemTags.HORSE_FOOD) ||
                stack.isIn(net.minecraft.registry.tag.ItemTags.RABBIT_FOOD)) {

            return true; // Hợp lệ -> Cho phép nhận
        }

        return false; // Không lọt vào danh sách trên -> Chặn!
    }

    // Thêm một hằng số sức chứa tối đa cho máng
    private static final int MAX_CAPACITY = 16;

    // =================================================================
    // 1. CẬP NHẬT HÀM ADD FOOD: Rút gọn sức chứa xuống 16
    // =================================================================
    public boolean addFood(ItemStack newStack) {

        // Chặn đồ không hợp lệ
        if (!isAnimalFood(newStack)) {
            return false;
        }

        // Trường hợp máng đang trống
        if (storedFood.isEmpty()) {
            // Lấy lượng nhỏ hơn giữa "số lượng trên tay" và "sức chứa tối đa (16)"
            int amountToAdd = Math.min(MAX_CAPACITY, newStack.getCount());

            storedFood = newStack.copy();
            storedFood.setCount(amountToAdd); // Nhét vào máng
            newStack.decrement(amountToAdd);  // Trừ đồ trên tay người chơi

            updateBlockState();
            return true;
        }
        // Trường hợp máng đã có đồ (nhưng chưa đầy 16)
        else if (ItemStack.areItemsEqual(storedFood, newStack) && storedFood.getCount() < MAX_CAPACITY) {

            int space = MAX_CAPACITY - storedFood.getCount(); // Khoảng trống còn lại (Tối đa 16)
            int amountToAdd = Math.min(space, newStack.getCount());

            storedFood.increment(amountToAdd);
            newStack.decrement(amountToAdd);

            updateBlockState();
            return true;
        }

        return false; // Máng đã đầy 16 cái, không nhận thêm
    }

    // =================================================================
    // 2. CẬP NHẬT HÌNH ẢNH: Chia lại tỷ lệ mốc đồ họa (Level 1, 2, 3)
    // =================================================================
    private void updateBlockState() {
        this.markDirty();
        int count = storedFood.getCount();
        int newLevel = 0; // Trống

        // Chia đều 16 item cho 3 mốc hình ảnh
        if (count > 0 && count <= 5) {
            newLevel = 1; // Ít (1 - 5 item)
        } else if (count > 5 && count <= 11) {
            newLevel = 2; // Vừa (6 - 11 item)
        } else if (count > 11) {
            newLevel = 3; // Đầy (12 - 16 item)
        }

        if (this.getCachedState().get(TroughBlock.LEVEL) != newLevel) {
            this.world.setBlockState(this.pos, this.getCachedState().with(TroughBlock.LEVEL, newLevel));
        }
    }

    public ItemStack takeAllFood() {
        ItemStack returnStack = storedFood.copy();
        storedFood = ItemStack.EMPTY;
        updateBlockState();
        return returnStack;
    }

    // ĐỘC CHIÊU: Trả về true nếu món ăn trong máng đúng là món con vật đó thích (lúa, cà rốt, hạt giống...)
    public boolean hasValidFoodFor(AnimalEntity animal) {
        return !storedFood.isEmpty() && animal.isBreedingItem(storedFood);
    }

    public void consumeOne() {
        if (!storedFood.isEmpty()) {
            storedFood.decrement(1);
            updateBlockState();
        }
    }

    // -------------------------------------------------------------
    // QUẢN LÝ THỜI GIAN PHÁT TÍN HIỆU GỌI THÚ (3 LẦN / NGÀY)
    // -------------------------------------------------------------
    // 1 ngày Minecraft = 24.000 ticks. Phát tín hiệu 3 lần / ngày = 24.000 / 3 = 8.000 ticks (~6.67 phút / lần)
    public static final int BROADCAST_INTERVAL = 8000;
    private int broadcastTimer = 7900; // Mặc định 7900 để khi vừa bỏ đồ vào máng, chỉ chờ 5s (100 ticks) là gọi ngay lần đầu

    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        super.writeNbt(nbt, registryLookup);
        if (!this.storedFood.isEmpty()) {
            nbt.put("StoredFood", this.storedFood.encode(registryLookup));
        }
        nbt.putInt("BroadcastTimer", this.broadcastTimer);
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        super.readNbt(nbt, registryLookup);
        if (nbt.contains("StoredFood")) {
            this.storedFood = ItemStack.fromNbt(registryLookup, nbt.get("StoredFood")).orElse(ItemStack.EMPTY);
        }
        if (nbt.contains("BroadcastTimer")) {
            this.broadcastTimer = nbt.getInt("BroadcastTimer");
        }
    }

    public void serverTick(World world, BlockPos pos, BlockState state) {
        if (storedFood.isEmpty()) {
            broadcastTimer = 7900;
            return;
        }

        broadcastTimer++;
        if (broadcastTimer >= BROADCAST_INTERVAL) {
            broadcastTimer = 0;

            if (world instanceof ServerWorld serverWorld) {
                // Hạt nổ ở máng ăn
                serverWorld.spawnParticles(ParticleTypes.HAPPY_VILLAGER,
                        pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 10, 0.3, 0.3, 0.3, 0.0);

                // Quét 12 block xung quanh
                net.minecraft.util.math.Box box = new net.minecraft.util.math.Box(pos).expand(12.0);
                java.util.List<AnimalEntity> animals = world.getEntitiesByClass(
                        AnimalEntity.class, box,
                        animal -> animal.getBreedingAge() == 0 && !animal.isInLove() && this.hasValidFoodFor(animal)
                );

                // Gửi lệnh ăn cho TẤT CẢ các con vật tìm thấy
                for (AnimalEntity animal : animals) {
                    if (animal instanceof villagermod.access.TroughSeeker seeker) {
                        seeker.setTroughTarget(pos); // Gắn cờ mục tiêu

                        // Bắn hạt ở từng con thú
                        serverWorld.spawnParticles(ParticleTypes.HAPPY_VILLAGER,
                                animal.getX(), animal.getY() + 1.0, animal.getZ(), 5, 0.3, 0.3, 0.3, 0.0);
                    }
                }
            }
        }
    }
}
