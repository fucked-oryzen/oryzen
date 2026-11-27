package pw.hachimi.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import java.awt.Color;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexFormat.DrawMode;
import net.minecraft.text.Text;
import org.joml.Matrix4f;
import pw.hachimi.client.Mc;
import pw.hachimi.client.manager.Managers;
import pw.hachimi.client.manager.RenderUtils;
import pw.hachimi.client.model.render.Easing;
import pw.hachimi.client.model.render.LeftMiddleMode;
import pw.hachimi.client.model.render.TopMiddleMode;
import pw.hachimi.client.module.ModuleCategory;
import pw.hachimi.client.module.client.HUD;
import pw.hachimi.client.module.client.UI;
import pw.hachimi.client.module.hud.RenderModule;
import pw.hachimi.client.render.BufferVertexBase;
import pw.hachimi.client.render.DrawBase;
import pw.hachimi.client.utils.UnidentifiedHelper7;
import pw.hachimi.client.utils.render.ColorUtils;
import pw.hachimi.client.utils.render.DrawHelper;
import pw.hachimi.client.utils.render.DrawHelper2;
import pw.hachimi.client.utils.render.DrawMatrixHelper;
import pw.hachimi.client.utils.render.MathHelperHelper;
import pw.hachimi.client.utils.render.MathHelperIdentifierHelper;
import pw.hachimi.client.utils.render.RenderHelper5;

public class DrawBufferScreen extends Screen {
   private final List list = new CopyOnWriteArrayList();
   private final HUD hud;
   private final UnidentifiedHelper7 unidentifiedHelper7 = new UnidentifiedHelper7(false, '\u0000', 200.0F, 496665058, '楚', Easing.LINEAR);
   private RenderModule renderModule;
   private double e;
   private double f;
   private int g;
   private int h;
   private String text;
   private boolean j = true;
   private static final String b = "HUD";

   public DrawBufferScreen(HUD hud2) {
      super(Text.literal("HUD"));
      this.hud = hud2;
      float f2 = 15.0F;
      ModuleCategory[] moduleCategorys = ModuleCategory.values();
      int temp = moduleCategorys.length;
      int n = 0;

      do {
         ModuleCategory moduleCategory = moduleCategorys[n];
         if (moduleCategory == ModuleCategory.HUD) {
            CategoryPanel categoryPanel = new CategoryPanel(moduleCategory, f2, 15.0F, 14936090835792L);
            this.list.add(categoryPanel);
            f2 += categoryPanel.vz() + 2.0F;
         }
      } while (++n < 8);
   }

