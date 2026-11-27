package pw.hachimi.client.module.player;

import java.util.Iterator;
import java.util.PriorityQueue;
import java.util.Queue;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.component.ComponentMap;
import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.screen.slot.SlotActionType;
import pw.hachimi.client.event.TickEntitiesPreEvent;
import pw.hachimi.client.manager.InventoryTracker;
import pw.hachimi.client.manager.Managers;
import pw.hachimi.client.model.DefaultDegreesMode;
import pw.hachimi.client.model.world.RegistryKeyOption;
import pw.hachimi.client.module.ClientModule;
import pw.hachimi.client.module.ModuleCategory;
import pw.hachimi.client.module.movement.FakeFly;
import pw.hachimi.client.setting.BooleanSetting;
import pw.hachimi.client.setting.EnumSetting;
import pw.hachimi.client.setting.NumberSetting;
import pw.hachimi.client.setting.Setting;
import pw.hachimi.client.utils.player.AutoArmorStackArmorItemHelper;
import pw.hachimi.eventbus.annotation.EventListener;

public class AutoArmor extends ClientModule {
   private final Queue queue = new PriorityQueue();
   private final Queue queue2 = new PriorityQueue();
   private final Queue queue3 = new PriorityQueue();
   private final Queue queue4 = new PriorityQueue();
   public Setting priority = this.registerSetting(new EnumSetting("Priority", "Armor enchantment priority", RegistryKeyOption.BLAST_PROTECTION, RegistryKeyOption.values()));
   Setting minDurability = this.registerSetting(new NumberSetting("MinDurability", "Durability percent to replace armor", 0.0F, 0.0F, 20.0F, DefaultDegreesMode.PERCENT));
   Setting elytraPriority = this.registerSetting(new BooleanSetting("ElytraPriority", "Prioritizes existing elytras in the chestplate armor slot", false));
   public Setting leggingsBlastPriority = this.registerSetting(new BooleanSetting("Leggings-BlastPriority", "Prioritizes Blast Protection leggings", true));
   Setting noBinding = this.registerSetting(new BooleanSetting("NoBinding", "Avoids armor with the Curse of Binding enchantment", true));
   Setting allowInventory = this.registerSetting(new BooleanSetting("AllowInventory", "Allows armor to be swapped while in the inventory menu", false));

   public AutoArmor() {
      super("AutoArmor", "Automatically replaces armor pieces", ModuleCategory.PLAYER);
   }

   private float getDurabilityPercent(ItemStack stack) {
      if (stack.isEmpty() || stack.getMaxDamage() <= 0) {
         return 100.0F;
      }
      return ((float)(stack.getMaxDamage() - stack.getDamage()) / (float)stack.getMaxDamage()) * 100.0F;
   }

   @EventListener
   public void s(TickEntitiesPreEvent tickEntitiesPreEvent) {
      if (client.player == null || client.world == null) {
         return;
      }
      if (FakeFly.qr() != null && FakeFly.qr().didSwapThisTick) {
         return;
      }
      if (client.currentScreen != null) {
         if (!(client.currentScreen instanceof InventoryScreen) || !(Boolean)this.allowInventory.atx()) {
            return;
         }
      }

      this.queue.clear();
      this.queue2.clear();
      this.queue3.clear();
      this.queue4.clear();

      for (int n = 0; n < 36; n++) {
         PlayerInventory temp = client.player.getInventory();
         ItemStack stack2 = temp.getStack(n);
         if (!stack2.isEmpty()) {
            Item item3 = stack2.getItem();
            if (item3 instanceof ArmorItem && (!(Boolean)this.noBinding.atx() || !this.u(stack2, Enchantments.BINDING_CURSE))) {
               int n4 = ((ArmorItem)item3).getSlotType().getEntitySlotId();
               if (this.getDurabilityPercent(stack2) >= (Float)this.minDurability.atx()) {
                  AutoArmorStackArmorItemHelper autoArmorStackArmorItemHelper2 = new AutoArmorStackArmorItemHelper(this, n4, n, stack2);
                  switch (n4) {
                     case 0:
                        this.queue.add(autoArmorStackArmorItemHelper2);
                        break;
                     case 1:
                        this.queue2.add(autoArmorStackArmorItemHelper2);
                        break;
                     case 2:
                        this.queue3.add(autoArmorStackArmorItemHelper2);
                        break;
                     case 3:
                        this.queue4.add(autoArmorStackArmorItemHelper2);
                  }
               }
            }
         }
      }

      boolean fakeFlyActive = FakeFly.qr() != null && FakeFly.qr().awg();

      for (int n5 = 0; n5 < 4; n5++) {
         if (n5 == 2 && fakeFlyActive && !client.player.isOnGround()) {
            continue;
         }

         PlayerInventory playerInventory = client.player.getInventory();
         ItemStack stack3 = playerInventory.getArmorStack(n5);
         if (!fakeFlyActive && (Boolean)this.elytraPriority.atx() && stack3.getItem() == Items.ELYTRA) {
            continue;
         }

         Queue targetQueue = switch (n5) {
            case 0 -> this.queue;
            case 1 -> this.queue2;
            case 2 -> this.queue3;
            case 3 -> this.queue4;
            default -> null;
         };

         if (targetQueue == null || targetQueue.isEmpty()) {
            continue;
         }

         AutoArmorStackArmorItemHelper bestCandidate = (AutoArmorStackArmorItemHelper)targetQueue.poll();
         boolean shouldEquip = false;
         if (stack3.isEmpty() || !(stack3.getItem() instanceof ArmorItem)) {
            shouldEquip = true;
         } else if (this.getDurabilityPercent(stack3) < (Float)this.minDurability.atx()) {
            shouldEquip = true;
         } else {
            AutoArmorStackArmorItemHelper currentEquipped = new AutoArmorStackArmorItemHelper(this, n5, -1, stack3);
            if (bestCandidate.anM(currentEquipped) < 0) {
               shouldEquip = true;
            }
         }

         if (shouldEquip) {
            this.t(bestCandidate.anO(), bestCandidate.anP());
            return;
         }
      }
   }

