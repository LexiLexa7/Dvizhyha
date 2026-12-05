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
import mindustry.world.blocks.distribution.*;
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

        //priority 1: kill power first. Every node is disconnected before anything else is touched.
        for(int i = 0; i < buildings.size && actions < budget; i++){
            Building build = buildings.get(i);
            if(build == null || !build.isValid() || build.dead() || build.team != team || build.block == null) continue;
            if(build.block instanceof PowerNode && build.power != null && build.power.links.size > 0){
                //exactly what double-clicking a node does - drops all of its links
                Call.tileConfig(player, build, new Point2[0]);
                recentActions[recentActionCount++] = now;
                actions++;
            }
        }

        if(actions >= budget) return;

        //priority 2: randomize everything else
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

    /** Re-links an item/liquid bridge to a different nearby bridge. @return whether an action was sent. */
    private boolean randomizeBridge(ItemBridge bridgeBlock, Building build, Player player){
        ItemBridge.ItemBridgeBuild bridge = (ItemBridge.ItemBridgeBuild)build;
        Tile tile = build.tile;
        Building chosen = null;
        int seen = 0;

        //scan straight lines in all 4 directions for other bridges in range
        for(int d = 0; d < 4; d++){
            int dx = Geometry.d4x(d), dy = Geometry.d4y(d);
            for(int i = 1; i <= bridgeBlock.range; i++){
                Tile other = tile.nearby(dx * i, dy * i);
                if(other == null || other.build == null) continue;

                Building otherBuild = other.build;
                if(otherBuild == build || otherBuild.team != build.team) continue;
                //checkDouble = false: allow a one-way link even if the other side is already linked
                if(!bridgeBlock.linkValid(tile, other, false)) continue;
                //never keep the connection that was already there
                if(other.pos() == bridge.link) continue;

                seen++;
                //reservoir sampling - pick uniformly without allocating
                if(Mathf.chance(1f / seen)) chosen = otherBuild;
            }
        }

        if(chosen != null){
            //Point2 config is relative, same as clicking the bridge in-game
            Call.tileConfig(player, build, new Point2(chosen.tileX() - tile.x, chosen.tileY() - tile.y));
            return true;
        }

        //no other bridge in range: drop the old link instead of keeping it
        if(bridge.link != -1){
            Call.tileConfig(player, build, -1);
            return true;
        }

        return false;
    }

    /** Applies one random state change to a building. @return whether an action was sent. */
    private boolean randomize(Building build, Player player){
        Block block = build.block;

        //turrets only change their aim direction, which has no real effect - skip them
        if(block instanceof BaseTurret) return false;

        //bridges have no rotation, their connection is a config value - move them separately
        if(block instanceof ItemBridge bridgeBlock) return randomizeBridge(bridgeBlock, build, player);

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
