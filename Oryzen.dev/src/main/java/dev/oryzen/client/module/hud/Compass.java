package pw.hachimi.client.module.hud;

import java.awt.Color;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;
import pw.hachimi.client.Mc;
import pw.hachimi.client.manager.RenderUtils;
import pw.hachimi.client.model.render.LeftMiddleMode;
import pw.hachimi.client.model.render.TopMiddleMode;
import pw.hachimi.client.setting.BooleanSetting;
import pw.hachimi.client.setting.ColorSetting;
import pw.hachimi.client.setting.NumberSetting;
import pw.hachimi.client.setting.Setting;

public class Compass extends RenderModule {
   private static final String[] CARDINALS = new String[]{"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
   private static final float EDGE_FADE_WIDTH = 36.0F;
   Setting width = this.registerSetting(new NumberSetting("Width", "Compass bar width", 320, 60, 600));
   Setting fov = this.registerSetting(new NumberSetting("FOV", "Degrees visible across the compass", 135.0F, 30.0F, 360.0F));
   Setting cardinals = this.registerSetting(new BooleanSetting("Cardinals", "Show cardinal directions", true));
   Setting numbers = this.registerSetting(new BooleanSetting("Numbers", "Show degree numbers", true));
   Setting heading = this.registerSetting(new BooleanSetting("Heading", "Show the current heading", true));
   Setting barBackground = this.registerSetting(new BooleanSetting("BarBackground", "Show the compass background", false));
   Setting cardinalScale = this.registerSetting(new NumberSetting("CardinalScale", "Cardinal label scale", 1.5F, 0.5F, 3.0F));
   Setting cardinalColor = this.registerSetting(
      new ColorSetting("CardinalColor", "Cardinal direction color", new Color(190, 190, 190), false, false)
   );
   Setting numberColor = this.registerSetting(new ColorSetting("NumberColor", "Degree number color", new Color(187, 187, 187), false, false));
   Setting tickColor = this.registerSetting(new ColorSetting("TickColor", "Compass tick color", Color.WHITE, false, false));
   Setting markerColor = this.registerSetting(new ColorSetting("MarkerColor", "Center marker color", Color.WHITE, false, false));
   Setting headingColor = this.registerSetting(new ColorSetting("HeadingColor", "Heading number color", Color.WHITE, false, false));
   Setting backgroundColor = this.registerSetting(
      new ColorSetting(
         "BackgroundColor", "Compass background color", new Color(0, 0, 0, 0), true, false, () -> (Boolean)this.barBackground.atx()
      )
   );
   private float contentWidth;
   private float contentHeight;

   public Compass() {
      super("Compass", "Fortnite-style horizontal compass");
      this.adf(0.0F, 2.0F, LeftMiddleMode.MIDDLE, TopMiddleMode.TOP);
   }

   @Override
   public void adb() {
      int n = this.getBarWidth();
      int n2 = RenderUtils.acG();
      int n3 = (Boolean)this.heading.atx() ? n2 : 0;
      int n4 = (Boolean)this.cardinals.atx() || (Boolean)this.numbers.atx()
         ? Math.round(n2 * Math.max(1.0F, ((Number)this.cardinalScale.atx()).floatValue()))
         : 0;
      this.contentWidth = n;
      this.contentHeight = n3 + 3 + 8 + 1 + n4;
   }

   @Override
   public void adc(DrawContext context) {
      if (Mc.client.player != null && Mc.client.world != null) {
         int n = this.getBarWidth();
         int n2 = RenderUtils.acG();
         int n3 = (Boolean)this.heading.atx() ? n2 : 0;
         int n4 = 3;
         int n5 = 8;
         int n6 = (Boolean)this.cardinals.atx() || (Boolean)this.numbers.atx()
            ? Math.round(n2 * Math.max(1.0F, ((Number)this.cardinalScale.atx()).floatValue()))
            : 0;
         int n7 = n3 + n4 + n5 + 1 + n6;
         int n8 = (int)this.add();
         int n9 = (int)this.ade();
         int n10 = n8 + n / 2;
         if ((Boolean)this.barBackground.atx() && ((Color)this.backgroundColor.atx()).getAlpha() > 0) {
            context.fill(n8, n9, n8 + n, n9 + n7, ((Color)this.backgroundColor.atx()).getRGB());
         }

         float f = this.currentBearing();
         int n11 = n9;
         int n12 = n11 + n3;
         int n13 = n12 + n4;
         int n14 = n13 + n5;
         int n15 = n14 + 1;
         if ((Boolean)this.heading.atx()) {
            String string = Integer.toString(Math.round(f) % 360);
            this.adr(context, string, n10 - RenderUtils.acF(string) / 2.0F, n11, ((Color)this.headingColor.atx()).getRGB());
         }

         int n16 = ((Color)this.markerColor.atx()).getRGB();

         for (int i = 0; i < n4; i++) {
            int j = n4 - 1 - i;
            context.fill(n10 - j, n12 + i, n10 + j + 1, n12 + i + 1, n16);
         }

         float g = n / Math.max(((Number)this.fov.atx()).floatValue(), 1.0F);
         float h = ((Number)this.fov.atx()).floatValue() * 0.5F;
         int k = ((Color)this.tickColor.atx()).getRGB();
         int l = ((Color)this.numberColor.atx()).getRGB();
         int m = ((Color)this.cardinalColor.atx()).getRGB();

         for (int o = 0; o < 360; o += 5) {
            float p = MathHelper.wrapDegrees(o - f);
            if (p >= -h && p <= h) {
               float q = n10 + p * g;
               int r = Math.round(q);
               if (r >= n8 && r < n8 + n) {
                  boolean bl = o % 45 == 0;
                  boolean bl2 = o % 15 == 0;
                  float s = this.edgeOpacity(q, 0.0F, n8, n);
                  int t = bl ? n5 : (bl2 ? 6 : 3);
                  context.fill(r, n13, r + 1, n13 + t, applyOpacity(k, s));
                  if (bl && (Boolean)this.cardinals.atx()) {
                     String string2 = CARDINALS[o / 45];
                     float u = Math.max(1.0F, ((Number)this.cardinalScale.atx()).floatValue());
                     float v = RenderUtils.acF(string2) * u;
                     this.renderCardinal(context, string2, q, n15, n6, this.edgeOpacity(q, v / 2.0F, n8, n), u, m);
                  } else if (bl2 && (Boolean)this.numbers.atx()) {
                     String string3 = Integer.toString(o);
                     float w = RenderUtils.acF(string3) / 2.0F;
                     float x = q - w;
                     int y = n15 + (n6 - n2) / 2;
                     this.adr(context, string3, x, y, applyOpacity(l, this.edgeOpacity(q, w, n8, n)));
                  }
               }
            }
         }
      }
   }

   private void renderCardinal(DrawContext context, String string, float f, int n, int n2, float g, float h, int i) {
      float j = RenderUtils.acF(string) * h;
      float k = RenderUtils.acG() * h;
      float l = f - j / 2.0F;
      float m = n + (n2 - k) / 2.0F;
      context.getMatrices().push();
      context.getMatrices().translate(l, m, 0.0F);
      context.getMatrices().scale(h, h, 1.0F);
      context.getMatrices().translate(-l, -m, 0.0F);
      this.adr(context, string, l, m, applyOpacity(i, g));
      context.getMatrices().pop();
   }

   private float edgeOpacity(float f, float g, int n, int n2) {
      float h = Math.min(f - n, n + n2 - f) - g;
      return MathHelper.clamp(h / EDGE_FADE_WIDTH, 0.0F, 1.0F);
   }

   private static int applyOpacity(int n, float f) {
      int g = Math.round((n >>> 24) * f);
      return g << 24 | n & 16777215;
   }

   private float currentBearing() {
      float f = MathHelper.lerpAngleDegrees(
         Mc.client.getRenderTickCounter().getTickDelta(true), Mc.client.player.prevYaw, Mc.client.player.getYaw()
      );
      float g = (f + 180.0F) % 360.0F;
      return g < 0.0F ? g + 360.0F : g;
   }

   private int getBarWidth() {
      return ((Number)this.width.atx()).intValue();
   }

   @Override
   public float adl() {
      return this.contentWidth + super.adl();
   }

   @Override
   public float adm() {
      return this.contentHeight + super.adm();
   }
}
