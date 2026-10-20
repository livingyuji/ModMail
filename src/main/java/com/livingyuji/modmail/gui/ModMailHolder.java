package com.livingyuji.modmail.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class ModMailHolder implements InventoryHolder {
    private final MenuType menuType;
    private final int page;
    private final String targetId;
    private final Object extraData;
    private Inventory inventory;

    public ModMailHolder(MenuType menuType) {
        this(menuType, 1, null, null);
    }

    public ModMailHolder(MenuType menuType, int page, String targetId, Object extraData) {
        this.menuType = menuType;
        this.page = page;
        this.targetId = targetId;
        this.extraData = extraData;
    }

    public MenuType getMenuType() {
        return menuType;
    }

    public int getPage() {
        return page;
    }

    public String getTargetId() {
        return targetId;
    }

    public Object getExtraData() {
        return extraData;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
