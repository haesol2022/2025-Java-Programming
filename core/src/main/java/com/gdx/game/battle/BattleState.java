package com.gdx.game.battle;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Timer;
import com.gdx.game.entities.Entity;
import com.gdx.game.entities.EntityConfig;
import com.gdx.game.inventory.InventoryObserver;
import com.gdx.game.map.MapManager;
import com.gdx.game.profile.ProfileManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.util.Map;

import static com.gdx.game.common.UtilityClass.calculateBonus;

public class BattleState extends BattleSubject {

    private static final Logger LOGGER = LoggerFactory.getLogger(BattleState.class);

    private Entity currentOpponent;
    private Entity player;

    private float speedRatioInit = 0;
    private float speedRatio = 0;

    private final float criticalMultiplier = 1.5f;

    private int currentPlayerAP;
    private int currentPlayerDP;

    // 몬스터 공격 타이머
    private Timer.Task opponentAttackCalculations;

    // 턴 중복 방지
    private boolean isTurnScheduled = false;

    public BattleState() {
        opponentAttackCalculations = getOpponentAttackCalculationTimer();

        currentPlayerAP = ProfileManager.getInstance().getProperty("currentPlayerAP", Integer.class);
        currentPlayerDP = ProfileManager.getInstance().getProperty("currentPlayerDP", Integer.class);

        updateStatWithBonus("bonusSet");

        LOGGER.debug("[전투 초기화] 플레이어 AP={}, DP={}", currentPlayerAP, currentPlayerDP);
    }

    public void resetDefaults() {
        opponentAttackCalculations.cancel();
        isTurnScheduled = false;
        LOGGER.debug("[전투 리셋] 상태 초기화 완료");
    }

    private void resetEntityBattleProps() {
        player.getEntityConfig().setPropertyValue(
                EntityConfig.EntityProperties.ENTITY_RECEIVED_CRITICAL.toString(), "false");
        player.getEntityConfig().setPropertyValue(
                EntityConfig.EntityProperties.ENTITY_HIT_DAMAGE_TOTAL.toString(), "0");

        currentOpponent.getEntityConfig().setPropertyValue(
                EntityConfig.EntityProperties.ENTITY_RECEIVED_CRITICAL.toString(), "false");
        currentOpponent.getEntityConfig().setPropertyValue(
                EntityConfig.EntityProperties.ENTITY_HIT_DAMAGE_TOTAL.toString(), "0");
    }

    public void setCurrentOpponent(Entity entity) {
        this.currentOpponent = entity;
        LOGGER.debug("[몬스터 등장] {}", entity.getEntityConfig().getEntityID());
        notifyObservers(entity, BattleObserver.BattleEvent.OPPONENT_ADDED);
    }

    public void setPlayer(Entity entity) {
        this.player = entity;
        LOGGER.debug("[플레이어 등록] {}", entity.getEntityConfig().getEntityID());
        notifyObservers(entity, BattleObserver.BattleEvent.PLAYER_ADDED);
    }

    public void setSpeedRatio(float speedRatio) {
        this.speedRatioInit = speedRatio;
        this.speedRatio = speedRatio;
        LOGGER.debug("[속도 설정] speedRatio={}", speedRatio);
    }

    /** 턴 결정 */
    public void determineTurn() {
        if (isTurnScheduled) return;

        isTurnScheduled = true;

        Timer.schedule(new Timer.Task() {
            @Override
            public void run() {
                isTurnScheduled = false;
                resetEntityBattleProps();

                LOGGER.debug("[턴 계산] speedRatio={}/{}", speedRatio, speedRatioInit);

                if (speedRatio < 1) {
                    speedRatio += speedRatioInit;
                    LOGGER.debug("[턴 결과] 몬스터 턴");
                    opponentAttacks();
                } else {
                    speedRatio--;
                    LOGGER.debug("[턴 결과] 플레이어 턴");
                    startPlayerTurn();
                }
            }
        }, 0.1f);
    }

