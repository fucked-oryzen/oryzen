package pw.hachimi.client.module.combat;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.FireworkRocketEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket.Action;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.BundleS2CPacket;
import net.minecraft.network.packet.s2c.play.DeathMessageS2CPacket;
import net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRespawnS2CPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import pw.hachimi.client.event.TickEntitiesPreEvent;
import pw.hachimi.client.event.network.ChannelRead0Event;
import pw.hachimi.client.manager.Managers;
import pw.hachimi.client.model.player.SwapMode;
import pw.hachimi.client.model.world.PosNeedPlaceSide;
import pw.hachimi.client.module.ModuleCategory;
import pw.hachimi.client.module.Multitask;
import pw.hachimi.client.module.exploit.Blink;
import pw.hachimi.client.module.player.BlockPosBoxMultitask;
import pw.hachimi.client.setting.BooleanSetting;
import pw.hachimi.client.setting.EnumSetting;
import pw.hachimi.client.setting.NumberSetting;
import pw.hachimi.client.setting.Setting;
import pw.hachimi.client.utils.player.RotationUtils;
import pw.hachimi.client.utils.player.StackSlotHelper;
import pw.hachimi.client.utils.render.WorldUtils;
import pw.hachimi.client.utils.world.BlockPosBlockItemHelper;
import pw.hachimi.client.utils.world.BlockUtils;
import pw.hachimi.client.utils.world.BoxUtils;
import pw.hachimi.client.utils.world.PlacementUtils;
import pw.hachimi.client.utils.world.PlayerBlockPosHelper;
import pw.hachimi.eventbus.annotation.EventListener;

public class FeetPlace extends Multitask {
   private static FeetPlace INSTANCE;

   Setting delay = this.registerSetting(new NumberSetting("Delay", "Delay, in ms, between placements", 0, 50, 250));
   Setting bpt = this.registerSetting(new NumberSetting("BPT", "Blocks placed per tick", 1, 8, 9));
   Setting swapAction = this.registerSetting(new EnumSetting("SwapAction", "Decide which swap mode to use", SwapMode.Hotbar, SwapMode.values()));
   Setting placeRange = this.registerSetting(new NumberSetting("PlaceRange", "The distance of your block reach", 0.0, 4.5, 6.0));
   Setting airPlace = this.registerSetting(new BooleanSetting("AirPlace", "Place blocks in air without support", false));
   Setting rotate = this.registerSetting(new BooleanSetting("Rotate", "Rotate towards placement positions", false));
   Setting attack = this.registerSetting(new BooleanSetting("Attack", "Break crystals blocking surround positions", true));
   Setting breakRange = this.registerSetting(new NumberSetting("BreakRange", "The distance of your entity reach", 0.0, 3.0, 6.0));
   Setting firework = this.registerSetting(new BooleanSetting("Firework", "Place fireworks in threatened surround blocks", false));
   Setting sequential = this.registerSetting(new EnumSetting("Sequential", "Sequential placement timing", SequentialMode.None, SequentialMode.values()));
   Setting center = this.registerSetting(new BooleanSetting("Center", "Centers player on enable", true));
   Setting flatten = this.registerSetting(new BooleanSetting("Flatten", "Places support blocks beneath feet", true));
   Setting cover = this.registerSetting(new BooleanSetting("Cover", "Places a block above your head", false));
   Setting smartFace = this.registerSetting(new BooleanSetting("SmartFace", "Places face blocks when surrounded by crystals", false));
   Setting blockIgnore = this.registerSetting(new EnumSetting("BlockIgnore", "Positions to ignore when placing", BlockIgnoreMode.None, BlockIgnoreMode.values()));
   Setting onlyObby = this.registerSetting(new BooleanSetting("OnlyObby", "Use only obsidian for placement", false));
   Setting instant = this.registerSetting(new BooleanSetting("Instant", "Instant crystal attack and discard", false));
   Setting jumpDisable = this.registerSetting(new BooleanSetting("Jump", "Disable when jumping", true));
   Setting rubberBandDisable = this.registerSetting(new BooleanSetting("RubberBand", "Disable on server position setback", false));
   Setting heightDisable = this.registerSetting(new BooleanSetting("Height", "Disable when height changes significantly", false));

