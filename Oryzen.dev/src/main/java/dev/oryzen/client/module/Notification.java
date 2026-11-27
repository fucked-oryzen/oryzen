package pw.hachimi.client.module;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import pw.hachimi.client.event.DisconnectEvent;
import pw.hachimi.client.event.network.ChannelRead0Event;
import pw.hachimi.client.event.player.UpdateDeathEvent;
import pw.hachimi.client.event.world.AddEntityEvent;
import pw.hachimi.client.event.world.RemoveEntityEvent;
import pw.hachimi.client.gui.DrawBufferScreen;
import pw.hachimi.client.manager.Managers;
import pw.hachimi.client.manager.RenderUtils;
import pw.hachimi.client.model.chat.NotificationLeftRightMode;
import pw.hachimi.client.model.render.LeftMiddleMode;
import pw.hachimi.client.module.hud.RenderModule;
import pw.hachimi.client.player.PlayerWorldOtherClientPlayerEntity;
import pw.hachimi.client.setting.BooleanSetting;
import pw.hachimi.client.setting.EnumSetting;
import pw.hachimi.client.setting.NumberSetting;
import pw.hachimi.client.setting.Setting;
import pw.hachimi.client.utils.render.ColorUtils;
import pw.hachimi.client.utils.render.FloatAnimator;
import pw.hachimi.eventbus.annotation.EventListener;

public class Notification extends RenderModule {
   public static Notification INSTANCE;
   Setting booleanSetting1_1 = this.registerSetting(new BooleanSetting("OnChat", "Client messages", true));
   Setting leftRightMode = this.registerSetting(new EnumSetting("X-Location", "", NotificationLeftRightMode.Auto, NotificationLeftRightMode.values()));
   Setting duration = this.registerSetting(new NumberSetting("Duration", "Notification duration in milliseconds", 1000, 2500, 10000));
   Setting totemPop = this.registerSetting(new BooleanSetting("TotemPop", "Notifies when a player pops a totem", true));
   Setting visualRange = this.registerSetting(new BooleanSetting("VisualRange", "Notifies when player enters visual range", true));
   Setting visualRangeLeave = this.registerSetting(new BooleanSetting("VisualLeave", "Notifies when player leaves visual range", false));
   Setting friends = this.registerSetting(new BooleanSetting("Friends", "Notifies for friends", true));
   Setting self = this.registerSetting(new BooleanSetting("Self", "Notifies when you pop", true));

   private final List<NotificationEntry> entries = new CopyOnWriteArrayList<>();
   private long lastFrameTime = System.currentTimeMillis();
   private float g = 0.0F;
   private float h = 0.0F;

   public static class NotificationEntry {
      public final String text;
      public final int id;
      public final long createdAt;
      public boolean removing = false;
      public final FloatAnimator widthAnim = new FloatAnimator(0.0F);
      public final FloatAnimator alphaAnim = new FloatAnimator(0.0F);
      public final FloatAnimator heightAnim = new FloatAnimator(0.0F);
      public final FloatAnimator yAnim = new FloatAnimator(0.0F);
      public boolean initialized = false;
      public float targetWidth = 0.0F;

      public NotificationEntry(String text, int id, long createdAt) {
         this.text = text;
         this.id = id;
         this.createdAt = createdAt;
         this.targetWidth = RenderUtils.acF(text);
      }
   }

   public Notification() {
      super("Notification", "HUD Notifications");
      INSTANCE = this;
      this.awb();
      this.numberSetting1.aty(0.0F);
      this.numberSetting2.aty(10.0F);
      this.leftMiddleMode.aty(LeftMiddleMode.MIDDLE);
   }

   @Override
   public void awe() {
      this.entries.clear();
   }

   @EventListener
   public void onChannelRead0(ChannelRead0Event channelRead0Event) {
      if (client.player != null && client.world != null) {
         Packet packet2 = channelRead0Event.getPacket();
         if (packet2 instanceof EntityStatusS2CPacket && ((EntityStatusS2CPacket)packet2).getStatus() == 35 && (Boolean)this.totemPop.atx()) {
            Entity entity2 = ((EntityStatusS2CPacket)packet2).getEntity(client.world);
            if (!(entity2 instanceof LivingEntity)) {
               return;
            }

            int n = Managers.entityEntityStatusS2CPacketManager.acp(entity2);
            String str = entity2.getName().getString();
            boolean isFriend = Managers.friendManager.awq(str);
            if (isFriend && !(Boolean)this.friends.atx()) {
               return;
            }
            if (entity2 == client.player && !(Boolean)this.self.atx()) {
               return;
            }

            String name = entity2 == client.player ? "§aYou" : (isFriend ? "§b" : "§f") + str;
            String verb = entity2 == client.player ? "have" : "has";
            String text = name + " §7" + verb + " popped §f" + n + " §7totem" + (n == 1 ? "." : "s.");
            this.ZS(text, entity2.getId());
         }
      }
   }

