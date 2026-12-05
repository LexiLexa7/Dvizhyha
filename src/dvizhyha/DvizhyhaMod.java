package dvizhyha;

import arc.*;
import arc.math.*;
import arc.math.geom.*;
import arc.struct.*;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.mod.*;
import mindustry.type.*;
import mindustry.ui.*;
import mindustry.world.*;
import mindustry.world.blocks.defense.turrets.*;
import mindustry.world.blocks.distribution.*;
import mindustry.world.blocks.logic.*;
import mindustry.world.blocks.power.*;

public class DvizhyhaMod extends Mod{
    /** Whether Dvizhyha is currently enabled. */
    public static boolean enabled = false;
    /** Whether random block-state changes are enabled (requires Dvizhyha to be enabled too). */
    public static boolean blocksEnabled = false;
    /** Whether own AI units ram nearby walls and die (requires Dvizhyha to be enabled too). */
    public static boolean unitsEnabled = false;

    /** How far a unit looks for a wall to ram, in tiles. */
    private static final int wallSearchRadius = 12;
    /** Ramming speed in tiles per second. */
    private static final float ramSpeed = 60f;

    /** Local play (singleplayer / hosting): big burst of actions every 100 ms. */
    private static final int localActionsPerBurst = 50;
    private static final long localBurstMs = 100;
    /**
     * Remote server mode: a burst big enough to feel instant, while staying under the default
     * 300 packets / 3 s spam limit together with regular client snapshots.
     */
    private static final int remoteActionsPerBurst = 25;
    private static final long remoteBurstMs = 350;

    /** Timestamp of the last action burst. */
    private long lastBurstTime = -1;

    public DvizhyhaMod(){
        Log.info("Loaded DvizhyhaMod constructor.");

        Events.on(ClientLoadEvent.class, e -> buildHud());
        Events.run(Trigger.update, this::update);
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
            ).size(170f, 40f).padTop(4f).row();

            table.button(b -> b.label(() -> unitsEnabled ? "Суицид: ON" : "Суицид: OFF").pad(4f),
                Styles.flatBordert, () -> unitsEnabled = !unitsEnabled
            ).size(170f, 40f).padTop(4f).row();

