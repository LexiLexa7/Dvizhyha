package evernight.services.impl;

import arc.struct.*;
import arc.util.*;
import mindustry.*;
import mindustry.gen.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.production.*;
import mindustry.world.blocks.storage.StorageBlock;
import mindustry.world.consumers.*;
import evernight.services.api.Service;
import java.util.Arrays;

public class ItemRankingService extends Service{
    private static final long flowIntervalMs = 500;
    private static ObjectMap<Item, Float> statics;

    private final ObjectMap<Item, Float> flow = new ObjectMap<>();
    private long lastFlowTime = -1;
    private boolean suspended;
    private int[] flowLast;
    private int[] flowTotals;

    @Override
    public void onUpdate(){
        if(suspended || Vars.player == null || !Vars.state.isGame() || Vars.state.isPaused()) return;

        Player player = Vars.player;
        long now = Time.millis();
        if(lastFlowTime >= 0 && now - lastFlowTime < flowIntervalMs) return;

        int size = Vars.content.items().size;
        if(flowTotals == null || flowTotals.length != size){
            flowTotals = new int[size];
            flowLast = new int[size];
        }

        fill(player);

        if(lastFlowTime < 0){
            lastFlowTime = now;
            System.arraycopy(flowTotals, 0, flowLast, 0, size);
            return;
        }

        float dt = (now - lastFlowTime) / 1000f;
        lastFlowTime = now;

        for(int i = 0; i < size; i++){
            int delta = flowTotals[i] - flowLast[i];
            flowLast[i] = flowTotals[i];

            Item item = Vars.content.items().get(i);
            float value = flow.get(item, 0f);
            if(delta > 0){
                value += (delta / dt - value) * 0.3f;
            }else{
                value *= 0.9f;
            }
            if(value < 0.001f) value = 0f;
            flow.put(item, value);
        }
    }

    @Override
    public void reset(){
        flow.clear();
        lastFlowTime = -1;
        suspended = false;
    }

    public void suspend(){
        suspended = true;
    }

    public void resume(){
        suspended = false;
        lastFlowTime = -1;
    }

    public float score(Item item){
        if(statics == null) statics = compute();
        return statics.get(item, item.cost) / (1f + flow.get(item, 0f));
    }

    private void fill(Player player){
        Arrays.fill(flowTotals, 0);

        for(Building build : player.team().data().buildings){
            if(!(build.block instanceof StorageBlock)) continue;
            if(!build.isValid() || build.dead() || build.items == null) continue;
            if(!build.block.hasItems || build.items.total() == 0) continue;
            if(!build.interactable(player.team())) continue;
            if(!player.within(build, Vars.itemTransferRange)) continue;

            build.items.each((item, amount) -> flowTotals[item.id] += amount);
        }
    }

    private static ObjectMap<Item, Float> compute(){
        ObjectMap<Item, Float> values = new ObjectMap<>();

        for(Item item : Vars.content.items()){
            values.put(item, item.cost);
        }

        for(Block block : Vars.content.blocks()){
            float inputCost = 0f;
            for(Consume consume : block.consumers){
                if(consume instanceof ConsumeItems items){
                    for(ItemStack stack : items.items){
                        inputCost += stack.item.cost * stack.amount;
                    }
                }
            }
            if(inputCost <= 0f) continue;

            ItemStack[] outputs = null;
            if(block instanceof GenericCrafter crafter && (crafter.outputItems != null || crafter.outputItem != null)){
                outputs = crafter.outputItems != null ? crafter.outputItems : new ItemStack[]{crafter.outputItem};
            }
            if(outputs == null && block instanceof Separator separator){
                outputs = separator.results;
            }
            if(outputs == null || outputs.length == 0) continue;

            for(ItemStack out : outputs){
                if(out == null || out.item == null) continue;
                float craft = inputCost / (out.amount * outputs.length);
                if(craft > values.get(out.item, 0f)){
                    values.put(out.item, craft);
                }
            }
        }

        for(Item item : Vars.content.items()){
            if(item.lowPriority){
                values.put(item, values.get(item, item.cost) * 0.5f);
            }
        }

        return values;
    }
}
