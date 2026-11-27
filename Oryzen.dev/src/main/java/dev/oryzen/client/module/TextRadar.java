package pw.hachimi.client.module;

import java.awt.Color;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Formatting;
import net.minecraft.util.Pair;
import pw.hachimi.client.gui.DrawBufferScreen;
import pw.hachimi.client.manager.Managers;
import pw.hachimi.client.manager.RenderUtils;
import pw.hachimi.client.model.LeftRightMode;
import pw.hachimi.client.model.render.LeftMiddleMode;
import pw.hachimi.client.module.hud.RenderModule;
import pw.hachimi.client.module.misc.PotionTracker;
import pw.hachimi.client.setting.BooleanSetting;
import pw.hachimi.client.setting.ColorSetting;
import pw.hachimi.client.setting.EnumSetting;
import pw.hachimi.client.setting.Setting;
import pw.hachimi.client.utils.render.ColorUtils;
import pw.hachimi.client.utils.render.FloatAnimator;
import pw.hachimi.client.utils.render.WorldUtils;

public class TextRadar extends RenderModule {
   private static TextRadar INSTANCE;
   Setting booleanSetting1_1 = this.registerSetting(new BooleanSetting("Red", "", false));
   Setting booleanSetting2_1 = this.registerSetting(new BooleanSetting("Self", "", false));
   Setting booleanSetting3 = this.registerSetting(new BooleanSetting("Health", "", true));
   Setting booleanSetting4 = this.registerSetting(new BooleanSetting("Pops", "", true));
   Setting booleanSetting5 = this.registerSetting(new BooleanSetting("Distance", "", true));
   Setting colorSetting1_1 = this.registerSetting(new ColorSetting("Color", "The color for player", new Color(16777215), false, false));
   Setting ignoreNakeds = this.registerSetting(new BooleanSetting("IgnoreNakeds", "Ignore players with no items", false));
   Setting xLocation = this.registerSetting(new EnumSetting("X-Location", "", LeftRightMode.Auto, LeftRightMode.values()));

   private final Map<String, PlayerRow> playerRows = new ConcurrentHashMap<>();
   private long lastFrameTime = System.currentTimeMillis();
   private float g = 0.0F;
   private float h = 0.0F;

   public static class PlayerRow {
      public final String playerName;
      public final FloatAnimator widthAnim = new FloatAnimator(0.0F);
      public final FloatAnimator alphaAnim = new FloatAnimator(0.0F);
      public final FloatAnimator heightAnim = new FloatAnimator(0.0F);
      public final FloatAnimator yAnim = new FloatAnimator(0.0F);
      public boolean initialized = false;
      public boolean active = false;
      public List<Pair<String, Integer>> segments = new ArrayList<>();
      public float totalWidth = 0.0F;
      public double distance = 0.0;

      public PlayerRow(String playerName) {
         this.playerName = playerName;
      }
   }

   public TextRadar() {
      super("TextRadar", "Displays nearby players and their info on HUD");
      INSTANCE = this;
   }

