package evernight.utils;

import mindustry.*;
import mindustry.core.*;
import mindustry.gen.*;

public class Teleport{
    public static void to(float x, float y){
        Player player = Vars.player;
        if(player == null || player.dead()) return;

        Unit unit = player.unit();
        if(unit == null) return;

        NetClient.setPosition(x, y);
        unit.vel.setZero();
    }
}
