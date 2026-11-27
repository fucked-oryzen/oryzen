package pw.hachimi.client.module.misc;

import com.mojang.serialization.DataResult;
import java.awt.Color;
import java.io.DataOutput;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.block.entity.BeehiveBlockEntity;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.tooltip.BundleTooltipComponent;
import net.minecraft.client.gui.tooltip.HoveredTooltipPositioner;
import net.minecraft.client.gui.tooltip.TooltipComponent;
import net.minecraft.client.render.MapRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BundleContentsComponent;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.component.type.MapIdComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.BlockItem;
import net.minecraft.item.FilledMapItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.map.MapState;
import net.minecraft.item.tooltip.TooltipData;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtOps;
import net.minecraft.registry.RegistryOps;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import org.apache.commons.lang3.math.Fraction;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.glfw.GLFW;
import pw.hachimi.client.Mc;
import pw.hachimi.client.gui.StackComponentTypeShulkerBoxScreen;
import pw.hachimi.client.module.ClientModule;
import pw.hachimi.client.module.ModuleCategory;
import pw.hachimi.client.setting.BooleanSetting;
import pw.hachimi.client.setting.Setting;

public class Tooltips extends ClientModule {
   private static final int SHULKER_SLOT_COUNT = 27;
   private static final float ITEM_PREVIEW_SCALE = 0.625F;
   private static final float ITEM_PREVIEW_OFFSET_X = 11.0F;
   public static Tooltips INSTANCE;

   public final Setting colored = this.registerSetting(new BooleanSetting("Colored", "Colors the tooltip with the shulker box color", true));
   public final Setting majorityItem = this.registerSetting(new BooleanSetting("MajorityItem", "Draws the majority item on shulker boxes", false));
   public final Setting keepText = this.registerSetting(new BooleanSetting("KeepText", "Keeps the item tooltip text when rendering previews", true));
   public final Setting shulkerContent = this.registerSetting(new BooleanSetting("ShulkerContent", "Renders shulker box contents in tooltips", true));
   public final Setting bundleContent = this.registerSetting(new BooleanSetting("BundleContent", "Renders bundle contents in tooltips", true));
   public final Setting beeNest = this.registerSetting(new BooleanSetting("BeeNest", "Shows bee flower positions in tooltips", false));
   public final Setting mapOverlay = this.registerSetting(new BooleanSetting("MapOverlay", "Renders map previews in tooltips and slots", true));
   public final Setting size = this.registerSetting(new BooleanSetting("Size", "Shows the NBT byte size of items in tooltips", false));

   private Color tooltipColor;
   private Slot currentFocusedSlot;
   private int currentMouseX;
   private int currentMouseY;
   private boolean renderingSubTooltip;
   private ItemStack hoveredSubItem;

   public Tooltips() {
      super("Tooltips", "Draws advanced tool tips on items.", ModuleCategory.RENDER);
      INSTANCE = this;
   }

   public static Tooltips aez() {
      return INSTANCE;
   }

   public boolean aeA() {
      return false;
   }

   public boolean aeB() {
      return (Boolean)this.majorityItem.atx();
   }

   public boolean aeC() {
      return (Boolean)this.shulkerContent.atx();
   }

   public boolean isMapOverlay() {
      return (Boolean)this.mapOverlay.atx();
   }

   public static boolean isAltDown() {
      return Mc.client != null
         && Mc.client.getWindow() != null
         && InputUtil.isKeyPressed(Mc.client.getWindow().getHandle(), GLFW.GLFW_KEY_LEFT_ALT);
   }

   public static boolean isShulkerBox(Item item) {
      return item instanceof BlockItem blockItem && blockItem.getBlock() instanceof ShulkerBoxBlock;
   }

   public boolean shouldInspectContents(ItemStack stack) {
      if (!this.awg() || stack == null || stack.isEmpty() || !isAltDown()) {
         return false;
      }
      if ((Boolean)this.shulkerContent.atx() && isShulkerBox(stack.getItem())) {
         return true;
      }
      if ((Boolean)this.bundleContent.atx() && stack.isOf(Items.BUNDLE)) {
         return true;
      }
      return false;
   }

