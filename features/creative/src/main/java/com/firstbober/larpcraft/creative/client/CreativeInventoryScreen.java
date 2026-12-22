package com.firstbober.larpcraft.creative.client;

import com.firstbober.larpcraft.core.Abilities;
import com.firstbober.larpcraft.creative.CreativePackets;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

/** A local template catalog backed by the player's real inventory handler. */
@Environment(EnvType.CLIENT)
public final class CreativeInventoryScreen extends HandledScreen {
    private static final int PANEL_WIDTH = 232;
    private static final int PANEL_HEIGHT = 236;
    private static final int COLUMNS = 9;
    private static final int ROWS = 5;
    private static final int CELL_SIZE = 18;
    private static final int GRID_X = 35;
    private static final int MAIN_Y = 151;
    private static final int HOTBAR_Y = 209;
    private static final int DESTROY_X = 206;
    private static final int DESTROY_Y = 209;
    private static final int MAIN_SLOT_FIRST = 9;
    private static final int MAIN_SLOT_LAST = 35;
    private static final int HOTBAR_SLOT_FIRST = 36;
    private static final int HOTBAR_SLOT_LAST = 44;
    private static final ItemRenderer ITEM_RENDERER = new ItemRenderer();

    private final PlayerEntity player;
    private final int[] originalSlotX;
    private final int[] originalSlotY;
    private Tab tab = Tab.BLOCKS;
    private List<ItemStack> entries = CreativeCatalog.blocks();
    private int scrollRows;
    private int left;
    private int top;
    private String searchText = "";
    private TextFieldWidget searchField;

    public CreativeInventoryScreen(PlayerEntity player) {
        super(player.playerScreenHandler);
        this.player = player;
        this.backgroundWidth = PANEL_WIDTH;
        this.backgroundHeight = PANEL_HEIGHT;
        this.originalSlotX = new int[this.handler.slots.size()];
        this.originalSlotY = new int[this.handler.slots.size()];
        for (int index = 0; index < this.handler.slots.size(); index++) {
            Slot slot = (Slot)this.handler.slots.get(index);
            this.originalSlotX[index] = slot.x;
            this.originalSlotY[index] = slot.y;
        }
    }

    @Override
    public void init() {
        super.init();
        this.left = (this.width - this.backgroundWidth) / 2;
        this.top = (this.height - this.backgroundHeight) / 2;
        this.layoutInventorySlots();
        this.buttons.add(new ButtonWidget(0, this.left + 4, this.top + 5, 56, 20, "Blocks"));
        this.buttons.add(new ButtonWidget(1, this.left + 60, this.top + 5, 56, 20, "Items"));
        this.buttons.add(new ButtonWidget(2, this.left + 116, this.top + 5, 56, 20, "Search"));
        this.buttons.add(new ButtonWidget(3, this.left + 172, this.top + 5, 56, 20, "Inventory"));
        this.updateSearchField();
        this.refreshEntries();
    }

    @Override
    protected void buttonClicked(ButtonWidget button) {
        switch (button.id) {
            case 0 -> this.selectTab(Tab.BLOCKS);
            case 1 -> this.selectTab(Tab.ITEMS);
            case 2 -> this.selectTab(Tab.SEARCH);
            case 3 -> this.selectTab(Tab.INVENTORY);
            default -> {
            }
        }
    }

    @Override
    protected void drawBackground(float tickDelta) {
        this.fill(this.left, this.top, this.left + PANEL_WIDTH, this.top + PANEL_HEIGHT, 0xFF151515);
        this.fill(this.left + 2, this.top + 2, this.left + PANEL_WIDTH - 2, this.top + PANEL_HEIGHT - 2, 0xFF444444);
        this.fill(this.left + 4, this.top + 27, this.left + PANEL_WIDTH - 4, this.top + PANEL_HEIGHT - 4, 0xFF292929);

        int selectedTabX = this.left + 4 + this.tab.ordinal() * 56;
        this.fill(selectedTabX + 2, this.top + 25, selectedTabX + 54, this.top + 27, 0xFFE0B54B);

        if (this.tab == Tab.SEARCH) this.searchField.render();
        if (this.tab != Tab.INVENTORY) this.drawCatalogCells();
        this.drawInventorySlots();
        this.drawDestroySlot();
        // Icons last: a 3D block icon leaves depth behind that later flat drawing must not compete with, and
        // the vanilla slot pass that follows expects the GL state it set up itself.
        if (this.tab != Tab.INVENTORY) {
            GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
            GL11.glDisable(GL11.GL_CULL_FACE);
            this.drawCatalogIcons();
            GL11.glPopAttrib();
        }
        // Flat sprite icons end by enabling face culling; the vanilla slot pass draws 3D block icons after
        // this and expects it off, as every vanilla screen does.
        GL11.glDisable(GL11.GL_CULL_FACE);
    }

