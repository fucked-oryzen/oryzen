package pw.hachimi.client.module.movement;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.MaceItem;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;
import pw.hachimi.client.Bootstrap;
import pw.hachimi.client.event.TickEntitiesPreEvent;
import pw.hachimi.client.event.Tick_PreEvent;
import pw.hachimi.client.event.network.SendImmediatelyEvent;
import pw.hachimi.client.handler.EntityHandler;
import pw.hachimi.client.manager.Managers;
import pw.hachimi.client.model.combat.TargetPriority;
import pw.hachimi.client.model.player.SwapMode;
import pw.hachimi.client.model.world.EntityInteractType;
import pw.hachimi.client.module.ModuleCategory;
import pw.hachimi.client.module.Multitask;
import pw.hachimi.client.setting.BooleanSetting;
import pw.hachimi.client.setting.EnumSetting;
import pw.hachimi.client.setting.NumberSetting;
import pw.hachimi.client.setting.Setting;
import pw.hachimi.client.utils.Stopwatch;
import pw.hachimi.client.utils.StopwatchImpl;
import pw.hachimi.client.utils.combat.TargetUtils;
import pw.hachimi.client.utils.movement.UnidentifiedUtils;
import pw.hachimi.client.utils.player.RotationUtils;
import pw.hachimi.client.utils.player.StackSlotHelper;
import pw.hachimi.client.utils.render.WorldUtils;
import pw.hachimi.client.utils.world.BoxUtils;
import pw.hachimi.client.utils.world.PlacementUtils;
import pw.hachimi.eventbus.annotation.EventListener;

public class AutoMace extends Multitask {
   private static AutoMace INSTANCE;
   private final List list = new ArrayList();
   private final Stopwatch stopwatch = new StopwatchImpl();
   private boolean descending = false;
   Setting sortPriority = this.registerSetting(new EnumSetting("SortPriority", "How to filter targets within range", TargetPriority.ClosestAngle, TargetPriority.values()));
   Setting numberSetting1 = this.registerSetting(new NumberSetting("Range", "The maximum range the entity can be to attack it", 0.0, 40.0, 300.0));
   Setting booleanSetting1_1 = this.registerSetting(new BooleanSetting("Friend", "Follow your friend", false));
   Setting booleanSetting2_1 = this.registerSetting(new BooleanSetting("OnlyFlying", "Only working when you fly", false));
   Setting fallDistance = this.registerSetting(new NumberSetting("FallDistance", "Rise height", 5.0, 20.0, 60.0));
   Setting attackDelay = this.registerSetting(new NumberSetting("AttackDelay", "Add delays between attacks", 0.0, 1000.0, 3000.0));
   Setting predictTicks = this.registerSetting(new NumberSetting("PredictTicks", "Lead target ticks ahead", 0.0, 2.0, 10.0));
   Setting autoSprint = this.registerSetting(new BooleanSetting("AutoSprint", "Sprint while following", true));
   Setting ignoreNakeds = this.registerSetting(new BooleanSetting("IgnoreNakeds", "Ignore players with no items", false));

   public AutoMace() {
      super("AutoMace", "Automatically mace attack your enemy", ModuleCategory.MOVEMENT, 4000);
      INSTANCE = this;
   }

   public static AutoMace getInstance() {
      return INSTANCE;
   }

   @Override
   protected void awd() {
      this.descending = false;
      if (FakeFly.qr() != null && !FakeFly.qr().awg()) {
         if (ElytraFly.di() == null || !ElytraFly.di().awg()) {
            FakeFly.qr().awb();
         }
      }
   }

   @Override
   public void awe() {
      this.descending = false;
      this.list.clear();
   }

   public boolean isMaceMode() {
      return this.awg() && !this.list.isEmpty();
   }

   public boolean shouldHoldFirework() {
      if (!this.isMaceMode() || !this.descending || client.player == null || client.world == null) {
         return false;
      }
      Entity target = (Entity)this.list.getFirst();
      double heightAboveTarget = client.player.getY() - target.getY();
      double groundDist = this.getGroundDistance();
      return heightAboveTarget <= 10.0 || groundDist <= 10.0;
   }