   public void render(DrawContext context, int mouseX, int mouseY, float delta) {
      if (this.renderModule != null && (this.g != mouseX || this.h != mouseY)) {
         this.Cu(this.renderModule, (float)(mouseX - this.e), (float)(mouseY - this.f));
         this.g = mouseX;
         this.h = mouseY;
      }

      if (UI.atK().aub()) {
         Mc.client.gameRenderer.renderBlur(delta);
         Mc.client.getFramebuffer().beginWrite(false);
      }

      float screenW = Mc.client.getWindow().getScaledWidth();
      float screenH = Mc.client.getWindow().getScaledHeight();
      BufferVertexBase.vi(context, 0.0, 0.0, screenW, screenH, 1711276032);
      Cx(context, 0.0F, screenH / 2.0F - 0.5F, screenW, 1.0F, Color.WHITE);
      Cx(context, screenW / 2.0F - 0.5F, 0.0F, 1.0F, screenH, Color.WHITE);

      int scaledMouseX = (int)(mouseX / DrawScreenScreen.b);
      int scaledMouseY = (int)(mouseY / DrawScreenScreen.b);

      context.getMatrices().push();
      context.getMatrices().scale(DrawScreenScreen.b, DrawScreenScreen.b, 1.0F);

      boolean found = false;
      Iterator iterator2 = this.list.iterator();

      while (iterator2.hasNext()) {
         CategoryPanel categoryPanel = (CategoryPanel)iterator2.next();
         if (categoryPanel.vC((float)scaledMouseX, (float)scaledMouseY) && DrawScreenScreen.i && this.Cy()) {
            categoryPanel.bL(true);
         }

         categoryPanel.aeU(context, scaledMouseX, scaledMouseY);
         Iterator iterator3 = categoryPanel.getList().iterator();

         while (iterator3.hasNext()) {
            DrawMatrixHelper drawMatrixHelper = (DrawMatrixHelper)iterator3.next();
            if (DrawHelper2.text != null && !drawMatrixHelper.getModuleBase().Kn().toLowerCase().contains(DrawHelper2.text.toLowerCase())) {
               continue;
            }

            if (drawMatrixHelper.vC((float)scaledMouseX, (float)scaledMouseY) && !drawMatrixHelper.getModuleBase().hw().isEmpty()) {
               this.text = drawMatrixHelper.getModuleBase().hw();
               found = true;
               break;
            }

            if (!drawMatrixHelper.anS()) {
               continue;
            }

            Iterator iterator4 = drawMatrixHelper.getList().iterator();

            while (iterator4.hasNext()) {
               DrawBase drawBase = (DrawBase)iterator4.next();
               if (drawBase.getSetting().isVisible()
                  && !drawBase.getSetting().atw().isEmpty()
                  && drawBase.vC((float)scaledMouseX, (float)scaledMouseY)) {
                  this.text = drawBase.getSetting().atw();
                  found = true;
                  break;
               }
            }
         }
      }

      if (UI.atK().aui()) {
         this.unidentifiedHelper7.qV(found && DrawScreenScreen.colorBase == null);
         if (this.unidentifiedHelper7.qW() > 0.01F && this.text != null) {
            int n = RenderUtils.acF(this.text);
            int n2 = (int)(60.0 * this.unidentifiedHelper7.qW());
            int n3 = new Color(0, 0, 0, 50 + n2).getRGB();
            BufferVertexBase.vi(context, (double)(scaledMouseX + 10.0F), (double)(scaledMouseY - 8.0F), (double)(n + 4.0F), (double)(RenderUtils.acG() + 2.0F), n3);
            RenderUtils.acE(context, this.text, scaledMouseX + 12.0F, scaledMouseY - 6.0F, ColorUtils.iH(-1, (float)this.unidentifiedHelper7.qW()));
         }
      }

      context.getMatrices().pop();

      DrawScreenScreen.h = false;
      DrawScreenScreen.f = false;
      DrawScreenScreen.c = scaledMouseX;
      DrawScreenScreen.d = scaledMouseY;
      Managers.drawMatrixManager.Hw(context, delta, true);
   }

   private void Cu(RenderModule renderModule2, float f2, float f3) {
      double d = renderModule2.getScaledWidth();
      double d2 = renderModule2.getScaledHeight();
      double screenW = Mc.client.getWindow().getScaledWidth();
      double screenH = Mc.client.getWindow().getScaledHeight();

      f2 = (float)Math.max(0.0, Math.min(f2, screenW - d));
      f3 = (float)Math.max(0.0, Math.min(f3, screenH - d2));

      if (!hasShiftDown()) {
         if (Math.abs(f2) <= 4.0) {
            f2 = 0.0F;
         } else if (Math.abs(f2 + d - screenW) <= 4.0) {
            f2 = (float)(screenW - d);
         }

         if (Math.abs(f3) <= 4.0) {
            f3 = 0.0F;
         } else if (Math.abs(f3 + d2 - screenH) <= 4.0) {
            f3 = (float)(screenH - d2);
         }

         double centerX = screenW / 2.0;
         double centerY = screenH / 2.0;
         if (Math.abs((f2 + d / 2.0) - centerX) <= 4.0) {
            f2 = (float)(centerX - d / 2.0);
         }
         if (Math.abs((f3 + d2 / 2.0) - centerY) <= 4.0) {
            f3 = (float)(centerY - d2 / 2.0);
         }
      }

      LeftMiddleMode leftMiddleMode;
      float offsetX;
      double moduleCenterX = f2 + d / 2.0;
      if (moduleCenterX < screenW / 3.0) {
         leftMiddleMode = LeftMiddleMode.LEFT;
         offsetX = f2;
      } else if (moduleCenterX > screenW * 2.0 / 3.0) {
         leftMiddleMode = LeftMiddleMode.RIGHT;
         offsetX = (float)(f2 - (screenW - d));
      } else {
         leftMiddleMode = LeftMiddleMode.MIDDLE;
         offsetX = (float)(f2 - (screenW / 2.0 - d / 2.0));
      }

      TopMiddleMode topMiddleMode;
      float offsetY;
      double moduleCenterY = f3 + d2 / 2.0;
      if (moduleCenterY < screenH / 3.0) {
         topMiddleMode = TopMiddleMode.TOP;
         offsetY = f3;
      } else if (moduleCenterY > screenH * 2.0 / 3.0) {
         topMiddleMode = TopMiddleMode.BOTTOM;
         offsetY = (float)(f3 - (screenH - d2));
      } else {
         topMiddleMode = TopMiddleMode.MIDDLE;
         offsetY = (float)(f3 - (screenH / 2.0 - d2 / 2.0));
      }

      renderModule2.adf(offsetX, offsetY, leftMiddleMode, topMiddleMode);
   }

