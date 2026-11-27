package pw.hachimi.client.mixin;

import java.awt.Color;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipData;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pw.hachimi.client.module.misc.Tooltips;

@Mixin(DrawContext.class)
public class DrawContextMixin {
   @Inject(method = "drawItemInSlot(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/item/ItemStack;IILjava/lang/String;)V", at = @At("TAIL"))
   public void onDrawItem(TextRenderer textRenderer, ItemStack stack, int n, int n2, String str, CallbackInfo callbackInfo) {
      if (Tooltips.aez() != null) {
         Tooltips.aez().aeD(DrawContext.class.cast(this), stack, n, n2);
      }
   }

   @Inject(method = "drawTooltip(Lnet/minecraft/client/font/TextRenderer;Ljava/util/List;Ljava/util/Optional;II)V", at = @At("HEAD"), cancellable = true)
   public void onDrawTooltip(TextRenderer textRenderer, List<Text> text, Optional<TooltipData> data, int x, int y, CallbackInfo callbackInfo) {
      if (Tooltips.aez() != null && Tooltips.aez().onDrawTooltip(DrawContext.class.cast(this), textRenderer, text, data, x, y)) {
         callbackInfo.cancel();
      }
   }

   @Inject(method = "method_51743(IIII)V", at = @At("HEAD"), cancellable = true)
   private void onRenderTooltipBackground(int x, int y, int width, int height, CallbackInfo callbackInfo) {
      Color tooltipColor = Tooltips.aez() != null ? Tooltips.aez().getTooltipColor() : null;
      if (tooltipColor != null) {
         DrawContext ctx = DrawContext.class.cast(this);
         int i = x - 3;
         int j = y - 3;
         int k = width + 3 + 3;
         int l = height + 3 + 3;
         int z = 400;
         int bg = -267386864;
         int borderStart = tooltipColor.getRGB();
         int borderEnd = new Color(
            Math.max((int)(tooltipColor.getRed() * 0.7F), 0),
            Math.max((int)(tooltipColor.getGreen() * 0.7F), 0),
            Math.max((int)(tooltipColor.getBlue() * 0.7F), 0),
            tooltipColor.getAlpha()
         ).getRGB();
         ctx.fill(i, j - 1, i + k, j, z, bg);
         ctx.fill(i, j + l, i + k, j + l + 1, z, bg);
         ctx.fill(i, j, i + k, j + l, z, bg);
         ctx.fill(i - 1, j, i, j + l, z, bg);
         ctx.fill(i + k, j, i + k + 1, j + l, z, bg);
         ctx.fillGradient(i, j + 1, i + 1, j + 1 + l - 2, z, borderStart, borderEnd);
         ctx.fillGradient(i + k - 1, j + 1, i + k, j + 1 + l - 2, z, borderStart, borderEnd);
         ctx.fill(i, j, i + k, j + 1, z, borderStart);
         ctx.fill(i, j + l - 1, i + k, j + l, z, borderEnd);
         callbackInfo.cancel();
      }
   }
}
