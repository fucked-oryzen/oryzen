package pw.hachimi.client.manager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.DrawContext;
import pw.hachimi.client.Mc;
import pw.hachimi.client.event.render.RenderEvent;
import pw.hachimi.client.gui.DrawBufferScreen;
import pw.hachimi.client.module.client.HUD;
import pw.hachimi.client.module.hud.RenderModule;
import pw.hachimi.client.utils.render.DrawTextLayerTypeHelper;
import pw.hachimi.client.utils.render.FramebufferWindowUtils;
import pw.hachimi.eventbus.EventBusImpl;
import pw.hachimi.eventbus.annotation.EventListener;

public final class DrawMatrixManager {
   private final Map map;
   public static DrawTextLayerTypeHelper drawTextLayerTypeHelper;
   public static boolean a;

   public DrawMatrixManager() {
      LinkedHashMap linkedHashMap = new LinkedHashMap();
      this.map = Collections.synchronizedMap(linkedHashMap);
      EventBusImpl.INSTANCE.rD(this);
   }

   @EventListener
   public void onRender(RenderEvent renderEvent) {
      if (!(Mc.client.currentScreen instanceof DrawBufferScreen) && HUD.zg().awg()) {
         this.Hw(renderEvent.getContext(), renderEvent.gA(), false);
      }
   }

   public void Hw(DrawContext context, float f, boolean flag) {
      if (drawTextLayerTypeHelper == null) {
         drawTextLayerTypeHelper = a();
      }

      Iterator iterator2 = this.map.values().iterator();

      while (iterator2.hasNext()) {
         RenderModule renderModule = (RenderModule)iterator2.next();
         if (renderModule.awg()) {
            renderModule.adb();
            if (renderModule.adk() && renderModule.adj()) {
               while (iterator2.hasNext()) {
                  renderModule = (RenderModule)iterator2.next();
                  if (renderModule.awg()) {
                     renderModule.adb();
                     if (renderModule.adk() && renderModule.adj()) {
                     }
                  }
               }

               drawTextLayerTypeHelper.wX();
               final DrawContext context2 = context;
               final DrawMatrixManager drawMatrixManager = this;
               Runnable temp = new Runnable() {
                  @Override
                  public void run() {
                     drawMatrixManager.HA(context2);
                  }
               };
               float f2 = HUD.zg().zh();
               FramebufferWindowUtils.wF(temp, f2, f);
               drawTextLayerTypeHelper.wY(context);
               break;
            }
         }
      }

      drawTextLayerTypeHelper.wX();
      iterator2 = this.map.values().iterator();

      float deltaFactor = Math.max(0.1F, Math.min(3.0F, f));
      while (iterator2.hasNext()) {
         RenderModule renderModule2 = (RenderModule)iterator2.next();
         boolean enabled = renderModule2.awg();
         renderModule2.hudFadeAnim.setTarget(enabled ? 1.0F : 0.0F);
         renderModule2.hudFadeAnim.update(8.0F, enabled ? 0.16F : 0.26F, deltaFactor);
         float fade = renderModule2.hudFadeAnim.getValue();

         if (enabled || fade > 0.01F) {
            float hudScale = renderModule2.getHudScale();
            float originX = renderModule2.getRenderX() + renderModule2.getScaledWidth() / 2.0F;
            float originY = renderModule2.getRenderY() + renderModule2.getScaledHeight() / 2.0F;
            float popScale = 0.92F + 0.08F * fade;
            float finalScale = hudScale * popScale;

            float slideX = 0.0F;
            float slideY = 0.0F;
            float invFade = 1.0F - fade;

            if (!(renderModule2 instanceof pw.hachimi.client.module.Modules)
               && !(renderModule2 instanceof pw.hachimi.client.module.TextRadar)
               && !(renderModule2 instanceof pw.hachimi.client.module.Notification)) {
               float offscreenDist = renderModule2.getScaledWidth() + 40.0F;
               pw.hachimi.client.model.render.LeftMiddleMode xMode = (pw.hachimi.client.model.render.LeftMiddleMode)renderModule2.leftMiddleMode.atx();
               boolean isRight = xMode == pw.hachimi.client.model.render.LeftMiddleMode.RIGHT 
                              || xMode == pw.hachimi.client.model.render.LeftMiddleMode.RIGHT_OFFSET
                              || (renderModule2.getRenderX() > Mc.client.getWindow().getScaledWidth() / 2.0F && xMode != pw.hachimi.client.model.render.LeftMiddleMode.MIDDLE);
               boolean isLeft = xMode == pw.hachimi.client.model.render.LeftMiddleMode.LEFT 
                             || xMode == pw.hachimi.client.model.render.LeftMiddleMode.LEFT_OFFSET
                             || (renderModule2.getRenderX() <= Mc.client.getWindow().getScaledWidth() / 2.0F && xMode != pw.hachimi.client.model.render.LeftMiddleMode.MIDDLE);

               if (isRight) {
                  slideX = invFade * offscreenDist;
               } else if (isLeft) {
                  slideX = -invFade * offscreenDist;
               } else {
                  pw.hachimi.client.model.render.TopMiddleMode yMode = (pw.hachimi.client.model.render.TopMiddleMode)renderModule2.topMiddleMode.atx();
                  if (yMode == pw.hachimi.client.model.render.TopMiddleMode.TOP || yMode == pw.hachimi.client.model.render.TopMiddleMode.TOP_OFFSET) {
                     slideY = -invFade * (renderModule2.getScaledHeight() + 30.0F);
                  } else {
                     slideY = invFade * (renderModule2.getScaledHeight() + 30.0F);
                  }
               }
            }

            context.getMatrices().push();
            context.getMatrices().translate(slideX, slideY, 0.0F);
            context.getMatrices().translate(originX, originY, 0.0F);
            context.getMatrices().scale(finalScale, finalScale, 1.0F);
            context.getMatrices().translate(-originX, -originY, 0.0F);

            if (renderModule2.adk()) {
               if (!renderModule2.adj()) {
                  renderModule2.adn(context);
               }

               context.getMatrices().push();
               context.getMatrices().translate(2.0F, 2.0F, 0.0F);
               renderModule2.adc(context);
               context.getMatrices().pop();
            } else {
               renderModule2.adc(context);
            }

            context.getMatrices().pop();

            if (flag && enabled) {
               renderModule2.acY(context);
            }
         }
      }

      drawTextLayerTypeHelper.wY(context);
   }

   public void Hx(RenderModule renderModule) {
      Map temp = this.map;
      String str = renderModule.Kn();
      temp.put(str, renderModule);
   }

   public RenderModule Hy(String str) {
      return (RenderModule)this.map.get(str);
   }

   public List Hz() {
      return new ArrayList(this.map.values());
   }

   void HA(DrawContext context) {
      Iterator iterator2 = this.map.values().iterator();

      while (iterator2.hasNext()) {
         RenderModule renderModule = (RenderModule)iterator2.next();
         if (renderModule.awg() && renderModule.adk() && renderModule.adj()) {
            renderModule.adn(context);
         }
      }
   }

   private static DrawTextLayerTypeHelper a() {
      return new DrawTextLayerTypeHelper(false);
   }
}