   @EventListener
   public void onUpdateDeath(UpdateDeathEvent updateDeathEvent) {
      if ((Boolean)this.totemPop.atx() && client.world != null) {
         LivingEntity living = updateDeathEvent.getLiving();
         if (living != null) {
            int n = Managers.entityEntityStatusS2CPacketManager.acp(living);
            if (n != 0) {
               String str = living.getName().getString();
               boolean isFriend = Managers.friendManager.awq(str);
               if (isFriend && !(Boolean)this.friends.atx()) {
                  return;
               }
               if (living == client.player && !(Boolean)this.self.atx()) {
                  return;
               }

               String name = living == client.player ? "§aYou" : (isFriend ? "§b" : "§f") + str;
               String text = name + " §7died after popping §f" + n + " §7totem" + (n == 1 ? "." : "s.");
               this.ZS(text, living.getId());
            }
         }
      }
   }

   @EventListener
   public void onAddEntity(AddEntityEvent addEntityEvent) {
      if ((Boolean)this.visualRange.atx() && client.world != null && client.player != null) {
         Entity entity2 = addEntityEvent.getEntity();
         if (entity2 instanceof PlayerEntity && !(entity2 instanceof PlayerWorldOtherClientPlayerEntity) && entity2 != client.player) {
            String str = entity2.getName().getString();
            boolean isFriend = Managers.friendManager.awq(str);
            if (isFriend && !(Boolean)this.friends.atx()) {
               return;
            }

            String name = (isFriend ? "§b" : "§f") + str;
            String text = name + " §7entered visual range.";
            this.ZS(text, entity2.getId() + 700000);
         }
      }
   }

   @EventListener
   public void onRemoveEntity(RemoveEntityEvent removeEntityEvent) {
      if ((Boolean)this.visualRangeLeave.atx() && client.world != null && client.player != null) {
         Entity entity2 = removeEntityEvent.getEntity();
         if (entity2 instanceof PlayerEntity && !(entity2 instanceof PlayerWorldOtherClientPlayerEntity) && entity2 != client.player) {
            String str = entity2.getName().getString();
            boolean isFriend = Managers.friendManager.awq(str);
            if (isFriend && !(Boolean)this.friends.atx()) {
               return;
            }

            String name = (isFriend ? "§b" : "§f") + str;
            String text = name + " §7left visual range.";
            this.ZS(text, entity2.getId() + 700000);
         }
      }
   }

   @EventListener
   public void onDisconnect(DisconnectEvent disconnectEvent) {
      this.entries.clear();
   }

   public void ZS(String str, int n) {
      if (this.awg()) {
         if (n != 0) {
            for (NotificationEntry entry : this.entries) {
               if (entry.id == n) {
                  entry.removing = true;
               }
            }
         }

         this.entries.add(new NotificationEntry(str, n, System.currentTimeMillis()));
      }
   }

   public boolean ZT() {
      return (Boolean)this.booleanSetting1_1.atx();
   }

   @Override
   public void adb() {
   }

