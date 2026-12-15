package MOD;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.object.builder.v1.trade.TradeOfferHelper;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradedItem;
import net.minecraft.village.VillagerProfession;
import net.minecraft.world.World;
import villagermod.block.FlaskBlockEntity;
import villagermod.block.ModBlocks;
import villagermod.item.ModItems;
import villagermod.manager.TextDisplayManager;

public class VillagerModMain implements ModInitializer {

    @Override
    public void onInitialize() {
        System.out.println("Kích hoạt Villager VJP Mod - Trái tim đã đập!");

        // Khởi tạo các Registry
        KnightProfessionRegistry.register();
        ModBlocks.registerAll();
        ModItems.registerModItems();
        villagermod.manager.VillagerActionEventHandler.registerEvents();
        villagermod.manager.TextDisplayManager.registerTickEvent();
        villagermod.manager.DialogueManager.loadDialogues();
        villagermod.util.ModVillagerTrades.registerTrades();
        villagermod.manager.WaxedJobSiteHandler.registerEvents();

        // Đăng ký Trade Offer
        TradeOfferHelper.registerVillagerOffers(VillagerProfession.WEAPONSMITH, 5, factories -> {
            factories.add((entity, random) -> new TradeOffer(
                    new TradedItem(Items.EMERALD, 35),
                    new ItemStack(ModItems.LANCE, 1),
                    2, 30, 0.2f
            ));
        });

        // ========================================================
        // ĐĂNG KÝ SỰ KIỆN: SHIFT + CLICK ĐỂ ĐẶT BÌNH THUỐC XUỐNG ĐẤT
        // ========================================================
        UseBlockCallback.EVENT.register((PlayerEntity player, World world, Hand hand, BlockHitResult hitResult) -> {
            if (!player.isSneaking()) {
                return ActionResult.PASS;
            }

            ItemStack stack = player.getStackInHand(hand);
            boolean isVanillaPotion = stack.isOf(Items.POTION) || stack.isOf(Items.SPLASH_POTION) || stack.isOf(Items.LINGERING_POTION);
            boolean isLargeFlask = stack.getItem().toString().contains("large_flask");

            if (!isVanillaPotion && !isLargeFlask) {
                return ActionResult.PASS;
            }

            ItemUsageContext usageContext = new ItemUsageContext(player, hand, hitResult);
            ItemPlacementContext placementContext = new ItemPlacementContext(usageContext);
            if (!placementContext.canPlace()) {
                return ActionResult.PASS;
            }

            BlockPos pos = placementContext.getBlockPos();

            if (!world.isClient) {
                net.minecraft.block.Block blockToPlace = isLargeFlask ? ModBlocks.LARGE_FLASK_BLOCK : ModBlocks.SMALL_FLASK_BLOCK;
                world.setBlockState(pos, blockToPlace.getDefaultState());

                net.minecraft.block.entity.BlockEntity be = world.getBlockEntity(pos);
                if (be instanceof FlaskBlockEntity flaskEntity) {
                    flaskEntity.setStoredFlask(stack);
                }

                world.playSound(null, pos, SoundEvents.BLOCK_GLASS_PLACE, SoundCategory.BLOCKS, 1.0F, 1.0F);

                if (!player.isCreative()) {
                    stack.decrement(1);
                }
            }
            return ActionResult.SUCCESS;
        });
    }
}