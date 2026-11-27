package pw.hachimi.client.module.hud;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityStatuses;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import pw.hachimi.client.Mc;
import pw.hachimi.client.event.DisconnectEvent;
import pw.hachimi.client.event.network.ChannelRead0Event;
import pw.hachimi.client.gui.DrawBufferScreen;
import pw.hachimi.client.manager.Managers;
import pw.hachimi.client.manager.RenderUtils;
import pw.hachimi.client.model.render.Easing;
import pw.hachimi.client.model.render.LeftMiddleMode;
import pw.hachimi.client.model.render.TopMiddleMode;
import pw.hachimi.client.setting.BooleanSetting;
import pw.hachimi.client.setting.NumberSetting;
import pw.hachimi.client.setting.Setting;
import pw.hachimi.eventbus.annotation.EventListener;

public class PopNotifications extends RenderModule {
   private static final long ANIMATION_TIME = 300L;
   private static final int FACE_SIZE = 9;
   private static final int ROW_BACKGROUND = 0xBE121212;
   private final List<PopNotification> notifications = new CopyOnWriteArrayList<>();
   Setting duration = this.registerSetting(new NumberSetting("Duration", "Notification duration in milliseconds", 3000, 500, 10000));
   Setting limit = this.registerSetting(new NumberSetting("Limit", "Maximum visible notifications", 4, 1, 10));
   Setting faces = this.registerSetting(new BooleanSetting("Faces", "Show player faces", true));
   Setting self = this.registerSetting(new BooleanSetting("Self", "Show your own totem pops", false));
   Setting rowBackground = this.registerSetting(new BooleanSetting("RowBackground", "Show a dark notification background", true));
   private float contentWidth;
   private float contentHeight;

   public PopNotifications() {
      super("PopNotifications", "Shows HUD notifications when players pop totems");
      this.adf(2.0F, 100.0F, LeftMiddleMode.LEFT, TopMiddleMode.TOP);
   }

   @EventListener(priority = Integer.MIN_VALUE)
   public void onPacketInbound(ChannelRead0Event channelRead0Event) {
      if (Mc.client.world != null && Mc.client.player != null) {
         Packet packet2 = channelRead0Event.getPacket();
         if (packet2 instanceof EntityStatusS2CPacket) {
            EntityStatusS2CPacket temp = (EntityStatusS2CPacket)packet2;
            if (temp.getStatus() == EntityStatuses.USE_TOTEM_OF_UNDYING) {
               Entity entity2 = temp.getEntity(Mc.client.world);
               if (entity2 instanceof PlayerEntity) {
                  PlayerEntity player2 = (PlayerEntity)entity2;
                  if (player2 != Mc.client.player || (Boolean)this.self.atx()) {
                     long l = System.currentTimeMillis();
                     int n = Math.max(1, Managers.entityEntityStatusS2CPacketManager.acp(player2));

                     for (PopNotification popNotification : this.notifications) {
                        if (popNotification.uuid.equals(player2.getUuid())) {
                           popNotification.pops = Math.max(n, popNotification.pops + 1);
                           popNotification.createdAt = l;
                           return;
                        }
                     }

                     this.notifications
                        .add(0, new PopNotification(player2.getUuid(), player2.getName().getString(), n, this.getSkinTexture(player2.getUuid()), l));
                     this.trimNotifications();
                  }
               }
            }
         }
      }
   }

   @EventListener
   public void onDisconnect(DisconnectEvent disconnectEvent) {
      this.notifications.clear();
   }

   @Override
   public void adb() {
      long l = System.currentTimeMillis();
      long l2 = this.getDuration();
      List<PopNotification> list = null;

      for (PopNotification popNotification : this.notifications) {
         if (l >= popNotification.createdAt + l2 + ANIMATION_TIME) {
            if (list == null) {
               list = new ArrayList<>();
            }

            list.add(popNotification);
         }
      }

      if (list != null) {
         this.notifications.removeAll(list);
      }

      this.trimNotifications();
      int n = 0;

      for (PopNotification popNotification2 : this.notifications) {
         n = Math.max(n, this.getNotificationWidth(popNotification2));
      }

      boolean flag = Mc.client.currentScreen instanceof DrawBufferScreen && this.notifications.isEmpty();
      if (flag) {
         n = this.getNotificationWidth(this.preview(l));
      }

      if (n == 0) {
         this.contentWidth = 0.0F;
         this.contentHeight = 0.0F;
      } else {
         this.contentWidth = n;
         this.contentHeight = (float)((flag ? 1 : this.notifications.size()) * this.getLineHeight());
      }
   }

