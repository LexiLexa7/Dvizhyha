package dvizhyha.utils;

import arc.struct.*;
import mindustry.*;
import mindustry.gen.*;
import mindustry.world.*;
import mindustry.world.blocks.logic.*;

public class ProcessorWipe{
    public static void clear(){
        if(Vars.player == null || !Vars.state.isGame()) return;

        Player player = Vars.player;
        boolean restricted = Vars.net.client();

        for(Building build : Groups.build){
            if(!(build instanceof LogicBlock.LogicBuild logic) || !build.isValid() || build.dead()) continue;
            if(restricted && !build.interactable(player.team())) continue;
            if(!((LogicBlock)build.block).accessible()) continue;
            if(logic.code.isEmpty() && logic.links.isEmpty()) continue;

            Call.tileConfig(player, build, LogicBlock.compress("", new Seq<>()));
        }
    }
}