   private final Map<BlockPos, PendingFirework> pendingFireworks = new HashMap<>();
   private final Map<BlockPos, Deque<Long>> itemSpawnTimes = new HashMap<>();
   private long lastPlaceTime;
   private long lastTeleportTime;
   private double placementBaselineY;
   private boolean recentPositionCorrection;
   private boolean sequentialPlacementComplete;
   private int nearbyCrystalCount;
   private boolean centered;
   private int placementsThisCycle;
   private boolean placedThisCycle;

   public FeetPlace() {
      super("FeetPlace", "Surrounds your feet with obby.", ModuleCategory.COMBAT, 950);
      INSTANCE = this;
   }

   public static FeetPlace zD() {
      return INSTANCE;
   }

   @Override
   public void awd() {
      this.nearbyCrystalCount = 0;
      this.pendingFireworks.clear();
      this.itemSpawnTimes.clear();
      this.placementsThisCycle = 0;
      if (client.player != null && client.world != null) {
         this.centered = false;
         this.placementBaselineY = client.player.getY();
         this.countNearbyCrystals();
      }
   }

   @Override
   public void awe() {
      this.pendingFireworks.clear();
      this.itemSpawnTimes.clear();
   }

   @EventListener
   private void onTick(TickEntitiesPreEvent event) {
      if (client.player == null || client.world == null) {
         return;
      }

      if (this.checkAutoDisable()) {
         return;
      }

      this.sequentialPlacementComplete = false;
      if (!this.centered && (Boolean)this.center.atx() && !client.player.hasVehicle()) {
         this.centered = centerPlayer();
      }

      this.runPlacementCycle(true);
   }

   @EventListener
   public void onChannelRead0(ChannelRead0Event event) {
      if (client.player == null || client.world == null) {
         return;
      }

      Packet<?> packet = event.getPacket();
      if (packet instanceof BundleS2CPacket bundle) {
         for (Packet<?> sub : bundle.getPackets()) {
            this.handlePacket(sub);
         }
      } else {
         this.handlePacket(packet);
      }
   }

   private void handlePacket(Packet<?> packet) {
      if (packet instanceof PlayerPositionLookS2CPacket posPacket) {
         Vec3d playerPos = client.player.getPos();
         Vec3d packetPos = new Vec3d(posPacket.getX(), posPacket.getY(), posPacket.getZ());
         double distSq = playerPos.squaredDistanceTo(packetPos);
         this.placementBaselineY = posPacket.getY();
         if (distSq > 9.0) {
            this.lastTeleportTime = System.currentTimeMillis();
         }
         if (distSq >= 1.0 && (Boolean)this.rubberBandDisable.atx()) {
            this.awc();
            return;
         }
      }

      if (packet instanceof PlayerRespawnS2CPacket) {
         this.awc();
         return;
      }

      if (packet instanceof DeathMessageS2CPacket deathPacket) {
         if (client.world.getEntityById(deathPacket.playerId()) == client.player) {
            this.awc();
            return;
         }
      }

      if (packet instanceof BlockUpdateS2CPacket) {
         SequentialMode mode = (SequentialMode)this.sequential.atx();
         if (mode != SequentialMode.None && (mode == SequentialMode.Strong || !this.sequentialPlacementComplete)) {
            client.execute(() -> {
               if (client.player != null && client.world != null && this.awg()) {
                  this.runPlacementCycle(false);
                  this.sequentialPlacementComplete = this.placedThisCycle;
               }
            });
         }
      }

      if (packet instanceof EntitySpawnS2CPacket spawnPacket) {
         if (spawnPacket.getEntityType() == EntityType.END_CRYSTAL) {
            BlockPos crystalPos = BlockPos.ofFloored(spawnPacket.getX(), spawnPacket.getY(), spawnPacket.getZ());
            if ((Boolean)this.smartFace.atx()) {
               client.execute(() -> {
                  if (client.player != null && client.world != null) {
                     Set<BlockPos> surroundPositions = getSurroundPositions(client.player);
                     if (surroundPositions.contains(crystalPos.down())) {
                        this.nearbyCrystalCount++;
                     }
                  }
               });
            }

            if ((Boolean)this.attack.atx() && (Boolean)this.instant.atx()) {
               client.execute(() -> {
                  if (client.player != null && client.world != null && this.awg()) {
                     Entity crystal = client.world.getEntityById(spawnPacket.getEntityId());
                     if (crystal instanceof EndCrystalEntity) {
                        List<BlockPos> candidates = this.getPlacementPositions();
                        Box crystalBox = crystal.getBoundingBox();
                        for (BlockPos candidate : candidates) {
                           if (crystalBox.intersects(new Box(candidate))) {
                              PlacementUtils.Fp(crystal, (Double)this.breakRange.atx(), (Boolean)this.rotate.atx());
                              if ((Boolean)this.instant.atx()) {
                                 crystal.discard();
                              }
                              this.placePositions(candidates, false);
                              break;
                           }
                        }
                     }
                  }
               });
            }
         } else if (spawnPacket.getEntityType() == EntityType.ITEM && (Boolean)this.firework.atx()) {
            long receivedAt = System.currentTimeMillis();
            BlockPos itemPos = BlockPos.ofFloored(spawnPacket.getX(), spawnPacket.getY(), spawnPacket.getZ());
            client.execute(() -> {
               Deque<Long> times = this.itemSpawnTimes.computeIfAbsent(itemPos, k -> new ArrayDeque<>());
               times.addLast(receivedAt);
               this.pruneSpawnTimes(times, receivedAt);
            });
         }
      }
   }

