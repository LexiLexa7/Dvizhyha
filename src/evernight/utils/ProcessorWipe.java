package evernight.utils;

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
            if(!build.isValid() || build.dead()) continue;
            if(restricted && !build.interactable(player.team())) continue;

            if(build instanceof LogicBlock.LogicBuild logic){
                if(!((LogicBlock)build.block).accessible()) continue;
                if(logic.code.isEmpty() && logic.links.isEmpty()) continue;

                Call.tileConfig(player, build, LogicBlock.compress("", new Seq<>()));
            }else if(build instanceof CanvasBlock.CanvasBuild canvas){
                if(blank(canvas.data)) continue;

                Call.tileConfig(player, build, new byte[canvas.data.length]);
            }else if(build instanceof MessageBlock.MessageBuild message){
                if(!((MessageBlock)build.block).accessible()) continue;
                if(message.message.length() == 0) continue;

                Call.tileConfig(player, build, "");
            }
        }
    }

    private static boolean blank(byte[] data){
        for(byte b : data){
            if(b != 0) return false;
        }

        return true;
    }
}
