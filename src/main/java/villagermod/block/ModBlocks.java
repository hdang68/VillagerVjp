package villagermod.block;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;
import villagermod.block.TroughBlock;
import villagermod.block.TroughBlockEntity;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;

public class ModBlocks {
    // 1. Khai báo Block Máng ăn (nonOpaque để không bị lỗi bóng râm vì nó không phải khối vuông đặc)
    public static final Block TROUGH_BLOCK = new TroughBlock(
            AbstractBlock.Settings.create().nonOpaque().sounds(BlockSoundGroup.WOOD).strength(2.0f)
    );

    // 2. Khai báo BlockEntity
    public static final BlockEntityType<TroughBlockEntity> TROUGH_BE = Registry.register(
            Registries.BLOCK_ENTITY_TYPE,
            Identifier.of("villagervjp", "trough_be"),
            FabricBlockEntityTypeBuilder.create(TroughBlockEntity::new, TROUGH_BLOCK).build()
    );

    // 1. Đăng ký Khối Bình Nhỏ
    public static final Block SMALL_FLASK_BLOCK = Registry.register(
            Registries.BLOCK, Identifier.of("villagervjp", "small_flask_block"),
            new FlaskBlock(AbstractBlock.Settings.create().nonOpaque().breakInstantly().luminance(state -> 6))
    );

    // 2. Đăng ký Khối Bình Lớn
    public static final Block LARGE_FLASK_BLOCK = Registry.register(
            Registries.BLOCK, Identifier.of("villagervjp", "large_flask_block"),
            new FlaskBlock(AbstractBlock.Settings.create().nonOpaque().breakInstantly().luminance(state -> 6))
    );

    // 3. Đăng ký BlockEntity cho CẢ HAI
    public static final BlockEntityType<FlaskBlockEntity> FLASK_BLOCK_ENTITY = Registry.register(
            Registries.BLOCK_ENTITY_TYPE, Identifier.of("villagervjp", "flask_be"),
            FabricBlockEntityTypeBuilder.create(FlaskBlockEntity::new, SMALL_FLASK_BLOCK, LARGE_FLASK_BLOCK).build()
    );
    // Hàm gọi để đăng ký tất cả
    public static void registerAll() {

        Registry.register(Registries.BLOCK, Identifier.of("villagervjp", "trough"), TROUGH_BLOCK);

        // Đăng ký Item (để cầm trên tay và hiện trong túi đồ)
        Registry.register(Registries.ITEM, Identifier.of("villagervjp", "trough"),
                new BlockItem(TROUGH_BLOCK, new Item.Settings()));


    }
}