   public Color getTooltipColor() {
      if (!this.awg() || !(Boolean)this.colored.atx() || this.renderingSubTooltip) {
         return null;
      }
      if (!(Mc.client.currentScreen instanceof HandledScreen) || this.currentFocusedSlot == null) {
         return null;
      }
      return this.tooltipColor;
   }

   public void setTooltipColor(Color color) {
      this.tooltipColor = color;
   }

   public void updateScreenContext(Slot focusedSlot, int mouseX, int mouseY) {
      this.currentFocusedSlot = focusedSlot;
      this.currentMouseX = mouseX;
      this.currentMouseY = mouseY;
      if (focusedSlot == null || !focusedSlot.hasStack()) {
         this.tooltipColor = null;
      }
   }

   public void aeD(DrawContext context, ItemStack stack, int x, int y) {
      if (!this.awg() || !(Boolean)this.majorityItem.atx() || stack == null || stack.isEmpty()) {
         return;
      }
      ItemStack previewStack = getMajorityItem(stack);
      if (previewStack != null && !previewStack.isEmpty()) {
         renderItemPreview(context, previewStack, x, y);
      }
   }

   public void renderItemPreview(DrawContext context, ItemStack stack, float x, float y) {
      MatrixStack matrices = context.getMatrices();
      matrices.push();
      matrices.scale(ITEM_PREVIEW_SCALE, ITEM_PREVIEW_SCALE, 1.0F);
      matrices.translate(ITEM_PREVIEW_OFFSET_X, 0.0F, 150.0F);
      int itemX = (int)(x / ITEM_PREVIEW_SCALE);
      int itemY = (int)(y / ITEM_PREVIEW_SCALE);
      context.drawItem(stack, itemX, itemY);
      matrices.pop();
   }

   private static ItemStack getMajorityItem(ItemStack stack) {
      if (!isShulkerBox(stack.getItem())) {
         return null;
      }
      ContainerComponent contents = stack.get(DataComponentTypes.CONTAINER);
      if (contents == null) {
         return null;
      }
      Map<Item, Integer> occupiedSlotCounts = new HashMap<>();
      for (ItemStack containedStack : contents.stream().toList()) {
         if (!containedStack.isEmpty()) {
            Item containedItem = containedStack.getItem();
            occupiedSlotCounts.put(containedItem, occupiedSlotCounts.getOrDefault(containedItem, 0) + 1);
         }
      }
      if (occupiedSlotCounts.isEmpty()) {
         return null;
      }
      Map.Entry<Item, Integer> selectedEntry = occupiedSlotCounts.entrySet().stream().max(Map.Entry.comparingByValue()).orElse(null);
      return selectedEntry == null ? null : selectedEntry.getKey().getDefaultStack();
   }

