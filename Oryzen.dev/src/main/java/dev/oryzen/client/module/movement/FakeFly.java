package pw.hachimi.client.module.movement;

import java.util.Iterator;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.projectile.FireworkRocketEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.ElytraItem;
import net.minecraft.item.FireworkRocketItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket.Mode;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import pw.hachimi.client.event.EventPhase;
import pw.hachimi.client.event.TickEntitiesPreEvent;
import pw.hachimi.client.event.TickEvent4;
import pw.hachimi.client.event.TickPreEvent;
import pw.hachimi.client.event.Tick_PreEvent;
import pw.hachimi.client.event.UnknownEvent7;
import pw.hachimi.client.event.movement.TravelHeadEvent;
import pw.hachimi.client.manager.Managers;
import pw.hachimi.client.manager.MovementTracker;
import pw.hachimi.client.manager.ServerManager;
import pw.hachimi.client.mixin.FireworkRocketEntityMixin;
import pw.hachimi.client.model.movement.FakeFlyOption;
import pw.hachimi.client.model.movement.FakeFlyTickableForceMode;
import pw.hachimi.client.module.ClientModule;
import pw.hachimi.client.module.ModuleCategory;
import pw.hachimi.client.module.combat.AutoSpear;
import pw.hachimi.client.module.player.Freecam;
import pw.hachimi.client.setting.BooleanSetting;
import pw.hachimi.client.setting.EnumSetting;
import pw.hachimi.client.setting.NumberSetting;
import pw.hachimi.client.setting.Setting;
import pw.hachimi.client.utils.StopwatchImpl;
import pw.hachimi.client.utils.movement.UnidentifiedHelper21;
import pw.hachimi.eventbus.annotation.EventListener;

public class FakeFly extends ClientModule {
   private static FakeFly fakeFly;
   private final Setting mode = this.registerSetting(new EnumSetting("Mode", "mode.", FakeFlyOption.a_, FakeFlyOption.values()));
   Setting swapAlternative = this.registerSetting(new BooleanSetting("SwapAlternative", "Uses inventory swap for swapping", true));
   Setting autoBoost = this.registerSetting(new BooleanSetting("AutoBoost", "Auto release firework when you flying", true));
   Setting grimFix = this.registerSetting(new BooleanSetting("GrimFix", "Fix sneak state (useless)", false));
   Setting rocketDelay = this.registerSetting(new NumberSetting("RocketDelay", "Delay for release rocket", 0.0F, 0.5F, 5.0F, this::isRocketDelayVisible));
   Setting rotate = this.registerSetting(new BooleanSetting("Rotate", "Rotates the player when moving", true));
   Setting pitch = this.registerSetting(new NumberSetting("Pitch", "Pitch", -90.0F, 0.0F, 90.0F, this::isPitchVisible));
   Setting freeze = this.registerSetting(new EnumSetting("Freeze", "Freeze when not moving", FakeFlyTickableForceMode.Tickable, FakeFlyTickableForceMode.values()));
   Setting time = this.registerSetting(new NumberSetting("Time", "Time to tick", 0, 1000, 5000));
   Setting autoJump = this.registerSetting(new BooleanSetting("AutoJump", "I dont know.", true));
   Setting highPriority = this.registerSetting(new BooleanSetting("HighPriority", "Rotation priority.", true, this::isHighPriorityVisible));
   private final StopwatchImpl stopwatchImpl = new StopwatchImpl();
   private final StopwatchImpl stopwatchImpl2 = new StopwatchImpl();
   private final StopwatchImpl stopwatchImpl3 = new StopwatchImpl();
   float p;
   float q;
   boolean r;
   boolean forceBoost;
   public boolean didSwapThisTick;
   public long lastChestSwapTime;
   public static boolean bs;

   public FakeFly() {
      super("FakeFly", "", ModuleCategory.MOVEMENT);
      fakeFly = this;
   }