   @EventListener(priority = 10)
   public void dN(TickEntitiesPreEvent tickEntitiesPreEvent) {
      this.list.clear();
      if (client.player == null || client.world == null) {
         this.descending = false;
         return;
      }

      boolean isFlying = ElytraFly.di().dt()
         || (FakeFly.qr() != null && FakeFly.qr().awg())
         || client.player.isFallFlying();
      if (!(Boolean)this.booleanSetting2_1.atx() || isFlying) {
         final AutoMace autoMace = this;
         TargetUtils.WY(this.list, new Predicate() {
            @Override
            public boolean test(Object tickEntitiesPreEvent) {
               return autoMace.dT((Entity)tickEntitiesPreEvent);
            }
         }, (TargetPriority)this.sortPriority.atx(), 1);
         if (this.list.isEmpty()) {
            this.descending = false;
            return;
         }

         if (FakeFly.qr() != null && !FakeFly.qr().awg() && (ElytraFly.di() == null || !ElytraFly.di().awg())) {
            FakeFly.qr().awb();
         }

         double fallDist = MathHelper.clamp(((Number)this.fallDistance.atx()).doubleValue(), 5.0, 60.0);
         if (((Number)this.fallDistance.atx()).doubleValue() != fallDist) {
            this.fallDistance.aty(fallDist);
         }

         Entity target = (Entity)this.list.getFirst();
         double predict = ((Number)this.predictTicks.atx()).doubleValue();
         double dx = (target.getX() - target.prevX) * predict;
         double dy = (target.getY() - target.prevY) * predict;
         double dz = (target.getZ() - target.prevZ) * predict;
         Vec3d predictedPos = target.getPos().add(dx, dy, dz);
         Vec3d predictedEyePos = target.getEyePos().add(dx, dy, dz);
         if (target instanceof PlayerEntity && this.dU((PlayerEntity)target)) {
            Vec3d shieldOffset = this.dV((PlayerEntity)target);
            predictedPos = predictedPos.add(shieldOffset);
            predictedEyePos = predictedEyePos.add(shieldOffset);
         }

         double groundDist = this.getGroundDistance();
         double heightAboveTarget = client.player.getY() - target.getY();
         double horizontalDist = Math.hypot(client.player.getX() - predictedPos.x, client.player.getZ() - predictedPos.z);
         double velY = client.player.getVelocity().y;

         if (!this.descending) {
            if (heightAboveTarget >= fallDist && horizontalDist <= Math.max(6.0, fallDist * 0.25)) {
               this.descending = true;
               if (FakeFly.qr() != null && FakeFly.qr().awg() && !FakeFly.qr().qD() && heightAboveTarget > 10.0) {
                  FakeFly.qr().qC();
               }
            } else if (client.player.verticalCollision && velY <= 0.05 && heightAboveTarget >= 5.0 && horizontalDist <= 6.0) {
               this.descending = true;
            }
         }

         if (this.descending) {
            Vec3d hitVec = BoxUtils.jz(target.getBoundingBox());
            double eyeDist = client.player.getEyePos().distanceTo(hitVec);
            boolean atTwoBlocksAboveGround = groundDist <= 2.5
               || heightAboveTarget <= 2.5
               || (groundDist <= 3.5 && groundDist + Math.min(0.0, velY) <= 2.0)
               || (heightAboveTarget <= 3.5 && heightAboveTarget + Math.min(0.0, velY) <= 2.0);

            if (atTwoBlocksAboveGround && eyeDist <= 5.0) {
               this.attackTarget(target);
               this.descending = false;
               if (FakeFly.qr() != null && FakeFly.qr().awg()) {
                  FakeFly.qr().qC();
               }
            } else if (groundDist <= 2.0 || (groundDist + Math.min(0.0, velY) <= 1.2) || client.player.isOnGround() || heightAboveTarget < -2.0) {
               if (eyeDist <= 6.0) {
                  this.attackTarget(target);
               }
               this.descending = false;
               if (FakeFly.qr() != null && FakeFly.qr().awg()) {
                  FakeFly.qr().qC();
               }
            } else if (horizontalDist > Math.max(25.0, fallDist + 10.0)) {
               this.descending = false;
            }
         }

         if (this.descending) {
            Vec3d diveAim = heightAboveTarget <= 5.0 ? BoxUtils.jz(target.getBoundingBox()) : predictedPos.add(0.0, 0.5, 0.0);
            float[] fs = RotationUtils.nM(diveAim);
            this.ajM(fs[0], fs[1]);
            if (FakeFly.qr() != null && FakeFly.qr().awg() && !FakeFly.qr().qD()) {
               if (heightAboveTarget > 10.0 && groundDist > 10.0) {
                  FakeFly.qr().qC();
               } else if (velY > -0.6) {
                  Vec3d v = client.player.getVelocity();
                  client.player.setVelocity(v.x, Math.min(v.y - 0.15, -0.6), v.z);
               }
            }
            return;
         }

         double climbOffset = 0.5 + fallDist;
         Vec3d vec4 = this.dO(predictedEyePos);
         if (vec4 != null) {
            Vec3d climbTarget = vec4.add(0.0, climbOffset, 0.0);
            float[] fs = RotationUtils.nM(climbTarget);
            if (FakeFly.qr() != null && FakeFly.qr().awg() && !FakeFly.qr().qD() && groundDist <= 4.0 && velY < -0.2) {
               fs[1] = Math.max(fs[1], -15.0F);
            }
            this.ajM(fs[0], fs[1]);
            return;
         }

         Vec3d vec9 = predictedEyePos.add(0.0, climbOffset, 0.0);
         if (!this.dP(client.player.getPos(), vec9)) {
            float[] fs2 = RotationUtils.nM(vec9);
            if (FakeFly.qr() != null && FakeFly.qr().awg() && !FakeFly.qr().qD() && groundDist <= 4.0 && velY < -0.2) {
               fs2[1] = Math.max(fs2[1], -15.0F);
            }
            this.ajM(fs2[0], fs2[1]);
            return;
         }

         Vec3d vec10 = client.player.getEyePos().add(0.0, 10.0, 0.0);
         if (!this.dP(client.player.getPos(), vec10)) {
            float[] fs3 = RotationUtils.nM(vec10);
            this.ajM(fs3[0], fs3[1]);
         }
      }
   }