   @Override
   public void adc(DrawContext context) {
      if (this.contentWidth > 0.0F) {
         long l = System.currentTimeMillis();
         float f = this.add();
         float f2 = this.ade();
         int n = this.getLineHeight();
         boolean flag = Mc.client.currentScreen instanceof DrawBufferScreen && this.notifications.isEmpty();
         if (flag) {
            this.renderNotification(context, this.preview(l), f, f2, (int)this.contentWidth, 1.0F);
         } else {
            int n2 = 0;

            for (PopNotification popNotification : this.notifications) {
               this.renderNotification(context, popNotification, f, f2 + n2 * n, (int)this.contentWidth, this.getFactor(popNotification, l));
               n2++;
            }
         }
      }
   }

   private void renderNotification(DrawContext context, PopNotification popNotification, float f, float f2, int n, float g) {
      float h = this.getSlideOffset(n, g);
      context.getMatrices().push();
      context.getMatrices().translate(h, 0.0F, 0.0F);
      int i = this.getLineHeight();
      if ((Boolean)this.rowBackground.atx()) {
         context.fill((int)f, (int)f2, (int)f + n, (int)f2 + i, ROW_BACKGROUND);
      }

      int j = (int)f + 2;
      boolean bl = (Boolean)this.faces.atx();
      if (bl) {
         int k = (int)f2 + (i - FACE_SIZE) / 2;
         if (popNotification.skin != null) {
            context.drawTexture(popNotification.skin, j, k, FACE_SIZE, FACE_SIZE, 8.0F, 8.0F, 8, 8, 64, 64);
            context.drawTexture(popNotification.skin, j, k, FACE_SIZE, FACE_SIZE, 40.0F, 8.0F, 8, 8, 64, 64);
         }

         j += FACE_SIZE + 2;
      }

      int k = (int)f2 + (i - RenderUtils.acG()) / 2;
      String string = " has popped " + popNotification.pops + " totem" + (popNotification.pops == 1 ? "." : "s.");
      this.adr(context, popNotification.name, j, k, 0xFFAAAAAA);
      j += RenderUtils.acF(popNotification.name);
      this.adr(context, string, j, k, 0xFFE0E0E0);
      context.getMatrices().pop();
   }

   private int getNotificationWidth(PopNotification popNotification) {
      String string = popNotification.name + " has popped " + popNotification.pops + " totem" + (popNotification.pops == 1 ? "." : "s.");
      return 4 + ((Boolean)this.faces.atx() ? FACE_SIZE + 2 : 0) + RenderUtils.acF(string);
   }

   private int getLineHeight() {
      return Math.max(RenderUtils.acG(), (Boolean)this.faces.atx() ? FACE_SIZE : 0) + 4;
   }

   private long getDuration() {
      return ((Number)this.duration.atx()).longValue();
   }

   private int getLimit() {
      return ((Number)this.limit.atx()).intValue();
   }

   private void trimNotifications() {
      while (this.notifications.size() > this.getLimit()) {
         this.notifications.remove(this.notifications.size() - 1);
      }
   }

   private float getFactor(PopNotification popNotification, long l) {
      long l2 = l - popNotification.createdAt;
      if (l2 < ANIMATION_TIME) {
         double d = MathHelper.clamp((double)l2 / ANIMATION_TIME, 0.0, 1.0);
         return (float)Easing.CUBIC_OUT.Yy(d);
      } else {
         long l3 = popNotification.createdAt + this.getDuration();
         if (l >= l3) {
            double d = MathHelper.clamp((double)(l - l3) / ANIMATION_TIME, 0.0, 1.0);
            return (float)Easing.CUBIC_OUT.Yy(1.0 - d);
         } else {
            return 1.0F;
         }
      }
   }

   private float getSlideOffset(int n, float f) {
      float g = MathHelper.clamp(f, 0.0F, 1.0F);
      float h = this.ads() != LeftMiddleMode.RIGHT && this.ads() != LeftMiddleMode.RIGHT_OFFSET ? -1.0F : 1.0F;
      return h * (n + 4.0F) * (1.0F - g);
   }

   private PopNotification preview(long l) {
      return new PopNotification(new UUID(0L, 0L), "Player", 1, null, l);
   }

   private Identifier getSkinTexture(UUID uuid) {
      if (Mc.client.getNetworkHandler() == null) {
         return null;
      } else {
         PlayerListEntry playerListEntry = Mc.client.getNetworkHandler().getPlayerListEntry(uuid);
         return playerListEntry != null ? playerListEntry.getSkinTextures().texture() : null;
      }
   }

   @Override
   public boolean adk() {
      return super.adk() && this.contentWidth > 0.0F;
   }

   @Override
   public float adl() {
      return this.contentWidth + super.adl();
   }

   @Override
   public float adm() {
      return this.contentHeight + super.adm();
   }

   private static class PopNotification {
      private final UUID uuid;
      private final String name;
      private final Identifier skin;
      private int pops;
      private long createdAt;

      private PopNotification(UUID uuid, String string, int n, Identifier identifier, long l) {
         this.uuid = uuid;
         this.name = string;
         this.pops = n;
         this.skin = identifier;
         this.createdAt = l;
      }
   }
}