   public static FakeFly qr() {
      return fakeFly;
   }

   public void qC() {
      this.forceBoost = true;
   }

   public boolean qD() {
      return this.qz();
   }

   @EventListener
   public void onTickEvent4(TickEvent4 tickEvent4) {
      tickEvent4.aim();
   }

   @Override
   public String hy() {
      return ((FakeFlyOption)this.mode.atx()).name();
   }

   @Override
   protected void awd() {
      if (client.player != null) {
         this.r = false;
         this.p = client.player.getYaw();
         this.q = client.player.getPitch();
         this.lastChestSwapTime = System.currentTimeMillis();
         this.ensureChestplateEquipped();
      }
   }

   @Override
   public void awe() {
      this.forceBoost = false;
      this.lastChestSwapTime = System.currentTimeMillis();
      if (client.player != null) {
         this.ensureChestplateEquipped();
      }
   }

   private int getSafeSwapHotbarButton() {
      int selected = Managers.inventoryTracker.JS();
      if (client.player != null) {
         for (int hb = 8; hb >= 0; hb--) {
            if (hb != selected) {
               ItemStack s = client.player.getInventory().getStack(hb);
               if (!(s.getItem() instanceof FireworkRocketItem) && !(s.getItem() instanceof ElytraItem)) {
                  return hb;
               }
            }
         }
         for (int hb = 8; hb >= 0; hb--) {
            if (hb != selected) {
               return hb;
            }
         }
      }
      return selected == 8 ? 7 : 8;
   }

   private int findBestChestplateSlot() {
      if (client.player == null) {
         return -1;
      }
      int bestSlot = -1;
      int bestProt = -1;
      float bestToughness = -1.0F;
      PlayerInventory inv = client.player.getInventory();
      for (int i = 0; i < 36; i++) {
         ItemStack stack = inv.getStack(i);
         if (!stack.isEmpty() && stack.getItem() instanceof ArmorItem armor && armor.getSlotType() == EquipmentSlot.CHEST) {
            ArmorMaterial mat = (ArmorMaterial)armor.getMaterial().value();
            int prot = mat.getProtection(armor.getType());
            float tough = mat.toughness();
            if (prot > bestProt || (prot == bestProt && tough > bestToughness)) {
               bestProt = prot;
               bestToughness = tough;
               bestSlot = i;
            }
         }
      }
      return bestSlot;
   }

   private int findElytraSlot() {
      if (client.player == null) {
         return -1;
      }
      PlayerInventory inv = client.player.getInventory();
      for (int i = 0; i < 36; i++) {
         ItemStack stack = inv.getStack(i);
         if (stack.getItem() instanceof ElytraItem && stack.getMaxDamage() - stack.getDamage() > 1) {
            return i;
         }
      }
      for (int i = 0; i < 36; i++) {
         ItemStack stack = inv.getStack(i);
         if (stack.getItem() instanceof ElytraItem) {
            return i;
         }
      }
      return -1;
   }

   public void ensureChestplateEquipped() {
      if (client.player == null || client.interactionManager == null) {
         return;
      }
      ItemStack equipped = client.player.getEquippedStack(EquipmentSlot.CHEST);
      if (equipped.getItem() instanceof ArmorItem armor && armor.getSlotType() == EquipmentSlot.CHEST) {
         return;
      }
      int chestSlot = this.findBestChestplateSlot();
      if (chestSlot != -1) {
         int syncId = client.player.playerScreenHandler.syncId;
         if (chestSlot < 9) {
            client.interactionManager.clickSlot(syncId, 6, chestSlot, SlotActionType.SWAP, (PlayerEntity)client.player);
         } else {
            int hb = this.getSafeSwapHotbarButton();
            client.interactionManager.clickSlot(syncId, chestSlot, hb, SlotActionType.SWAP, (PlayerEntity)client.player);
            client.interactionManager.clickSlot(syncId, 6, hb, SlotActionType.SWAP, (PlayerEntity)client.player);
            client.interactionManager.clickSlot(syncId, chestSlot, hb, SlotActionType.SWAP, (PlayerEntity)client.player);
         }
         this.didSwapThisTick = true;
         this.lastChestSwapTime = System.currentTimeMillis();
      }
   }