   public boolean onDrawTooltip(DrawContext context, TextRenderer textRenderer, List<Text> text, Optional<TooltipData> data, int tooltipX, int tooltipY) {
      if (!this.awg() || this.renderingSubTooltip || !(Mc.client.currentScreen instanceof HandledScreen)) {
         return false;
      }
      Slot focusedSlot = this.currentFocusedSlot;
      if (focusedSlot == null || !focusedSlot.hasStack()) {
         this.setTooltipColor(null);
         return false;
      }

      ItemStack hoveredStack = focusedSlot.getStack();
      List<TooltipComponent> components = new ArrayList<>();
      for (Text line : text) {
         components.add(TooltipComponent.of(line.asOrderedText()));
      }
      data.ifPresent(d -> components.add(components.isEmpty() ? 0 : 1, TooltipComponent.of(d)));

      if (hoveredStack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof ShulkerBoxBlock shulkerBlock && shulkerBlock.getColor() != null) {
         Color baseColor = new Color(shulkerBlock.getColor().getMapColor().color, false);
         float[] rgb = new float[3];
         baseColor.getColorComponents(rgb);
         this.setTooltipColor(new Color(rgb[0], rgb[1], rgb[2], 0.75F));
      } else {
         this.setTooltipColor(null);
      }

      BundleContentsComponent bundleContents = hoveredStack.get(DataComponentTypes.BUNDLE_CONTENTS);
      if (bundleContents != null && (Boolean)this.bundleContent.atx()) {
         components.removeIf(c -> c instanceof BundleTooltipComponent);
         components.add(new ZioBundleTooltipComponent(bundleContents, hoveredStack));
      }

      DefaultedList<ItemStack> containerItems = DefaultedList.ofSize(SHULKER_SLOT_COUNT, ItemStack.EMPTY);
      ContainerComponent containedItems = hoveredStack.get(DataComponentTypes.CONTAINER);
      if (containedItems != null) {
         List<ItemStack> contentList = containedItems.stream().toList();
         int slotCount = Math.min(contentList.size(), containerItems.size());
         for (int i = 0; i < slotCount; i++) {
            containerItems.set(i, contentList.get(i));
         }
      }
      this.readLegacyContainerItems(hoveredStack, containerItems);

      if (!containerItems.stream().allMatch(ItemStack::isEmpty) && (Boolean)this.shulkerContent.atx()) {
         long windowHandle = Mc.client.getWindow().getHandle();
         if (GLFW.glfwGetMouseButton(windowHandle, GLFW.GLFW_MOUSE_BUTTON_MIDDLE) == GLFW.GLFW_PRESS
            && !(Mc.client.currentScreen instanceof StackComponentTypeShulkerBoxScreen)) {
            ItemStack[] previewStacks = containerItems.toArray(new ItemStack[SHULKER_SLOT_COUNT]);
            Mc.client.setScreen(new StackComponentTypeShulkerBoxScreen(hoveredStack, previewStacks, Mc.client.currentScreen));
         }

         if ((Boolean)this.keepText.atx()) {
            components.add(new ZioContainerTooltipComponent(containerItems));
         } else {
            components.clear();
            components.add(TooltipComponent.of(hoveredStack.getName().asOrderedText()));
            components.add(new ZioContainerTooltipComponent(containerItems));
         }
      }

      if (hoveredStack.getItem() == Items.FILLED_MAP) {
         MapIdComponent mapId = hoveredStack.get(DataComponentTypes.MAP_ID);
         MapState mapState = mapId == null || Mc.client.world == null ? null : FilledMapItem.getMapState(mapId, Mc.client.world);
         if (mapState != null) {
            if (!(Boolean)this.keepText.atx()) {
               components.clear();
               components.add(TooltipComponent.of(hoveredStack.getName().asOrderedText()));
               components.add(new ZioMapTooltipComponent(mapId, mapState));
            } else {
               components.add(new ZioMapTooltipComponent(mapId, mapState));
            }

            if ((Boolean)this.mapOverlay.atx()) {
               MutableText overlayHint = Text.literal("Hold Left-Alt to hide item amount.").formatted(Formatting.YELLOW);
               components.add(TooltipComponent.of(overlayHint.asOrderedText()));
            }
         }
      }

      List<BeehiveBlockEntity.BeeData> bees = hoveredStack.get(DataComponentTypes.BEES);
      if (bees != null && (Boolean)this.beeNest.atx()) {
         for (BeehiveBlockEntity.BeeData bee : bees) {
            NbtCompound beeTag = bee.entityData().copyNbt();
            if (beeTag.contains("flower_pos")) {
               Optional<BlockPos> flowerPos = NbtHelper.toBlockPos(beeTag, "flower_pos");
               if (flowerPos.isPresent()) {
                  MutableText flowerText = Text.literal("Position " + flowerPos.get().toShortString());
                  components.add(TooltipComponent.of(flowerText.asOrderedText()));
               }
            } else if (beeTag.contains("FlowerPos")) {
               NbtCompound flowerCompound = beeTag.getCompound("FlowerPos");
               BlockPos pos = new BlockPos(flowerCompound.getInt("X"), flowerCompound.getInt("Y"), flowerCompound.getInt("Z"));
               MutableText flowerText = Text.literal("Position " + pos.toShortString());
               components.add(TooltipComponent.of(flowerText.asOrderedText()));
            }
         }
      }

      if ((Boolean)this.size.atx() && Mc.client.player != null) {
         try {
            CountingDataOutput counter = new CountingDataOutput();
            RegistryOps<NbtElement> registryOps = Mc.client.player.getRegistryManager().getOps(NbtOps.INSTANCE);
            DataResult<NbtElement> encoded = ItemStack.CODEC.encodeStart(registryOps, hoveredStack);
            if (encoded.result().isPresent()) {
               encoded.result().get().write(counter);
               String formattedSize = this.formatSize(counter.getByteCount());
               components.add(TooltipComponent.of(Text.literal(formattedSize).asOrderedText()));
            }
         } catch (Throwable ignored) {
         }
      }

      this.hoveredSubItem = null;
      context.drawTooltip(textRenderer, components, tooltipX, tooltipY, HoveredTooltipPositioner.INSTANCE);

      if (this.hoveredSubItem != null && !this.hoveredSubItem.isEmpty()) {
         this.renderingSubTooltip = true;
         try {
            context.drawItemTooltip(textRenderer, this.hoveredSubItem, this.currentMouseX, this.currentMouseY);
         } finally {
            this.renderingSubTooltip = false;
         }
      }

      return true;
   }