    @Override
    public void mouseClicked(int mouseX, int mouseY, int button) {
        super.mouseClicked(mouseX, mouseY, button);
        if (this.searchField != null) this.searchField.mouseClicked(mouseX, mouseY, button);

        if (button == 0 || button == 1) {
            int itemIndex = this.catalogIndexAt(mouseX, mouseY);
            if (itemIndex >= 0) {
                if (this.player.inventory.getCursorStack() != null) {
                    this.player.inventory.setCursorStack(null);
                } else if (itemIndex < this.entries.size()) {
                    ItemStack template = this.entries.get(itemIndex);
                    int count = button == 1 ? 1 : Math.max(1, template.getMaxCount());
                    this.player.inventory.setCursorStack(new ItemStack(template.itemId, count, template.getDamage()));
                }
            } else if (this.isDestroySlot(mouseX, mouseY)) {
                this.player.inventory.setCursorStack(null);
            }
        }
        this.syncInventoryIfRemote();
    }

    @Override
    public void onMouseEvent() {
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) {
            super.onMouseEvent();
            return;
        }

        int mouseX = Mouse.getEventX() * this.width / this.minecraft.displayWidth;
        int mouseY = this.height - Mouse.getEventY() * this.height / this.minecraft.displayHeight - 1;
        if (this.tab != Tab.INVENTORY && this.isInsideCatalog(mouseX, mouseY)) {
            int steps = Math.max(1, Math.abs(wheel) / 120);
            int maxRows = Math.max(0, (this.entries.size() + COLUMNS - 1) / COLUMNS - ROWS);
            this.scrollRows = Math.max(0, Math.min(maxRows, this.scrollRows - Integer.signum(wheel) * steps));
        }
    }

    @Override
    protected void keyPressed(char character, int keyCode) {
        if (keyCode == 1 || keyCode == this.minecraft.options.inventoryKey.code) {
            super.keyPressed(character, keyCode);
            return;
        }
        if (this.searchField != null && this.searchField.focused) {
            String before = this.searchField.getText();
            this.searchField.keyPressed(character, keyCode);
            String after = this.searchField.getText();
            if (!after.equals(before)) {
                this.searchText = after;
                this.refreshEntries();
            }
            return;
        }
        super.keyPressed(character, keyCode);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.searchField != null) this.searchField.tick();
    }

    @Override
    public void removed() {
        this.syncInventoryIfRemote();
        this.restoreInventorySlots();
        super.removed();
    }

    private void selectTab(Tab selected) {
        if (this.tab == selected) return;
        this.tab = selected;
        this.scrollRows = 0;
        this.updateSearchField();
        this.refreshEntries();
    }

    private void updateSearchField() {
        if (this.tab != Tab.SEARCH) {
            this.searchField = null;
            return;
        }
        this.searchField = new TextFieldWidget(this, this.textRenderer, this.left + 18, this.top + 29, 196, 16, this.searchText);
        this.searchField.setMaxLength(50);
    }

    private void refreshEntries() {
        this.entries = switch (this.tab) {
            case BLOCKS -> CreativeCatalog.blocks();
            case ITEMS -> CreativeCatalog.items();
            case SEARCH -> CreativeCatalog.search(this.searchText);
            case INVENTORY -> List.of();
        };
        this.scrollRows = 0;
    }

    private void drawCatalogCells() {
        int gridY = this.catalogY();
        for (int row = 0; row < ROWS; row++) {
            for (int column = 0; column < COLUMNS; column++) {
                this.drawCell(this.left + GRID_X + column * CELL_SIZE, this.top + gridY + row * CELL_SIZE);
            }
        }

        int totalRows = (this.entries.size() + COLUMNS - 1) / COLUMNS;
        if (totalRows > ROWS) {
            int trackY = this.top + gridY;
            int trackHeight = ROWS * CELL_SIZE;
            int thumbHeight = Math.max(12, trackHeight * ROWS / totalRows);
            int maxRows = totalRows - ROWS;
            int thumbY = trackY + (trackHeight - thumbHeight) * this.scrollRows / maxRows;
            this.fill(this.left + 203, trackY, this.left + 209, trackY + trackHeight, 0xFF141414);
            this.fill(this.left + 203, thumbY, this.left + 209, thumbY + thumbHeight, 0xFFB8B8B8);
        }
    }

    private void drawCatalogIcons() {
        int gridY = this.catalogY();
        for (int row = 0; row < ROWS; row++) {
            for (int column = 0; column < COLUMNS; column++) {
                int index = (this.scrollRows + row) * COLUMNS + column;
                if (index >= this.entries.size()) continue;
                ItemStack stack = this.entries.get(index);
                int x = this.left + GRID_X + column * CELL_SIZE + 1;
                int y = this.top + gridY + row * CELL_SIZE + 1;
                ITEM_RENDERER.renderGuiItem(this.textRenderer, this.minecraft.textureManager, stack, x, y);
                ITEM_RENDERER.renderGuiItemDecoration(this.textRenderer, this.minecraft.textureManager, stack, x, y);
            }
        }
    }

    private void drawInventorySlots() {
        int labelY = this.tab == Tab.INVENTORY ? 134 : this.catalogY() + ROWS * CELL_SIZE + 4;
        this.drawTextWithShadow(this.textRenderer, "Inventory", this.left + GRID_X, this.top + labelY, 0xFFD0D0D0);
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < COLUMNS; column++) {
                this.drawCell(this.left + GRID_X + column * CELL_SIZE, this.top + MAIN_Y + row * CELL_SIZE);
            }
        }
        for (int column = 0; column < COLUMNS; column++) {
            this.drawCell(this.left + GRID_X + column * CELL_SIZE, this.top + HOTBAR_Y);
        }
    }

    private void drawDestroySlot() {
        int x = this.left + DESTROY_X;
        int y = this.top + DESTROY_Y;
        this.drawCell(x, y);
        this.fill(x + 5, y + 5, x + 13, y + 13, 0xFF8F302C);
        this.fill(x + 6, y + 4, x + 12, y + 14, 0xFFB5473F);
        this.fill(x + 4, y + 6, x + 14, y + 12, 0xFFB5473F);
    }

    private void drawCell(int x, int y) {
        this.fill(x, y, x + CELL_SIZE, y + CELL_SIZE, 0xFF111111);
        this.fill(x + 1, y + 1, x + CELL_SIZE - 1, y + CELL_SIZE - 1, 0xFF777777);
        this.fill(x + 2, y + 2, x + CELL_SIZE - 2, y + CELL_SIZE - 2, 0xFF303030);
    }

    private int catalogIndexAt(int mouseX, int mouseY) {
        if (this.tab == Tab.INVENTORY || !this.isInsideCatalog(mouseX, mouseY)) return -1;
        int column = (mouseX - this.left - GRID_X) / CELL_SIZE;
        int row = (mouseY - this.top - this.catalogY()) / CELL_SIZE;
        return (this.scrollRows + row) * COLUMNS + column;
    }

    private boolean isInsideCatalog(int mouseX, int mouseY) {
        int x = mouseX - this.left - GRID_X;
        int y = mouseY - this.top - this.catalogY();
        return x >= 0 && x < COLUMNS * CELL_SIZE && y >= 0 && y < ROWS * CELL_SIZE;
    }

    private boolean isDestroySlot(int mouseX, int mouseY) {
        int x = mouseX - this.left - DESTROY_X;
        int y = mouseY - this.top - DESTROY_Y;
        return x >= 0 && x < CELL_SIZE && y >= 0 && y < CELL_SIZE;
    }

    private int catalogY() {
        return this.tab == Tab.SEARCH ? 49 : 34;
    }

    private void layoutInventorySlots() {
        for (int index = 0; index < this.handler.slots.size(); index++) {
            Slot slot = (Slot)this.handler.slots.get(index);
            if (index >= MAIN_SLOT_FIRST && index <= MAIN_SLOT_LAST) {
                int inventoryIndex = index - MAIN_SLOT_FIRST;
                slot.x = GRID_X + inventoryIndex % COLUMNS * CELL_SIZE;
                slot.y = MAIN_Y + inventoryIndex / COLUMNS * CELL_SIZE;
            } else if (index >= HOTBAR_SLOT_FIRST && index <= HOTBAR_SLOT_LAST) {
                int inventoryIndex = index - HOTBAR_SLOT_FIRST;
                slot.x = GRID_X + inventoryIndex * CELL_SIZE;
                slot.y = HOTBAR_Y;
            } else {
                slot.x = -1000;
                slot.y = -1000;
            }
        }
    }

    private void restoreInventorySlots() {
        for (int index = 0; index < this.handler.slots.size(); index++) {
            Slot slot = (Slot)this.handler.slots.get(index);
            slot.x = this.originalSlotX[index];
            slot.y = this.originalSlotY[index];
        }
    }

    private void syncInventoryIfRemote() {
        if (this.player.world != null && this.player.world.isRemote && Abilities.get(this.player).instabuild()) {
            CreativePackets.sendInventory(this.player.inventory);
        }
    }

    private enum Tab {
        BLOCKS,
        ITEMS,
        SEARCH,
        INVENTORY
    }
}
