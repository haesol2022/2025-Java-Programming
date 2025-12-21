package com.gdx.game.map;

import com.gdx.game.map.worldMap.HouseMap;
import com.gdx.game.map.worldMap.ToppleRoad1;
import com.gdx.game.map.worldMap.Topple;

import java.util.Hashtable;

public class MapFactory {
    //All maps for the game
    private static Hashtable<MapType, Map> mapTable = new Hashtable<>();

    public enum MapType {
        TOPPLE_ROAD_1,
        TOPPLE,
        HOUSE_MAP
    }

    public static Hashtable<MapType, Map> getMapTable() {
        return mapTable;
    }

    public static Map getMap(MapType mapType) {
        Map map = null;
        switch(mapType) {
            case TOPPLE_ROAD_1:
                map = mapTable.get(MapType.TOPPLE_ROAD_1);
                if (map == null) {
                    map = new ToppleRoad1();
                    mapTable.put(MapType.TOPPLE_ROAD_1, map);
                }
                break;
            case TOPPLE:
                map = mapTable.get(MapType.TOPPLE);
                if (map == null) {
                    map = new Topple();
                    mapTable.put(MapType.TOPPLE, map);
                }
                break;
            case HOUSE_MAP:
                map = mapTable.get(MapType.HOUSE_MAP);
                if (map == null) {
                    map = new HouseMap();  // ← 새 집 맵 클래스
                    mapTable.put(MapType.HOUSE_MAP, map);
                }
                break;

            default:
                break;
        }
        return map;
    }

    public static void clearCache() {
        for(Map map: mapTable.values()) {
            map.dispose();
        }
        mapTable.clear();
    }
}
