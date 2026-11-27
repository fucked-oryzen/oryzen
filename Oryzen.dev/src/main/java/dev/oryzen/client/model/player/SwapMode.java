package pw.hachimi.client.model.player;

import pw.hachimi.client.api.UnidentifiedInterface;
import pw.hachimi.client.manager.Managers;

public enum SwapMode {
   Screen,
   Hotbar,
   Pick,
   Inventory;

   private static final SwapMode[] d = es();
   private static final UnidentifiedInterface INVENTORY_SWAP = new UnidentifiedInterface() {
      @Override
      public boolean ba(int n, int n2) {
         if (n < 9) {
            Managers.inventoryTracker.JF(n);
         } else {
            Managers.inventoryTracker.JK(n, n2);
         }

         return true;
      }

      @Override
      public boolean bc() {
         return false;
      }

      @Override
      public void bb(int n, int n2) {
         if (n < 9) {
            Managers.inventoryTracker.JF(n2);
         } else {
            Managers.inventoryTracker.JK(n, n2);
         }
      }
   };

   public UnidentifiedInterface er() {
      return (UnidentifiedInterface)(switch (this) {
         case Screen -> SwapModeInstanceMode3.INSTANCE;
         case Pick -> SwapModeInstanceMode.INSTANCE;
         case Inventory -> INVENTORY_SWAP;
         default -> SwapModeInstanceMode2.INSTANCE;
      });
   }

   private static SwapMode[] es() {
      return new SwapMode[]{Screen, Hotbar, Pick, Inventory};
   }
}
