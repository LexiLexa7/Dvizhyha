package dvizhyha.modules;

import arc.math.*;
import arc.util.*;
import mindustry.*;
import mindustry.gen.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.storage.StorageBlock;
import dvizhyha.utils.ItemValue;

public class DumpModule{
    private static final long dumpIntervalMs = 300;

    private long lastDumpTime = -1;
    private final ItemValue value = new ItemValue();

    public void reset(){
        lastDumpTime = -1;
        value.reset();
    }

    public void pause(){
        lastDumpTime = -1;
    }

    public void updateFlow(Player player){
        value.updateFlow(player);
    }

    public void update(){
        long now = Time.millis();
        if(lastDumpTime >= 0 && now - lastDumpTime < dumpIntervalMs) return;
        lastDumpTime = now;

        Player player = Vars.player;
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
                float score = value.score(candidate);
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
