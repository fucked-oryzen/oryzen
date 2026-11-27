package pw.hachimi.client.module.hud;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import pw.hachimi.client.Mc;
import pw.hachimi.client.event.DisconnectEvent;
import pw.hachimi.client.event.player.UpdateDeathEvent;
import pw.hachimi.client.gui.DrawBufferScreen;
import pw.hachimi.client.manager.RenderUtils;
import pw.hachimi.client.model.render.LeftMiddleMode;
import pw.hachimi.client.model.render.TopMiddleMode;
import pw.hachimi.client.setting.BooleanSetting;
import pw.hachimi.client.setting.NumberSetting;
import pw.hachimi.client.setting.Setting;
import pw.hachimi.eventbus.annotation.EventListener;

public class KillFeed extends RenderModule {
   private static final Identifier SKULL = Identifier.of("hachimiclient", "textures/icons/skull.png");
   private static final long DEDUPE_TIME = 2000L;
   private static final int ICON_SIZE = 10;
   private static final int ICON_GAP = 3;
   private static final int ROW_HEIGHT = 10;
   Setting fade = this.registerSetting(new NumberSetting("Fade", "How long a kill stays on screen in milliseconds", 1000, 250, 5000));
   Setting spacing = this.registerSetting(new NumberSetting("Spacing", "Vertical distance between kill feed rows", 12.0F, 10.0F, 15.0F));
   Setting icons = this.registerSetting(new BooleanSetting("Icons", "Show the victim's face next to the kill", false));
   Setting reverse = this.registerSetting(new BooleanSetting("Reverse", "Add new kills to the top of the list", false));
   Setting test = this.registerSetting(new BooleanSetting("Test", "Adds a fake entry, use this to see the position of the element", false));
   private final List<KillEntry> entries = new CopyOnWriteArrayList<>();
   private final Map<UUID, Long> victims = new ConcurrentHashMap<>();
   private float contentWidth;
   private float contentHeight;
   private boolean preview;

   public KillFeed() {
      super("KillFeed", "Shows nearby player kills");
      this.adf(2.0F, 100.0F, LeftMiddleMode.RIGHT, TopMiddleMode.TOP);
   }

   @EventListener
   public void onDeath(UpdateDeathEvent updateDeathEvent) {
      if (Mc.client.world != null && Mc.client.player != null) {
         LivingEntity living = updateDeathEvent.getLiving();
         if (living instanceof PlayerEntity) {
            PlayerEntity victim = (PlayerEntity)living;
            long l = System.currentTimeMillis();
            Long long_ = this.victims.get(victim.getUuid());
            if (long_ == null || l - long_ >= DEDUPE_TIME) {
               this.victims.put(victim.getUuid(), l);
               this.victims.entrySet().removeIf(entry -> l - entry.getValue() > DEDUPE_TIME);
               List<PlayerEntity> list = new ArrayList<>();

               for (PlayerEntity player : Mc.client.world.getPlayers()) {
                  if (player != null
                     && !player.isDead()
                     && player.isAlive()
                     && !player.isSpectator()
                     && !player.isCreative()
                     && player != victim
                     && !(player.squaredDistanceTo(victim) > 100.0)) {
                     list.add(player);
                  }
               }

               if (list.contains(Mc.client.player)) {
                  StringBuilder stringBuilder = new StringBuilder(Mc.client.player.getNameForScoreboard());

                  for (PlayerEntity attacker : list) {
                     if (attacker != Mc.client.player) {
                        stringBuilder.append(" + ").append(attacker.getNameForScoreboard());
                     }
                  }

                  stringBuilder.append(" -> ").append(victim.getNameForScoreboard());
                  this.addEntry(new KillEntry(stringBuilder.toString(), this.getSkinTexture(victim), false, l));
               }
            }
         }
      }
   }

   @EventListener
   public void onDisconnect(DisconnectEvent disconnectEvent) {
      this.entries.clear();
      this.victims.clear();
   }

   @Override
   public void adb() {
      long l = System.currentTimeMillis();
      if ((Boolean)this.test.atx()) {
         this.addEntry(new KillEntry("Attacker -> Victim", null, true, l));
         this.test.aty(false);
      }

      long l2 = this.getFade();
      this.entries.removeIf(entry -> entry.removing && entry.alpha <= 0.01F);
      float f = 0.0F;
      float g = 0.0F;

      for (KillEntry killEntry : this.entries) {
         if (!killEntry.removing && l - killEntry.createdAt >= l2) {
            killEntry.removing = true;
         }

         killEntry.alpha = this.animate(killEntry.alpha, killEntry.removing ? 0.0F : 1.0F);
         killEntry.widthAlpha = this.animate(killEntry.widthAlpha, killEntry.removing ? 0.0F : 1.0F);
         g = Math.max(g, this.getRowWidth(killEntry.text));
         f += this.getSpacing() * killEntry.alpha;
      }

      this.preview = this.entries.isEmpty() && Mc.client.currentScreen instanceof DrawBufferScreen;
      if (this.preview) {
         g = Math.max(g, this.getRowWidth("Attacker -> Victim"));
         f = this.getSpacing();
      }

      if (g == 0.0F) {
         this.contentWidth = 0.0F;
         this.contentHeight = 0.0F;
      } else {
         this.contentWidth = g;
         this.contentHeight = Math.max(ROW_HEIGHT, f - 2.0F);
      }
   }

