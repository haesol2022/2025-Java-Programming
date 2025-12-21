package com.gdx.game.battle;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.actions.MoveToAction;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Json;
import com.gdx.game.animation.AnimatedImage;
import com.gdx.game.component.Component;
import com.gdx.game.component.ComponentObserver;
import com.gdx.game.dialog.ConversationUI;
import com.gdx.game.entities.Entity;
import com.gdx.game.entities.EntityConfig;
import com.gdx.game.entities.EntityFactory;
import com.gdx.game.entities.player.characterclass.ClassObserver;
import com.gdx.game.entities.player.characterclass.tree.Node;
import com.gdx.game.entities.player.characterclass.tree.Tree;
import com.gdx.game.inventory.InventoryObserver;
import com.gdx.game.inventory.item.InventoryItem;
import com.gdx.game.inventory.item.InventoryItemLocation;
import com.gdx.game.manager.ResourceManager;
import com.gdx.game.map.MapManager;
import com.gdx.game.profile.ProfileManager;
import com.gdx.game.screen.GameScreen;
import com.gdx.game.status.StatsUpUI;
import com.gdx.game.status.StatusObserver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;

import static com.gdx.game.entities.player.characterclass.tree.Tree.saveNewClass;

public class BattleHUD implements Screen, BattleObserver, ClassObserver, ComponentObserver, InventoryObserver, StatusObserver {

    private static final Logger LOGGER = LoggerFactory.getLogger(BattleHUD.class);

    private Stage battleHUDStage;

    private BattleUI battleUI;
    private BattleStatusUI battleStatusUI;
    private ConversationUI notificationUI;
    private BattleInventoryUI battleInventoryUI;
    private StatsUpUI statsUpUI;

    private Json json;
    private MapManager mapManager;
    private AnimatedImage playerImage;
    private Entity player;
    private AnimatedImage opponentImage;
    private Entity enemy;
    private BattleState battleState;
    private BattleConversation battleConversation;
    private Array<String> drops;

    private final int enemyWidth = 50;
    private final int enemyHeight = 50;
    private final int playerWidth = 50;
    private final int playerHeight = 50;

    private float origDmgPlayerValLabelY = 0;
    private float origDmgOpponentValLabelY = 0;
    private Label dmgPlayerValLabel;
    private Label dmgOpponentValLabel;
    private Table dmgPlayerLabelTable = new Table();
    private Table dmgOpponentLabelTable = new Table();
    private Vector2 currentOpponentImagePosition = new Vector2(0,0);
    private Vector2 currentPlayerImagePosition = new Vector2(0,0);
    private boolean opponentDefeated = false;
    private float fadeTimeAlpha = 1;
    private final ResourceManager resourceManager;
    private BitmapFont koreanFont; // 한글 폰트

    // 맞춤법 문제 관련
    private Label spellingQuestionLabel;
    private TextButton correctButton;
    private TextButton wrongButton;
    private Table spellingTable;
    private Array<SpellingQuestion> spellingQuestions;
    private int currentQuestionIndex = 0;



