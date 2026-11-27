package pw.hachimi.client.module;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.gui.DrawContext;
import pw.hachimi.client.event.EventPhase;
import pw.hachimi.client.event.TickPreEvent;
import pw.hachimi.client.gui.DrawBufferScreen;
import pw.hachimi.client.manager.Managers;
import pw.hachimi.client.manager.RenderUtils;
import pw.hachimi.client.model.LeftRightMode;
import pw.hachimi.client.model.ModulesOption;
import pw.hachimi.client.model.ModulesTopBottomMode;
import pw.hachimi.client.model.render.LeftMiddleMode;
import pw.hachimi.client.module.client.HUD;
import pw.hachimi.client.module.hud.RenderModule;
import pw.hachimi.client.setting.BooleanSetting;
import pw.hachimi.client.setting.EnumSetting;
import pw.hachimi.client.setting.Setting;
import pw.hachimi.client.utils.render.ColorUtils;
import pw.hachimi.client.utils.render.FloatAnimator;
import pw.hachimi.eventbus.annotation.EventListener;

public class Modules extends RenderModule {
   Setting optionMode = this.registerSetting(new EnumSetting("Ordering", "The ordering of the arraylist", ModulesOption.LENGTH, ModulesOption.values()));
   Setting booleanSetting1_1 = this.registerSetting(new BooleanSetting("BoundOnly", "Hide unbind modules", false));
   Setting leftRightMode = this.registerSetting(new EnumSetting("X-Location", "", LeftRightMode.Auto, LeftRightMode.values()));
   Setting topBottomMode = this.registerSetting(new EnumSetting("Y-Location", "", ModulesTopBottomMode.Auto, ModulesTopBottomMode.values()));

   private final Map<ClientModule, ModuleEntry> moduleEntries = new ConcurrentHashMap<>();
   private long lastFrameTime = System.currentTimeMillis();
   private float g;
   private float h;
   private boolean i;
   private boolean j;

   public static class ModuleEntry {
      public final ClientModule module;
      public final FloatAnimator widthAnim = new FloatAnimator(0.0F);
      public final FloatAnimator alphaAnim = new FloatAnimator(0.0F);
      public final FloatAnimator heightAnim = new FloatAnimator(0.0F);
      public final FloatAnimator yAnim = new FloatAnimator(0.0F);
      public boolean initialized = false;
      public String cachedText = "";

      public ModuleEntry(ClientModule module) {
         this.module = module;
      }
   }

   public Modules() {
      super("Modules", "Displays active modules list on the HUD");
      this.awb();
      this.numberSetting1.aty(2.0F);
      this.numberSetting2.aty(1.0F);
      this.leftMiddleMode.aty(LeftMiddleMode.RIGHT);
   }

   @EventListener
   public void onTickPre(TickPreEvent tickPreEvent) {
      if (tickPreEvent.getEventPhase() == EventPhase.PRE) {
         LeftRightMode leftRightMode2 = (LeftRightMode)this.leftRightMode.atx();
         this.i = leftRightMode2 == LeftRightMode.Right
            || leftRightMode2 == LeftRightMode.Auto
               && (
                  this.ads() == LeftMiddleMode.RIGHT
                     || this.ads() == LeftMiddleMode.RIGHT_OFFSET
                     || this.adi().isEmpty() && this.add() > client.getWindow().getScaledWidth() / 2.0
               );
         ModulesTopBottomMode modulesTopBottomMode = (ModulesTopBottomMode)this.topBottomMode.atx();
         this.j = modulesTopBottomMode == ModulesTopBottomMode.Bottom
            || modulesTopBottomMode == ModulesTopBottomMode.Auto && this.adi().isEmpty() && this.ade() > client.getWindow().getScaledHeight() / 2.0;
      }
   }