   private boolean checkAutoDisable() {
      this.recentPositionCorrection = System.currentTimeMillis() - this.lastTeleportTime <= 100L;
      if (this.recentPositionCorrection) {
         this.placementBaselineY = client.player.getY();
      } else {
         double heightSinceBaseline = client.player.getY() - this.placementBaselineY;
         if (client.player.isOnGround()) {
            this.placementBaselineY = client.player.getY();
         }
         boolean jumpedOrSleeping = (client.player.getY() > this.placementBaselineY + 0.1 && heightSinceBaseline >= 0.4)
            || client.player.isSleeping()
            || client.player.input.jumping;
         if ((Boolean)this.jumpDisable.atx() && jumpedOrSleeping) {
            this.awc();
            return true;
         }
      }

      if ((Boolean)this.heightDisable.atx() && !client.player.isOnGround()) {
         if (Math.abs(client.player.getY() - this.placementBaselineY) >= 2.0) {
            this.awc();
            return true;
         }
      }

      return false;
   }

   private void runPlacementCycle(boolean tickActive) {
      this.placedThisCycle = false;
      if (client.player == null || client.world == null) {
         return;
      }
      if (client.player.hasVehicle() || client.player.isSpectator() || !client.player.isAlive() || client.player.isSleeping()) {
         return;
      }
      if (Blink.bm()) {
         return;
      }
      if (!(Boolean)this.breakSetting.atx() && client.player.isUsingItem()) {
         return;
      }

      if ((Boolean)this.firework.atx()) {
         this.processFireworks();
      }

      long delayMs = ((Number)this.delay.atx()).longValue();
      if (System.currentTimeMillis() - this.lastPlaceTime < delayMs) {
         return;
      }

      List<BlockPos> candidates = this.getPlacementPositions();
      if (candidates.isEmpty()) {
         return;
      }

      this.sortPlacementPositions(candidates);
      this.placementsThisCycle = 0;
      this.placePositions(candidates, tickActive);
   }

