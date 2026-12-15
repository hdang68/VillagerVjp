package villagermod.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.MerchantScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.MerchantScreenHandler;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(MerchantScreen.class)
public abstract class MerchantScreenMixin extends HandledScreen<MerchantScreenHandler> {

    @Unique
    private final List<String> vjpExtractedIcons = new ArrayList<>();

    public MerchantScreenMixin(MerchantScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    /**
     * BƯỚC 1: Bóc icon ra giấu đi, trả lại tên sạch cho giao diện
     */
    @Inject(method = "init", at = @At("HEAD"))
    private void onInit(CallbackInfo ci) {
        String fullTitle = this.title.getString();
        StringBuilder cleanName = new StringBuilder();
        this.vjpExtractedIcons.clear();

        for (char c : fullTitle.toCharArray()) {
            // Lọc các ký tự Unicode icon của bạn
            if (c >= '\uE001' && c <= '\uE00B') {
                this.vjpExtractedIcons.add(String.valueOf(c));
            } else {
                cleanName.append(c);
            }
        }

        // Gọi hàm setter từ Accessor để ép thay đổi giá trị của title
        ((ScreenAccessor) this).setVjpTitle(Text.literal(cleanName.toString().trim()));
    }

    /**
     * BƯỚC 2: Vẽ đè (Overlay) icon sát góc phải
     */
    @Inject(method = "drawForeground", at = @At("TAIL"))
    private void onDrawOverlayIcons(DrawContext context, int mouseX, int mouseY, CallbackInfo ci) {
        if (this.vjpExtractedIcons.isEmpty()) return;

        int iconX = this.backgroundWidth - 24;
        int iconY = 6;

        for (String icon : this.vjpExtractedIcons) {
            context.drawText(this.textRenderer, Text.literal(icon), iconX, iconY, 0xFFFFFF, false);
            iconY += 21; // Rớt xuống dòng để xếp thành cột
        }
    }
}