package pw.hachimi.client.module;

import net.minecraft.util.math.MathHelper;
import pw.hachimi.client.setting.BooleanSetting;
import pw.hachimi.client.setting.Setting;

public class Direction extends DrawRenderModule {
   public Direction() {
      super("Direction", "Displays player facing direction");
   }

   Setting postEffect = this.registerSetting(new BooleanSetting("Rotation", "Displays player yaw degrees", false));

   public static String getFacingName(float yaw) {
      int deg = Math.round(MathHelper.wrapDegrees(yaw) / 45.0F) * 45;
      return switch (deg) {
         case -180, 180 -> "North";
         case -135 -> "North-East";
         case -90 -> "East";
         case -45 -> "South-East";
         case 0 -> "South";
         case 45 -> "South-West";
         case 90 -> "West";
         case 135 -> "North-West";
         default -> "North";
      };
   }

   public static String getAxisDesc(float yaw) {
      int deg = Math.round(MathHelper.wrapDegrees(yaw) / 45.0F) * 45;
      return switch (deg) {
         case -180, 180 -> "-Z";
         case -135 -> "+X, -Z";
         case -90 -> "+X";
         case -45 -> "+X, +Z";
         case 0 -> "+Z";
         case 45 -> "-X, +Z";
         case 90 -> "-X";
         case 135 -> "-X, -Z";
         default -> "-Z";
      };
   }

   @Override
   public void adb() {
      if (client.player == null) {
         super.adb();
         return;
      }

      float yaw = client.player.getYaw();
      String facing = getFacingName(yaw);
      String axis = getAxisDesc(yaw);

      String rotStr = "";
      if ((Boolean)this.postEffect.atx()) {
         int deg = (int)MathHelper.wrapDegrees(yaw);
         rotStr = String.format(", %d", deg);
      }

      this.text = String.format("%s §7[§f%s%s§7]", facing, axis, rotStr);
      super.adb();
   }
}
