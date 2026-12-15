package villagermod.mixin;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Screen.class)
public interface ScreenAccessor {
    // Ép Mixin xóa bỏ từ khóa 'final' và tạo hàm cài đặt (setter) cho biến 'title'
    @Mutable
    @Accessor("title")
    void setVjpTitle(Text title);
}