   @Override
   public void adc(DrawContext context) {
      long now = System.currentTimeMillis();
      float delta = (float)(now - this.lastFrameTime) / 16.6667F;
      this.lastFrameTime = now;
      delta = Math.max(0.05F, Math.min(3.0F, delta));

      List<ClientModule> allModules = new ArrayList<>();
      for (Object obj : Managers.moduleManager.XM()) {
         if (obj instanceof ClientModule m && !m.WS()) {
            allModules.add(m);
         }
      }

      List<ModuleEntry> activeEntries = new ArrayList<>();
      boolean boundOnly = (Boolean)this.booleanSetting1_1.atx();

      for (ClientModule m : allModules) {
         ModuleEntry entry = this.moduleEntries.computeIfAbsent(m, ModuleEntry::new);
         boolean isEnabled = m.awg() && (!boundOnly || m.awi().agt() != -1);
         if (isEnabled) {
            entry.cachedText = this.Sg(m);
         } else if (entry.cachedText.isEmpty()) {
            entry.cachedText = this.Sg(m);
         }

         float textWidth = RenderUtils.acF(entry.cachedText);
         float targetWidth = isEnabled ? textWidth : 0.0F;
         float targetAlpha = isEnabled ? 1.0F : 0.0F;

         entry.widthAnim.setTarget(targetWidth);
         entry.widthAnim.update(5.0F, isEnabled ? 0.12F : 0.22F, delta);
         float currentWidth = entry.widthAnim.getValue();

         entry.alphaAnim.setTarget(targetAlpha);
         entry.alphaAnim.update(isEnabled ? 10.0F : 5.0F, isEnabled ? 0.15F : 0.35F, delta);
         float currentAlpha = entry.alphaAnim.getValue();

         float widthDiff = Math.abs(targetWidth - currentWidth);
         float targetHeight = isEnabled ? 1.0F : (widthDiff < 6.0F ? 0.0F : 1.0F);
         entry.heightAnim.setTarget(targetHeight);
         entry.heightAnim.update(10.0F, isEnabled ? 0.12F : 0.3F, delta);
         float currentHeight = entry.heightAnim.getValue();

         if (isEnabled || currentAlpha > 0.01F || currentHeight > 0.01F || currentWidth > 0.01F) {
            activeEntries.add(entry);
         }
      }

      ModulesOption option = (ModulesOption)this.optionMode.atx();
      if (option == ModulesOption.LENGTH) {
         activeEntries.sort(Comparator.comparingDouble((ModuleEntry e) -> -RenderUtils.acF(e.cachedText)));
      } else {
         activeEntries.sort(Comparator.comparing(e -> e.cachedText));
      }

      float startX = this.add();
      float baseY = this.ade();
      float rowSpacing = (float)RenderUtils.acG() + 2.0F;

      float maxWidth = 0.0F;
      float totalHeight = 0.0F;

      for (ModuleEntry entry : activeEntries) {
         float w = entry.widthAnim.getValue();
         float h = entry.heightAnim.getValue();
         maxWidth = Math.max(maxWidth, w);
         totalHeight += rowSpacing * h;
      }

      this.g = maxWidth;
      this.h = totalHeight;

      if (activeEntries.isEmpty() && client.currentScreen instanceof DrawBufferScreen) {
         this.adr(context, "Modules", startX, baseY + 1.0F, -1);
         this.g = RenderUtils.acF("Modules");
         this.h = (float)RenderUtils.acG();
         return;
      }

      float renderY = baseY;
      if (this.j) {
         renderY += Math.max(0.0F, totalHeight - rowSpacing);
      }

      for (ModuleEntry entry : activeEntries) {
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

         float textWidth = RenderUtils.acF(entry.cachedText);
         float actualX;
         if (this.i) {
            actualX = startX + this.g - currentWidth;
         } else {
            actualX = startX - textWidth + currentWidth;
         }

         if (currentAlpha > 0.02F) {
            int color = ColorUtils.iF(HUD.zg().zo(actualY), (float)Math.clamp(currentAlpha, 0.0, 1.0));
            this.adr(context, entry.cachedText, actualX, actualY + 1.0F, color);
         }

         float step = rowSpacing * currentHeight;
         if (this.j) {
            renderY -= step;
         } else {
            renderY += step;
         }
      }
   }

   @Override
   public void adb() {
   }

   @Override
   public void awe() {
      this.moduleEntries.clear();
   }

   private String Sg(ModuleBase moduleBase) {
      String str = this.Sh(moduleBase.hy());
      if (str.isEmpty()) {
         return moduleBase.OO();
      } else {
         return this.i ? moduleBase.OO() + " " + str : str + " §r" + moduleBase.OO();
      }
   }

   private String Sh(String str) {
      return !str.isEmpty() ? "§7[§f" + str + "§7]" : "";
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
