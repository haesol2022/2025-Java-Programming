package com.gdx.game.screen.cutscene;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Action;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.actions.RunnableAction;
import com.gdx.game.GdxGame;
import com.gdx.game.animation.AnimatedImage;
import com.gdx.game.entities.Entity;
import com.gdx.game.entities.EntityFactory;
import com.gdx.game.manager.ResourceManager;
import com.gdx.game.map.MapFactory;

public class CreatorIntroScreen extends CutSceneBaseScreen {
    private Action setupScene01;
    private AnimatedImage creator;

    public CreatorIntroScreen(GdxGame game, ResourceManager resourceManager) {
        super(game, resourceManager);

        creator = getAnimatedImage(EntityFactory.EntityType.THIEF);
        creator.setName("제작자");

        setupScene01 = new RunnableAction() {
            @Override
            public void run() {
                hideMessage();
                mapManager.loadMap(MapFactory.MapType.TOPPLE);
                mapManager.disableCurrentMapMusic();
                setCameraPosition(17, 10);

                creator.setCurrentAnimation(Entity.AnimationType.WALK_UP);
                creator.setVisible(true);
                creator.setPosition(17, 0);
            }
        };

        getStage().addActor(creator);
    }

    Action getCutsceneAction() {
        setupScene01.reset();
        getSwitchScreenAction().reset();

        return Actions.sequence(
                Actions.addAction(setupScene01),
                Actions.delay(1),
                Actions.addAction(Actions.moveTo(17, 10, 5, Interpolation.linear), creator),
                Actions.delay(Float.parseFloat("2.5")),
                Actions.addAction(Actions.run(() -> creator.setCurrentAnimation(Entity.AnimationType.IMMOBILE))),
                Actions.run(() -> showMessage(creator,
                        "안녕, 모험가! 게임에 온 걸 환영해!")),
                Actions.delay(5),

                Actions.run(() -> showMessage(creator,
                        "여긴 말 한 마디, 글자 하나가 곧 싸움의 힘이 되는 세계야.")),
                Actions.delay(5),

                Actions.run(() -> showMessage(creator,
                        "몬스터와 싸우려면, 그들이 내는 맞춤법 문제를 맞혀야만 해.")),
                Actions.delay(5),

                Actions.run(() -> showMessage(creator,
                        "올바른 표현을 고르면 공격이 나가고, 문제를 많이 맞힐수록 더 큰 데미지를 입힐 수 있어.")),
                Actions.delay(5),

                Actions.run(() -> showMessage(creator,
                        "자, 이세계의 맞춤법 용사가 될 준비됐지? 재미있게 놀다 가!")),
                Actions.delay(3),
                Actions.after(getSwitchScreenAction())
        );

    }
}