   private void placePositions(List<BlockPos> positions, boolean tickActive) {
      if (positions.isEmpty()) {
         return;
      }

      int limit = tickActive ? ((Number)this.bpt.atx()).intValue() : 1;
      List<Block> allowedBlocks = this.getPlacementBlocks();
      if (allowedBlocks.isEmpty()) {
         return;
      }

      for (BlockPos pos : positions) {
         if (this.placementsThisCycle >= limit) {
            break;
         }

         BlockPosBlockItemHelper helper = new BlockPosBlockItemHelper(
            pos,
            allowedBlocks,
            (Boolean)this.airPlace.atx(),
            (SwapMode)this.swapAction.atx()
         );

         boolean placed = helper.avM(
            (Double)this.placeRange.atx(),
            (Boolean)this.rotate.atx(),
            (Boolean)this.attack.atx(),
            (Double)this.breakRange.atx()
         );

         if (placed) {
            if ((Boolean)this.attack.atx() && (Boolean)this.instant.atx()) {
               Box box = new Box(pos);
               for (Entity entity : client.world.getOtherEntities(null, box, e -> e instanceof EndCrystalEntity)) {
                  entity.discard();
               }
            }
            this.placementsThisCycle++;
            this.placedThisCycle = true;
            this.lastPlaceTime = System.currentTimeMillis();
         }
      }
   }

   private List<Block> getPlacementBlocks() {
      if ((Boolean)this.onlyObby.atx()) {
         return List.of(Blocks.OBSIDIAN);
      }
      return List.of(
         Blocks.OBSIDIAN,
         Blocks.CRYING_OBSIDIAN,
         Blocks.ENDER_CHEST,
         Blocks.NETHERITE_BLOCK,
         Blocks.ANCIENT_DEBRIS,
         Blocks.RESPAWN_ANCHOR,
         Blocks.ENCHANTING_TABLE
      );
   }

   public List<BlockPos> getPlacementPositions() {
      Set<BlockPos> fireworkPositions = (Boolean)this.firework.atx() ? getFireworkPositions() : Collections.emptySet();
      List<Integer> visitedHashes = new ArrayList<>();
      BlockPos origin = this.getPlacementOrigin();
      List<BlockPos> positions = this.collectPlacementPositions(visitedHashes, origin, 0);

      BlockIgnoreMode ignoreMode = (BlockIgnoreMode)this.blockIgnore.atx();
      Set<BlockPos> enemyPositions = (ignoreMode == BlockIgnoreMode.Enemy || ignoreMode == BlockIgnoreMode.Both)
         ? this.collectEnemyPositions()
         : Collections.emptySet();

      positions.removeIf(pos -> {
         if (this.isIgnoredBlockPosition(pos, enemyPositions)) {
            return true;
         }
         if ((Boolean)this.firework.atx() && this.isTrackedFireworkPosition(fireworkPositions, pos)) {
            return true;
         }
         return WorldUtils.Nn(pos) > (Double)this.placeRange.atx() + 1.5;
      });

      LinkedHashSet<BlockPos> unique = new LinkedHashSet<>(positions);
      return new ArrayList<>(unique);
   }

   private BlockPos getPlacementOrigin() {
      if (!hasCollisionBelow(client.player)) {
         return BlockPos.ofFloored(client.player.getX(), client.player.getY(), client.player.getZ());
      }
      return WorldUtils.MX(client.player, false);
   }

