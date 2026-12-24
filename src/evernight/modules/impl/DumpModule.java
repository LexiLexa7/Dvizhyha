package evernight.modules.impl;

import arc.math.*;
import arc.util.*;
import mindustry.*;
import mindustry.gen.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.storage.StorageBlock;
import evernight.modules.api.Category;
import evernight.modules.api.DoubleSetting;
import evernight.modules.api.Module;
import evernight.modules.api.SettingGroup;
import evernight.services.impl.ItemRankingService;

public class DumpModule extends Module{
    private static final int defaultDumpIntervalMs = 300;
    private static final int maxDumpIntervalMs = 2000;

    private final SettingGroup general = group("General");
    private final DoubleSetting dumpInterval = general.add(DoubleSetting.builder("evernight-dump-interval", defaultDumpIntervalMs)
        .name("Dump interval, ms")
        .range(defaultDumpIntervalMs, maxDumpIntervalMs)
        .step(50)
        .build());
    private final ItemRankingService ranking;
    private long lastDumpTime = -1;

    public DumpModule(ItemRankingService ranking){
        super("Dump", "Drops items from nearby storages of your team", Category.PLAYER);
        this.ranking = ranking;
    }

    @Override
    public void onEnable(){
        lastDumpTime = -1;
        ranking.suspend();
    }

    @Override
    public void onDisable(){
        lastDumpTime = -1;
        ranking.resume();
    }

    @Override
    protected void onReset(){
        lastDumpTime = -1;
    }

    @Override
    public void onUpdate(){
        Player player = Vars.player;
        if(player == null || !Vars.state.isGame() || Vars.state.isPaused()) return;

        long now = Time.millis();
        if(lastDumpTime >= 0 && now - lastDumpTime < dumpInterval.intValue()) return;
        lastDumpTime = now;

        Unit unit = player.unit();
        if(player.dead() || unit == null || unit.dead) return;

        if(unit.stack.amount > 0){
            Call.dropItem(Mathf.random(360f));
            return;
        }

        Building bestBuild = null;
        Item bestItem = null;
        float bestScore = -1f;

        for(Building build : player.team().data().buildings){
            if(!(build.block instanceof StorageBlock)) continue;
            if(!build.isValid() || build.dead() || build.items == null) continue;
            if(!build.block.hasItems || build.items.total() == 0) continue;
            if(!build.interactable(player.team())) continue;
            if(!player.within(build, Vars.itemTransferRange)) continue;

            for(Item candidate : Vars.content.items()){
                if(build.items.get(candidate) <= 0) continue;
                float score = ranking.score(candidate);
                if(score > bestScore){
                    bestScore = score;
                    bestBuild = build;
                    bestItem = candidate;
                }
            }
        }

        if(bestBuild == null || bestItem == null) return;

        int amount = unit.maxAccepted(bestItem);
        if(amount <= 0) return;

        Call.requestItem(player, bestBuild, bestItem, amount);
    }
}
