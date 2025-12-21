package com.gdx.game.inventory.item;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.Scaling;

import java.util.ArrayList;
import java.util.Hashtable;

import static com.gdx.game.manager.ResourceManager.ITEMS_TEXTURE_ATLAS;
import static com.gdx.game.inventory.item.InventoryItem.ItemTypeID;

public class InventoryItemFactory {

    private Json json = new Json();
    private static final String INVENTORY_ITEM = "scripts/inventory_items.json";
    private static InventoryItemFactory instance = null;
    private Hashtable<ItemTypeID, InventoryItem> inventoryItemList;

    public static InventoryItemFactory getInstance() {
        if (instance == null) {
            instance = new InventoryItemFactory();
        }
        return instance;
    }

    private InventoryItemFactory() {
        ArrayList<JsonValue> list = json.fromJson(ArrayList.class, Gdx.files.internal(INVENTORY_ITEM));
        inventoryItemList = new Hashtable<>();

        for (JsonValue jsonVal : list) {
            // JSON에서 안전하게 값 읽기
            String typeIdStr = jsonVal.getString("itemTypeID", "NONE");
            ItemTypeID typeID = ItemTypeID.valueOf(typeIdStr);

            InventoryItem inventoryItem = new InventoryItem();
            inventoryItem.setItemTypeID(typeID);
            inventoryItem.setItemAttributes(jsonVal.getInt("itemAttributes", 0));
            inventoryItem.setItemUseType(jsonVal.getInt("itemUseType", 0));
            inventoryItem.setItemUseTypeValue(jsonVal.getInt("itemUseTypeValue", 0));
            inventoryItem.setItemValue(jsonVal.getInt("itemValue", 0));
            inventoryItem.setDisplayName(jsonVal.getString("displayName", typeID.toString()));
            inventoryItem.setItemShortDescription(jsonVal.getString("itemShortDescription", ""));
            inventoryItem.setItemRarityFromString(jsonVal.getString("itemRarity", "COMMON"));

            if (jsonVal.has("itemSetID")) {
                inventoryItem.setItemSetIDFromString(jsonVal.getString("itemSetID"));
            }

            inventoryItemList.put(typeID, inventoryItem);
        }
    }

    public InventoryItem getInventoryItem(ItemTypeID inventoryItemType) {
        InventoryItem baseItem = inventoryItemList.get(inventoryItemType);
        InventoryItem item = new InventoryItem();

        // 모든 값 수동 복사
        item.setItemTypeID(baseItem.getItemTypeID());
        item.setItemAttributes(baseItem.getItemAttributes());
        item.setItemUseType(baseItem.getItemUseType());
        item.setItemUseTypeValue(baseItem.getItemUseTypeValue());
        item.setItemValue(baseItem.getItemValue());
        item.setItemRarity(baseItem.getItemRarity());
        item.setItemSetID(baseItem.getItemSetID());
        item.setItemShortDescription(baseItem.getItemShortDescription());
        item.setDisplayName(baseItem.getDisplayName()); // <- 이 줄 중요!

        item.setDrawable(new TextureRegionDrawable(ITEMS_TEXTURE_ATLAS.findRegion(item.getItemTypeID().toString())));
        item.setScaling(Scaling.none);

        return item;
    }

}
