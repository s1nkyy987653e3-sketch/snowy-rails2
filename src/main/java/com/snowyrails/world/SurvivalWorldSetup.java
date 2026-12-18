package com.snowyrails.world;

import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;

/** Explicit new campaign creation; old saves remain available through the Worlds button. */
public final class SurvivalWorldSetup {
    private SurvivalWorldSetup() {}
    public static LevelSettings settings(String name){
        var rules=new GameRules();rules.getRule(GameRules.RULE_SPAWN_RADIUS).set(0,null);
        return new LevelSettings(name,GameType.SURVIVAL,false,Difficulty.NORMAL,false,rules,WorldDataConfiguration.DEFAULT);
    }
}
