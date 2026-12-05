package dvizhyha;

import arc.*;
import arc.math.*;
import arc.math.geom.*;
import arc.struct.*;
import arc.util.*;
import mindustry.*;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.mod.*;
import mindustry.type.*;
import mindustry.ui.*;
import mindustry.world.*;
import mindustry.world.blocks.defense.turrets.*;
import mindustry.world.blocks.power.*;

public class DvizhyhaMod extends Mod{
    /** Whether Dvizhyha is currently enabled. */
    public static boolean enabled = false;
    /** Whether random block-state changes are enabled (requires Dvizhyha to be enabled too). */
    public static boolean blocksEnabled = false;

    /** Local play (singleplayer / hosting): at most 5 actions per 0.03 s. */
    private static final int localActionsPerWindow = 5;
    private static final long localWindowMs = 30;
    /**
     * Remote server safe mode. Vanilla dedicated servers enable anti-spam by default:
     * 25 block interactions per 6 s, with a kick after 60 attempts in the same window.
     */
    private static final int remoteActionsPerWindow = 25;
    private static final long remoteWindowMs = 6000;

    /** Last logic tick in which actions were sent. */
    private double lastActionTick = -1;
    /** Timestamps of actions sent inside the current rate window. */
    private final long[] recentActions = new long[Math.max(localActionsPerWindow, remoteActionsPerWindow)];
    private int recentActionCount = 0;

    public DvizhyhaMod(){
        Log.info("Loaded DvizhyhaMod constructor.");

        Events.on(ClientLoadEvent.class, e -> buildHud());
        Events.run(Trigger.update, this::updateBlocks);
    }

    private void buildHud(){
        if(Vars.ui == null || Vars.ui.hudGroup == null) return;

        Vars.ui.hudGroup.fill(table -> {
            table.top().right();
            table.marginTop(170f);
            table.marginRight(10f);
            table.visible(() -> Vars.state.isGame());

            //status is shown right in the button text
            table.button(b -> b.label(() -> enabled ? "Движуха: ON" : "Движуха: OFF").pad(4f),
                Styles.flatBordert, () -> enabled = !enabled
            ).size(170f, 40f).row();

            table.button(b -> b.label(() -> blocksEnabled ? "Блоки: ON" : "Блоки: OFF").pad(4f),
                Styles.flatBordert, () -> blocksEnabled = !blocksEnabled
            ).size(170f, 40f).padTop(4f);
        });
    }

    /** Randomizes block states of the local player's team, synchronized to the logic tick. */
    private void updateBlocks(){
        if(Vars.player == null || !enabled || !blocksEnabled || !Vars.state.isGame() || Vars.state.isPaused()){
            lastActionTick = -1;
            recentActionCount = 0;
            return;
        }

        //at most one batch of actions per game tick
        double tick = Vars.state.tick;
        if(lastActionTick >= 0 && tick - lastActionTick < 1) return;
        if(lastActionTick > tick) lastActionTick = -1;
        lastActionTick = tick;

        //pick rate limits: fast locally, vanilla-safe when connected to a dedicated server
        boolean remote = Vars.net.client();
        int maxActions = remote ? remoteActionsPerWindow : localActionsPerWindow;
        long windowMs = remote ? remoteWindowMs : localWindowMs;

        //sliding rate window: never exceed the limit inside the window
        long now = Time.millis();
        int kept = 0;
        for(int i = 0; i < recentActionCount; i++){
            if(now - recentActions[i] < windowMs){
                recentActions[kept++] = recentActions[i];
            }
        }
        recentActionCount = kept;

        int budget = maxActions - recentActionCount;
        if(budget <= 0) return;

        Player player = Vars.player;
        Team team = player.team();
        Seq<Building> buildings = team.data().buildings;
        if(buildings.isEmpty()) return;

        int actions = 0;
        int attempts = 0;
        //limit attempts so non-randomizable buildings cannot stall the loop
        while(actions < budget && attempts < budget * 8){
            attempts++;

            Building build = buildings.random();
            if(build == null || !build.isValid() || build.dead() || build.team != team || build.block == null) continue;

            if(randomize(build, player)){
                recentActions[recentActionCount++] = now;
                actions++;
            }
        }
    }

    /** Applies one random state change to a building. @return whether an action was sent. */
    private boolean randomize(Building build, Player player){
        Block block = build.block;

        //turrets only change their aim direction, which has no real effect - skip them
        if(block instanceof BaseTurret) return false;

        //power nodes: same as double-clicking them in-game - clear all connections
        if(block instanceof PowerNode){
            if(build.power.links.size == 0) return false;
            Call.tileConfig(player, build, new Point2[0]);
            return true;
        }

        boolean canRotate = block.rotate;
        boolean canConfigItem = block.configurations.containsKey(Item.class);

        if(!canRotate && !canConfigItem) return false;

        boolean rotate = canRotate && (!canConfigItem || Mathf.chance(0.5f));

        if(rotate){
            //turn the block left or right by 90 degrees - exactly one action
            Call.rotateBlock(player, build, Mathf.chance(0.5f));
        }else{
            //unloaders, sorters and similar item-configurable blocks get a random item
            Item item = Vars.content.items().random();
            if(item == null) return false;
            Call.tileConfig(player, build, item);
        }

        return true;
    }
}
