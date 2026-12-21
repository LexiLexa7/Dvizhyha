package dvizhyha.modules.impl;

import arc.struct.*;
import arc.util.*;
import mindustry.*;
import mindustry.entities.units.*;
import mindustry.gen.*;
import mindustry.type.*;
import mindustry.world.*;
import dvizhyha.modules.api.Module;

public class DemolitionModule extends Module{
    private static final int turretPriority = 0;
    private static final int productionPriority = 1;
    private static final int otherPriority = 2;
    private static final int infrastructurePriority = 3;
    private static final long actionIntervalMs = 50;
    private static final long rescanDelayMs = 1000;

    private final Seq<Target> targets = new Seq<>();
    private final IntSet processed = new IntSet();

    private BuildPlan pendingPlan;
    private Unit pendingUnit;
    private long lastActionAt;
    private long rescanAt;
    private int nextTarget;

    public DemolitionModule(){
        super("Снос");
    }

    @Override
    protected void onEnabled(){
        resetQueue();
        rebuildQueue();
    }

    @Override
    protected void onDisabled(){
        resetQueue();
    }

    @Override
    protected void onReset(){
        resetQueue();
    }

    private void resetQueue(){
        cancelPending();
        targets.clear();
        processed.clear();
        lastActionAt = 0;
        rescanAt = 0;
        nextTarget = 0;
    }

    private void cancelPending(){
        if(pendingPlan != null && pendingUnit != null && pendingUnit.isAdded()){
            pendingUnit.removeBuild(pendingPlan.x, pendingPlan.y, true);
        }
        pendingPlan = null;
        pendingUnit = null;
    }

    @Override
    public void onUpdate(){
        cancelPending();

        Player player = Vars.player;
        if(player == null || !Vars.state.isGame() || Vars.state.isPaused() || player.dead() || !player.isBuilder()) return;

        Unit unit = player.unit();
        if(unit == null || unit.dead || !unit.canBuild() || !unit.updateBuilding) return;

        long now = Time.millis();

        if(nextTarget >= targets.size){
            if(now < rescanAt) return;
            rebuildQueue();
            if(targets.isEmpty()){
                rescanAt = now + rescanDelayMs;
                return;
            }
        }

        if(now - lastActionAt < actionIntervalMs) return;

        Target target = targets.get(nextTarget++);
        Tile tile = target.tile;
        if(!isValidTarget(unit, tile)) return;

        BuildPlan plan = new BuildPlan(tile.x, tile.y);
        unit.addBuild(plan, false);

        pendingPlan = plan;
        pendingUnit = unit;
        lastActionAt = now;
        processed.add(tile.pos());
        Call.beginBreak(unit, unit.team(), tile.x, tile.y);
    }

    private void rebuildQueue(){
        targets.clear();
        nextTarget = 0;

        Player player = Vars.player;
        if(player == null || player.unit() == null || Vars.world == null || Vars.world.tiles == null) return;

        Unit unit = player.unit();
        float range = Vars.state.rules.infiniteResources ? Float.MAX_VALUE : unit.type.buildRange;

        for(Tile tile : Vars.world.tiles){
            if(tile.build != null && tile.build.tile != tile) continue;
            if(processed.contains(tile.pos()) || !inRange(unit, tile, range)) continue;
            if(!Build.validBreak(unit.team(), tile.x, tile.y)) continue;
            targets.add(new Target(tile, priority(tile.block()), unit.dst2(planX(tile), planY(tile))));
        }

        targets.sort((first, second) -> {
            int priority = Integer.compare(first.priority, second.priority);
            return priority != 0 ? priority : Float.compare(first.distance, second.distance);
        });
    }

    private boolean isValidTarget(Unit unit, Tile tile){
        if(tile == null || tile.build != null && tile.build.tile != tile) return false;
        float range = Vars.state.rules.infiniteResources ? Float.MAX_VALUE : unit.type.buildRange;
        return inRange(unit, tile, range) && Build.validBreak(unit.team(), tile.x, tile.y);
    }

    private boolean inRange(Unit unit, Tile tile, float range){
        return unit.within(planX(tile), planY(tile), range);
    }

    private float planX(Tile tile){
        return tile.x * Vars.tilesize + tile.block().offset;
    }

    private float planY(Tile tile){
        return tile.y * Vars.tilesize + tile.block().offset;
    }

    private int priority(Block block){
        if(block.category == Category.turret) return turretPriority;
        if(block.category == Category.production || block.category == Category.crafting || block.category == Category.units){
            return productionPriority;
        }
        if(block.category == Category.distribution || block.category == Category.liquid || block.category == Category.power){
            return infrastructurePriority;
        }
        return otherPriority;
    }

    private static class Target{
        final Tile tile;
        final int priority;
        final float distance;

        Target(Tile tile, int priority, float distance){
            this.tile = tile;
            this.priority = priority;
            this.distance = distance;
        }
    }
}