   private void readLegacyContainerItems(ItemStack stack, List<ItemStack> slots) {
      if (Mc.client.player == null) {
         return;
      }
      NbtComponent blockEntityData = stack.get(DataComponentTypes.BLOCK_ENTITY_DATA);
      NbtCompound blockEntityTag = null;
      if (blockEntityData != null) {
         blockEntityTag = blockEntityData.copyNbt();
      } else {
         NbtComponent customData = stack.get(DataComponentTypes.CUSTOM_DATA);
         if (customData != null) {
            NbtCompound root = customData.copyNbt();
            if (root.contains("BlockEntityTag", 10)) {
               blockEntityTag = root.getCompound("BlockEntityTag");
            }
         }
      }
      if (blockEntityTag == null || !blockEntityTag.contains("Items", 9)) {
         return;
      }
      NbtList itemTags = blockEntityTag.getList("Items", 10);
      for (int i = 0; i < itemTags.size(); i++) {
         NbtCompound itemTag = itemTags.getCompound(i);
         int slot = itemTag.contains("Slot", 99) ? (itemTag.getByte("Slot") & 255) : i;
         if (slot >= 0 && slot < slots.size()) {
            ItemStack parsed = ItemStack.fromNbtOrEmpty(Mc.client.player.getRegistryManager(), itemTag);
            if (!parsed.isEmpty()) {
               slots.set(slot, parsed);
            }
         }
      }
   }

   private String formatSize(long bytes) {
      long kilobytes = bytes / 1024L;
      long megabytes = kilobytes / 1024L;
      if (megabytes > 0L) {
         return String.format("%,d MB", megabytes);
      } else if (kilobytes > 0L) {
         return String.format("%,d KB", kilobytes);
      } else {
         return String.format("%,d B", bytes);
      }
   }

   public static void renderMapOverlay(DrawContext context, MapState mapState, MapIdComponent mapId, float x, float y) {
      if (mapState == null || mapId == null) {
         return;
      }
      MatrixStack matrices = context.getMatrices();
      VertexConsumerProvider.Immediate immediate = context.getVertexConsumers();
      matrices.push();
      matrices.translate(x, y, 200.0F);
      matrices.scale(0.125F, 0.125F, 1.0F);
      MapRenderer mapRenderer = Mc.client.gameRenderer.getMapRenderer();
      mapRenderer.draw(matrices, immediate, mapId, mapState, false, 15728880);
      immediate.draw();
      matrices.pop();
   }

   public void aeF(DrawContext context, double d, double d2) {
   }

   public void aeH(double d, double d2, int n) {
   }

   public void aeI(Slot slot, double d) {
   }

   public void aeQ() {
   }

   private class ZioContainerTooltipComponent implements TooltipComponent {
      private final List<ItemStack> items;

      public ZioContainerTooltipComponent(List<ItemStack> items) {
         this.items = items;
      }

      @Override
      public int getHeight() {
         return 53;
      }

      @Override
      public int getWidth(TextRenderer textRenderer) {
         return 155;
      }

