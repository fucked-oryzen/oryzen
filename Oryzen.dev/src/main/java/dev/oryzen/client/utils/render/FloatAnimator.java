package pw.hachimi.client.utils.render;

public class FloatAnimator {
   private float target;
   private float value;

   public FloatAnimator() {
      this(0.0F);
   }

   public FloatAnimator(float initial) {
      this.target = initial;
      this.value = initial;
   }

   public float getTarget() {
      return this.target;
   }

   public void setTarget(float target) {
      this.target = target;
   }

   public float getValue() {
      return this.value;
   }

   public void setValue(float value) {
      this.value = value;
   }

   public void reset(float val) {
      this.target = val;
      this.value = val;
   }

   public void update(float maxSpeed, float speedRate, float delta) {
      float f3 = Math.max(0.1F, Math.min(3.0F, delta * 2.2F));
      double diff = (double)this.target - (double)this.value;
      if (Math.abs(diff) < 0.0001) {
         this.value = this.target;
         return;
      }
      double dir = diff > 0.0 ? 1.0 : -1.0;
      double dist = Math.abs(diff);
      double step = Math.min((double)maxSpeed, dist * (double)speedRate);
      double next = (double)this.value + dir * step * (double)f3;
      double clamped = dir == 1.0 ? Math.min(next, (double)this.target) : Math.max(next, (double)this.target);
      this.value = (float)clamped;
   }

   public void update(float maxSpeed, float speedRate) {
      this.update(maxSpeed, speedRate, 1.0F);
   }

   public static class Double {
      private double target;
      private double value;

      public Double() {
         this(0.0);
      }

      public Double(double initial) {
         this.target = initial;
         this.value = initial;
      }

      public double getTarget() {
         return this.target;
      }

      public void setTarget(double target) {
         this.target = target;
      }

      public double getValue() {
         return this.value;
      }

      public void setValue(double value) {
         this.value = value;
      }

      public void reset(double val) {
         this.target = val;
         this.value = val;
      }

      public void update(double maxSpeed, double speedRate) {
         this.update(maxSpeed, speedRate, 1.0F);
      }

      public void update(double maxSpeed, double speedRate, float delta) {
         float f3 = Math.max(0.1F, Math.min(3.0F, delta * 2.2F));
         double diff = this.target - this.value;
         if (Math.abs(diff) < 0.0001) {
            this.value = this.target;
            return;
         }
         double dir = diff > 0.0 ? 1.0 : -1.0;
         double dist = Math.abs(diff);
         double step = Math.min(maxSpeed, dist * speedRate);
         double next = this.value + dir * step * (double)f3;
         double clamped = dir == 1.0 ? Math.min(next, this.target) : Math.max(next, this.target);
         this.value = clamped;
      }
   }
}
