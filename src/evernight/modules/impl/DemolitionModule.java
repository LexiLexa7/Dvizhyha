package evernight.modules.impl;

import arc.math.*;
import arc.struct.*;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.entities.units.*;
import mindustry.gen.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.ConstructBlock.*;
import evernight.modules.api.Category;
import evernight.modules.api.DoubleSetting;
import evernight.modules.api.Module;
import evernight.modules.api.SettingGroup;

public class DemolitionModule extends Module{
    private static final int turretPriority = 0;
    private static final int productionPriority = 1;
    private static final int otherPriority = 2;
    private static final int infrastructurePriority = 3;
    private static final int defaultMaxPending = 10;
    private static final int defaultActionIntervalMs = 25;
    private static final int defaultPendingTimeoutMs = 1500;
    private static final int defaultFailedCooldownMs = 4000;

    private final SettingGroup plans = group("Plans");
    private final SettingGroup timing = group("Timing");
    private final DoubleSetting maxPending = plans.add(DoubleSetting.builder("evernight-demolition-max-pending", defaultMaxPending)
        .name("Max active plans")
        .range(1, 30)
        .step(1)
        .build());
    private final DoubleSetting actionInterval = timing.add(DoubleSetting.builder("evernight-demolition-action-interval", defaultActionIntervalMs)
        .name("New target interval, ms")
        .range(10, 500)
        .step(5)
        .build());
    private final DoubleSetting pendingTimeout = timing.add(DoubleSetting.builder("evernight-demolition-pending-timeout", defaultPendingTimeoutMs)
        .name("Confirmation timeout, ms")
        .range(200, 5000)
        .step(50)
        .build());
    private final DoubleSetting failedCooldown = timing.add(DoubleSetting.builder("evernight-demolition-failed-cooldown", defaultFailedCooldownMs)
        .name("Retry delay, ms")
        .range(500, 10000)
        .step(100)
        .build());

    private final Seq<Pending> pending = new Seq<>();
    private final IntMap<Long> failedUntil = new IntMap<>();
    private long lastActionAt;

    public DemolitionModule(){
        super("Demolition", "Leaves buildings as unfinished constructs", Category.WORLD);
    }

    @Override
    public void onEnable(){
        resetState();
    }

    @Override
    public void onDisable(){
        resetState();
    }

    @Override
    protected void onReset(){
        resetState();
    }

    private void resetState(){
        for(Pending entry : pending){
            entry.cancel();
        }
        pending.clear();
        failedUntil.clear();
        lastActionAt = 0;
    }

    @Override
    public void onUpdate(){
        Player player = Vars.player;
        if(player == null || !Vars.state.isGame() || Vars.state.isPaused()) return;

        long now = Time.millis();
        updatePending(now);

        if(player.dead() || !player.isBuilder()) return;

        Unit unit = player.unit();
        if(unit == null || unit.dead || !unit.canBuild() || !unit.updateBuilding) return;
        if(pending.size >= maxPending.intValue()) return;
        if(now - lastActionAt < actionInterval.intValue()) return;

        Tile target = findTarget(unit, now);
        if(target == null) return;

        BuildPlan plan = new BuildPlan(target.x, target.y);
        unit.addBuild(plan, false);
        pending.add(new Pending(plan, unit, target, now));
        lastActionAt = now;
    }

    private void updatePending(long now){
        for(int i = pending.size - 1; i >= 0; i--){
            Pending entry = pending.get(i);
            boolean started = entry.tile.block() != entry.block;
            boolean timedOut = now - entry.since >= pendingTimeout.intValue();

            if(started || timedOut){
                entry.cancel();
                if(timedOut){
                    failedUntil.put(entry.tile.pos(), now + failedCooldown.intValue());
                }
                pending.remove(i);
            }
        }
    }

    private Tile findTarget(Unit unit, long now){
        float range = unit.type.buildRange;
        int radius = (int)Math.ceil(range / Vars.tilesize) + 1;
        int cx = Mathf.round(unit.x / Vars.tilesize);
        int cy = Mathf.round(unit.y / Vars.tilesize);
        int minX = Math.max(0, cx - radius), maxX = Math.min(Vars.world.width() - 1, cx + radius);
        int minY = Math.max(0, cy - radius), maxY = Math.min(Vars.world.height() - 1, cy + radius);

        Tile best = null;
        int bestPriority = Integer.MAX_VALUE;
        float bestDistance = Float.MAX_VALUE;

        for(int x = minX; x <= maxX; x++){
            for(int y = minY; y <= maxY; y++){
                Tile tile = Vars.world.tile(x, y);
                if(tile == null || tile.block() == Blocks.air) continue;
                if(tile.build instanceof ConstructBuild) continue;
                if(tile.build != null && tile.build.tile != tile) continue;
                if(hasPlan(unit, tile)) continue;
                if(!inRange(unit, tile, range) || !Build.validBreak(unit.team(), x, y)) continue;
                if(isPending(tile) || retryBlocked(tile, now)) continue;

                int priority = priority(tile.block());
                float distance = unit.dst2(planX(tile), planY(tile));

                if(priority < bestPriority || (priority == bestPriority && distance < bestDistance)){
                    best = tile;
                    bestPriority = priority;
                    bestDistance = distance;
                }
            }
        }

        return best;
    }

    private boolean hasPlan(Unit unit, Tile tile){
        for(BuildPlan plan : unit.plans){
            if(plan.x == tile.x && plan.y == tile.y) return true;
        }
        return false;
    }

    private boolean isPending(Tile tile){
        for(Pending entry : pending){
            if(entry.tile == tile) return true;
        }
        return false;
    }

    private boolean retryBlocked(Tile tile, long now){
        Long until = failedUntil.get(tile.pos());
        return until != null && until > now;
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
        if(block.category == mindustry.type.Category.turret) return turretPriority;
        if(block.category == mindustry.type.Category.production || block.category == mindustry.type.Category.crafting || block.category == mindustry.type.Category.units){
            return productionPriority;
        }
        if(block.category == mindustry.type.Category.distribution || block.category == mindustry.type.Category.liquid || block.category == mindustry.type.Category.power){
            return infrastructurePriority;
        }
        return otherPriority;
    }

    private static class Pending{
        final BuildPlan plan;
        final Unit unit;
        final Tile tile;
        final Block block;
        final long since;

        Pending(BuildPlan plan, Unit unit, Tile tile, long since){
            this.plan = plan;
            this.unit = unit;
            this.tile = tile;
            this.block = tile.block();
            this.since = since;
        }

        void cancel(){
            if(unit.isAdded()){
                unit.removeBuild(plan.x, plan.y, true);
            }
        }
    }
}