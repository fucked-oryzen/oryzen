package pw.hachimi.client.module;

import java.awt.Color;
import net.minecraft.client.gui.DrawContext;
import pw.hachimi.client.Mc;
import pw.hachimi.client.manager.RenderUtils;
import pw.hachimi.client.model.render.LeftMiddleMode;
import pw.hachimi.client.module.hud.RenderModule;
import pw.hachimi.client.setting.BooleanSetting;
import pw.hachimi.client.setting.Setting;
import pw.hachimi.client.utils.render.FloatAnimator;

public abstract class DrawRenderModule extends RenderModule {
   public final FloatAnimator xAnim = new FloatAnimator();
   public final FloatAnimator widthAnim = new FloatAnimator();
   Setting setting;
   public String text;
   float k;

   public DrawRenderModule(String str, String str2) {
      super(str, "");
      this.setting = this.registerSetting(new BooleanSetting("Animation", "Smooth slide and resize animation", true));
   }

   @Override
   public void adb() {
      float textW = (this.text != null ? RenderUtils.acF(this.text) : 0.0F) + super.adl();
      if ((Boolean)this.setting.atx()) {
         if (this.widthAnim.getValue() <= 0.0F && textW > 0.0F) {
            this.widthAnim.reset(textW);
         } else {
            this.widthAnim.setTarget(textW);
            this.widthAnim.update(6.0F, 0.12F);
         }
      } else {
         this.widthAnim.reset(textW);
      }

      float targetX = this.add();
      if ((Boolean)this.setting.atx()) {
         if (this.xAnim.getValue() == 0.0F && targetX != 0.0F) {
            this.xAnim.reset(targetX);
            this.k = targetX;
         } else {
            this.xAnim.setTarget(targetX);
            this.xAnim.update(10.0F, 0.15F);
            this.k = this.xAnim.getValue();
         }
      } else {
         this.xAnim.reset(targetX);
         this.k = targetX;
      }
   }

   public float computeRenderX() {
      if (this.text == null || !(Boolean)this.setting.atx()) {
         return this.k;
      }
      float textW = RenderUtils.acF(this.text) * this.getHudScale();
      float animW = this.widthAnim.getValue() * this.getHudScale();

      LeftMiddleMode xMode = (LeftMiddleMode)this.leftMiddleMode.atx();
      boolean isRight = xMode == LeftMiddleMode.RIGHT || xMode == LeftMiddleMode.RIGHT_OFFSET
         || (this.k > Mc.client.getWindow().getScaledWidth() / 2.0F && xMode != LeftMiddleMode.MIDDLE);

      if (isRight) {
         // Right anchored: smoothly slide text from the right edge
         return this.k + (animW - textW);
      } else if (xMode == LeftMiddleMode.MIDDLE) {
         // Middle anchored: smoothly expand symmetrically
         return this.k + (animW - textW) / 2.0F;
      } else {
         // Left anchored: Phobos formula (leftEdge - textW + animW)
         return this.k - textW + animW;
      }
   }

   @Override
   public void adc(DrawContext context) {
      if (this.text != null) {
         this.adq(context, this.text, this.computeRenderX(), this.ade());
      }
   }

   @Override
   public void adn(DrawContext context) {
      RenderUtils.acH(context.getMatrices(), this.k, this.ade(), this.getScaledWidth(), this.getScaledHeight(), (Float)this.numberSetting3.atx(), (Color)this.colorSetting1.atx());
   }

   @Override
   public float getRenderX() {
      return this.k;
   }

   @Override
   public float adl() {
      if (this.text == null) {
         return 1.0F;
      }

      if ((Boolean)this.setting.atx() && this.widthAnim.getValue() > 0.0F) {
         return this.widthAnim.getValue();
      }

      return RenderUtils.acF(this.text) + super.adl();
   }

   @Override
   public float adm() {
      return RenderUtils.acG() + super.adm();
   }
}
