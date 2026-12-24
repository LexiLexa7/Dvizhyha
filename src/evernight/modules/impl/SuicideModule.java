package evernight.modules.impl;

import arc.math.*;
import arc.struct.*;
import arc.util.*;
import mindustry.*;
import mindustry.gen.*;
import mindustry.world.*;
import evernight.modules.api.Category;
import evernight.modules.api.Module;
import evernight.utils.Teleport;
import evernight.utils.Walls;

public class SuicideModule extends Module{
    private static final int phaseIdle = 0, phaseAcquiring = 1, phaseKilling = 2;

    private static final long attemptTimeoutMs = 10000;
    private static final long acquireSettleMs = 250;
    private static final long acquireTimeoutMs = 600;
    private static final long acquireThrottleMs = 400;
    private static final long acquireRetryDelayMs = 2000;
    private static final int maxAcquireAttempts = 3;
    private static final long killSettleMs = 250;
    private static final int maxReleasesWithoutKill = 3;

    private final Walls walls = new Walls();
    private final IntSet usedIds = new IntSet();

    private int phase = phaseIdle;
    private int unitId = -1;
    private Tile wall;
    private boolean wallSearched;
    private long attemptStart;
    private long wallSettleAt;

    private Unit target;
    private int targetId = -1;
    private int baseUnitId = -1;
    private long sentAt;
    private long lastSentAt;
    private int acquireAttempts;
    private long quietUntil;

    private int lastReleasedId = -1;
    private int releasesWithoutKill;

    public SuicideModule(){
        super("Suicide", "Destroys your team's units by teleporting them into a lethal wall", Category.EXPLOIT);
    }

    @Override
    public void onEnable(){
        resetAttempt();
    }

    @Override
    public void onDisable(){
        resetAttempt();
        clearReleased();
    }

    @Override
    protected void onReset(){
        resetAttempt();
        clearReleased();
        walls.reset();
    }

    private void resetAttempt(){
        phase = phaseIdle;
        unitId = -1;
        wall = null;
        wallSearched = false;
        attemptStart = 0;
        wallSettleAt = 0;
        target = null;
        targetId = -1;
        baseUnitId = -1;
        sentAt = 0;
        lastSentAt = 0;
        acquireAttempts = 0;
        quietUntil = 0;
    }

    private void clearReleased(){
        usedIds.clear();
        lastReleasedId = -1;
        releasesWithoutKill = 0;
    }

    @Override
    public void onUpdate(){
        Player player = Vars.player;
        if(player == null || !Vars.state.isGame() || Vars.state.isPaused()){
            resetAttempt();
            return;
        }

        Unit unit = player.unit();

        if(player.dead() || unit == null || unit.dead){
            resetAttempt();
            return;
        }

        walls.ensure();

        if(phase == phaseAcquiring){
            updateAcquire(unit);
        }else if(phase == phaseKilling && unitId != unit.id){
            activateOrIdle(unit);
        }else if(phase == phaseIdle){
            startAcquire(player, unit);
        }

        if(phase == phaseKilling && unitId == unit.id){
            updateTeleport(player, unit);
        }
    }

    private void startAcquire(Player player, Unit unit){
        long now = Time.millis();

        if(!Vars.state.rules.possessionAllowed){
            activateOrIdle(unit);
            return;
        }

        if(now < quietUntil) return;

        if(acquireAttempts >= maxAcquireAttempts){
            acquireAttempts = 0;
            quietUntil = now + acquireRetryDelayMs;
            activateOrIdle(unit);
            return;
        }

        if(now - lastSentAt < acquireThrottleMs) return;

        Unit next = findTarget(player);
        if(next == null){
            acquireAttempts = 0;
            activateOrIdle(unit);
            return;
        }

        Call.unitControl(player, next);

        target = next;
        targetId = next.id;
        baseUnitId = unit.id;
        sentAt = now;
        lastSentAt = now;
        acquireAttempts++;
        phase = phaseAcquiring;
    }

    private void updateAcquire(Unit unit){
        long now = Time.millis();

        if(target == null || target.dead){
            phase = phaseIdle;
            return;
        }

        if(unit.id == targetId){
            if(now - sentAt >= acquireSettleMs){
                activate(unit);
            }
            return;
        }

        if(unit.id != baseUnitId){
            phase = phaseIdle;
            activateOrIdle(unit);
            return;
        }

        if(now - sentAt >= acquireTimeoutMs){
            phase = phaseIdle;
        }
    }

    private void activate(Unit unit){
        phase = phaseKilling;
        unitId = unit.id;
        attemptStart = Time.millis();
        wallSettleAt = 0;
        wall = null;
        wallSearched = false;
        target = null;
        targetId = -1;
        baseUnitId = -1;
        acquireAttempts = 0;
        quietUntil = 0;
    }

    private void activateOrIdle(Unit unit){
        if(walls.killable(unit)){
            activate(unit);
        }else{
            phase = phaseIdle;
            unitId = -1;
        }
    }

    private Unit findTarget(Player player){
        Unit best = null;
        float bestDst = Float.MAX_VALUE;

        for(Unit other : Groups.unit){
            if(other == null || other.dead) continue;
            if(other.team != player.team() || !other.isAI() || !other.playerControllable()) continue;
            if(!walls.killable(other)) continue;
            if(usedIds.contains(other.id)) continue;
            if(walls.standsIn(other)) continue;

            float dst = Mathf.dst2(player.x, player.y, other.x, other.y);
            if(dst < bestDst){
                bestDst = dst;
                best = other;
            }
        }

        return best;
    }

    private void updateTeleport(Player player, Unit unit){
        if(wall == null && !wallSearched){
            wall = walls.find(unit);
            wallSearched = true;
        }else if(wall != null && !walls.kills(unit, wall)){
            wall = walls.find(unit);
        }

        if(wall == null) return;

        Teleport.to(wall.worldx(), wall.worldy());

        long now = Time.millis();

        if(wallSettleAt == 0){
            wallSettleAt = now;
        }else if(now - wallSettleAt >= killSettleMs){
            switchOrRelease(player, unit);
            return;
        }

        if(now - attemptStart > attemptTimeoutMs){
            setEnabled(false);
        }
    }

    private void switchOrRelease(Player player, Unit unit){
        long now = Time.millis();

        Tile on = unit.tileOn();
        if(on == null || on != wall){
            setEnabled(false);
            return;
        }

        if(lastReleasedId != -1){
            Unit previous = Groups.unit.getByID(lastReleasedId);
            if(previous != null && !previous.dead && !walls.standsIn(previous)){
                if(++releasesWithoutKill >= maxReleasesWithoutKill){
                    setEnabled(false);
                    return;
                }
            }else{
                releasesWithoutKill = 0;
            }
        }

        lastReleasedId = unit.id;
        usedIds.add(unit.id);

        Unit next = findTarget(player);
        if(next == null){
            Call.unitClear(player);
            setEnabled(false);
            return;
        }

        Call.unitControl(player, next);
        target = next;
        targetId = next.id;
        baseUnitId = unit.id;
        sentAt = now;
        lastSentAt = now;
        acquireAttempts = 0;
        phase = phaseAcquiring;
        wallSettleAt = 0;
    }
}