   @Override
   public void adc(DrawContext context) {
      long now = System.currentTimeMillis();
      float delta = (float)(now - this.lastFrameTime) / 16.6667F;
      this.lastFrameTime = now;
      delta = Math.max(0.05F, Math.min(3.0F, delta));

      long displayDuration = ((Number)this.duration.atx()).longValue();
      for (NotificationEntry entry : this.entries) {
         if (now - entry.createdAt >= displayDuration) {
            entry.removing = true;
         }
      }

      List<NotificationEntry> activeEntries = new ArrayList<>();
      for (NotificationEntry entry : this.entries) {
         boolean isVisible = !entry.removing;

         float targetW = isVisible ? entry.targetWidth : 0.0F;
         float targetAlpha = isVisible ? 1.0F : 0.0F;

         entry.widthAnim.setTarget(targetW);
         entry.widthAnim.update(5.0F, isVisible ? 0.12F : 0.22F, delta);
         float currentWidth = entry.widthAnim.getValue();

         entry.alphaAnim.setTarget(targetAlpha);
         entry.alphaAnim.update(isVisible ? 10.0F : 5.0F, isVisible ? 0.15F : 0.35F, delta);
         float currentAlpha = entry.alphaAnim.getValue();

         float widthDiff = Math.abs(targetW - currentWidth);
         float targetHeight = isVisible ? 1.0F : (widthDiff < 6.0F ? 0.0F : 1.0F);
         entry.heightAnim.setTarget(targetHeight);
         entry.heightAnim.update(10.0F, isVisible ? 0.12F : 0.3F, delta);
         float currentHeight = entry.heightAnim.getValue();

         if (isVisible || currentAlpha > 0.01F || currentHeight > 0.01F || currentWidth > 0.01F) {
            activeEntries.add(entry);
         }
      }

      this.entries.removeIf(entry -> entry.removing
         && entry.alphaAnim.getValue() <= 0.01F
         && entry.heightAnim.getValue() <= 0.01F
         && entry.widthAnim.getValue() <= 0.01F);

      float startX = this.add();
      float baseY = this.ade();
      float rowSpacing = (float)RenderUtils.acG() + 2.0F;

      float maxWidth = 0.0F;
      float totalHeight = 0.0F;
      for (NotificationEntry entry : activeEntries) {
         maxWidth = Math.max(maxWidth, entry.widthAnim.getValue());
         totalHeight += rowSpacing * entry.heightAnim.getValue();
      }
      this.g = maxWidth;
      this.h = totalHeight;

      if (activeEntries.isEmpty() && client.currentScreen instanceof DrawBufferScreen) {
         this.adr(context, "Notification", startX, baseY + 1.0F, -1);
         this.g = RenderUtils.acF("Notification");
         this.h = (float)RenderUtils.acG();
         return;
      }

      NotificationLeftRightMode mode = (NotificationLeftRightMode)this.leftRightMode.atx();
      boolean isRight = mode == NotificationLeftRightMode.Right
         || mode == NotificationLeftRightMode.Auto
            && (
               this.ads() == LeftMiddleMode.RIGHT
                  || this.ads() == LeftMiddleMode.RIGHT_OFFSET
                  || this.adi().isEmpty() && startX > client.getWindow().getScaledWidth() / 2.0
            );
      boolean isMiddle = mode == NotificationLeftRightMode.Middle
         || mode == NotificationLeftRightMode.Auto && this.ads() == LeftMiddleMode.MIDDLE;

      float renderY = baseY;
      for (NotificationEntry entry : activeEntries) {
         float currentWidth = entry.widthAnim.getValue();
         float currentAlpha = entry.alphaAnim.getValue();
         float currentHeight = entry.heightAnim.getValue();

         if (!entry.initialized) {
            entry.yAnim.reset(renderY);
            entry.initialized = true;
         } else {
            entry.yAnim.setTarget(renderY);
            entry.yAnim.update(10.0F, 0.16F, delta);
         }
         float actualY = entry.yAnim.getValue();

         float actualX;
         if (isRight) {
            actualX = startX + this.g - currentWidth;
         } else if (isMiddle) {
            actualX = startX + (this.g - currentWidth) / 2.0F;
         } else {
            actualX = startX - entry.targetWidth + currentWidth;
         }

         if (currentAlpha > 0.02F) {
            int color = ColorUtils.iF(0xFFFFFFFF, (float)Math.clamp(currentAlpha, 0.0, 1.0));
            this.adr(context, entry.text, actualX, actualY + 1.0F, color);
         }

         renderY += rowSpacing * currentHeight;
      }
   }

   @Override
   public void adn(DrawContext context) {
      if ((Boolean)this.booleanSetting1_2.atx() && this.h > 0.0F && this.g > 0.0F) {
         RenderUtils.acH(context.getMatrices(), this.add(), this.ade(), this.getScaledWidth(), this.getScaledHeight(), (Float)this.numberSetting3.atx(), (Color)this.colorSetting1.atx());
      }
   }

   @Override
   public float adl() {
      return this.g < 5.0F && client.currentScreen instanceof DrawBufferScreen ? 40.0F : this.g + super.adl();
   }

   @Override
   public float adm() {
      return this.h < 5.0F && client.currentScreen instanceof DrawBufferScreen ? 12.0F : this.h + super.adm();
   }
}