    /** ================== 맞춤법 정답 공격 ================== */
    public void playerCorrectAnswerAttack() {
        if (currentOpponent == null) return;

        notifyObservers(currentOpponent, BattleObserver.BattleEvent.PLAYER_PHASE_START);

        int opponentDP = Integer.parseInt(
                currentOpponent.getEntityConfig().getPropertyValue(
                        EntityConfig.EntityProperties.ENTITY_PHYSICAL_DEFENSE_POINTS.toString()));

        int playerAP = currentPlayerAP; // 프로필에서 가져온 AP 사용


        LOGGER.debug("[플레이어 공격] AP={}, 몬스터 DP={}", playerAP, opponentDP);

        int damage = MathUtils.clamp(playerAP - opponentDP, 0, playerAP);

        if (BattleUtils.isSuccessful(BattleUtils.criticalChance(playerAP))) {
            damage *= criticalMultiplier;
            currentOpponent.getEntityConfig().setPropertyValue(
                    EntityConfig.EntityProperties.ENTITY_RECEIVED_CRITICAL.toString(), "true");
            LOGGER.debug("[플레이어 공격] 치명타 발생");
        }


        LOGGER.debug("[플레이어 공격] 최종 데미지={}", damage);

        applyDamageToOpponent(damage);
    }

    private void applyDamageToOpponent(int damage) {

        int beforeHP = Integer.parseInt(
                currentOpponent.getEntityConfig().getPropertyValue(
                        EntityConfig.EntityProperties.ENTITY_HEALTH_POINTS.toString()));

        int afterHP = MathUtils.clamp(beforeHP - damage, 0, beforeHP);

        if (damage > 0) {
            LOGGER.debug(
                    "[몬스터 피격] HP {} → {} ({} 데미지)",
                    beforeHP, afterHP, damage
            );
        } else {
            LOGGER.debug(
                    "[공격 무효] 플레이어 공격력이 몬스터 방어력을 넘지 못함"
            );
        }

        currentOpponent.getEntityConfig().setPropertyValue(
                EntityConfig.EntityProperties.ENTITY_HEALTH_POINTS.toString(),
                String.valueOf(afterHP));

        currentOpponent.getEntityConfig().setPropertyValue(
                EntityConfig.EntityProperties.ENTITY_HIT_DAMAGE_TOTAL.toString(),
                String.valueOf(damage));

        if (damage > 0) {
            notifyObservers(currentOpponent, BattleObserver.BattleEvent.OPPONENT_HIT_DAMAGE);
        }

        if (afterHP == 0) {
            LOGGER.debug("[몬스터 처치] 전투 종료");
            // 경험치, 골드 메시지
            String resumeMsg = currentOpponent.getEntityConfig().getResumeConfigPath();
            int xp = Integer.parseInt(currentOpponent.getEntityConfig()
                    .getPropertyValue("ENTITY_XP_REWARD"));
            int gold = Integer.parseInt(currentOpponent.getEntityConfig()
                    .getPropertyValue("ENTITY_GP_REWARD"));

            // 한글화
            resumeMsg = "경험치 " + xp + " 획득, 골드 " + gold + " 획득";
            LOGGER.debug(resumeMsg);

            calculateDrops();
            notifyObservers(currentOpponent, BattleObserver.BattleEvent.OPPONENT_DEFEATED);
        }
    }

    public void notifyOpponentHitAnimationFinished() {
        LOGGER.debug("[애니메이션 종료] 다음 턴 결정");
        determineTurn();
    }

    /** ================== 몬스터 공격 ================== */
    public void opponentAttacks() {
        if (!opponentAttackCalculations.isScheduled()) {
            Timer.schedule(opponentAttackCalculations, 1f);
        }
    }