   private List<BlockPos> collectPlacementPositions(List<Integer> visitedHashes, BlockPos anchor, int offsetY) {
      BlockState placementState = Blocks.OBSIDIAN.getDefaultState();
      List<BlockPos> placements = new ArrayList<>();
      visitedHashes.add(anchor.hashCode());

      for (Vec3d offset : this.getRelativePlacementOffsets(offsetY)) {
         BlockPos blockOffset = BlockPos.ofFloored(offset.x, offset.y, offset.z);
         BlockPos position = anchor.add(blockOffset);

         if ((Boolean)this.flatten.atx() && offset.y == -1.0 && this.shouldSkipFlattenPosition(position)) {
            continue;
         }

         if ((Boolean)this.cover.atx() && offset.y == this.getPlayerHeightInBlocks() && client.player.isCrawling()) {
            continue;
         }

         VoxelShape collisionShape = placementState.getCollisionShape((BlockView)client.world, BlockPos.ORIGIN, ShapeContext.absent());
         Box placementBounds = collisionShape.isEmpty()
            ? new Box(position)
            : collisionShape.getBoundingBox().offset(position);

         this.breakInstantlyMineableBlock(position);

         BlockState positionState = client.world.getBlockState(position);
         boolean occupied = !positionState.isReplaceable();

         if (occupied) {
            Box playerBounds = client.player.getBoundingBox();
            Box posBounds = new Box(position);
            if (!hasVolumeOverlap(playerBounds, posBounds)) {
               continue;
            }
         }

         Predicate<LivingEntity> blocksPlacement = entity -> {
            if (entity != client.player) {
               return hasVolumeOverlap(placementBounds, entity.getBoundingBox());
            }
            return hasVolumeOverlap(placementBounds, client.player.getBoundingBox());
         };

         List<LivingEntity> blockingEntities = client.world.getEntitiesByClass(LivingEntity.class, placementBounds, blocksPlacement);
         if (!blockingEntities.isEmpty()) {
            int posHash = position.hashCode();
            if (!visitedHashes.contains(posHash) && offset.y == offsetY) {
               placements.addAll(this.collectPlacementPositions(visitedHashes, position, offsetY));
               continue;
            }
         }

         if (!occupied) {
            double range = (Double)this.placeRange.atx();
            if (PlacementUtils.Fk(position, range) == null && !(Boolean)this.airPlace.atx()) {
               List<?> supportList = PlacementUtils.Fs(position, range, 2);
               if (supportList != null && !supportList.isEmpty()) {
                  for (Object obj : supportList) {
                     if (obj instanceof PosNeedPlaceSide side) {
                        placements.add(side.getPos());
                     }
                  }
               } else {
                  BlockPos supportPos = PlacementUtils.Fu(position, range);
                  if (supportPos != null) {
                     placements.add(supportPos);
                  }
               }
            }
            placements.add(position);
         }
      }

      return placements;
   }

   private List<Vec3d> getRelativePlacementOffsets(int offsetY) {
      List<Vec3d> offsets = new ArrayList<>(List.of(
         new Vec3d(-1.0, offsetY, 0.0),
         new Vec3d(1.0, offsetY, 0.0),
         new Vec3d(0.0, offsetY, 1.0),
         new Vec3d(0.0, offsetY, -1.0)
      ));

      if (this.nearbyCrystalCount > 3 && (Boolean)this.smartFace.atx()) {
         List<Vec3d> raised = new ArrayList<>();
         for (Vec3d off : offsets) {
            raised.add(off.add(0.0, 1.0, 0.0));
         }
         offsets.addAll(raised);
      }

      if ((Boolean)this.flatten.atx()) {
         offsets.add(new Vec3d(0.0, offsetY - 1, 0.0));
      }

      if ((Boolean)this.cover.atx()) {
         offsets.add(new Vec3d(0.0, offsetY + this.getPlayerHeightInBlocks(), 0.0));
      }

      return offsets;
   }

   private void sortPlacementPositions(List<BlockPos> positions) {
      float playerYaw = client.player.getYaw();
      positions.sort(Comparator.comparingDouble(pos -> this.getPlacementPriority(playerYaw, pos)));
   }

   private float getPlacementPriority(float yaw, BlockPos position) {
      BlockPos playerBlockPos = WorldUtils.MX(client.player, false);
      if (position.getY() == playerBlockPos.getY() && this.hasNontrivialSurroundCollision(client.player)) {
         return (float)playerBlockPos.getSquaredDistance(position);
      }
      return this.getYawPlacementCost(yaw, position);
   }

   private float getYawPlacementCost(float yaw, BlockPos position) {
      float targetYaw = RotationUtils.nM(position.toCenterPos())[0];
      float yawDiff = Math.abs(MathHelper.wrapDegrees(yaw - targetYaw));
      return yawDiff + position.getY() * 0.001F;
   }