      @Override
      public void drawItems(TextRenderer textRenderer, int x, int y, DrawContext context) {
         int column = 0;
         int row = 0;
         int mouseX = Tooltips.this.currentMouseX;
         int mouseY = Tooltips.this.currentMouseY;

         for (ItemStack item : this.items) {
            int itemX = x + 17 * column;
            int itemY = y + 17 * row;
            boolean markedCount = item.getCount() == 69;

            if (mouseX >= itemX && mouseX <= itemX + 17 && mouseY >= itemY && mouseY <= itemY + 17 && Tooltips.this.hoveredSubItem == null && !item.isEmpty()) {
               Tooltips.this.hoveredSubItem = item;
            }

            MapIdComponent mapId = item.get(DataComponentTypes.MAP_ID);
            MapState mapState = mapId != null && Mc.client.world != null ? FilledMapItem.getMapState(mapId, Mc.client.world) : null;
            if ((Boolean)Tooltips.this.mapOverlay.atx() && mapId != null && mapState != null) {
               renderMapOverlay(context, mapState, mapId, itemX + 1, itemY + 1);
               if (!isAltDown()) {
                  context.drawItemInSlot(textRenderer, item, itemX + 1, itemY + 1);
               }
            } else {
               context.drawItem(item, itemX + 1, itemY + 1);
               String countLabel = markedCount ? Formatting.RED + "0" : null;
               context.drawItemInSlot(textRenderer, item, itemX + 1, itemY + 1, countLabel);
            }

            column++;
            if (column >= 9) {
               column = 0;
               row++;
            }
         }
      }
   }

   private class ZioBundleTooltipComponent implements TooltipComponent {
      private static final int CELL_SIZE = 20;
      private static final int MAX_COLUMNS = 6;
      private final List<ItemStack> entries = new ArrayList<>();
      private final BundleContentsComponent bundleContents;
      private final ItemStack bundleStack;

      public ZioBundleTooltipComponent(BundleContentsComponent bundleContents, ItemStack bundleStack) {
         this.bundleContents = bundleContents;
         this.bundleStack = bundleStack;
         for (ItemStack item : bundleContents.iterate()) {
            this.entries.add(item);
         }
      }

      private int columns() {
         return this.entries.size() > 16 ? MAX_COLUMNS : 5;
      }

      @Override
      public int getHeight() {
         return (int)Math.ceil((double)this.entries.size() / this.columns()) * CELL_SIZE + 12;
      }

      @Override
      public int getWidth(TextRenderer textRenderer) {
         return this.columns() * CELL_SIZE + 2;
      }

      @Override
      public void drawItems(TextRenderer textRenderer, int x, int y, DrawContext context) {
         int columns = this.columns();
         int mouseX = Tooltips.this.currentMouseX;
         int mouseY = Tooltips.this.currentMouseY;

         for (int index = 0; index < this.entries.size(); index++) {
            ItemStack entry = this.entries.get(index);
            int itemX = x + (index % columns) * CELL_SIZE;
            int itemY = y + (index / columns) * CELL_SIZE;
            if (mouseX >= itemX && mouseX < itemX + CELL_SIZE && mouseY >= itemY && mouseY < itemY + CELL_SIZE && !entry.isEmpty()) {
               Tooltips.this.hoveredSubItem = entry;
            }
            MapIdComponent mapId = entry.get(DataComponentTypes.MAP_ID);
            MapState mapState = mapId != null && Mc.client.world != null ? FilledMapItem.getMapState(mapId, Mc.client.world) : null;
            if ((Boolean)Tooltips.this.mapOverlay.atx() && mapId != null && mapState != null) {
               renderMapOverlay(context, mapState, mapId, itemX + 1, itemY + 1);
               if (!isAltDown()) {
                  context.drawItemInSlot(textRenderer, entry, itemX + 1, itemY + 1);
               }
            } else {
               context.drawItem(entry, itemX + 2, itemY + 2);
               context.drawItemInSlot(textRenderer, entry, itemX + 2, itemY + 2);
            }
         }

         int barY = y + (int)Math.ceil((double)this.entries.size() / columns) * CELL_SIZE;
         int barWidth = columns * CELL_SIZE - 2;
         Fraction weight = this.bundleContents.getOccupancy();
         int filledWidth = MathHelper.multiplyFraction(weight, barWidth);
         int barRgb = this.bundleStack.getItemBarColor() | 0xFF000000;
         Color barColor = new Color(barRgb, true);
         Color darkBarColor = new Color(
            Math.max((int)(barColor.getRed() * 0.3F), 0),
            Math.max((int)(barColor.getGreen() * 0.3F), 0),
            Math.max((int)(barColor.getBlue() * 0.3F), 0),
            255
         );
         context.fill(x + 4, barY + 2, x + 4 + barWidth, barY + 8, darkBarColor.getRGB());
         if (filledWidth > 0) {
            context.fill(x + 2, barY, x + 2 + filledWidth, barY + 6, barRgb);
         }
      }
   }

