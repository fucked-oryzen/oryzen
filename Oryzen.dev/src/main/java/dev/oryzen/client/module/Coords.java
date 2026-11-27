package pw.hachimi.client.module;

import net.minecraft.world.World;
import pw.hachimi.client.setting.BooleanSetting;
import pw.hachimi.client.setting.Setting;
import pw.hachimi.client.utils.render.FloatAnimator;

public class Coords extends DrawRenderModule {
   public final Setting dynamic = this.registerSetting(new BooleanSetting("Dynamic", "Smoothly rolls coordinates as you move", true));
   public final Setting postEffect = this.registerSetting(new BooleanSetting("NetherCoords", "Displays nether coordinates", true));

   private final FloatAnimator.Double xAnim = new FloatAnimator.Double();
   private final FloatAnimator.Double yAnim = new FloatAnimator.Double();
   private final FloatAnimator.Double zAnim = new FloatAnimator.Double();
   private boolean initialized = false;

   public Coords() {
      super("Coords", "");
   }

   @Override
   public void adb() {
      if (client.player == null || client.world == null) {
         super.adb();
         return;
      }

      double realX = client.player.getX();
      double realY = client.player.getY();
      double realZ = client.player.getZ();

      if (!this.initialized || Math.abs(realX - this.xAnim.getValue()) > 500.0 || Math.abs(realZ - this.zAnim.getValue()) > 500.0) {
         this.xAnim.reset(realX);
         this.yAnim.reset(realY);
         this.zAnim.reset(realZ);
         this.initialized = true;
      }

      if ((Boolean)this.dynamic.atx()) {
         this.xAnim.setTarget(realX);
         this.yAnim.setTarget(realY);
         this.zAnim.setTarget(realZ);
         this.xAnim.update(8.0, 0.15);
         this.yAnim.update(8.0, 0.15);
         this.zAnim.update(8.0, 0.15);
      } else {
         this.xAnim.reset(realX);
         this.yAnim.reset(realY);
         this.zAnim.reset(realZ);
      }

      double d = (Boolean)this.dynamic.atx() ? this.xAnim.getValue() : realX;
      double d2 = (Boolean)this.dynamic.atx() ? this.yAnim.getValue() : realY;
      double d3 = (Boolean)this.dynamic.atx() ? this.zAnim.getValue() : realZ;

      if (client.world.getRegistryKey() == World.NETHER) {
         String str = (Boolean)this.postEffect.atx() ? "§7[§f%s, %s§7]" : "";
         String temp2 = "XYZ §f%s, %s, %s " + str;
         double d4 = d * 8.0;
         double d5 = d3 * 8.0;
         this.text = String.format(temp2, bo.format(d), bo.format(d2), bo.format(d3), bo.format(d4), bo.format(d5));
      } else {
         String str2 = (Boolean)this.postEffect.atx() ? "§7[§f%s, %s§7]" : "";
         String temp2 = "XYZ §f%s, %s, %s " + str2;
         double d6 = d / 8.0;
         double d7 = d3 / 8.0;
         this.text = String.format(temp2, bo.format(d), bo.format(d2), bo.format(d3), bo.format(d6), bo.format(d7));
      }

      super.adb();
   }
}
