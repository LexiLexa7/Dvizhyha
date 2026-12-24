package evernight.modules.impl;

import arc.math.*;
import arc.math.geom.*;
import arc.struct.*;
import arc.util.*;
import mindustry.*;
import mindustry.gen.*;
import mindustry.game.*;
import mindustry.world.*;
import mindustry.world.blocks.defense.turrets.*;
import mindustry.world.blocks.distribution.*;
import mindustry.world.blocks.power.*;
import mindustry.type.*;
import evernight.modules.api.Category;
import evernight.modules.api.DoubleSetting;
import evernight.modules.api.Module;
import evernight.modules.api.SettingGroup;

public class BlocksModule extends Module{
    private static final int localActionsPerBurst = 50;
    private static final int localBurstMs = 100;
    private static final int remoteActionsPerBurst = 25;
    private static final int remoteBurstMs = 350;

    private final SettingGroup local = group("Local");
    private final SettingGroup server = group("Server");
    private final DoubleSetting localBudget = local.add(DoubleSetting.builder("evernight-blocks-local-budget", localActionsPerBurst)
        .name("Actions per burst (local)")
        .range(1, localActionsPerBurst)
        .step(1)
        .build());
    private final DoubleSetting localInterval = local.add(DoubleSetting.builder("evernight-blocks-local-interval", localBurstMs)
        .name("Burst interval (local), ms")
        .range(20, 2000)
        .step(10)
        .build());
    private final DoubleSetting remoteBudget = server.add(DoubleSetting.builder("evernight-blocks-remote-budget", remoteActionsPerBurst)
        .name("Actions per burst (server)")
        .range(1, remoteActionsPerBurst)
        .step(1)
        .build());
    private final DoubleSetting remoteInterval = server.add(DoubleSetting.builder("evernight-blocks-remote-interval", remoteBurstMs)
        .name("Burst interval (server), ms")
        .range(50, 3000)
        .step(10)
        .build());

    private long lastBurstTime = -1;

    public BlocksModule(){
        super("Blocks", "Randomly changes the state of your team's blocks", Category.WORLD);
    }

    @Override
    public void onEnable(){
        lastBurstTime = -1;
    }

    @Override
    public void onDisable(){
        lastBurstTime = -1;
    }

    @Override
    protected void onReset(){
        lastBurstTime = -1;
    }

    @Override
    public void onUpdate(){
        Player player = Vars.player;
        if(player == null || !Vars.state.isGame() || Vars.state.isPaused()) return;

        boolean remote = Vars.net.client();
        int budget = remote ? remoteBudget.intValue() : localBudget.intValue();
        long burstMs = remote ? remoteInterval.intValue() : localInterval.intValue();

        long now = Time.millis();
        if(lastBurstTime >= 0 && now - lastBurstTime < burstMs) return;
        lastBurstTime = now;

        Team team = player.team();
        Seq<Building> buildings = team.data().buildings;
        if(buildings.isEmpty()) return;

        int actions = 0;

        for(int i = 0; i < buildings.size && actions < budget; i++){
            Building build = buildings.get(i);
            if(build == null || !build.isValid() || build.dead() || build.team != team || build.block == null) continue;
            if(build.block instanceof PowerNode && build.power != null && build.power.links.size > 0){
                Call.tileConfig(player, build, new Point2[0]);
                actions++;
            }else if(!remote && build instanceof BeamNode.BeamNodeBuild node && hasBeamLinks(node)){
                if(disconnectBeamNode(node)) actions++;
            }
        }

        if(actions >= budget) return;

        int attempts = 0;
        while(actions < budget && attempts < budget * 8){
            attempts++;

            Building build = buildings.random();
            if(build == null || !build.isValid() || build.dead() || build.team != team || build.block == null) continue;

            if(randomize(build, player)){
                actions++;
            }
        }
    }

    private boolean hasBeamLinks(BeamNode.BeamNodeBuild node){
        for(Building link : node.links){
            if(link != null) return true;
        }
        return false;
    }

    private boolean disconnectBeamNode(BeamNode.BeamNodeBuild node){
        boolean changed = false;

        for(int i = 0; i < node.links.length; i++){
            Building prev = node.links[i];
            node.links[i] = null;
            node.dests[i] = null;

            if(prev == null) continue;
            changed = true;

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

    private boolean randomizeBridge(ItemBridge bridgeBlock, Building build, Player player){
        ItemBridge.ItemBridgeBuild bridge = (ItemBridge.ItemBridgeBuild)build;
        Tile tile = build.tile;
        Building chosen = null;
        int seen = 0;

        for(int d = 0; d < 4; d++){
            int dx = Geometry.d4x(d), dy = Geometry.d4y(d);
            for(int i = 1; i <= bridgeBlock.range; i++){
                Tile other = tile.nearby(dx * i, dy * i);
                if(other == null || other.build == null) continue;

                Building otherBuild = other.build;
                if(otherBuild == build || otherBuild.team != build.team) continue;
                if(!bridgeBlock.linkValid(tile, other, false)) continue;
                if(other.pos() == bridge.link) continue;

                seen++;
                if(Mathf.chance(1f / seen)) chosen = otherBuild;
            }
        }

        if(chosen != null){
            Call.tileConfig(player, build, new Point2(chosen.tileX() - tile.x, chosen.tileY() - tile.y));
            return true;
        }

        if(bridge.link != -1){
            Call.tileConfig(player, build, -1);
            return true;
        }

        return false;
    }

    private boolean randomize(Building build, Player player){
        Block block = build.block;

        if(block instanceof BaseTurret) return false;
        if(block instanceof ItemBridge bridgeBlock) return randomizeBridge(bridgeBlock, build, player);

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
            Call.rotateBlock(player, build, Mathf.chance(0.5f));
        }else{
            Item item = Vars.content.items().random();
            if(item == null) return false;
            Call.tileConfig(player, build, item);
        }

        return true;
    }
}
