package com.gdx.game.inventory.slot;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Window;
import com.badlogic.gdx.scenes.scene2d.ui.Window.WindowStyle;
import com.gdx.game.inventory.item.InventoryItem;
import com.gdx.game.manager.ResourceManager;

public class InventorySlotTooltip extends Window {

    private Skin skin;
    private Label description;

    public InventorySlotTooltip(final Skin skin) {
        super("", createWindowStyle(skin)); // <-- 첫 줄에서 스타일 전달
        this.skin = skin;

        description = new Label("", skin, "korean-label");
        description.setWrap(true);

        this.add(description)
                .width(220)
                .pad(6)
                .left();

        this.pack();
        this.setVisible(false);
    }

    // WindowStyle 생성 메소드
    private static WindowStyle createWindowStyle(Skin skin) {
        WindowStyle style = new WindowStyle();
        style.titleFont = ResourceManager.koreanFont; // 한글 폰트
        style.titleFontColor = Color.WHITE;
        style.background = skin.getDrawable("default-window"); // uiskin에서 배경
        return style;
    }

    public void setVisible(InventorySlot inventorySlot, boolean visible) {
        super.setVisible(visible);

        if (inventorySlot == null || !inventorySlot.hasItem()) {
            super.setVisible(false);
        }
    }

    public void updateTooltip(InventorySlot inventorySlot) {
        if (inventorySlot != null && inventorySlot.hasItem()) {
            StringBuilder string = new StringBuilder();
            InventoryItem item = inventorySlot.getTopInventoryItem();

            // 희귀도
            string.append(String.format("희귀도: %s", item.getItemRarity().getValue()));
            string.append(System.lineSeparator());

            // 아이템 설명
            string.append(item.getItemShortDescription());

            // 공격 / 방어 수치
            if (item.isInventoryItemOffensive()) {
                string.append(System.lineSeparator());
                string.append(String.format("공격력: %s", item.getItemUseTypeValue()));
            } else if (item.isInventoryItemDefensive()) {
                string.append(System.lineSeparator());
                string.append(String.format("방어력: %s", item.getItemUseTypeValue()));
            }

            // 가격 정보
            string.append(System.lineSeparator());
            string.append(String.format("기본 가치: %s GP", item.getItemValue()));
            string.append(System.lineSeparator());
            string.append(String.format("거래 가치: %s GP", item.getTradeValue()));

            description.setText(string);

            // 제목(아이템 이름)
            String title = item.getDisplayName();
            if (title == null || title.isEmpty()) {
                title = item.getItemTypeID().toString(); // fallback
            }

            this.getTitleLabel().setText(title);
            this.getTitleLabel().setColor(item.getItemRarity().getColor());

        } else {
            description.setText("");
            this.getTitleLabel().setText("");
        }

        this.pack();
    }
}