   private boolean Cw(double d, double d2) {
      Iterator iterator2 = this.list.iterator();

      while (iterator2.hasNext()) {
         CategoryPanel categoryPanel = (CategoryPanel)iterator2.next();
         Iterator iterator3 = categoryPanel.getList().iterator();

         while (iterator3.hasNext()) {
            DrawMatrixHelper drawMatrixHelper = (DrawMatrixHelper)iterator3.next();
            if (drawMatrixHelper.getModuleBase() instanceof RenderModule renderModule
               && renderModule.awg()
               && renderModule.acZ(d, d2)) {
               categoryPanel.bH(true);
               drawMatrixHelper.anU(true);
               return true;
            }
         }
      }

      return false;
   }

   private boolean Cz(double d, double d2) {
      Iterator iterator2 = this.list.iterator();

      while (iterator2.hasNext()) {
         if (((CategoryPanel)iterator2.next()).bD((float)d, (float)d2)) {
            return true;
         }
      }

      return false;
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      double scaledMouseX = mouseX / DrawScreenScreen.b;
      double scaledMouseY = mouseY / DrawScreenScreen.b;
      boolean clickedOnPanel = this.Cz(scaledMouseX, scaledMouseY);

      if (button == 0) {
         if (!clickedOnPanel) {
            Iterator iterator2 = Managers.drawMatrixManager.Hz().iterator();

            while (iterator2.hasNext()) {
               RenderModule renderModule2 = (RenderModule)iterator2.next();
               if (renderModule2.awg() && renderModule2.acZ(mouseX, mouseY)) {
                  this.renderModule = renderModule2;
                  float currentX = renderModule2.add();
                  float currentY = renderModule2.ade();
                  this.e = mouseX - currentX;
                  this.f = mouseY - currentY;
                  this.g = (int)mouseX;
                  this.h = (int)mouseY;
                  this.Cu(renderModule2, currentX, currentY);
                  return true;
               }
            }
         }

         DrawScreenScreen.h = true;
         DrawScreenScreen.i = true;
      } else if (button == 1) {
         DrawScreenScreen.f = true;
         DrawScreenScreen.g = true;
         if (!clickedOnPanel && this.Cw(mouseX, mouseY)) {
            return true;
         }
      }

      Iterator iterator3 = this.list.iterator();

      while (iterator3.hasNext()) {
         ((CategoryPanel)iterator3.next()).UU((int)scaledMouseX, (int)scaledMouseY, button);
      }

      return super.mouseClicked(mouseX, mouseY, button);
   }