   @Override
   public void adc(DrawContext context) {
      if (client.world == null || client.player == null) {
         return;
      }

      long now = System.currentTimeMillis();
      float delta = (float)(now - this.lastFrameTime) / 16.6667F;
      this.lastFrameTime = now;
      delta = Math.max(0.05F, Math.min(3.0F, delta));

      float spaceW = RenderUtils.acF(" ");

      // Update active state of all tracked rows
      for (PlayerRow r : this.playerRows.values()) {
         r.active = false;
      }

      List<PlayerEntity> players = new ArrayList<>(client.world.getPlayers());
      for (PlayerEntity player2 : players) {
         if ((!(Boolean)this.ignoreNakeds.atx() || !WorldUtils.NO(player2)) && (player2 != client.player || (Boolean)this.booleanSetting2_1.atx())) {
            String pName = player2.getName().getString();
            PlayerRow row = this.playerRows.computeIfAbsent(pName, PlayerRow::new);
            row.active = true;
            row.distance = client.player.distanceTo(player2);

            List<Pair<String, Integer>> segs = new ArrayList<>();
            StringBuilder stringBuilder = new StringBuilder();

            if ((Boolean)this.booleanSetting3.atx()) {
               Formatting formatting = aab(player2);
               stringBuilder.append(formatting);
               DecimalFormat temp = bo;
               double d = player2.getHealth() + player2.getAbsorptionAmount();
               stringBuilder.append(temp.format(d)).append(" ");
            }

            stringBuilder.append(Formatting.RESET).append(pName);

            if ((Boolean)this.booleanSetting5.atx()) {
               stringBuilder.append(" ").append(Formatting.WHITE);
               DecimalFormat decimalFormat = bo;
               stringBuilder.append(decimalFormat.format(row.distance)).append("m");
            }

            if ((Boolean)this.booleanSetting4.atx()) {
               int n = Managers.entityEntityStatusS2CPacketManager.acp(player2);
               if (n > 0) {
                  stringBuilder.append(" ").append(this.aac(n)).append("-").append(n);
               }
            }

            int n2 = Managers.friendManager.awr(player2) ? ColorHelper.wx().wB().getRGB() : ((Color)this.colorSetting1_1.atx()).getRGB();
            segs.add(new Pair(stringBuilder.toString(), n2));

            float rowW = RenderUtils.acF(stringBuilder.toString());

            PotionTracker potionTracker = PotionTracker.Ec();
            if (potionTracker != null && potionTracker.Ef()) {
               List list2 = (List)potionTracker.getMap2().get(player2);
               if (list2 != null && !list2.isEmpty()) {
                  HashMap hashMap = new HashMap();
                  Iterator iterator3 = list2.iterator();

                  while (iterator3.hasNext()) {
                     StatusEffectInstance statusEffectInstance = (StatusEffectInstance)iterator3.next();
                     RegistryEntry registryEntry = statusEffectInstance.getEffectType();
                     StatusEffectInstance statusEffectInstance2 = (StatusEffectInstance)hashMap.get(registryEntry);
                     if (statusEffectInstance2 == null
                        || statusEffectInstance.getAmplifier() >= statusEffectInstance2.getAmplifier()
                           && (statusEffectInstance.getAmplifier() != statusEffectInstance2.getAmplifier() || statusEffectInstance.getDuration() >= statusEffectInstance2.getDuration())) {
                        RegistryEntry registryEntry2 = statusEffectInstance.getEffectType();
                        hashMap.put(registryEntry2, statusEffectInstance);
                     }
                  }

                  iterator3 = hashMap.values().iterator();

                  while (iterator3.hasNext()) {
                     StatusEffectInstance statusEffectInstance3 = (StatusEffectInstance)iterator3.next();
                     StringBuilder stringBuilder2 = new StringBuilder();
                     StatusEffect statusEffect = (StatusEffect)statusEffectInstance3.getEffectType().value();
                     stringBuilder2.append(" ").append(statusEffect.getName().getString()).append(" ");
                     int n3 = statusEffectInstance3.getAmplifier() + 1;
                     stringBuilder2.append(n3).append(" §7");
                     DecimalFormat decimalFormat2 = bo;
                     double d3 = statusEffectInstance3.getDuration() / 20.0;
                     stringBuilder2.append(decimalFormat2.format(d3));

                     segs.add(new Pair(stringBuilder2.toString(), ColorUtils.iE(new Color(statusEffect.getColor()), 255).getRGB()));
                     rowW += spaceW + RenderUtils.acF(stringBuilder2.toString());
                  }
               }
            }

            row.segments = segs;
            row.totalWidth = rowW;
         }
      }

      // Animate rows
      List<PlayerRow> activeRows = new ArrayList<>();
      for (PlayerRow row : this.playerRows.values()) {
         float targetWidth = row.active ? row.totalWidth : 0.0F;
         float targetAlpha = row.active ? 1.0F : 0.0F;

         row.widthAnim.setTarget(targetWidth);
         row.widthAnim.update(5.0F, row.active ? 0.12F : 0.22F, delta);
         float currentWidth = row.widthAnim.getValue();

         row.alphaAnim.setTarget(targetAlpha);
         row.alphaAnim.update(row.active ? 10.0F : 5.0F, row.active ? 0.15F : 0.35F, delta);
         float currentAlpha = row.alphaAnim.getValue();

         float widthDiff = Math.abs(targetWidth - currentWidth);
         float targetHeight = row.active ? 1.0F : (widthDiff < 6.0F ? 0.0F : 1.0F);
         row.heightAnim.setTarget(targetHeight);
         row.heightAnim.update(10.0F, row.active ? 0.12F : 0.3F, delta);
         float currentHeight = row.heightAnim.getValue();

         if (row.active || currentAlpha > 0.01F || currentHeight > 0.01F || currentWidth > 0.01F) {
            activeRows.add(row);
         }
      }

      // Clean up completely faded out rows
      this.playerRows.entrySet().removeIf(entry -> !entry.getValue().active
         && entry.getValue().alphaAnim.getValue() <= 0.01F
         && entry.getValue().heightAnim.getValue() <= 0.01F);

      // Sort by distance
      activeRows.sort(Comparator.comparingDouble(r -> r.distance));

      float startX = this.add();
      float baseY = this.ade();
      float rowSpacing = (float)RenderUtils.acG() + 2.0F;

      float maxWidth = 0.0F;
      float totalHeight = 0.0F;
      for (PlayerRow row : activeRows) {
         maxWidth = Math.max(maxWidth, row.widthAnim.getValue());
         totalHeight += rowSpacing * row.heightAnim.getValue();
      }
      this.g = maxWidth;
      this.h = totalHeight;

      if (activeRows.isEmpty() && client.currentScreen instanceof DrawBufferScreen) {
         this.adr(context, "TextRadar", startX, baseY + 1.0F, -1);
         this.g = RenderUtils.acF("TextRadar");
         this.h = (float)RenderUtils.acG();
         return;
      }

      boolean isRight = this.xLocation.atx() == LeftRightMode.Right
         || this.xLocation.atx() == LeftRightMode.Auto
            && (
               this.ads() == LeftMiddleMode.RIGHT
                  || this.ads() == LeftMiddleMode.RIGHT_OFFSET
                  || this.adi().isEmpty() && startX > client.getWindow().getScaledWidth() / 2.0
            );

      float renderY = baseY;
      for (PlayerRow row : activeRows) {
         float currentWidth = row.widthAnim.getValue();
         float currentAlpha = row.alphaAnim.getValue();
         float currentHeight = row.heightAnim.getValue();

         if (!row.initialized) {
            row.yAnim.reset(renderY);
            row.initialized = true;
         } else {
            row.yAnim.setTarget(renderY);
            row.yAnim.update(10.0F, 0.16F, delta);
         }
         float actualY = row.yAnim.getValue();

         float actualX;
         if (isRight) {
            actualX = startX + this.g - currentWidth;
         } else {
            actualX = startX - row.totalWidth + currentWidth;
         }

         if (currentAlpha > 0.02F) {
            float segOffset = 0.0F;
            for (Pair<String, Integer> pair : row.segments) {
               String text = ((String)pair.getLeft()).trim();
               float segW = RenderUtils.acF(text);
               int origColor = (Integer)pair.getRight();
               int colorWithAlpha = ColorUtils.iF(origColor, (float)Math.clamp(currentAlpha, 0.0, 1.0));

               this.adr(context, text, actualX + segOffset, actualY + 1.0F, colorWithAlpha);
               segOffset += segW + spaceW;
            }
         }

         renderY += rowSpacing * currentHeight;
      }
   }

