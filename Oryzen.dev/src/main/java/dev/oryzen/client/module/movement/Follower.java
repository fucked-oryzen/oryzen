package pw.hachimi.client.module.movement;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import pw.hachimi.client.Bootstrap;
import pw.hachimi.client.event.TickEntitiesPreEvent;
import pw.hachimi.client.event.Tick_PreEvent;
import pw.hachimi.client.manager.Managers;
import pw.hachimi.client.model.combat.TargetPriority;
import pw.hachimi.client.module.ModuleCategory;
import pw.hachimi.client.module.Multitask;
import pw.hachimi.client.setting.BooleanSetting;
import pw.hachimi.client.setting.EnumSetting;
import pw.hachimi.client.setting.NumberSetting;
import pw.hachimi.client.setting.Setting;
import pw.hachimi.client.utils.combat.TargetUtils;
import pw.hachimi.client.utils.movement.UnidentifiedUtils;
import pw.hachimi.client.utils.player.RotationUtils;
import pw.hachimi.client.utils.render.WorldUtils;
import pw.hachimi.eventbus.annotation.EventListener;

public class Follower extends Multitask {
   private static Follower INSTANCE;
   private final List list = new ArrayList();
   Setting sortPriority = this.registerSetting(new EnumSetting("SortPriority", "How to filter targets within range", TargetPriority.ClosestAngle, TargetPriority.values()));
   Setting numberSetting1 = this.registerSetting(new NumberSetting("Range", "The maximum range the entity can be to attack it", 0.0, 40.0, 300.0));
   Setting booleanSetting1_1 = this.registerSetting(new BooleanSetting("Friend", "Follow your friend", false));
   Setting booleanSetting2_1 = this.registerSetting(new BooleanSetting("OnlyFlying", "Only working when you fly", false));
   Setting predictTicks = this.registerSetting(new NumberSetting("PredictTicks", "Lead target ticks ahead", 0.0, 2.0, 10.0));
   Setting autoSprint = this.registerSetting(new BooleanSetting("AutoSprint", "Sprint while following", true));
   Setting ignoreNakeds = this.registerSetting(new BooleanSetting("IgnoreNakeds", "Ignore players with no items", false));

   public Follower() {
      super("Follower", "Follow your enemy", ModuleCategory.MOVEMENT, 4000);
      INSTANCE = this;
   }

   public static Follower dM() {
      return INSTANCE;
   }

   @Override
   public void awe() {
      this.list.clear();
   }

   public boolean isMaceMode() {
      return false;
   }

   public boolean shouldHoldFirework() {
      return false;
   }

   @EventListener(priority = 10)
   public void dN(TickEntitiesPreEvent tickEntitiesPreEvent) {
      this.list.clear();
      if (client.player == null || client.world == null) {
         return;
      }

      boolean isFlying = ElytraFly.di().dt()
         || (FakeFly.qr() != null && FakeFly.qr().awg())
         || client.player.isFallFlying();
      if (!(Boolean)this.booleanSetting2_1.atx() || isFlying) {
         final Follower follower = this;
         TargetUtils.WY(this.list, new Predicate() {
            @Override
            public boolean test(Object tickEntitiesPreEvent) {
               return follower.dT((Entity)tickEntitiesPreEvent);
            }
         }, (TargetPriority)this.sortPriority.atx(), 1);
         if (this.list.isEmpty()) {
            return;
         }

         Object obj3 = this.list.getFirst();
         Vec3d vec11 = ((Entity)obj3).getEyePos();
         double d11 = (((Entity)obj3).getX() - ((Entity)obj3).prevX) * ((Number)this.predictTicks.atx()).doubleValue();
         double d12 = (((Entity)obj3).getY() - ((Entity)obj3).prevY) * ((Number)this.predictTicks.atx()).doubleValue();
         double d13 = (((Entity)obj3).getZ() - ((Entity)obj3).prevZ) * ((Number)this.predictTicks.atx()).doubleValue();
         float[] fs4 = RotationUtils.nM(vec11.add(d11, d12, d13));
         this.ajM(fs4[0], fs4[1]);
      }
   }

   @Override
   protected int ajP() {
      return 114514;
   }

   @EventListener(priority = -99)
   public void onTick_Pre(Tick_PreEvent tickPreEvent) {
      if (!Bootstrap.NV() || !UnidentifiedUtils.eP()) {
         if (!this.list.isEmpty()) {
            client.player.input.movementForward = 1.0F;
            client.player.input.movementSideways = 0.0F;
            if ((Boolean)this.autoSprint.atx()) {
               client.player.setSprinting(true);
            }
         }
      }
   }

   public boolean dS() {
      boolean flag;
      if (this.awg() && !this.list.isEmpty()) {
         flag = true;
      } else {
         flag = false;
      }

      return flag;
   }

   boolean dT(Entity entity2) {
      ClientPlayerEntity player2 = client.player;
      if (!entity2.equals(player2)) {
         Entity entity3 = client.cameraEntity;
         if (!entity2.equals(entity3)) {
            if (entity2 instanceof PlayerEntity) {
               if (((PlayerEntity)entity2).isDead()) {
                  return false;
               }

               if (!((PlayerEntity)entity2).isAlive()) {
                  return false;
               }

               if (((PlayerEntity)entity2).isCreative()) {
                  return false;
               }

               Vec3d temp = client.player.getEyePos();
               Vec3d vec = ((PlayerEntity)entity2).getPos();
               double maxRange = ((Number)this.numberSetting1.atx()).doubleValue();
               if (temp.distanceTo(vec) > maxRange) {
                  return false;
               }

               if ((Boolean)this.ignoreNakeds.atx() && WorldUtils.NO((PlayerEntity)entity2)) {
                  return false;
               }

               boolean flag;
               if (!(Boolean)this.booleanSetting1_1.atx() && Managers.friendManager.awr((PlayerEntity)entity2)) {
                  flag = false;
               } else {
                  flag = true;
               }

               return flag;
            }

            return false;
         }
      }

      return false;
   }
}