   private double getGroundDistance() {
      Vec3d start = client.player.getPos();
      Vec3d end = start.add(0.0, -70.0, 0.0);
      RaycastContext raycastContext = new RaycastContext(start, end, ShapeType.COLLIDER, FluidHandling.NONE, client.player);
      BlockHitResult hitResult = client.world.raycast(raycastContext);
      if (hitResult != null && hitResult.getType() == Type.BLOCK) {
         return start.y - hitResult.getPos().y;
      }
      return 999.0;
   }

   private void attackTarget(Entity target) {
      if (client.player == null || client.world == null || client.interactionManager == null) {
         return;
      }

      int prevSlot = Managers.inventoryTracker.JS();
      StackSlotHelper maceHelper = null;
      if (!(client.player.getMainHandStack().getItem() instanceof MaceItem)) {
         maceHelper = new StackSlotHelper(Items.MACE, SwapMode.Hotbar).LK();
         if (!maceHelper.LL()) {
            maceHelper = new StackSlotHelper(Items.MACE, SwapMode.Pick).LK();
         }
         if (maceHelper.LL()) {
            maceHelper.LO(prevSlot);
         }
      }

      Vec3d hitVec = BoxUtils.jz(target.getBoundingBox());
      float[] rot = RotationUtils.nM(hitVec);
      RotationUtils.nH(rot[0], rot[1]);

      if (PlacementUtils.k) {
         PlayerInteractEntityC2SPacket packet = PlayerInteractEntityC2SPacket.attack(target, client.player.isSneaking());
         client.player.networkHandler.sendPacket((Packet)packet);
         client.player.resetLastAttackedTicks();
      } else {
         client.interactionManager.attackEntity((PlayerEntity)client.player, target);
      }

      client.player.swingHand(Hand.MAIN_HAND);
      Sprint.a = true;
      Managers.movementTracker.Mk();

      if (maceHelper != null && maceHelper.LL()) {
         maceHelper.LP(prevSlot);
      }

      this.stopwatch.afr(29432, 5265492, (byte)40);
   }

   @Override
   protected int ajP() {
      return 114514;
   }

   public Vec3d dO(Vec3d vec) {
      Vec3d vec2 = client.player.getPos();
      if (!this.dP(vec, vec2)) {
         return vec;
      }

      for (int n = -1; n <= 1; n++) {
         for (int n2 = -1; n2 <= 1; n2++) {
            double temp = n;
            double d = n2;
            double d2 = temp;
            Vec3d vec3 = vec.add(d2, 0.5, d);
            if (!this.dP(vec3, vec2)) {
               return vec3;
            }
         }
      }

      return null;
   }

   public boolean dP(Vec3d vec, Vec3d vec2) {
      ClientWorld temp = client.world;
      RaycastContext raycastContext = new RaycastContext(vec, vec2, ShapeType.COLLIDER, FluidHandling.NONE, client.player);
      boolean flag;
      if (temp.raycast(raycastContext).getType() == Type.BLOCK) {
         flag = true;
      } else {
         flag = false;
      }

      return flag;
   }

   @EventListener
   public void onSendImmediately(SendImmediatelyEvent sendImmediatelyEvent) {
      if (client.world != null && client.player != null) {
         Packet packet2 = sendImmediatelyEvent.getPacket();
         if (packet2 instanceof EntityHandler && ((EntityHandler)packet2).Qd() == EntityInteractType.ATTACK) {
            this.stopwatch.afr(29432, 5265492, (byte)40);
         }
      }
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
            if (client.player.isOnGround()) {
               client.player.input.jumping = true;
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
               double maxRange = Math.max((Double)this.numberSetting1.atx(), ((Number)this.fallDistance.atx()).doubleValue() + 30.0);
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

   private boolean dU(PlayerEntity player2) {
      ItemStack temp = player2.getMainHandStack();
      Item item2 = Items.SHIELD;
      if (!temp.isOf(item2)) {
         temp = player2.getOffHandStack();
         Item item3 = Items.SHIELD;
         if (!temp.isOf(item3)) {
            return false;
         }
      }

      return true;
   }

   private Vec3d dV(PlayerEntity player2) {
      Vec3d vec = RotationUtils.nS(0.0F, player2.getYaw());
      Vec3d vec2 = t(-vec.x, -vec.z);
      return vec2.lengthSquared() == 0.0 ? Vec3d.ZERO : vec2.normalize().multiply(0.8);
   }

   private static Vec3d t(double d, double d2) {
      return new Vec3d(d, 0.0, d2);
   }
}
