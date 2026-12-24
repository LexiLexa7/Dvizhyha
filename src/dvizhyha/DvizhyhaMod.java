package dvizhyha;

import arc.*;
import arc.input.*;
import arc.scene.ui.layout.*;
import arc.util.*;
import mindustry.*;
import mindustry.game.EventType.*;
import mindustry.mod.*;
import mindustry.ui.*;
import dvizhyha.modules.api.Module;
import dvizhyha.modules.impl.*;
import dvizhyha.services.api.Service;
import dvizhyha.services.impl.ItemRankingService;
import dvizhyha.utils.*;

public class DvizhyhaMod extends Mod{
    private final ItemRankingService itemRanking = new ItemRankingService();
    private final Service[] services = {itemRanking};
    private final Module[] modules = {
        new BlocksModule(),
        new SuicideModule(),
        new DumpModule(itemRanking),
        new DemolitionModule(),
        new SpamModule(),
        new TeleportModule()
    };

    public DvizhyhaMod(){
        Log.info("Loaded DvizhyhaMod constructor.");

        Events.on(ClientLoadEvent.class, e -> buildHud());
        Events.on(ClientLoadEvent.class, e -> JoinAccounts.install());
        Events.on(WorldLoadEvent.class, e -> resetAll());
        Events.run(Trigger.update, this::update);
    }

    private void resetAll(){
        for(Service service : services){
            service.reset();
        }

        for(Module module : modules){
            module.reset();
        }
    }

    private void buildHud(){
        if(Vars.ui == null || Vars.ui.hudGroup == null) return;

        Vars.ui.hudGroup.fill(table -> {
            table.top().right();
            table.marginTop(170f);
            table.marginRight(10f);
            table.visible(() -> Vars.state.isGame());

            for(Module module : modules){
                table.button(b -> {
                    b.label(() -> module.name() + (module.isEnabled() ? ": ON" : ": OFF")).pad(4f);
                    b.clicked(KeyCode.mouseRight, module::config);
                }, Styles.flatBordert, () -> module.setEnabled(!module.isEnabled())
                ).size(170f, 40f).padTop(4f).row();
            }

            table.button(b -> b.label(() -> "Очистить логику").pad(4f),
                Styles.flatBordert, ProcessorWipe::clear
            ).size(170f, 40f);
        });
    }

    private void update(){
        for(Service service : services){
            service.onUpdate();
        }

        for(Module module : modules){
            if(module.isEnabled()){
                module.onUpdate();
            }
        }
    }
}