   @EventListener(priority = -999999)
   public void onTickPre(TickPreEvent tickPreEvent) {
      if (tickPreEvent.getEventPhase() == EventPhase.PRE) {
         label132: {
            label115: {
               label129: {
                  if (client.options.forwardKey.isPressed() && !client.options.backKey.isPressed()) {
                     if (client.options.backKey.isPressed() && !client.options.forwardKey.isPressed()) {
                     }
                  } else if (!client.options.backKey.isPressed() || client.options.forwardKey.isPressed()) {
                     if (!client.options.leftKey.isPressed() || client.options.rightKey.isPressed()) {
                        if (!client.options.rightKey.isPressed() || client.options.leftKey.isPressed()) {
                           boolean flag = client.options.jumpKey.isPressed();
                           boolean flag2 = client.options.sneakKey.isPressed();
                           if ((flag || flag2 || Follower.dM().dS() || AutoMace.getInstance().dS() || AutoSpear.hP()) && !Freecam.gP().awg()) {
                              this.r = false;
                              float f;
                              if (flag) {
                                 f = -89.0F;
                              } else if (flag2) {
                                 f = 89.0F;
                              } else {
                                 f = (Float)this.pitch.atx();
                              }

                              this.q = f;
                              break label132;
                           }

                           this.r = true;
                           break label132;
                        }
                        break label115;
                     }
                     break label129;
                  }

                  if (client.options.leftKey.isPressed() && !client.options.rightKey.isPressed()) {
                  }
               }

               if (client.options.rightKey.isPressed() && !client.options.leftKey.isPressed()) {
               }
            }

            boolean flag3 = client.options.jumpKey.isPressed();
            boolean flag4 = client.options.sneakKey.isPressed();
            if (!flag3 && !flag4) {
            }

            if (Freecam.gP().awg()) {
               this.r = true;
            } else {
               this.r = false;
               float f2;
               if (flag3) {
                  f2 = -89.0F;
               } else if (flag4) {
                  f2 = 89.0F;
               } else {
                  f2 = (Float)this.pitch.atx();
               }

               this.q = f2;
               if (flag3 || flag4) {
                  if (flag3) {
                     f2 = -45.0F;
                  } else {
                     f2 = 45.0F;
                  }

                  this.q = f2;
               }
            }

            this.p = Sprint.mD().mL(client.player.getYaw());
         }

         if ((Boolean)this.rotate.atx() && !Follower.dM().dS() && !AutoMace.getInstance().dS() && !AutoSpear.hP()) {
            if (this.r) {
               Managers.movementTracker.Mh(new UnidentifiedHelper21(50, this.p, this.q));
            } else {
               Managers.movementTracker.Mh(new UnidentifiedHelper21((Boolean)this.highPriority.atx() ? 99999 : 200, this.p, this.q));
            }
         }
      }
   }

   @EventListener(priority = -100)
   public void onTick_Pre(Tick_PreEvent tickPreEvent) {
      if ((Boolean)this.autoJump.atx() && client.player.isOnGround() && tickPreEvent.getEventPhase() == EventPhase.POST) {
         client.player.input.jumping = true;
      }
   }

   @EventListener
   public void onTravelHead(TravelHeadEvent travelHeadEvent) {
      if (!this.r
         || Follower.dM().dS()
         || AutoMace.getInstance().dS()
         || AutoSpear.hP()
         || this.freeze.atx() != FakeFlyTickableForceMode.Force
            && (this.freeze.atx() != FakeFlyTickableForceMode.Tickable || this.stopwatchImpl3.afq((Number)this.time.atx()))) {
         this.stopwatchImpl3.afr(29432, 5265492, (byte)40);
      } else {
         travelHeadEvent.aim();
      }
   }