   private boolean hasNontrivialSurroundCollision(LivingEntity entity) {
      for (Object obj : WorldUtils.MZ(entity.getPos())) {
         BlockPos pos = (BlockPos)obj;
         BlockState state = client.world.getBlockState(pos);
         VoxelShape shape = state.getCollisionShape((BlockView)client.world, BlockPos.ORIGIN, ShapeContext.absent());
         if (!shape.isEmpty()) {
            Box bounds = shape.getBoundingBox();
            if (bounds.getLengthX() != 1.0 || bounds.getLengthY() != 1.0 || bounds.getLengthZ() != 1.0) {
               return true;
            }
         }
      }
      return false;
   }

   private void breakInstantlyMineableBlock(BlockPos blockPos) {
      BlockState state = client.world.getBlockState(blockPos);
      if (!state.isReplaceable() && state.getHardness((BlockView)client.world, blockPos) == 0.0F) {
         Managers.serverManager.iO('\uf560', new PlayerActionC2SPacket(Action.START_DESTROY_BLOCK, blockPos, Direction.DOWN));
         Managers.serverManager.iO('\uf560', new PlayerActionC2SPacket(Action.STOP_DESTROY_BLOCK, blockPos, Direction.DOWN));
      }
   }

   private boolean shouldSkipFlattenPosition(BlockPos position) {
      if (isInHole() && !client.player.isOnGround()) {
         return true;
      }
      if (client.player.isCrawling() && !Managers.serverManager.iY()) {
         return true;
      }
      return Managers.breakManager.Rx(position);
   }

   private int getPlayerHeightInBlocks() {
      return (int)Math.ceil(client.player.getHeight());
   }

   private boolean isIgnoredMiningPosition(BlockPos position) {
      BlockPosBoxMultitask speedMine = BlockPosBoxMultitask.alv();
      if (speedMine == null || !speedMine.awg()) {
         return false;
      }
      BlockPos miningPos = speedMine.alG();
      return miningPos != null && miningPos.equals(position);
   }

   private boolean isIgnoredBlockPosition(BlockPos position, Set<BlockPos> enemyPositions) {
      return switch ((BlockIgnoreMode)this.blockIgnore.atx()) {
         case None -> false;
         case Mining -> this.isIgnoredMiningPosition(position);
         case Enemy -> enemyPositions.contains(position);
         case Both -> this.isIgnoredMiningPosition(position) || enemyPositions.contains(position);
      };
   }

   private Set<BlockPos> collectEnemyPositions() {
      Set<BlockPos> positions = new HashSet<>();
      for (PlayerEntity player : client.world.getPlayers()) {
         if (!player.isAlive() || player == client.player || player.distanceTo(client.player) > 4.0F || Managers.friendManager.awr(player)) {
            continue;
         }
         for (Object obj : WorldUtils.MZ(player.getPos())) {
            BlockPos occupied = (BlockPos)obj;
            BlockState state = client.world.getBlockState(occupied);
            if (state.isAir() || state.isReplaceable()) {
               for (Direction dir : BoxUtils.b) {
                  positions.add(occupied.offset(dir));
               }
            }
         }
      }
      return positions;
   }

   private void countNearbyCrystals() {
      Set<BlockPos> surroundPositions = getSurroundPositions(client.player);
      for (Entity entity : client.world.getEntities()) {
         if (entity instanceof EndCrystalEntity) {
            if (surroundPositions.contains(entity.getBlockPos().down())) {
               this.nearbyCrystalCount++;
            }
         }
      }
   }

   public static boolean centerPlayer() {
      if (client.player == null || client.world == null || !client.player.isOnGround() || isInHole()) {
         return false;
      }

      Vec3d originalPos = client.player.getPos();
      Vec3d centerPos = new Vec3d(
         Math.floor(client.player.getX()) + 0.5,
         client.player.getY(),
         Math.floor(client.player.getZ()) + 0.5
      );
      Vec3d delta = centerPos.subtract(originalPos);
      double distance = delta.length();
      if (distance <= 0.01) {
         return true;
      }

      double maxStep = 0.2873 + 0.02;
      if (distance > maxStep) {
         centerPos = originalPos.add(delta.multiply(maxStep / distance));
      }

      client.player.setPosition(centerPos.x, centerPos.y, centerPos.z);
      client.player.networkHandler.sendPacket(
         new PlayerMoveC2SPacket.PositionAndOnGround(centerPos.x, centerPos.y, centerPos.z, client.player.isOnGround())
      );
      return originalPos.distanceTo(centerPos) <= 0.01;
   }