   @Override
   public void adc(DrawContext context) {
      if (this.contentWidth > 0.0F) {
         float f = this.add();
         float g = this.ade();
         boolean bl = this.ads() == LeftMiddleMode.RIGHT || this.ads() == LeftMiddleMode.RIGHT_OFFSET;
         if (this.preview) {
            float h = this.getRowWidth("Attacker -> Victim");
            float i = bl ? f + this.contentWidth - h : f;
            this.renderRow(context, "Attacker -> Victim", null, true, i, g, 1.0F, bl);
         } else {
            float h = 0.0F;

            for (KillEntry killEntry : this.entries) {
               if (!(killEntry.alpha <= 0.001F) || !killEntry.removing) {
                  float i = this.getRowWidth(killEntry.text);
                  float j = i * killEntry.widthAlpha;
                  float k = bl ? f + this.contentWidth - j : f + j - i;
                  this.renderRow(context, killEntry.text, killEntry.skin, killEntry.skull, k, g + h, killEntry.alpha, bl);
                  h += this.getSpacing() * killEntry.alpha;
               }
            }
         }
      }
   }

   private void renderRow(DrawContext context, String string, Identifier identifier, boolean bl, float f, float g, float h, boolean bl2) {
      boolean bl3 = (Boolean)this.icons.atx();
      float i = RenderUtils.acF(string);
      if (bl3) {
         float j = bl2 ? f + i + ICON_GAP : f;
         this.drawIcon(context, identifier, bl, j, g - 0.5F, h);
      }

      float j = bl2 ? f : f + (bl3 ? ICON_SIZE + ICON_GAP : 0);
      this.adr(context, string, j, g, applyOpacity(-1, h));
   }

   private void drawIcon(DrawContext context, Identifier identifier, boolean bl, float f, float g, float h) {
      if (bl) {
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, h);

         context.drawTexture(SKULL, (int)f, (int)g, ICON_SIZE, ICON_SIZE, 0.0F, 0.0F, 8, 8, 8, 8);

         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      } else if (identifier != null) {
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, h);
         context.drawTexture(identifier, (int)f, (int)g, ICON_SIZE, ICON_SIZE, 8.0F, 8.0F, 8, 8, 64, 64);
         context.drawTexture(identifier, (int)f, (int)g, ICON_SIZE, ICON_SIZE, 40.0F, 8.0F, 8, 8, 64, 64);
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      }
   }

   private void addEntry(KillEntry killEntry) {
      if ((Boolean)this.reverse.atx()) {
         this.entries.add(0, killEntry);
      } else {
         this.entries.add(killEntry);
      }
   }

   private float animate(float f, float g) {
      float h = MathHelper.clamp(Mc.client.getRenderTickCounter().getLastFrameDuration() * 0.9F, 0.12F, 0.65F);
      return MathHelper.lerp(h, f, g);
   }

   private int getRowWidth(String string) {
      int n = RenderUtils.acF(string);
      return n + ((Boolean)this.icons.atx() ? ICON_SIZE + ICON_GAP : 0);
   }

   private long getFade() {
      return ((Number)this.fade.atx()).longValue();
   }

   private float getSpacing() {
      return ((Number)this.spacing.atx()).floatValue();
   }

   private Identifier getSkinTexture(PlayerEntity player) {
      if (Mc.client.getNetworkHandler() == null) {
         return null;
      } else {
         PlayerListEntry playerListEntry = Mc.client.getNetworkHandler().getPlayerListEntry(player.getUuid());
         return playerListEntry != null ? playerListEntry.getSkinTextures().texture() : null;
      }
   }

   private static int applyOpacity(int n, float f) {
      int g = Math.round((n >>> 24) * f);
      return g << 24 | n & 16777215;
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

   private static class KillEntry {
      private final String text;
      private final Identifier skin;
      private final boolean skull;
      private final long createdAt;
      private boolean removing;
      private float alpha;
      private float widthAlpha;

      private KillEntry(String string, Identifier identifier, boolean bl, long l) {
         this.text = string;
         this.skin = identifier;
         this.skull = bl;
         this.createdAt = l;
      }
   }
}
