package com.gdx.game.entities.player;

import java.util.HashMap;
import java.util.Map;

public class CharacterDisplayNames {
    private static final Map<String, String> names = new HashMap<>();

    static {
        names.put("WARRIOR", "전사");
        names.put("MAGE", "마법사");
        names.put("THIEF", "도적");
        names.put("GRAPPLER", "격투가");
        names.put("CLERIC", "성직자");
    }

    public static String get(String key) {
        return names.getOrDefault(key, key);
    }
}