   public void t(int n, int n2) {
      int armorScreenSlot = 8 - n;
      if (client.currentScreen == null && client.interactionManager != null) {
         int syncId = client.player.playerScreenHandler.syncId;
         if (n2 < 9) {
            client.interactionManager.clickSlot(syncId, armorScreenSlot, n2, SlotActionType.SWAP, (PlayerEntity)client.player);
         } else {
            int hb = (Managers.inventoryTracker.JS() + 1) % 9;
            client.interactionManager.clickSlot(syncId, n2, hb, SlotActionType.SWAP, (PlayerEntity)client.player);
            client.interactionManager.clickSlot(syncId, armorScreenSlot, hb, SlotActionType.SWAP, (PlayerEntity)client.player);
            client.interactionManager.clickSlot(syncId, n2, hb, SlotActionType.SWAP, (PlayerEntity)client.player);
         }
         return;
      }

      ItemStack stack = client.player.getInventory().getArmorStack(n);
      n = armorScreenSlot;
      InventoryTracker inventoryTracker2 = Managers.inventoryTracker;
      int n3;
      if (n2 < 9) {
         InventoryTracker temp = inventoryTracker2;
         n3 = n2 + 36;
         inventoryTracker2 = temp;
      } else {
         InventoryTracker inventoryTracker3 = inventoryTracker2;
         n3 = n2;
         inventoryTracker2 = inventoryTracker3;
      }

      inventoryTracker2.JM(n3);
      if (!stack.isEmpty()) {
         Managers.inventoryTracker.JM(n);
         inventoryTracker2 = Managers.inventoryTracker;
         if (n2 < 9) {
            InventoryTracker inventoryTracker4 = inventoryTracker2;
            n3 = n2 + 36;
            inventoryTracker2 = inventoryTracker4;
         } else {
            InventoryTracker inventoryTracker5 = inventoryTracker2;
            n3 = n2;
            inventoryTracker2 = inventoryTracker5;
         }

         inventoryTracker2.JM(n3);
      } else {
         Managers.inventoryTracker.JM(n);
      }
   }

   public boolean u(ItemStack stack, RegistryKey registryKey) {
      ComponentMap temp = stack.getComponents();
      ComponentType componentType = DataComponentTypes.ENCHANTMENTS;
      if (temp.contains(componentType)) {
         temp = stack.getComponents();
         ComponentType componentType2 = DataComponentTypes.ENCHANTMENTS;
         Iterator iterator2 = ((ItemEnchantmentsComponent)temp.get(componentType2)).getEnchantments().iterator();

         while (iterator2.hasNext()) {
            RegistryEntry registryEntry = (RegistryEntry)iterator2.next();
            if (registryEntry.getKey().isPresent() && ((RegistryKey)registryEntry.getKey().get()).equals(registryKey)) {
               return true;
            }
         }
      }

      return false;
   }
}