   @Override
   public void adb() {
   }

   @Override
   public void awe() {
      this.playerRows.clear();
   }

   @Override
   public float adl() {
      return this.g < 5.0F && client.currentScreen instanceof DrawBufferScreen ? 40.0F : this.g + super.adl();
   }

   @Override
   public float adm() {
      return this.h < 5.0F && client.currentScreen instanceof DrawBufferScreen ? 12.0F : this.h + super.adm();
   }

   public static Formatting aab(PlayerEntity player2) {
      double d = player2.getHealth() + player2.getAbsorptionAmount();
      if (d > 18.0) {
         return Formatting.GREEN;
      } else if (d > 16.0) {
         return Formatting.DARK_GREEN;
      } else if (d > 12.0) {
         return Formatting.YELLOW;
      } else if (d > 8.0) {
         return Formatting.GOLD;
      } else {
         return d > 4.0 ? Formatting.RED : Formatting.DARK_RED;
      }
   }

   public Formatting aac(int n) {
      if ((Boolean)INSTANCE.booleanSetting1_1.atx()) {
         return Formatting.RED;
      } else if (n > 10) {
         return Formatting.DARK_RED;
      } else if (n > 8) {
         return Formatting.RED;
      } else if (n > 6) {
         return Formatting.GOLD;
      } else if (n > 4) {
         return Formatting.YELLOW;
      } else {
         return n > 2 ? Formatting.DARK_GREEN : Formatting.GREEN;
      }
   }

   static double aad(AbstractClientPlayerEntity player2) {
      return client.player.distanceTo((Entity)player2);
   }
}