   public boolean mouseReleased(double mouseX, double mouseY, int button) {
      double scaledMouseX = mouseX / DrawScreenScreen.b;
      double scaledMouseY = mouseY / DrawScreenScreen.b;
      if (button == 0) {
         this.renderModule = null;
         DrawScreenScreen.colorBase = null;
         DrawScreenScreen.i = false;
      } else if (button == 1) {
         DrawScreenScreen.g = false;
      }

      Iterator iterator2 = this.list.iterator();

      while (iterator2.hasNext()) {
         ((CategoryPanel)iterator2.next()).UV();
      }

      return super.mouseReleased(mouseX, mouseY, button);
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      mouseX /= DrawScreenScreen.b;
      mouseY /= DrawScreenScreen.b;
      Iterator iterator2 = this.list.iterator();

      while (iterator2.hasNext()) {
         CategoryPanel categoryPanel = (CategoryPanel)iterator2.next();
         if (DrawScreenScreen.j) {
            float f3 = (float)(categoryPanel.vv() + verticalAmount * UI.atK().aul());
            categoryPanel.vE(f3, categoryPanel.vw());
         } else {
            float f2 = (float)(categoryPanel.vw() + verticalAmount * UI.atK().aul());
            categoryPanel.vE(categoryPanel.vv(), f2);
         }
      }

      return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (keyCode == 340) {
         DrawScreenScreen.j = true;
      }

      this.j = true;
      Iterator iterator2 = this.list.iterator();

      while (iterator2.hasNext()) {
         CategoryPanel categoryPanel = (CategoryPanel)iterator2.next();
         if (categoryPanel.getDrawHelper2() != null && categoryPanel.getDrawHelper2().afc()) {
            this.j = false;
         } else {
            Iterator iterator3 = categoryPanel.getList().iterator();

            while (iterator3.hasNext()) {
               Iterator iterator4 = ((DrawMatrixHelper)iterator3.next()).getList().iterator();

               while (iterator4.hasNext()) {
                  DrawBase drawBase = (DrawBase)iterator4.next();
                  if (drawBase instanceof DrawHelper && ((DrawHelper)drawBase).lW()
                     || drawBase instanceof RenderHelper5 && ((RenderHelper5)drawBase).afG()
                     || drawBase instanceof MathHelperIdentifierHelper && ((MathHelperIdentifierHelper)drawBase).aA()
                     || drawBase instanceof MathHelperHelper && ((MathHelperHelper)drawBase).nX()) {
                     this.j = false;
                     break;
                  }
               }
            }
         }
      }

      iterator2 = this.list.iterator();

      while (iterator2.hasNext()) {
         ((CategoryPanel)iterator2.next()).UW(keyCode);
      }

      return super.keyPressed(keyCode, scanCode, modifiers);
   }

   public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
      if (keyCode == 340) {
         DrawScreenScreen.j = false;
      }

      return super.keyReleased(keyCode, scanCode, modifiers);
   }

   public boolean charTyped(char chr, int modifiers) {
      Iterator iterator2 = this.list.iterator();

      while (iterator2.hasNext()) {
         ((CategoryPanel)iterator2.next()).UX(chr);
      }

      return super.charTyped(chr, modifiers);
   }

   public boolean shouldPause() {
      return false;
   }

   public void close() {
      this.renderModule = null;
      super.close();
   }

   public void onDisplayed() {
      DrawScreenScreen.h = false;
      DrawScreenScreen.i = false;
      DrawScreenScreen.f = false;
      DrawScreenScreen.g = false;
      DrawScreenScreen.j = false;
   }

   public boolean shouldCloseOnEsc() {
      return this.j;
   }

   public HUD getHud() {
      return this.hud;
   }

   public static void Cx(DrawContext context2, float f2, float f3, float f4, float f5, Color color2) {
      f4 += f2;
      f5 += f3;
      Matrix4f matrix4f = context2.getMatrices().peek().getPositionMatrix();
      if (f2 < f4) {
         float f6 = f2;
         f2 = f4;
         f4 = f6;
      }

      if (f3 < f5) {
         float f7 = f3;
         f3 = f5;
         f5 = f7;
      }

      RenderSystem.enableBlend();
      if (RenderSystem.getShader() != GameRenderer.getPositionColorProgram()) {
         RenderSystem.setShader(GameRenderer::getPositionColorProgram);
      }

      Tessellator temp = Tessellator.getInstance();
      VertexFormat vertexFormat = VertexFormats.POSITION_COLOR;
      DrawMode drawMode = DrawMode.QUADS;
      BufferBuilder bufferBuilder = temp.begin(drawMode, vertexFormat);
      VertexConsumer vertexConsumer = bufferBuilder.vertex(matrix4f, f2, f3, 0.0F);
      int n = color2.getRGB();
      vertexConsumer.color(n);
      VertexConsumer vertexConsumer2 = bufferBuilder.vertex(matrix4f, f2, f5, 0.0F);
      int n2 = color2.getRGB();
      vertexConsumer2.color(n2);
      VertexConsumer vertexConsumer3 = bufferBuilder.vertex(matrix4f, f4, f5, 0.0F);
      int n3 = color2.getRGB();
      vertexConsumer3.color(n3);
      VertexConsumer vertexConsumer4 = bufferBuilder.vertex(matrix4f, f4, f3, 0.0F);
      int n4 = color2.getRGB();
      vertexConsumer4.color(n4);
      BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
      RenderSystem.disableBlend();
   }

   private boolean Cy() {
      Iterator iterator2 = this.list.iterator();

      while (iterator2.hasNext()) {
         if (((CategoryPanel)iterator2.next()).bK()) {
            return false;
         }
      }

      return true;
   }
}
