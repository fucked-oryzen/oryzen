package pw.hachimi.client.module.combat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.BundleS2CPacket;
import net.minecraft.network.packet.s2c.play.DeathMessageS2CPacket;
import net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRespawnS2CPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import pw.hachimi.client.event.TickEntitiesPreEvent;
import pw.hachimi.client.event.network.ChannelRead0Event;
import pw.hachimi.client.manager.Managers;
import pw.hachimi.client.model.player.SwapMode;
import pw.hachimi.client.module.ModuleCategory;
import pw.hachimi.client.module.Multitask;
import pw.hachimi.client.module.exploit.Blink;
import pw.hachimi.client.setting.BooleanSetting;
import pw.hachimi.client.setting.EnumSetting;
import pw.hachimi.client.setting.NumberSetting;
import pw.hachimi.client.setting.Setting;
import pw.hachimi.client.utils.render.WorldUtils;
import pw.hachimi.client.utils.world.BlockPosBlockItemHelper;
import pw.hachimi.client.utils.world.CollisionUtils;
import pw.hachimi.client.utils.world.PlacementUtils;
import pw.hachimi.eventbus.annotation.EventListener;

public class SelfTrap extends Multitask {
   private static SelfTrap INSTANCE;

   Setting delay = this.registerSetting(new NumberSetting("Delay", "Delay, in ms, between placements", 0, 50, 250));
   Setting bpt = this.registerSetting(new NumberSetting("BPT", "Blocks placed per tick", 1, 8, 9));
   Setting swapAction = this.registerSetting(new EnumSetting("SwapAction", "Decide which swap mode to use", SwapMode.Hotbar, SwapMode.values()));
   Setting placeRange = this.registerSetting(new NumberSetting("PlaceRange", "The distance of your block reach", 0.0, 4.5, 6.0));
   Setting airPlace = this.registerSetting(new BooleanSetting("AirPlace", "Place blocks in air without support", false));
   Setting rotate = this.registerSetting(new BooleanSetting("Rotate", "Rotate towards placement positions", false));
   Setting attack = this.registerSetting(new BooleanSetting("Attack", "Break crystals blocking trap positions", true));
   Setting breakRange = this.registerSetting(new NumberSetting("BreakRange", "The distance of your entity reach", 0.0, 3.0, 6.0));
   Setting sequential = this.registerSetting(new BooleanSetting("Sequential", "Place immediately on block updates", false));
   Setting head = this.registerSetting(new BooleanSetting("Head", "Place a block above your head", true));
   Setting face = this.registerSetting(new BooleanSetting("Face", "Place blocks around your face", true));
   Setting legs = this.registerSetting(new BooleanSetting("Legs", "Place blocks around your legs", false));
   Setting antiStep = this.registerSetting(new BooleanSetting("AntiStep", "Place an extra block on top of head", false));
   Setting onlyObby = this.registerSetting(new BooleanSetting("OnlyObby", "Use only obsidian for placement", false));
   Setting onlyHole = this.registerSetting(new BooleanSetting("OnlyHole", "Only trap while standing in a hole", false));
   Setting onlyStanding = this.registerSetting(new BooleanSetting("OnlyStanding", "Only trap when standing upright", false));
   Setting smart = this.registerSetting(new BooleanSetting("Smart", "Only trap when an enemy is nearby", false));
   Setting enemyRange = this.registerSetting(new NumberSetting("EnemyRange", "Maximum distance to enemy for Smart mode", 1.0, 3.0, 6.0, this::isEnemyRangeVisible));
   Setting complete = this.registerSetting(new BooleanSetting("Complete", "Disable when trap is complete", false));
   Setting jumpDisable = this.registerSetting(new BooleanSetting("Jump", "Disable when jumping", true));
   Setting rubberBandDisable = this.registerSetting(new BooleanSetting("RubberBand", "Disable on server position setback", false));
   Setting heightDisable = this.registerSetting(new BooleanSetting("Height", "Disable when height changes significantly", false));

   private long lastPlaceTime;
   private double placementBaselineY;
   private boolean sequentialHandled;
   private int placementsThisCycle;
   private boolean placedThisCycle;