   public static boolean isInHole() {
      if (client.player == null || client.world == null) {
         return false;
      }
      List<?> occupied = WorldUtils.MZ(client.player.getPos());
      if (occupied.isEmpty()) {
         return false;
      }
      for (Object obj : occupied) {
         BlockPos pos = (BlockPos)obj;
         if (!BlockUtils.TP(pos.down()) && !BlockUtils.TR(pos.down())) {
            return false;
         }
         for (Direction dir : BoxUtils.b) {
            BlockPos neighbor = pos.offset(dir);
            if (!occupied.contains(neighbor) && !BlockUtils.TP(neighbor) && !BlockUtils.TR(neighbor)) {
               return false;
            }
         }
      }
      return true;
   }

   private static Set<BlockPos> getSurroundPositions(LivingEntity entity) {
      Set<BlockPos> result = new HashSet<>();
      List<?> occupied = WorldUtils.MZ(entity.getPos());
      for (Object obj : occupied) {
         BlockPos pos = (BlockPos)obj;
         for (Direction dir : BoxUtils.b) {
            BlockPos neighbor = pos.offset(dir);
            if (!occupied.contains(neighbor)) {
               result.add(neighbor);
            }
         }
      }
      return result;
   }

   private static boolean hasCollisionBelow(PlayerEntity player) {
      Box belowBox = player.getBoundingBox().offset(0.0, -0.5, 0.0);
      return client.world.getBlockCollisions(player, belowBox).iterator().hasNext();
   }

   private static boolean hasVolumeOverlap(Box a, Box b) {
      return a.minX < b.maxX && a.maxX > b.minX
         && a.minY < b.maxY && a.maxY > b.minY
         && a.minZ < b.maxZ && a.maxZ > b.minZ;
   }

   private static Set<BlockPos> getFireworkPositions() {
      Set<BlockPos> positions = new HashSet<>();
      if (client.world != null) {
         for (Entity entity : client.world.getEntities()) {
            if (entity instanceof FireworkRocketEntity) {
               positions.add(entity.getBlockPos());
            }
         }
      }
      return positions;
   }

   private void processFireworks() {
      long now = System.currentTimeMillis();
      this.pruneSpawnHistory(now);
      BlockPos targetPos = this.selectFireworkPosition(now);
      if (targetPos == null) {
         return;
      }

      double range = (Double)this.placeRange.atx();
      Direction face = PlacementUtils.Fk(targetPos, range);
      if (face == null && !(Boolean)this.airPlace.atx()) {
         return;
      }

      StackSlotHelper rocketSlot = new StackSlotHelper(Items.FIREWORK_ROCKET, (SwapMode)this.swapAction.atx()).LK();
      if (!rocketSlot.LL()) {
         return;
      }

      int prevSlot = Managers.inventoryTracker.JS();
      rocketSlot.LO(prevSlot);
      try {
         if (face != null) {
            PlacementUtils.Fd(targetPos, face, Hand.MAIN_HAND, PlacementUtils.p, (Boolean)this.rotate.atx());
         } else {
            Direction airDir = PlacementUtils.Fi(targetPos, range);
            if (airDir != null) {
               PlacementUtils.Fc(targetPos, airDir, Hand.MAIN_HAND, PlacementUtils.p, (Boolean)this.rotate.atx());
            }
         }
         this.pendingFireworks.put(targetPos, new PendingFirework(now, 20, targetPos));
      } finally {
         rocketSlot.LP(prevSlot);
      }
   }

