package com.gdx.game.battle;

import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Window;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.gdx.game.entities.Entity;
import com.gdx.game.inventory.InventoryObserver;
import com.gdx.game.manager.ResourceManager;

// ✅ BattleEvent enum import
import com.gdx.game.battle.BattleObserver.BattleEvent;

public class BattleUI extends Window {

    private BattleState battleState;
    private BattleHUD battleHUD;

    private Table topTable;
    private Table bottomTable;
    private Table attackTable;
    private BattleInventoryUI battleInventoryUI;

    private TextButton atkOptButton;   // 상단 Attack 옵션 버튼
    private TextButton objOptButton;   // 상단 Object 버튼
    private TextButton escapeButton;   // 하단 Escape 버튼
    private TextButton atkButton;      // Attack HUD 내부 버튼
    private TextButton backButton;     // Attack HUD 내부 Back 버튼

    private Label messageLabel;        // 한글 메시지 출력용

    public BattleUI(BattleHUD battleHUD, BattleState battleState, BattleInventoryUI battleInventoryUI) {
        super("battle", ResourceManager.skin);

        this.battleHUD = battleHUD;
        this.battleState = battleState;
        this.battleInventoryUI = battleInventoryUI;

        topTable = new Table();
        bottomTable = new Table();
        attackTable = new Table();

        createTopButtons();
        createBottomButtons();
        createAttackHUD();
        createMessageLabel();
        createBattleHUD();
        registerBattleObserver();
    }

    /** 일반 배틀 HUD 상단 버튼 생성 */
    private void createTopButtons() {
        atkOptButton = new TextButton("Attack", ResourceManager.skin);
        atkOptButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                battleInventoryUI.setVisible(false);
                showAttackHUD();
            }
        });

        objOptButton = new TextButton("Object", ResourceManager.skin);
        objOptButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                battleInventoryUI.setVisible(!battleInventoryUI.isVisible());
            }
        });

        topTable.clear();
        topTable.add(atkOptButton).expand().fill();
        topTable.add(objOptButton).expand().fill();
    }

    /** 일반 배틀 HUD 하단 버튼 생성 */
    private void createBottomButtons() {
        escapeButton = new TextButton("Escape", ResourceManager.skin);
        escapeButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                battleState.playerRuns();
            }
        });

        bottomTable.clear();
        bottomTable.add(escapeButton).expand().fill();
    }

    /** Attack 전용 HUD 생성 */
    private void createAttackHUD() {
        atkButton = new TextButton("Atk", ResourceManager.skin);
        atkButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (battleHUD != null) {
                    battleHUD.showNextSpellingQuestion(); // 랜덤 문제
                }
                atkButton.setDisabled(true);
                atkButton.setTouchable(Touchable.disabled);
            }
        });

        backButton = new TextButton("Back", ResourceManager.skin);
        backButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                showBattleHUD();
            }
        });

        attackTable.clear();
        attackTable.add(atkButton).expand().fill();
        attackTable.add(backButton).expand().fill();
    }

    /** 메시지 라벨 생성 */
    private void createMessageLabel() {
        messageLabel = new Label("", ResourceManager.skin);
        messageLabel.setWrap(true);
        messageLabel.setAlignment(com.badlogic.gdx.utils.Align.center);
    }

    /** 초기 배틀 HUD 표시 */
    private void createBattleHUD() {
        this.defaults().expand().fill();
        showBattleHUD();
        this.pack();
    }

    /** 일반 배틀 HUD 보여주기 */
    public void showBattleHUD() {
        this.clearChildren();
        this.add(topTable).expandX().fillX();
        this.row();
        this.add(bottomTable).expandX().fillX();
        this.row();
        this.add(messageLabel).expandX().fillX().padTop(10f); // 메시지 표시
        this.pack();

        atkOptButton.setDisabled(false);
        atkOptButton.setTouchable(Touchable.enabled);
    }

    /** Attack HUD 보여주기 */
    public void showAttackHUD() {
        this.clearChildren();
        this.add(attackTable).expand().fill();
        this.row();
        this.add(messageLabel).expandX().fillX().padTop(10f); // 메시지 표시
        this.pack();

        atkButton.setDisabled(false);
        atkButton.setTouchable(Touchable.enabled);
    }

    /** Getter */
    public TextButton getAtkButton() {
        return atkButton;
    }

    private void registerBattleObserver() {
        battleState.addObserver(new BattleObserver() {
            @Override
            public void onNotify(Entity enemy, BattleEvent event) {
                switch (event) {
                    case OPPONENT_DEFEATED:
                        String msg = enemy.getEntityConfig().getPropertyValue("RESUME_MSG");
                        messageLabel.setText(msg);
                        break;
                    case PLAYER_HIT_DAMAGE:
                    case OPPONENT_HIT_DAMAGE:
                        break;
                    default:
                        break;
                }
            }

            @Override
            public void onNotify(String drop, InventoryObserver.InventoryEvent event) {
                // 필요 없으면 빈 구현
            }
        });


    }

}