    public BattleHUD(MapManager mapManager_, Stage battleStage, BattleState battleState_, ResourceManager resourceManager) {
        this.mapManager = mapManager_;
        this.battleState = battleState_;
        this.resourceManager = resourceManager;

        initSpellingQuestions();
        battleState.addObserver(this);

        battleState.setEscapeListener(mapManager);


        // 한글 폰트 로드
        koreanFont = new BitmapFont(Gdx.files.internal("fonts/korean.fnt"));

        json = new Json();
        player = mapManager.getPlayer();
        battleConversation = new BattleConversation();
        drops = new Array<>();

        battleState.addObserver(this);
        battleConversation.addObserver(this);

        battleHUDStage = new Stage(battleStage.getViewport());
        playerImage = new AnimatedImage();
        playerImage.setTouchable(Touchable.disabled);
        enemy = EntityFactory.getInstance().getEntityByName(mapManager.getPlayer().getEntityEncounteredType());
        opponentImage = new AnimatedImage();
        opponentImage.setTouchable(Touchable.disabled);
        battleState.setPlayer(player);
        battleState.setCurrentOpponent(enemy);
        battleState.setSpeedRatio(ProfileManager.getInstance().getProperty("currentPlayerSPDP", Integer.class) /
                Float.parseFloat(enemy.getEntityConfig().getEntityProperties().get(EntityConfig.EntityProperties.ENTITY_SPEED_POINTS.name())));

        dmgPlayerValLabel = new Label("0", new Label.LabelStyle(koreanFont, Color.WHITE));
        dmgPlayerValLabel.setVisible(false);
        origDmgPlayerValLabelY = dmgPlayerValLabel.getY() + playerHeight;
        dmgOpponentValLabel = new Label("0", new Label.LabelStyle(koreanFont, Color.WHITE));
        dmgOpponentValLabel.setVisible(false);
        origDmgOpponentValLabelY = dmgOpponentValLabel.getY() + enemyHeight;

        battleStatusUI = new BattleStatusUI();
        battleStatusUI.setKeepWithinStage(false);
        battleStatusUI.setVisible(true);
        battleStatusUI.setPosition(0, 0);
        battleStatusUI.setWidth(battleStage.getWidth() / 2);
        battleStatusUI.setHeight(battleStage.getHeight() / 4);

        battleInventoryUI = new BattleInventoryUI();
        battleInventoryUI.setKeepWithinStage(false);
        battleInventoryUI.setMovable(true);
        battleInventoryUI.setVisible(false);
        battleInventoryUI.setPosition(battleStage.getWidth() / 4, battleStage.getHeight() / 4);
        fillInventory();

        battleUI = new BattleUI(this, battleState, battleInventoryUI);
        battleUI.setMovable(false);
        battleUI.setVisible(true);
        battleUI.setKeepWithinStage(false);
        battleUI.setPosition(battleStage.getWidth() / 10, 2 * battleStage.getHeight() / 3);
        battleUI.setWidth(battleStage.getWidth() / 2);
        battleUI.setHeight(battleStage.getHeight() / 4);

        notificationUI = new ConversationUI(this.resourceManager);
        notificationUI.removeActor(notificationUI.findActor("scrollPane"));
        notificationUI.getCloseButton().setVisible(false);
        notificationUI.getCloseButton().setTouchable(Touchable.disabled);
        notificationUI.setTitle("");
        notificationUI.setMovable(false);
        notificationUI.setVisible(false);
        notificationUI.setPosition(0, 0);
        notificationUI.setWidth(battleHUDStage.getWidth());
        notificationUI.setHeight(battleHUDStage.getHeight() / 5);
        notificationUI.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                notificationUI.setVisible(false);
                battleState.notifyOpponentHitAnimationFinished();
            }
        });

        battleUI.validate();
        battleStatusUI.validate();
        notificationUI.validate();
        battleInventoryUI.validate();

        dmgPlayerLabelTable.add(dmgPlayerValLabel).padLeft(playerWidth / 2).padBottom(playerHeight * 4);
        dmgPlayerLabelTable.setPosition(currentPlayerImagePosition.x, currentPlayerImagePosition.y);
        dmgOpponentLabelTable.add(dmgOpponentValLabel).padLeft(enemyWidth / 2).padBottom(enemyHeight * 4);
        dmgOpponentLabelTable.setPosition(currentOpponentImagePosition.x, currentOpponentImagePosition.y);

        battleHUDStage.addActor(playerImage);
        battleHUDStage.addActor(opponentImage);
        battleHUDStage.addActor(dmgPlayerLabelTable);
        battleHUDStage.addActor(dmgOpponentLabelTable);
        battleHUDStage.addActor(battleUI);
        battleHUDStage.addActor(battleStatusUI);
        battleHUDStage.addActor(notificationUI);
        battleHUDStage.addActor(battleInventoryUI);

        Array<Actor> actors = battleInventoryUI.getInventoryActors();
        for(Actor actor : actors) {
            battleHUDStage.addActor(actor);
        }

        battleStatusUI.addObserver(this);
        battleInventoryUI.addObserver(this);
    }


    public void showSpellingQuestion(String question, String correctAnswer, String wrongAnswer) {
        // 기존 HUD 숨기기
        battleUI.setVisible(false);
        battleUI.setTouchable(Touchable.disabled);

        // 기존 테이블 제거
        if (spellingTable != null) {
            spellingTable.remove();
            spellingTable = null;
        }

        // 새 테이블 생성
        spellingTable = new Table();
        spellingTable.setBackground(ResourceManager.skin.getDrawable("default-window"));
        spellingTable.setPosition(battleHUDStage.getWidth() / 2 - 150, battleHUDStage.getHeight() / 2 - 30);
        spellingTable.setSize(300, 100);
        spellingTable.defaults().pad(5);

        // 문제 글씨 스타일 (맞춤법 문제 전용, 글씨 작게)
        TextButton.TextButtonStyle questionStyle = new TextButton.TextButtonStyle();
        questionStyle.font = koreanFont;
        questionStyle.fontColor = Color.WHITE;
        questionStyle.font.getData().setScale(0.7f); // 문제 글씨 작게

        TextButton questionButton = new TextButton(question, questionStyle);
        questionButton.setDisabled(true);
        spellingTable.add(questionButton).colspan(2).fillX().padBottom(10);
        spellingTable.row();

        // 정답/오답 버튼 스타일 (맞춤법 문제 전용, 글씨 작게)
        TextButton.TextButtonStyle answerStyle = new TextButton.TextButtonStyle();
        answerStyle.font = koreanFont;
        answerStyle.fontColor = Color.WHITE;
        answerStyle.font.getData().setScale(0.6f); // 버튼 글씨 작게

        correctButton = new TextButton(correctAnswer, answerStyle);
        wrongButton = new TextButton(wrongAnswer, answerStyle);

        // ✅ 버튼 위치 랜덤 섞기
        boolean swap = Math.random() < 0.5; // 50% 확률
        if (swap) {
            spellingTable.add(wrongButton).expandX().fillX();
            spellingTable.add(correctButton).expandX().fillX();
        } else {
            spellingTable.add(correctButton).expandX().fillX();
            spellingTable.add(wrongButton).expandX().fillX();
        }

        // Stage에 추가
        battleHUDStage.addActor(spellingTable);
        spellingTable.toFront();

        // 버튼 리스너
        correctButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                LOGGER.debug("[SPELLING] Correct clicked");
                battleState.playerCorrectAnswerAttack();
                removeSpellingUI();
            }
        });

        wrongButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                LOGGER.debug("[SPELLING] Wrong clicked");
                battleState.playerMissed();
                removeSpellingUI();
            }
        });
    }



    // HUD 복원 함수 (Atk 버튼 활성화)
    private void removeSpellingUI() {
        if (spellingTable != null) {
            spellingTable.remove();
            spellingTable = null;
        }

        // HUD 복원
        battleUI.setVisible(true);
        battleUI.setTouchable(Touchable.enabled);

        if (battleUI.getAtkButton() != null) {
            battleUI.getAtkButton().setDisabled(false);
            battleUI.getAtkButton().setTouchable(Touchable.enabled);
        }
    }







    // 기존 onNotify와 render 등 나머지 코드는 그대로 유지...
    @Override
    public void onNotify(Entity entity, BattleEvent event) {
        switch (event) {
            case PLAYER_TURN_START -> {
                LOGGER.debug("Player turn start");
                if (GameScreen.getGameState() != GameScreen.GameState.GAME_OVER) {
                    battleUI.setVisible(true);
                    battleUI.setTouchable(Touchable.enabled);
                }
            }
            case PLAYER_PHASE_START -> {
                battleUI.setVisible(false);
                battleUI.setTouchable(Touchable.disabled);
            }
            case PLAYER_ADDED -> {
                playerImage.setEntity(entity);
                playerImage.setCurrentAnimation(Entity.AnimationType.WALK_RIGHT);
                playerImage.setSize(playerWidth, playerHeight);
                playerImage.setPosition(0, 200);
                playerImage.addAction(Actions.moveTo(200, 200, 2));
                currentPlayerImagePosition.set(((MoveToAction) playerImage.getActions().get(0)).getX(), playerImage.getY());
            }
            case OPPONENT_ADDED -> {
                opponentImage.setEntity(entity);
                opponentImage.setCurrentAnimation(Entity.AnimationType.IMMOBILE);
                opponentImage.setSize(enemyWidth, enemyHeight);
                opponentImage.setPosition(600, 200);
                currentOpponentImagePosition.set(opponentImage.getX(), opponentImage.getY());
            }
            case PLAYER_HIT_DAMAGE -> {
                int damagePlayer = Integer.parseInt(entity.getEntityConfig()
                        .getPropertyValue(EntityConfig.EntityProperties.ENTITY_HIT_DAMAGE_TOTAL.toString()));
                boolean isCritical = Boolean.parseBoolean(entity.getEntityConfig()
                        .getPropertyValue(EntityConfig.EntityProperties.ENTITY_RECEIVED_CRITICAL.toString()));

                dmgPlayerValLabel.setText(String.valueOf(damagePlayer));
                dmgPlayerValLabel.setY(origDmgPlayerValLabelY);
                dmgPlayerValLabel.setColor(isCritical ? Color.ORANGE : Color.WHITE);
                dmgPlayerValLabel.setVisible(true);

                // Actions로 점수 올라가는 애니메이션 처리
                dmgPlayerValLabel.addAction(Actions.sequence(
                        Actions.moveBy(0, 50, 0.5f),
                        Actions.run(() -> dmgPlayerValLabel.setVisible(false))
                ));

                int hpVal = ProfileManager.getInstance().getProperty("currentPlayerHP", Integer.class);
                battleStatusUI.setHPValue(hpVal);
                if (hpVal <= 0) GameScreen.setGameState(GameScreen.GameState.GAME_OVER);
            }
            case OPPONENT_HIT_DAMAGE -> {
                int damageEnemy = Integer.parseInt(entity.getEntityConfig().getPropertyValue(EntityConfig.EntityProperties.ENTITY_HIT_DAMAGE_TOTAL.toString()));
                boolean isCritical = Boolean.parseBoolean(entity.getEntityConfig().getPropertyValue(EntityConfig.EntityProperties.ENTITY_RECEIVED_CRITICAL.toString()));

                dmgOpponentValLabel.setText(String.valueOf(damageEnemy));
                dmgOpponentValLabel.setY(origDmgOpponentValLabelY);
                dmgOpponentValLabel.setColor(isCritical ? Color.ORANGE : Color.WHITE);
                dmgOpponentValLabel.setVisible(true);

                // 점수가 위로 올라가도록 액션 추가
                dmgOpponentValLabel.addAction(Actions.sequence(
                        Actions.moveBy(0, 50, 0.5f), // 0.5초 동안 위로 이동
                        Actions.run(() -> {
                            dmgOpponentValLabel.setVisible(false);
                            // battleState.determineTurn() 호출 제거!
                            battleState.notifyOpponentHitAnimationFinished();
                        })
                ));
            }
            case OPPONENT_DEFEATED -> {
                dmgOpponentValLabel.setVisible(false);
                dmgOpponentValLabel.setY(origDmgOpponentValLabelY);
                opponentDefeated = true;
                int xpReward = Integer.parseInt(entity.getEntityConfig()
                        .getPropertyValue(EntityConfig.EntityProperties.ENTITY_XP_REWARD.toString()));
                battleStatusUI.addXPValue(xpReward);
                battleUI.setVisible(false);
                battleUI.setTouchable(Touchable.disabled);
                battleStatusUI.setVisible(false);
                battleConversation.notifBattleResume(enemy);
            }
            case OPPONENT_TURN_DONE, PLAYER_TURN_DONE -> {
                if (GameScreen.getGameState() != GameScreen.GameState.GAME_OVER) {
                    battleState.determineTurn();
                }
            }
            default -> {}
        }
    }

    private void initSpellingQuestions() {
        spellingQuestions = new Array<>();
        spellingQuestions.add(new SpellingQuestion("금일의 뜻은?", "오늘", "금요일"));
        spellingQuestions.add(new SpellingQuestion("그는 나_ 대해 솔직히 말했다", "에", "의"));
        spellingQuestions.add(new SpellingQuestion("‘왠만하면 좋다’는 옳은 문장인가?", "예", "아니오"));

    }

    // 맞춤법 문제 출제
    public void showNextSpellingQuestion() {
        if (spellingQuestions == null || spellingQuestions.size == 0) return;

        // 매번 클릭 시 랜덤 문제 선택
        int randomIndex = (int) (Math.random() * spellingQuestions.size);
        SpellingQuestion q = spellingQuestions.get(randomIndex);

        showSpellingQuestion(q.getQuestion(), q.getCorrectAnswer(), q.getWrongAnswer());
    }



    @Override
    public void onNotify(String value, ComponentEvent event) {
        switch (event) {
            case LOAD_RESUME -> {
                EntityConfig config = json.fromJson(EntityConfig.class, value);
                notificationUI.loadResume(config, drops);
            }
            case SHOW_RESUME -> {
                EntityConfig configShow = json.fromJson(EntityConfig.class, value);
                if (configShow.getEntityID().equalsIgnoreCase(notificationUI.getCurrentEntityID())) {
                    notificationUI.setVisible(true);
                }
            }
            default -> {
            }
        }
    }

    @Override
    public void onNotify(String value, InventoryEvent event) {
        switch (event) {
            case ITEM_CONSUMED -> {
                String[] strings = value.split(Component.MESSAGE_TOKEN);
                if (strings.length != 2) {
                    return;
                }

                int type = Integer.parseInt(strings[0]);
                int typeValue = Integer.parseInt(strings[1]);

                if (InventoryItem.doesRestoreHP(type)) {
                    battleStatusUI.addHPValue(typeValue);
                } else if (InventoryItem.doesRestoreMP(type)) {
                    battleStatusUI.addMPValue(typeValue);
                }
            }
            case DROP_ITEM_ADDED -> {
                if (battleInventoryUI.doesInventoryHaveSpace()) {
                    battleInventoryUI.addEntityToInventory(value, value);
                    drops.add(value);
                }
            }
            default -> {
            }
        }
    }

    @Override
    public void onNotify(int value, StatusObserver.StatusEvent event) {
        switch (event) {
            case UPDATED_HP -> {
                ProfileManager.getInstance().setProperty("currentPlayerHP", battleStatusUI.getHPValue());
            }
            case UPDATED_LEVEL -> {
                ProfileManager.getInstance().setProperty("currentPlayerLevel", battleStatusUI.getLevelValue());
                createStatsUpUI(battleStatusUI.getNbrLevelUp());
            }
            case UPDATED_MP -> {
                ProfileManager.getInstance().setProperty("currentPlayerMP", battleStatusUI.getMPValue());
            }
            case UPDATED_XP -> {
                ProfileManager.getInstance().setProperty("currentPlayerXP", battleStatusUI.getXPValue());
            }
            case LEVELED_UP -> {
            }
            default -> {
            }
        }
    }

    @Override
    public void onNotify(String value, ClassObserver.ClassEvent event) {
        switch (event) {
            case CHECK_UPGRADE_TREE_CLASS -> {
                String currentClass = ProfileManager.getInstance().getProperty("characterClass", String.class);
                int AP = ProfileManager.getInstance().getProperty("currentPlayerCharacterAP", Integer.class);
                int DP = ProfileManager.getInstance().getProperty("currentPlayerCharacterDP", Integer.class);
                String configFilePath = player.getEntityConfig().getClassTreePath();
                Tree tree = Tree.buildClassTree(configFilePath);
                Node node = tree.checkForClassUpgrade(currentClass, AP, DP);

                if (node != null) {
                    saveNewClass(node);

                    notificationUI.loadUpgradeClass(node.getClassId());
                }
            }
            default -> {
            }
        }
    }

    private void createStatsUpUI(int nbrLevelUp) {
        statsUpUI = new StatsUpUI(nbrLevelUp, koreanFont); // BitmapFont 전달
        statsUpUI.setPosition(battleHUDStage.getWidth() / 4, battleHUDStage.getHeight() / 4);
        statsUpUI.setKeepWithinStage(false);
        statsUpUI.setWidth(battleHUDStage.getWidth() / 2);
        statsUpUI.setHeight(battleHUDStage.getHeight() / 2);
        statsUpUI.setMovable(false);

        statsUpUI.validate();
        statsUpUI.addObserver((ClassObserver) this);
        battleHUDStage.addActor(statsUpUI);
        spellingTable.toFront();
    }

    public Stage getBattleHUDStage() {
        return battleHUDStage;
    }

    public BattleUI getBattleUI() {
        return battleUI;
    }

    public BattleStatusUI getBattleStatusUI() {
        return battleStatusUI;
    }

    public BattleInventoryUI getBattleInventoryUI() {
        return battleInventoryUI;
    }

    public Label getDmgPlayerValLabel() {
        return dmgPlayerValLabel;
    }

    public Label getDmgOpponentValLabel() {
        return dmgOpponentValLabel;
    }

    private void setOpponentDefeated() {
        this.opponentDefeated = true;
    }

    private void fillInventory() {
        Array<InventoryItemLocation> inventory = ProfileManager.getInstance().getProperty("playerInventory", Array.class);
        BattleInventoryUI.populateInventory(battleInventoryUI.getInventorySlotTable(), inventory, battleInventoryUI.getDragAndDrop(), BattleInventoryUI.PLAYER_INVENTORY, false);
    }

    @Override
    public void show() {

    }

    @Override
    public void render(float delta) {
        battleHUDStage.act(delta);
        battleHUDStage.draw();

        if (dmgPlayerValLabel.isVisible() && dmgPlayerValLabel.getY() < this.battleHUDStage.getHeight()) {
            dmgPlayerValLabel.setY(dmgPlayerValLabel.getY()+5);
        }
        if (dmgOpponentValLabel.isVisible() && dmgOpponentValLabel.getY() < this.battleHUDStage.getHeight()) {
            dmgOpponentValLabel.setY(dmgOpponentValLabel.getY()+5);
        }

        if (playerImage.getActions().size == 0 && !playerImage.getCurrentAnimationType().equals(Entity.AnimationType.LOOK_RIGHT)) {
            playerImage.setCurrentAnimation(Entity.AnimationType.LOOK_RIGHT);
        }

        if (opponentDefeated) {
            fadeTimeAlpha -= (1f / 60f) / 2;
            opponentImage.setColor(1.0f, 1.0f, 1.0f, fadeTimeAlpha);
        }
    }



    @Override
    public void resize(int width, int height) {
        battleHUDStage.getViewport().update(width, height, true);
    }

    @Override
    public void pause() {

    }

    @Override
    public void resume() {

    }

    @Override
    public void hide() {

    }

    @Override
    public void dispose() {
        battleHUDStage.dispose();
        player.dispose();
        enemy.dispose();
        battleUI.remove();
        battleStatusUI.remove();
        notificationUI.remove();
        battleInventoryUI.remove();
        playerImage.remove();
        opponentImage.remove();
        dmgPlayerLabelTable.remove();
        dmgOpponentLabelTable.remove();
        dmgOpponentValLabel.remove();
        dmgPlayerValLabel.remove();
    }
}