   private BlockPos selectFireworkPosition(long now) {
      List<?> occupiedList = WorldUtils.MZ(client.player.getPos());
      Set<BlockPos> openPositions = new HashSet<>();
      for (Object obj : occupiedList) {
         BlockPos pos = (BlockPos)obj;
         if (client.world.isAir(pos)) {
            openPositions.add(pos);
         }
      }

      Set<BlockPos> surroundPositions = getSurroundPositions(client.player);
      Set<BlockPos> fireworkPositions = getFireworkPositions();
      boolean hasThreatened = false;

      for (BlockPos pos : surroundPositions) {
         if (this.hasCoveredAirBlock(pos) && this.isThreatenedPosition(pos, now)) {
            hasThreatened = true;
            break;
         }
      }

      int latency = Managers.serverManager.iS();
      long retryDelay = latency + 50L;

      for (BlockPos candidate : surroundPositions) {
         if (this.hasCoveredAirBlock(candidate) && this.hasHorizontalNeighbor(candidate, openPositions)) {
            BlockPos below = candidate.down();
            if (!BlockUtils.TP(below) && !BlockUtils.TR(below)) {
               continue;
            }
            boolean threatened = this.isThreatenedPosition(candidate, now);
            if (!hasThreatened || threatened) {
               PendingFirework pending = this.pendingFireworks.get(candidate);
               if (pending == null) {
                  if (threatened && !fireworkPositions.contains(candidate)) {
                     return candidate;
                  }
               } else {
                  long expiryTime = pending.sentAtMillis() + pending.durationTicks() * 50L;
                  boolean ready = now >= expiryTime || !fireworkPositions.contains(candidate);
                  if (ready && now > pending.sentAtMillis() + retryDelay) {
                     return candidate;
                  }
               }
            }
         }
      }

      return null;
   }

   private boolean hasHorizontalNeighbor(BlockPos position, Iterable<BlockPos> positions) {
      for (BlockPos neighbor : positions) {
         if (neighbor.getManhattanDistance(position) == 1 && position.getY() == neighbor.getY()) {
            return true;
         }
      }
      return false;
   }

   private boolean hasCoveredAirBlock(BlockPos position) {
      BlockState state = client.world.getBlockState(position);
      if (state.isReplaceable()) {
         BlockState above = client.world.getBlockState(position.up());
         return !above.isReplaceable();
      }
      return false;
   }

   private boolean isThreatenedPosition(BlockPos position, long now) {
      Deque<Long> spawnTimes = this.itemSpawnTimes.get(position);
      if (spawnTimes != null) {
         this.pruneSpawnTimes(spawnTimes, now);
         if (spawnTimes.size() >= 2) {
            return true;
         }
      }
      PlayerBlockPosHelper breakHelper = Managers.breakManager.Rt(position);
      return breakHelper != null && (breakHelper.MU() > 0.9 || breakHelper.f);
   }

   private boolean isTrackedFireworkPosition(Set<BlockPos> positions, BlockPos position) {
      long retryDelay = Managers.serverManager.iS() + 50L;
      PendingFirework pending = this.pendingFireworks.get(position);
      if (pending != null) {
         if (positions.contains(position)) {
            return true;
         }
         if (System.currentTimeMillis() < pending.sentAtMillis() + retryDelay) {
            return true;
         }
      }
      return positions.contains(position);
   }

   private void pruneSpawnTimes(Deque<Long> times, long now) {
      Long oldest;
      while ((oldest = times.peekFirst()) != null) {
         if (now - oldest > 500L) {
            times.pollFirst();
         } else {
            break;
         }
      }
   }

   private void pruneSpawnHistory(long now) {
      this.itemSpawnTimes.entrySet().removeIf(entry -> {
         this.pruneSpawnTimes(entry.getValue(), now);
         return entry.getValue().isEmpty();
      });
   }

   public enum BlockIgnoreMode {
      None,
      Mining,
      Enemy,
      Both
   }

   public enum SequentialMode {
      None,
      Strict,
      Strong
   }

   private record PendingFirework(long sentAtMillis, int durationTicks, BlockPos position) {
   }
}
