package evernight.utils;

import arc.math.*;
import arc.struct.*;
import mindustry.*;
import mindustry.gen.*;
import mindustry.world.*;

public class Walls{
    private final Seq<Tile> tiles = new Seq<>();
    private boolean cached;
    private boolean hasSolid;
    private boolean hasLegSolid;

    public void reset(){
        tiles.clear();
        cached = false;
        hasSolid = false;
        hasLegSolid = false;
    }

    public void ensure(){
        if(cached) return;

        tiles.clear();
        hasSolid = false;
        hasLegSolid = false;

        for(int x = 0; x < Vars.world.width(); x++){
            for(int y = 0; y < Vars.world.height(); y++){
                Tile tile = Vars.world.tile(x, y);
                if(tile != null && (tile.solid() || tile.legSolid())){
                    tiles.add(tile);
                    if(tile.solid()) hasSolid = true;
                    if(tile.legSolid()) hasLegSolid = true;
                }
            }
        }

        cached = true;
    }

    public boolean kills(Unit unit, Tile tile){
        if(tile == null) return false;
        if(unit.type.flying || unit.type.canBoost) return false;
        return unit.type.allowLegStep ? tile.legSolid() : tile.solid();
    }

    public boolean killable(Unit unit){
        if(unit.type.flying || unit.type.canBoost) return false;
        return unit.type.allowLegStep ? hasLegSolid : hasSolid;
    }

    public boolean standsIn(Unit unit){
        if(!cached) return false;
        Tile tile = unit.tileOn();
        return tile != null && tiles.contains(tile) && kills(unit, tile);
    }

    public Tile find(Unit unit){
        if(unit.type.flying || unit.type.canBoost) return null;

        Tile best = null;
        float bestDst = Float.MAX_VALUE;

        for(Tile tile : tiles){
            if(!kills(unit, tile)) continue;

            float dst = Mathf.dst2(unit.x, unit.y, tile.worldx(), tile.worldy());
            if(dst < bestDst){
                bestDst = dst;
                best = tile;
            }
        }

        return best;
    }
}
