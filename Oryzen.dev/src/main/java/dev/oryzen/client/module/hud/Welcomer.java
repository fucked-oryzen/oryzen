package pw.hachimi.client.module.hud;

import net.minecraft.client.gui.DrawContext;
import pw.hachimi.client.Mc;
import pw.hachimi.client.manager.RenderUtils;
import pw.hachimi.client.model.render.LeftMiddleMode;
import pw.hachimi.client.model.render.TopMiddleMode;
import pw.hachimi.client.module.ColorHelper3;
import pw.hachimi.client.setting.BooleanSetting;
import pw.hachimi.client.setting.EnumSetting;
import pw.hachimi.client.setting.Setting;
import pw.hachimi.client.setting.StringSetting;

public class Welcomer extends RenderModule {
   public enum WelcomerMode {
      WELCOME,
      WELCOMETO,
      HI,
      HELLO,
      CUSTOM
   }

   Setting mode = this.registerSetting(new EnumSetting("Mode", "Welcome message mode", WelcomerMode.WELCOME, WelcomerMode.values()));
   Setting customText = this.registerSetting(new StringSetting("CustomText", "Custom text", "Welcome to Oryzen"));
   Setting showName = this.registerSetting(new BooleanSetting("ShowName", "Show player name", true));
   Setting smiley = this.registerSetting(new BooleanSetting("Smiley", "Show smiley", true));
   private String prefix = "";
   private String name = "";
   private String smile = "";
   private float contentWidth;
   private float contentHeight;
   private final pw.hachimi.client.utils.render.FloatAnimator widthAnim = new pw.hachimi.client.utils.render.FloatAnimator();

   public Welcomer() {
      super("Welcomer", "Displays a welcome message");
      this.adf(0.0F, 40.0F, LeftMiddleMode.MIDDLE, TopMiddleMode.TOP);
   }

   @Override
   public void adb() {
      if (Mc.client.player != null && Mc.client.world != null) {
         String string = Mc.client.getSession().getUsername();
         switch ((WelcomerMode)this.mode.atx()) {
            case WELCOME:
               this.prefix = "Welcome ";
               break;
            case WELCOMETO:
               this.prefix = "Welcome to Oryzen ";
               break;
            case HI:
               this.prefix = "hi ";
               break;
            case HELLO:
               this.prefix = "Hello ";
               break;
            case CUSTOM:
               this.prefix = this.customText.atx() + " ";
         }

         this.name = (Boolean)this.showName.atx() ? string : "";
         this.smile = (Boolean)this.smiley.atx() ? " <3" : "";
         float targetW = RenderUtils.acF(this.prefix + this.name + this.smile);
         if (this.widthAnim.getValue() <= 0.0F && targetW > 0.0F) {
            this.widthAnim.reset(targetW);
         } else {
            this.widthAnim.setTarget(targetW);
            this.widthAnim.update(8.0F, 0.15F);
         }
         this.contentWidth = this.widthAnim.getValue() > 0.0F ? this.widthAnim.getValue() : targetW;
         this.contentHeight = RenderUtils.acG();
      } else {
         this.contentWidth = 0.0F;
         this.contentHeight = 0.0F;
      }
   }

   @Override
   public void adc(DrawContext context) {
      if (this.contentWidth > 0.0F) {
         float f = this.add();
         float f2 = this.ade();
         int n = ColorHelper3.auO().auX();
         this.adr(context, this.prefix, f, f2, n);
         float g = f + RenderUtils.acF(this.prefix);
         if (!this.name.isEmpty()) {
            this.adr(context, this.name, g, f2, -1);
         }

         if (!this.smile.isEmpty()) {
            this.adr(context, this.smile, g + RenderUtils.acF(this.name), f2, n);
         }
      }
   }

   @Override
   public float adl() {
      return this.contentWidth + super.adl();
   }

   @Override
   public float adm() {
      return this.contentHeight + super.adm();
   }
}
