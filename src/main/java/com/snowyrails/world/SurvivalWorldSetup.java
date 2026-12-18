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
        return settings(name,Difficulty.NORMAL);
    }
    public static LevelSettings settings(String name,Difficulty difficulty){
        if(difficulty==Difficulty.PEACEFUL)throw new IllegalArgumentException("Campaign requires hostile encounters");
        var rules=new GameRules();rules.getRule(GameRules.RULE_SPAWN_RADIUS).set(0,null);
        return new LevelSettings(name,GameType.SURVIVAL,false,difficulty,false,rules,WorldDataConfiguration.DEFAULT);
    }
}