   public SelfTrap() {
      super("SelfTrap", "Covers you with blocks.", ModuleCategory.COMBAT, 150);
      INSTANCE = this;
   }

   public static SelfTrap Zf() {
      return INSTANCE;
   }

   private Boolean isEnemyRangeVisible() {
      return (Boolean)this.smart.atx();
   }

   @Override
   public void awd() {
      this.placementsThisCycle = 0;
      this.sequentialHandled = false;
      if (client.player != null) {
         this.placementBaselineY = client.player.getY();
      }
   }

   @EventListener
   private void onTick(TickEntitiesPreEvent event) {
      if (client.player == null || client.world == null) {
         return;
      }

      if (this.checkAutoDisable()) {
         return;
      }

      this.sequentialHandled = false;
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
         this.placementBaselineY = posPacket.getY();
         if (playerPos.squaredDistanceTo(packetPos) >= 1.0 && (Boolean)this.rubberBandDisable.atx()) {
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

      if (packet instanceof BlockUpdateS2CPacket && (Boolean)this.sequential.atx() && !this.sequentialHandled) {
         client.execute(() -> {
            if (client.player != null && client.world != null && this.awg()) {
               this.runPlacementCycle(false);
               this.sequentialHandled = this.placedThisCycle;
            }
         });
      }

      if (packet instanceof EntitySpawnS2CPacket spawnPacket && spawnPacket.getEntityType() == EntityType.END_CRYSTAL && (Boolean)this.attack.atx()) {
         client.execute(() -> {
            if (client.player != null && client.world != null && this.awg()) {
               Entity crystal = client.world.getEntityById(spawnPacket.getEntityId());
               if (crystal instanceof EndCrystalEntity) {
                  List<BlockPos> candidates = this.getPlacementPositions();
                  Box crystalBox = crystal.getBoundingBox();
                  for (BlockPos candidate : candidates) {
                     if (crystalBox.intersects(new Box(candidate))) {
                        PlacementUtils.Fp(crystal, (Double)this.breakRange.atx(), (Boolean)this.rotate.atx());
                        this.placePositions(candidates, false);
                        break;
                     }
                  }
               }
            }
         });
      }
   }

   private boolean checkAutoDisable() {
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
      if (client.player.isSpectator() || !client.player.isAlive() || client.player.isSleeping()) {
         return;
      }
      if (Blink.bm()) {
         return;
      }
      if (!(Boolean)this.breakSetting.atx() && client.player.isUsingItem()) {
         return;
      }

      long delayMs = ((Number)this.delay.atx()).longValue();
      if (System.currentTimeMillis() - this.lastPlaceTime < delayMs) {
         return;
      }

      List<BlockPos> candidates = this.getPlacementPositions();
      if (candidates.isEmpty()) {
         if ((Boolean)this.complete.atx()) {
            this.awc();
         }
         return;
      }

      this.sortPlacementPositions(candidates);
      this.placementsThisCycle = 0;
      this.placePositions(candidates, tickActive);
   }

   private void placePositions(List<BlockPos> positions, boolean tickActive) {
      if (positions.isEmpty()) {
         if ((Boolean)this.complete.atx()) {
            this.awc();
         }
         return;
      }

      int limit = tickActive ? ((Number)this.bpt.atx()).intValue() : 1;
      List<Block> allowedBlocks = this.getPlacementBlocks();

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
      if ((Boolean)this.onlyStanding.atx() && client.player.getHeight() < 1.0F) {
         return Collections.emptyList();
      }
      if ((Boolean)this.smart.atx() && this.findNearestEnemy() == null) {
         return Collections.emptyList();
      }
      if ((Boolean)this.onlyHole.atx() && !FeetPlace.isInHole()) {
         return Collections.emptyList();
      }

      Vec3d targetPos = client.player.getPos();
      List<BlockPos> positions;
      try {
         positions = this.collectTrapPositions(new ArrayList<>(), BlockPos.ofFloored(targetPos.x, targetPos.y, targetPos.z), 0);
      } catch (Throwable t) {
         return Collections.emptyList();
      }

      positions.removeIf(this::shouldSkipPlacement);
      positions.removeIf(this::shouldSkipUnsupportedPlacement);

      Optional<BlockPos> topPriority = positions.stream()
         .filter(this::isInsideTargetTopBounds)
         .findFirst();
      if (topPriority.isPresent()) {
         BlockPos priorityPos = topPriority.get();
         positions.remove(priorityPos);
         positions.add(0, priorityPos);
      }

      LinkedHashSet<BlockPos> unique = new LinkedHashSet<>(positions);
      return new ArrayList<>(unique);
   }

   private List<BlockPos> collectTrapPositions(List<Integer> visitedHashes, BlockPos origin, int baseYOffset) {
      List<BlockPos> positions = new ArrayList<>();
      visitedHashes.add(origin.hashCode());

      float targetHeight = client.player.getHeight();
      for (Vec3d offset : this.collectTargetOffsets(origin, baseYOffset, targetHeight)) {
         int ox = (int)offset.x;
         int oy = (int)offset.y;
         int oz = (int)offset.z;
         BlockPos candidatePos = origin.add(ox, oy, oz);
         boolean solidCandidate = !client.world.getBlockState(candidatePos).isReplaceable();
         if (solidCandidate) {
            Box targetBounds = client.player.getBoundingBox();
            Box candidateBounds = new Box(candidatePos);
            if (!hasVolumeOverlap(targetBounds, candidateBounds) || offset.y != 0.0) {
               continue;
            }
         }

         Box collisionBounds = new Box(candidatePos);
         if (!client.world.getEntitiesByClass(PlayerEntity.class, collisionBounds, e -> true).isEmpty()) {
            int candidateHash = candidatePos.hashCode();
            if (!visitedHashes.contains(candidateHash) && offset.y == 0.0) {
               positions.addAll(this.collectTrapPositions(visitedHashes, candidatePos, baseYOffset));
               continue;
            }
         }

         if (this.findSupportDirection(candidatePos, positions) == null && !(Boolean)this.airPlace.atx()) {
            BlockPos supportNeighbor = this.findSupportNeighbor(candidatePos, positions);
            if (supportNeighbor != null) {
               positions.add(supportNeighbor);
            }
         }

         positions.add(candidatePos);
      }

      if (!this.isHeadOnly() && !(Boolean)this.legs.atx() && targetHeight > 1.0F) {
         int playerY = (int)Math.floor(client.player.getY());
         positions.removeIf(pos -> pos.getY() == playerY);
      }

      positions.remove(origin);
      return positions;
   }

   private List<Vec3d> collectTargetOffsets(BlockPos targetPos, int baseYOffset, float targetHeight) {
      List<Vec3d> offsets = new ArrayList<>();
      double range = (Double)this.placeRange.atx();

      if (this.isHeadOnly()) {
         offsets.add(new Vec3d(0.0, baseYOffset + targetHeight + 1.0F, 0.0));
         List<Vec3d> baseOffsets = this.collectBaseOffsets(baseYOffset, targetHeight);
         if (!baseOffsets.isEmpty()) {
            Vec3d headOffset = baseOffsets.get(0);
            if (!(Boolean)this.airPlace.atx()) {
               BlockPos headNeighborPos = BlockPos.ofFloored(headOffset.x, headOffset.y, headOffset.z).add(targetPos);
               if (client.world.getBlockState(headNeighborPos).isReplaceable()) {
                  if (PlacementUtils.Fk(headNeighborPos, range) == null) {
                     if (headOffset.y > baseYOffset) {
                        offsets.add(new Vec3d(-1.0, baseYOffset + 1, 0.0));
                     } else {
                        offsets.add(new Vec3d(-1.0, baseYOffset, 0.0));
                     }
                  }
               }
            }
         }
      } else if ((Boolean)this.head.atx()) {
         offsets.add(new Vec3d(0.0, baseYOffset + targetHeight + 1.0F, 0.0));
      }

      for (Vec3d sideOffset : this.collectBaseOffsets(baseYOffset, targetHeight)) {
         if (sideOffset.y <= targetHeight) {
            if (!(Boolean)this.face.atx() && sideOffset.y > baseYOffset) {
               continue;
            }
            offsets.add(sideOffset);
         }
      }

      if ((Boolean)this.antiStep.atx()) {
         offsets.add(new Vec3d(0.0, baseYOffset + targetHeight + 2.0F, 0.0));
      }

      return offsets;
   }

   private List<Vec3d> collectBaseOffsets(int baseYOffset, float targetHeight) {
      return Arrays.asList(
         new Vec3d(0.0, baseYOffset + targetHeight + 1.0F, 0.0),
         new Vec3d(1.0, baseYOffset, 0.0),
         new Vec3d(0.0, baseYOffset, 1.0),
         new Vec3d(0.0, baseYOffset, -1.0),
         new Vec3d(-1.0, baseYOffset, 0.0),
         new Vec3d(1.0, baseYOffset + 1, 0.0),
         new Vec3d(0.0, baseYOffset + 1, 1.0),
         new Vec3d(0.0, baseYOffset + 1, -1.0),
         new Vec3d(-1.0, baseYOffset + 1, 0.0)
      );
   }

   private boolean isHeadOnly() {
      return (Boolean)this.head.atx() && !(Boolean)this.face.atx();
   }

   private Direction findSupportDirection(BlockPos blockPos, List<BlockPos> plannedPositions) {
      for (Direction direction : Direction.values()) {
         BlockPos neighborPos = blockPos.offset(direction);
         if (!client.world.getBlockState(neighborPos).isReplaceable() || plannedPositions.contains(neighborPos)) {
            return direction;
         }
      }
      return null;
   }

   private BlockPos findSupportNeighbor(BlockPos blockPos, List<BlockPos> plannedPositions) {
      return Arrays.stream(Direction.values())
         .map(blockPos::offset)
         .sorted(Comparator.comparingInt(BlockPos::getY))
         .filter(neighborPos -> this.findSupportDirection(neighborPos, plannedPositions) != null && CollisionUtils.aiD(neighborPos))
         .findFirst()
         .orElse(null);
   }

   private boolean shouldSkipPlacement(BlockPos blockPos) {
      double distance = client.player.getEyePos().distanceTo(blockPos.toCenterPos());
      if (distance > (Double)this.placeRange.atx()) {
         return true;
      }

      if (!(Boolean)this.legs.atx() && client.player.getHeight() > 1.0F) {
         if (blockPos.getY() == client.player.getBlockPos().getY()) {
            BlockPos abovePos = blockPos.up();
            if (!client.world.getBlockState(abovePos).isReplaceable()) {
               return true;
            }
         }
      }

      return false;
   }

   private boolean shouldSkipUnsupportedPlacement(BlockPos blockPos) {
      if (!CollisionUtils.aiD(blockPos)) {
         return true;
      }
      if ((Boolean)this.airPlace.atx()) {
         return false;
      }
      return PlacementUtils.Fk(blockPos, (Double)this.placeRange.atx()) == null;
   }

   private boolean isInsideTargetTopBounds(BlockPos blockPos) {
      double topY = Math.ceil(client.player.getY() + client.player.getHeight());
      double minY = topY + 1.0;
      double maxY = minY + 1.0;
      Box pBox = client.player.getBoundingBox();
      Box topBounds = new Box(pBox.minX, minY, pBox.minZ, pBox.maxX, maxY, pBox.maxZ);
      return topBounds.contains(blockPos.toCenterPos());
   }

   private void sortPlacementPositions(List<BlockPos> positions) {
      positions.sort(Comparator.comparingInt((BlockPos pos) -> -pos.getY()));
   }

   private Entity findNearestEnemy() {
      double maxRange = (Double)this.enemyRange.atx();
      return client.world.getPlayers().stream()
         .filter(candidate -> {
            if (candidate == client.player || !candidate.isAlive() || candidate.isSpectator()) {
               return false;
            }
            if (client.player.distanceTo(candidate) > maxRange) {
               return false;
            }
            return !Managers.friendManager.awr(candidate);
         })
         .min(Comparator.comparingDouble(candidate -> client.player.squaredDistanceTo(candidate)))
         .orElse(null);
   }

   private static boolean hasVolumeOverlap(Box a, Box b) {
      return a.minX < b.maxX && a.maxX > b.minX
         && a.minY < b.maxY && a.maxY > b.minY
         && a.minZ < b.maxZ && a.maxZ > b.minZ;
   }
}