   @EventListener
   public void qw(TickEntitiesPreEvent tickEntitiesPreEvent) {
      this.didSwapThisTick = false;
      if (client.player != null && client.world != null) {
         this.ensureChestplateEquipped();
         boolean followerMace = AutoMace.getInstance() != null && AutoMace.getInstance().isMaceMode();
         if ((Follower.dM() != null && Follower.dM().dS()) || (AutoMace.getInstance() != null && AutoMace.getInstance().dS())) {
            this.r = false;
            if (AutoMace.getInstance() != null && AutoMace.getInstance().shouldHoldFirework()) {
               this.ensureChestplateEquipped();
               return;
            }
         }

         EquipmentSlot equipmentSlot = EquipmentSlot.CHEST;
         ItemStack temp = client.player.getEquippedStack(equipmentSlot);
         Item item2 = Items.ELYTRA;
         if (!temp.isOf(item2)) {
            int n3 = this.findElytraSlot();
            boolean shouldBoost = ((Boolean)this.autoBoost.atx() || this.forceBoost || followerMace)
               && !this.qz()
               && (this.forceBoost || followerMace || this.stopwatchImpl2.afq((Float)this.rocketDelay.atx() * 1000.0F));
            if (n3 != -1
               && (
                  !client.player.isFallFlying()
                     || this.stopwatchImpl.afq(200) && shouldBoost
               )
               && !client.player.isOnGround()
               && !client.player.isTouchingWater()
               && !this.r) {
               this.stopwatchImpl.afr(29432, 5265492, (byte)40);
               int syncId = client.player.playerScreenHandler.syncId;
               int hb = this.getSafeSwapHotbarButton();
               if (n3 >= 9) {
                  client.interactionManager.clickSlot(syncId, n3, hb, SlotActionType.SWAP, (PlayerEntity)client.player);
                  client.interactionManager.clickSlot(syncId, 6, hb, SlotActionType.SWAP, (PlayerEntity)client.player);
               } else {
                  client.interactionManager.clickSlot(syncId, 6, n3, SlotActionType.SWAP, (PlayerEntity)client.player);
               }

               try {
                  ServerManager serverManager2 = Managers.serverManager;
                  ClientCommandC2SPacket clientCommandC2SPacket = new ClientCommandC2SPacket(client.player, Mode.START_FALL_FLYING);
                  serverManager2.iO('\uf560', clientCommandC2SPacket);
                  if ((Boolean)this.grimFix.atx() && !client.player.isSneaking()) {
                     ServerManager serverManager3 = Managers.serverManager;
                     clientCommandC2SPacket = new ClientCommandC2SPacket(client.player, Mode.PRESS_SHIFT_KEY);
                     serverManager3.iO('\uf560', clientCommandC2SPacket);
                     ServerManager serverManager4 = Managers.serverManager;
                     clientCommandC2SPacket = new ClientCommandC2SPacket(client.player, Mode.RELEASE_SHIFT_KEY);
                     serverManager4.iO('\uf560', clientCommandC2SPacket);
                  }

                  client.player.startFallFlying();
                  this.qx();
               } finally {
                  if (n3 >= 9) {
                     client.interactionManager.clickSlot(syncId, 6, hb, SlotActionType.SWAP, (PlayerEntity)client.player);
                     client.interactionManager.clickSlot(syncId, n3, hb, SlotActionType.SWAP, (PlayerEntity)client.player);
                  } else {
                     client.interactionManager.clickSlot(syncId, 6, n3, SlotActionType.SWAP, (PlayerEntity)client.player);
                  }
                  this.didSwapThisTick = true;
                  this.lastChestSwapTime = System.currentTimeMillis();
               }
            }
         } else if (!client.player.isFallFlying() && !client.player.isOnGround() && !client.player.isTouchingWater()) {
            ClientCommandC2SPacket clientCommandC2SPacket2 = new ClientCommandC2SPacket(client.player, Mode.START_FALL_FLYING);
            client.getNetworkHandler().sendPacket((Packet)clientCommandC2SPacket2);
            client.player.startFallFlying();
            this.qx();
         } else if (client.player.isFallFlying()) {
            this.qx();
         }

         this.ensureChestplateEquipped();
      }
   }

