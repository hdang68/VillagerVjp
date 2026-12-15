package villagermod.block; // Đổi package theo project của ông

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

public class FlaskBlockEntity extends BlockEntity {
    // Biến lưu trữ nguyên vẹn cái bình thuốc
    private ItemStack storedFlask = ItemStack.EMPTY;

    public FlaskBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.FLASK_BLOCK_ENTITY, pos, state);
    }

    public ItemStack getStoredFlask() {
        return storedFlask;
    }

    public void setStoredFlask(ItemStack stack) {
        this.storedFlask = stack.copy();
        this.storedFlask.setCount(1);
        this.markDirty();
        // Báo cho game biết là khối này vừa thay đổi dữ liệu, cần cập nhật hình ảnh
        if (this.world != null) {
            this.world.updateListeners(this.pos, this.getCachedState(), this.getCachedState(), 3);
        }
    }

    // ==========================================
    // 1. LƯU VÀ ĐỌC DỮ LIỆU KHI THOÁT GAME (SERVER)
    // ==========================================
    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        super.writeNbt(nbt, registryLookup);
        if (!this.storedFlask.isEmpty()) {
            nbt.put("StoredFlask", this.storedFlask.encode(registryLookup));
        }
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        super.readNbt(nbt, registryLookup);
        if (nbt.contains("StoredFlask")) {
            this.storedFlask = ItemStack.fromNbt(registryLookup, nbt.get("StoredFlask")).orElse(ItemStack.EMPTY);
        }
    }

    // ==========================================
    // 2. ĐỒNG BỘ DỮ LIỆU XUỐNG CLIENT ĐỂ VẼ MÀU (QUAN TRỌNG NHẤT)
    // ==========================================
    @Nullable
    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registryLookup) {
        return createNbt(registryLookup);
    }
}