package evernight.modules.impl;

import arc.*;
import arc.graphics.g2d.*;
import arc.input.*;
import arc.math.*;
import arc.math.geom.*;
import arc.scene.ui.layout.*;
import arc.util.*;
import evernight.modules.api.BooleanSetting;
import evernight.modules.api.Category;
import evernight.modules.api.DoubleSetting;
import evernight.modules.api.Module;
import evernight.modules.api.SettingGroup;
import evernight.utils.Teleport;
import mindustry.*;
import mindustry.gen.*;
import mindustry.graphics.*;

public class TeleportModule extends Module{
    private static final int phaseIdle = 0, phaseVerify = 1, phaseStep = 2;

    private static final long verifyMs = 500;
    private static final float snapDist = 32f;
    private static final float defaultStepFactor = 1.05f;
    private static final float arriveDist = 2f;
    private static final float progressEps = 8f;

    private final SettingGroup movement = group("Movement");
    private final SettingGroup visual = group("Visual");
    private final DoubleSetting stepFactor = movement.add(DoubleSetting.builder("evernight-teleport-step-factor", defaultStepFactor)
        .name("Step speed multiplier")
        .range(0.25, 1.1)
        .step(0.01)
        .build());
    private final BooleanSetting showMarker = visual.add(BooleanSetting.builder("evernight-teleport-marker", true)
        .name("Show target marker")
        .build());

    private int phase = phaseIdle;
    private int unitId = -1;
    private float targetX, targetY;
    private float startX, startY;
    private float prevX, prevY;
    private float anchorDist;
    private long verifyStart;

    public TeleportModule(){
        super("Teleport", "Teleports your unit to the cursor", Category.PLAYER);
        defaultBind(KeyCode.z);
    }

    @Override
    public void onBindPressed(){
        if(!isEnabled()) return;

        Player player = Vars.player;
        if(player == null || !Vars.state.isGame() || Vars.state.isPaused() || player.dead()) return;

        Unit unit = player.unit();
        if(unit == null || unit.dead) return;

        begin(unit);
    }

    @Override
    public void onDisable(){
        stop();
    }

    @Override
    protected void onReset(){
        stop();
    }

    private void stop(){
        phase = phaseIdle;
        unitId = -1;
    }

    @Override
    public void onUpdate(){
        Player player = Vars.player;
        if(player == null || !Vars.state.isGame() || Vars.state.isPaused() || player.dead()){
            stop();
            return;
        }

        Unit unit = player.unit();
        if(unit == null || unit.dead){
            stop();
            return;
        }

        if(phase == phaseIdle) return;

        if(unit.id != unitId){
            stop();
            return;
        }

        if(phase == phaseVerify){
            updateVerify(unit);
        }else{
            updateStep(unit);
        }
    }

    private void begin(Unit unit){
        Vec2 mouse = Core.input.mouseWorld();
        float x = Mathf.clamp(mouse.x, 0f, Vars.world.unitWidth());
        float y = Mathf.clamp(mouse.y, 0f, Vars.world.unitHeight());

        unitId = unit.id;
        targetX = x;
        targetY = y;
        startX = unit.x;
        startY = unit.y;
        phase = phaseVerify;
        verifyStart = Time.millis();

        Teleport.to(x, y);

        prevX = unit.x;
        prevY = unit.y;
    }

    private void updateVerify(Unit unit){
        if(jumpDetected(unit)){
            startStep(unit);
            return;
        }

        if(Time.millis() - verifyStart < verifyMs) return;

        if(Mathf.dst2(unit.x, unit.y, targetX, targetY) > Mathf.dst2(unit.x, unit.y, startX, startY)){
            startStep(unit);
        }else{
            stop();
        }
    }

    private void startStep(Unit unit){
        phase = phaseStep;
        anchorDist = Mathf.dst(unit.x, unit.y, targetX, targetY);
        prevX = unit.x;
        prevY = unit.y;
    }

    private void updateStep(Unit unit){
        boolean jumped = jumpDetected(unit);
        float dist = Mathf.dst(unit.x, unit.y, targetX, targetY);

        if(jumped){
            if(dist > anchorDist - progressEps){
                stop();
                return;
            }
            anchorDist = dist;
        }

        float step = 60f * unit.speed() * stepFactor.floatValue() * Time.delta;

        if(dist <= Math.max(step, arriveDist)){
            Teleport.to(targetX, targetY);
            stop();
            return;
        }

        Teleport.to(unit.x + (targetX - unit.x) / dist * step, unit.y + (targetY - unit.y) / dist * step);
    }

    @Override
    public void onDraw(){
        if(phase == phaseIdle || !showMarker.get()) return;

        Draw.draw(Layer.overlayUI, () -> {
            float radius = Scl.scl(6f);

            Draw.color(Pal.accent);
            Lines.stroke(Scl.scl(1.5f));
            Lines.circle(targetX, targetY, radius);
            Lines.line(targetX - radius * 1.6f, targetY, targetX + radius * 1.6f, targetY);
            Lines.line(targetX, targetY - radius * 1.6f, targetX, targetY + radius * 1.6f);
            Draw.reset();
        });
    }

    private boolean jumpDetected(Unit unit){
        boolean jumped = Mathf.dst(prevX, prevY, unit.x, unit.y) > snapDist;
        prevX = unit.x;
        prevY = unit.y;
        return jumped;
    }
}