    protected Timer.Task getOpponentAttackCalculationTimer() {
        return new Timer.Task() {
            @Override
            public void run() {
                int opponentAP = Integer.parseInt(
                        currentOpponent.getEntityConfig().getPropertyValue(
                                EntityConfig.EntityProperties.ENTITY_PHYSICAL_ATTACK_POINTS.toString()));

                int playerDP = Integer.parseInt(
                        player.getEntityConfig().getPropertyValue(
                                EntityConfig.EntityProperties.ENTITY_PHYSICAL_DEFENSE_POINTS.toString())
                );

                LOGGER.debug("[몬스터 공격] AP={}, 플레이어 DP={}", opponentAP, playerDP);

                int damage = MathUtils.clamp(opponentAP - playerDP, 0, opponentAP);

                if (BattleUtils.isSuccessful(BattleUtils.criticalChance(opponentAP))) {
                    damage *= criticalMultiplier;
                    player.getEntityConfig().setPropertyValue(
                            EntityConfig.EntityProperties.ENTITY_RECEIVED_CRITICAL.toString(), "true");
                    LOGGER.debug("[몬스터 공격] 치명타 발생");
                }

                LOGGER.debug("[플레이어 피격] 받은 데미지={}", damage);

                int hp = ProfileManager.getInstance()
                        .getProperty("currentPlayerHP", Integer.class);

                ProfileManager.getInstance().setProperty(
                        "currentPlayerHP", MathUtils.clamp(hp - damage, 0, hp));

                player.getEntityConfig().setPropertyValue(
                        EntityConfig.EntityProperties.ENTITY_HIT_DAMAGE_TOTAL.toString(),
                        String.valueOf(damage));

                notifyObservers(player, BattleObserver.BattleEvent.PLAYER_HIT_DAMAGE);
                notifyObservers(currentOpponent, BattleObserver.BattleEvent.OPPONENT_TURN_DONE);
            }
        };
    }

    public void startPlayerTurn() {
        LOGGER.debug("[플레이어 턴 시작]");
        notifyObservers(player, BattleObserver.BattleEvent.PLAYER_TURN_START);
    }

    private void calculateDrops() {
        Array<EntityConfig.Drop> drops = currentOpponent.getEntityConfig().getDrops();
        for (EntityConfig.Drop drop : drops) {
            if (BattleUtils.isSuccessful(drop.getProbability())) {
                String itemID = drop.getItemTypeID();
                String itemName = getItemName(itemID); // ID → 이름 변환
                LOGGER.debug("[아이템 드랍] {}를 획득했다", itemName);
                notifyObservers(itemID, InventoryObserver.InventoryEvent.DROP_ITEM_ADDED);
            }
        }
    }

    private String getItemName(String itemID) {
        switch (itemID) {
            case "HERB001": return "약초";
            case "FUR001": return "모피";
            default: return itemID;
        }
    }

    /** ================== 맞춤법 오답 처리 ================== */
    public void playerMissed() {
        LOGGER.debug("[오답] 플레이어 공격 실패 → 턴 종료");
        notifyObservers(player, BattleObserver.BattleEvent.PLAYER_MISSED);
        determineTurn();
    }

    public interface BattleEscapeListener {
        void onPlayerEscape();
    }

    private BattleEscapeListener escapeListener;

    public void setEscapeListener(MapManager mapManager) {
        this.escapeListener = mapManager::handlePlayerEscape;
    }

    /** ================== 플레이어 도망 ================== */
    public void playerRuns() {
        LOGGER.debug("[도망] 플레이어가 전투에서 이탈");

        if (opponentAttackCalculations != null) {
            opponentAttackCalculations.cancel();
        }

        isTurnScheduled = false;
        notifyObservers(player, BattleObserver.BattleEvent.PLAYER_RUN);

        // ⚡ Escape listener 호출
        if (escapeListener != null) {
            escapeListener.onPlayerEscape();
        }
    }


    private void updateStatWithBonus(String bonusAttribute) {
        String playerAP = "currentPlayerAP";
        String playerDP = "currentPlayerDP";

        Map<String, Integer> bonusMap =
                calculateBonus(bonusAttribute, playerAP, playerDP);

        Map<String, String> mapping = Map.of(
                EntityConfig.EntityProperties.ENTITY_PHYSICAL_ATTACK_POINTS.name(), playerAP,
                EntityConfig.EntityProperties.ENTITY_PHYSICAL_DEFENSE_POINTS.name(), playerDP
        );

        mapping.forEach((key, value) -> {
            if (bonusMap.get(key) != null) {
                try {
                    Field valueField = this.getClass().getDeclaredField(value);
                    int currentValue = valueField.getInt(this);
                    valueField.setInt(this, currentValue + bonusMap.get(key));
                } catch (NoSuchFieldException | IllegalAccessException e) {
                    throw new RuntimeException(e);
                }
            }
        });
    }



}
