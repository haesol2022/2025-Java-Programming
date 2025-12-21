package com.gdx.game.map.worldMap;

import com.gdx.game.map.MapFactory;
import com.gdx.game.map.Map;
import com.gdx.game.audio.AudioObserver;

import static com.gdx.game.audio.AudioObserver.AudioTypeEvent.TOPPLE_THEME;  // 또는 새 BGM

public class HouseMap extends Map {

    private static String mapPath = "asset/map/House.tmx";  // ← 새 .tmx 경로

    public HouseMap() {
        super(MapFactory.MapType.HOUSE_MAP, mapPath);
        // NPC 없음! 빈 맵
    }

    @Override
    public AudioObserver.AudioTypeEvent getMusicTheme() {
        return TOPPLE_THEME;  // 기존 BGM 재사용 또는 새 BGM
    }

    @Override
    public void unloadMusic() {
        notify(AudioObserver.AudioCommand.MUSIC_STOP, getMusicTheme());
    }

    @Override
    public void loadMusic() {
        notify(AudioObserver.AudioCommand.MUSIC_LOAD, getMusicTheme());
        notify(AudioObserver.AudioCommand.MUSIC_PLAY_LOOP, getMusicTheme());
    }
}