   private static class ZioMapTooltipComponent implements TooltipComponent {
      private static final int MAP_SIZE = 96;
      private static final int MAP_TEXTURE_SIZE = 128;
      private static final int BACKGROUND_TEXTURE_SIZE = 64;
      private static final int BORDER = 7;
      private static final int TOOLTIP_SIZE = MAP_SIZE + BORDER * 2;
      private static final Identifier BACKGROUND_TEXTURE = Identifier.of("textures/map/map_background.png");

      private final MapIdComponent mapId;
      private final MapState mapState;

      public ZioMapTooltipComponent(MapIdComponent mapId, MapState mapState) {
         this.mapId = mapId;
         this.mapState = mapState;
      }

      @Override
      public int getHeight() {
         return TOOLTIP_SIZE;
      }

      @Override
      public int getWidth(TextRenderer textRenderer) {
         return TOOLTIP_SIZE;
      }

      @Override
      public void drawItems(TextRenderer textRenderer, int x, int y, DrawContext context) {
         MatrixStack matrices = context.getMatrices();
         matrices.push();
         try {
            matrices.translate(x, y, 400.0F);
            context.drawTexture(BACKGROUND_TEXTURE, 0, 0, 0.0F, 0.0F, TOOLTIP_SIZE, TOOLTIP_SIZE, BACKGROUND_TEXTURE_SIZE, BACKGROUND_TEXTURE_SIZE);
            matrices.translate(BORDER, BORDER, 1.0F);
            float scale = (float)MAP_SIZE / MAP_TEXTURE_SIZE;
            matrices.scale(scale, scale, 1.0F);
            MapRenderer renderer = Mc.client.gameRenderer.getMapRenderer();
            VertexConsumerProvider.Immediate immediate = context.getVertexConsumers();
            renderer.draw(matrices, immediate, this.mapId, this.mapState, false, 15728880);
            immediate.draw();
         } finally {
            matrices.pop();
         }
      }
   }

   private static class CountingDataOutput implements DataOutput {
      private int byteCount;

      public int getByteCount() {
         return this.byteCount;
      }

      @Override
      public void write(int value) {
         this.byteCount++;
      }

      @Override
      public void write(byte[] bytes) {
         this.byteCount += bytes.length;
      }

      @Override
      public void write(byte @NotNull [] bytes, int offset, int length) {
         this.byteCount += length;
      }

      @Override
      public void writeBoolean(boolean value) {
         this.byteCount++;
      }

      @Override
      public void writeByte(int value) {
         this.byteCount++;
      }

      @Override
      public void writeShort(int value) {
         this.byteCount += 2;
      }

      @Override
      public void writeChar(int value) {
         this.byteCount += 2;
      }

      @Override
      public void writeInt(int value) {
         this.byteCount += 4;
      }

      @Override
      public void writeLong(long value) {
         this.byteCount += 8;
      }

      @Override
      public void writeFloat(float value) {
         this.byteCount += 4;
      }

      @Override
      public void writeDouble(double value) {
         this.byteCount += 8;
      }

      @Override
      public void writeBytes(String value) {
         this.byteCount += value.length();
      }

      @Override
      public void writeChars(String value) {
         this.byteCount += value.getBytes().length;
      }

      @Override
      public void writeUTF(@NotNull String value) {
         this.byteCount += value.getBytes().length;
      }
   }
}