   private void qx() {
      boolean followerMace = AutoMace.getInstance() != null && AutoMace.getInstance().isMaceMode();
      if (((Boolean)this.autoBoost.atx() || this.forceBoost || followerMace)
         && !this.r
         && !this.qz()
         && (this.forceBoost || followerMace || this.stopwatchImpl2.afq((Float)this.rocketDelay.atx() * 1000.0F))) {
         this.forceBoost = false;
         int n = 0;
         if ((Boolean)this.swapAlternative.atx()) {
            if (client.player.getInventory().getStack(0).getItem() instanceof FireworkRocketItem) {
               n = Managers.inventoryTracker.JS();
               Managers.inventoryTracker.JF(0);
               Managers.serverManager.iQ(FakeFly::qB);
               Managers.inventoryTracker.JF(n);
               this.stopwatchImpl2.afr(29432, 5265492, (byte)40);
               return;
            }

            n++;
            byte b;
            if ((Boolean)this.swapAlternative.atx()) {
               b = 36;
            } else {
               b = 9;
            }

            if (n >= b) {
               return;
            }
         }

         byte b2;
         do {
            PlayerInventory temp = client.player.getInventory();
            int n2 = n;
            if (temp.getStack(n2).getItem() instanceof FireworkRocketItem) {
               int n3 = n;
               if (n3 != -1) {
                  n = Managers.inventoryTracker.JS();
                  if (n3 < 9) {
                     Managers.inventoryTracker.JF(n3);
                     Managers.serverManager.iQ(FakeFly::qB);
                     Managers.inventoryTracker.JF(n);
                  } else {
                     Managers.inventoryTracker.JK(n3, n);
                     Managers.serverManager.iQ(FakeFly::qA);
                     Managers.inventoryTracker.JK(n3, n);
                  }

                  this.stopwatchImpl2.afr(29432, 5265492, (byte)40);
               }

               return;
            }

            n++;
            if ((Boolean)this.swapAlternative.atx()) {
               b2 = 36;
            } else {
               b2 = 9;
            }
         } while (n < b2);
      }
   }

   @EventListener
   public void qy(UnknownEvent7 unknownEvent7) {
      if (client.player != null && !client.player.isOnGround()) {
         unknownEvent7.aim();
      }
   }

   private boolean qz() {
      Iterator iterator2 = client.world.getEntities().iterator();

      while (iterator2.hasNext()) {
         Entity entity2 = (Entity)iterator2.next();
         if (entity2 instanceof FireworkRocketEntity
            && ((FireworkRocketEntityMixin)entity2).hookWasShotByEntity()
            && ((FireworkRocketEntityMixin)entity2).hookGetShooter() == client.player) {
            return true;
         }
      }

      return false;
   }

   private static Packet qA(int n) {
      return new PlayerInteractItemC2SPacket(Hand.MAIN_HAND, n, client.player.getYaw(), client.player.getPitch());
   }

   private static Packet qB(int n) {
      return new PlayerInteractItemC2SPacket(Hand.MAIN_HAND, n, client.player.getYaw(), client.player.getPitch());
   }

   private Boolean isHighPriorityVisible() {
      return (Boolean)this.rotate.atx();
   }

   private Boolean isPitchVisible() {
      return (Boolean)this.rotate.atx();
   }

   private Boolean isRocketDelayVisible() {
      return (Boolean)this.autoBoost.atx();
   }
}