            table.button(b -> b.label(() -> "Очистить процессоры").pad(4f),
                Styles.flatBordert, this::clearProcessors
            ).size(170f, 40f).padTop(4f);
        });
    }

    /** Runs every tick; blocks and unit suicide are independent and can work at the same time. */
    private void update(){
        if(Vars.player == null || !enabled || !Vars.state.isGame() || Vars.state.isPaused()){
            lastBurstTime = -1;
            return;
        }

        if(blocksEnabled){
            updateBlocks();
        }else{
            lastBurstTime = -1;
        }

        if(unitsEnabled){
            updateUnits();
        }
    }

    /** Makes every own AI unit charge the nearest wall at high speed and die on impact. */
    private void updateUnits(){
        //unit movement and deaths are simulated by the server; a remote client cannot move them
        if(Vars.net.client()) return;

        Player player = Vars.player;
        Team team = player.team();
        float step = ramSpeed * Vars.tilesize * Time.delta / 60f;

        for(int i = Groups.unit.size() - 1; i >= 0; i--){
            Unit unit = Groups.unit.index(i);
            if(unit == null || unit.dead || unit.team != team) continue;
            //don't instakill the unit the player is currently controlling
            if(!unit.isAI()) continue;

            Tile wall = findWall(unit);
            if(wall == null) continue;

            float angle = Angles.angle(unit.x, unit.y, wall.worldx(), wall.worldy());
            float dst = Mathf.dst(unit.x, unit.y, wall.worldx(), wall.worldy());
            float move = Math.min(step, dst);

            //move directly: normal unit movement stops at solid tiles instead of hitting them
            unit.x += Angles.trnsx(angle, move);
            unit.y += Angles.trnsy(angle, move);
            unit.rotation = angle;

            //once the center is inside a solid tile the unit has hit the wall
            Tile impact = Vars.world.tileWorld(unit.x, unit.y);
            if(impact != null && impact.solid()){
                unit.kill();
            }
        }
    }

    /** @return the nearest solid block (wall, cliff, container...) within the search radius. */
    private Tile findWall(Unit unit){
        int cx = unit.tileX(), cy = unit.tileY();
        Tile best = null;
        float bestDst = Float.MAX_VALUE;

        for(int dx = -wallSearchRadius; dx <= wallSearchRadius; dx++){
            for(int dy = -wallSearchRadius; dy <= wallSearchRadius; dy++){
                if(dx == 0 && dy == 0) continue;

                Tile tile = Vars.world.tile(cx + dx, cy + dy);
                if(tile == null || tile.block() == Blocks.air || !tile.solid()) continue;

                float dst = dx * dx + dy * dy;
                if(dst < bestDst){
                    bestDst = dst;
                    best = tile;
                }
            }
        }

        return best;
    }

    /** Randomizes block states of the local player's team in fast bursts. */
    private void updateBlocks(){
        //burst mode: do a lot of actions at once, then wait a short cooldown
        boolean remote = Vars.net.client();
        int budget = remote ? remoteActionsPerBurst : localActionsPerBurst;
        long burstMs = remote ? remoteBurstMs : localBurstMs;

        long now = Time.millis();
        if(lastBurstTime >= 0 && now - lastBurstTime < burstMs) return;
        lastBurstTime = now;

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
                actions++;
            }else if(!remote && build instanceof BeamNode.BeamNodeBuild node && hasBeamLinks(node)){
                //Erekir beam nodes auto-link and have no config packet, so only the host can cut them
                if(disconnectBeamNode(node)) actions++;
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
                actions++;
            }
        }
    }

    /** Wipes the code and links of every processor on the map (only editable ones in multiplayer). */
    private void clearProcessors(){
        if(Vars.player == null || !Vars.state.isGame()) return;

        Player player = Vars.player;
        //on a remote server only own/neutral blocks can be configured - enemies are rejected
        boolean restricted = Vars.net.client();

        for(Building build : Groups.build){
            if(!(build instanceof LogicBlock.LogicBuild logic) || !build.isValid() || build.dead()) continue;
            if(restricted && !build.interactable(player.team())) continue;
            if(!((LogicBlock)build.block).accessible()) continue;
            if(logic.code.isEmpty() && logic.links.isEmpty()) continue;

            //empty compressed code = no instructions and no links
            Call.tileConfig(player, build, LogicBlock.compress("", new Seq<>()));
        }
    }

    private boolean hasBeamLinks(BeamNode.BeamNodeBuild node){
        for(Building link : node.links){
            if(link != null) return true;
        }
        return false;
    }

    /**
     * Cuts all links of an Erekir beam node and splits the power graph, mirroring what
     * BeamNodeBuild.updateDirections() does when a link disappears. There is no config value
     * for beam nodes, so this can only be done by the host.
     */
    private boolean disconnectBeamNode(BeamNode.BeamNodeBuild node){
        boolean changed = false;

        for(int i = 0; i < node.links.length; i++){
            Building prev = node.links[i];
            node.links[i] = null;
            node.dests[i] = null;

            if(prev == null) continue;
            changed = true;

            //delete the reverse link too, otherwise the other node keeps drawing/using the beam
            if(prev instanceof BeamNode.BeamNodeBuild other){
                for(int j = 0; j < other.links.length; j++){
                    if(other.links[j] == node){
                        other.links[j] = null;
                        other.dests[j] = null;
                    }
                }
            }

            if(prev.isAdded() && prev.power != null){
                prev.power.links.removeValue(node.pos());
                node.power.links.removeValue(prev.pos());

                PowerGraph newgraph = new PowerGraph();
                newgraph.reflow(node);

                if(prev.power.graph != newgraph){
                    PowerGraph otherGraph = new PowerGraph();
                    otherGraph.reflow(prev);
                }
            }
        }

        return changed;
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
