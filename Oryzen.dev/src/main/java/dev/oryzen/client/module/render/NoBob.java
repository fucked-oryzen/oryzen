package pw.hachimi.client.module.render;

import pw.hachimi.client.event.TickPreEvent;
import pw.hachimi.client.event.network.SendMovementPacketsTailEvent;
import pw.hachimi.client.module.ClientModule;
import pw.hachimi.client.module.ModuleCategory;
import pw.hachimi.client.setting.NumberSetting;
import pw.hachimi.client.setting.Setting;
import pw.hachimi.eventbus.annotation.EventListener;

public class NoBob extends ClientModule {
   private static NoBob INSTANCE;
   public Setting multiplier = this.registerSetting(new NumberSetting("Multiplier", "Modifies the bobbing animation", 0.0F, 0.0F, 1.0F));

   public NoBob() {
      super("NoBob", "Modifies the bobbing animation.", ModuleCategory.RENDER);
      INSTANCE = this;
   }

   public static NoBob getInstance() {
      return INSTANCE;
   }

   @EventListener
   public void onSendMovementPacketsTail(SendMovementPacketsTailEvent event) {
      if (client.player == null || client.world == null) {
         return;
      }

      float mult = ((Number)this.multiplier.atx()).floatValue();
      if (mult <= 0.0F) {
         client.player.horizontalSpeed = 0.0F;
      }
   }

   @EventListener
   public void onTickPre(TickPreEvent event) {
      if (client.player == null || client.world == null) {
         return;
      }

      float mult = ((Number)this.multiplier.atx()).floatValue();
      if (mult <= 0.0F) {
         client.player.horizontalSpeed = 0.0F;
      }
   }
}
