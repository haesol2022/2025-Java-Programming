package com.gdx.game.status;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Window;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Array;
import com.gdx.game.entities.player.characterclass.ClassObserver;
import com.gdx.game.entities.player.characterclass.ClassSubject;
import com.gdx.game.inventory.InventoryObserver;
import com.gdx.game.inventory.InventorySubject;
import com.gdx.game.manager.ResourceManager;
import com.gdx.game.profile.ProfileManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StatsUpUI extends Window implements ClassSubject, InventorySubject {

    private static final Logger LOGGER = LoggerFactory.getLogger(StatsUpUI.class);

    private TextButton validateBtn;
    private Array<InventoryObserver> observers;
    private Array<ClassObserver> classObservers;

    private final int maxPoint;
    private Label PValLabel;
    private int PVal;
    private int DPVal;
    private int bonusDPAdded = 0;
    private final int DPValInit;
    private int APVal;
    private int bonusAPAdded = 0;
    private final int APValInit;
    private int SPDPVal;
    private int bonusSPDPAdded = 0;
    private final int SPDPValInit;

    public StatsUpUI(int nbrLevelUp, BitmapFont koreanFont) {
        super("스텟 상승", ResourceManager.skin); // 창 제목 한글
        final int pointPerLvl = 5;
        this.maxPoint = nbrLevelUp * pointPerLvl;

        observers = new Array<>();
        classObservers = new Array<>();

        PVal = maxPoint;
        APValInit = ProfileManager.getInstance().getProperty("currentPlayerCharacterAP", Integer.class);
        DPValInit = ProfileManager.getInstance().getProperty("currentPlayerCharacterDP", Integer.class);
        SPDPValInit = ProfileManager.getInstance().getProperty("currentPlayerCharacterSPDP", Integer.class);
        APVal = APValInit;
        DPVal = DPValInit;
        SPDPVal = SPDPValInit;

        // 한글 폰트를 적용한 LabelStyle
        Label.LabelStyle labelStyle = new Label.LabelStyle(ResourceManager.skin.get(Label.LabelStyle.class));
        labelStyle.font = koreanFont;

        createPointsStatUp(labelStyle);
        this.row().padTop(30);
        createAtkStatUp(labelStyle);
        this.row().padTop(10);
        createDefStatUp(labelStyle);
        this.row().padTop(10);
        createSpdStatUp(labelStyle);
        this.row().padTop(30);
        validateBtn = createValidateButton(koreanFont);
    }

    private void createPointsStatUp(Label.LabelStyle labelStyle) {
        Label bonusPLabel = new Label("남은 포인트: ", labelStyle);
        PValLabel = new Label(String.valueOf(PVal), labelStyle);

        this.add(bonusPLabel);
        this.add(PValLabel);
    }

    private void createAtkStatUp(Label.LabelStyle labelStyle) {
        Label APLabel = new Label("공격력: ", labelStyle);
        Label APValLabel = new Label(String.valueOf(APVal), labelStyle);
        Label bonusAPAddedLabel = new Label(String.valueOf(bonusAPAdded), labelStyle);

        ImageButton btnPlus = new ImageButton(ResourceManager.skin, "plus");
        btnPlus.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (PVal > 0) {
                    APVal += 1;
                    APValLabel.setText(String.valueOf(APVal));
                    pValChange(false);
                    bonusAPAdded += 1;
                    bonusAPAddedLabel.setText(String.valueOf(bonusAPAdded));
                }
            }
        });

        ImageButton btnMinus = new ImageButton(ResourceManager.skin, "minus");
        btnMinus.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (PVal < maxPoint && (APVal > APValInit)) {
                    APVal -= 1;
                    APValLabel.setText(String.valueOf(APVal));
                    pValChange(true);
                    bonusAPAdded -= 1;
                    bonusAPAddedLabel.setText(String.valueOf(bonusAPAdded));
                }
            }
        });

        this.add(APLabel);
        this.row();
        this.add(btnMinus);
        this.add(APValLabel);
        this.add(btnPlus).padRight(10);
        this.add(createBonusPointAddedLabel(labelStyle));
        this.add(bonusAPAddedLabel);
    }

    private void createDefStatUp(Label.LabelStyle labelStyle) {
        Label DPLabel = new Label("방어력: ", labelStyle);
        Label DPValLabel = new Label(String.valueOf(DPVal), labelStyle);
        Label bonusDPAddedLabel = new Label(String.valueOf(bonusDPAdded), labelStyle);

        ImageButton btnPlus = new ImageButton(ResourceManager.skin, "plus");
        btnPlus.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (PVal > 0) {
                    DPVal += 1;
                    DPValLabel.setText(String.valueOf(DPVal));
                    pValChange(false);
                    bonusDPAdded += 1;
                    bonusDPAddedLabel.setText(String.valueOf(bonusDPAdded));
                }
            }
        });

        ImageButton btnMinus = new ImageButton(ResourceManager.skin, "minus");
        btnMinus.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (PVal < maxPoint && (DPVal > DPValInit)) {
                    DPVal -= 1;
                    DPValLabel.setText(String.valueOf(DPVal));
                    pValChange(true);
                    bonusDPAdded -= 1;
                    bonusDPAddedLabel.setText(String.valueOf(bonusDPAdded));
                }
            }
        });

        this.add(DPLabel);
        this.row();
        this.add(btnMinus);
        this.add(DPValLabel);
        this.add(btnPlus).padRight(10);
        this.add(createBonusPointAddedLabel(labelStyle));
        this.add(bonusDPAddedLabel);
    }

    private void createSpdStatUp(Label.LabelStyle labelStyle) {
        Label SPDPLabel = new Label("속도: ", labelStyle);
        Label SPDPValLabel = new Label(String.valueOf(SPDPVal), labelStyle);
        Label bonusSPDPAddedLabel = new Label(String.valueOf(bonusSPDPAdded), labelStyle);

        ImageButton btnPlus = new ImageButton(ResourceManager.skin, "plus");
        btnPlus.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (PVal > 0) {
                    SPDPVal += 1;
                    SPDPValLabel.setText(String.valueOf(SPDPVal));
                    pValChange(false);
                    bonusSPDPAdded += 1;
                    bonusSPDPAddedLabel.setText(String.valueOf(bonusSPDPAdded));
                }
            }
        });

        ImageButton btnMinus = new ImageButton(ResourceManager.skin, "minus");
        btnMinus.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (PVal < maxPoint && (SPDPVal > SPDPValInit)) {
                    SPDPVal -= 1;
                    SPDPValLabel.setText(String.valueOf(SPDPVal));
                    pValChange(true);
                    bonusSPDPAdded -= 1;
                    bonusSPDPAddedLabel.setText(String.valueOf(bonusSPDPAdded));
                }
            }
        });

        this.add(SPDPLabel);
        this.row();
        this.add(btnMinus);
        this.add(SPDPValLabel);
        this.add(btnPlus).padRight(10);
        this.add(createBonusPointAddedLabel(labelStyle));
        this.add(bonusSPDPAddedLabel);
    }

    private TextButton createValidateButton(BitmapFont koreanFont) {
        TextButton.TextButtonStyle btnStyle = new TextButton.TextButtonStyle(ResourceManager.skin.get(TextButton.TextButtonStyle.class));
        btnStyle.font = koreanFont;

        TextButton validateBtn = new TextButton("저장", btnStyle);
        validateBtn.setPosition((this.getWidth() - validateBtn.getWidth()) / 2, this.getHeight() / 6);
        validateBtn.setVisible(false);
        validateBtn.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                ProfileManager.getInstance().setProperty("currentPlayerCharacterAP", APValInit + bonusAPAdded);
                ProfileManager.getInstance().setProperty("currentPlayerCharacterDP", DPValInit + bonusDPAdded);
                ProfileManager.getInstance().setProperty("currentPlayerCharacterSPDP", SPDPValInit + bonusSPDPAdded);
                LOGGER.info("Attack bonus point : {}", bonusAPAdded);
                LOGGER.info("Defense bonus point : {}", bonusDPAdded);
                LOGGER.info("Speed bonus point : {}", bonusSPDPAdded);
                setVisible(false);

                StatsUpUI.this.notify("", ClassObserver.ClassEvent.CHECK_UPGRADE_TREE_CLASS);
                StatsUpUI.this.notify("", InventoryObserver.InventoryEvent.REFRESH_STATS);
                remove();
            }
        });

        this.add(validateBtn);
        return validateBtn;
    }

    private Label createBonusPointAddedLabel(Label.LabelStyle labelStyle) {
        return new Label("+", labelStyle);
    }

    private void pValChange(boolean inc) {
        if (inc) {
            PVal += 1;
        } else {
            PVal -= 1;
        }
        PValLabel.setText(String.valueOf(PVal));
        validateBtn.setVisible(PVal == 0);
    }

    @Override
    public void addObserver(InventoryObserver inventoryObserver) {
        observers.add(inventoryObserver);
    }

    @Override
    public void removeObserver(InventoryObserver inventoryObserver) {
        observers.removeValue(inventoryObserver, true);
    }

    @Override
    public void removeAllObservers() {
        for (InventoryObserver observer : observers) {
            observers.removeValue(observer, true);
        }
    }

    @Override
    public void notify(String value, InventoryObserver.InventoryEvent event) {
        for (InventoryObserver observer : observers) {
            observer.onNotify(value, event);
        }
    }

    @Override
    public void addObserver(ClassObserver classObserver) {
        classObservers.add(classObserver);
    }

    @Override
    public void removeObserver(ClassObserver classObserver) {
        classObservers.removeValue(classObserver, true);
    }

    @Override
    public void notify(String value, ClassObserver.ClassEvent event) {
        for (ClassObserver observer : classObservers) {
            observer.onNotify(value, event);
        }
    }
}
