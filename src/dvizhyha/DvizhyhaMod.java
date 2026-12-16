package dvizhyha;

import arc.*;
import arc.scene.ui.layout.*;
import arc.util.*;
import mindustry.*;
import mindustry.game.EventType.*;
import mindustry.mod.*;
import mindustry.ui.*;
import dvizhyha.modules.*;
import dvizhyha.utils.ItemValue;

public class DvizhyhaMod extends Mod{
    private final BlocksModule blocks = new BlocksModule();
    private final SuicideModule suicide = new SuicideModule();
    private final ItemValue itemValue = new ItemValue();
    private final DumpModule dump = new DumpModule(itemValue);

    public DvizhyhaMod(){
        Log.info("Loaded DvizhyhaMod constructor.");

        Events.on(ClientLoadEvent.class, e -> buildHud());
        Events.on(WorldLoadEvent.class, e -> resetAll());
        Events.run(Trigger.update, this::update);
    }

    private void resetAll(){
        blocks.reset();
        suicide.reset();
        dump.reset();
    }

    private void buildHud(){
        if(Vars.ui == null || Vars.ui.hudGroup == null) return;

        Vars.ui.hudGroup.fill(table -> {
            table.top().right();
            table.marginTop(170f);
            table.marginRight(10f);
            table.visible(() -> Vars.state.isGame());

            table.button(b -> b.label(() -> blocks.isEnabled() ? "Блоки: ON" : "Блоки: OFF").pad(4f),
                Styles.flatBordert, () -> blocks.setEnabled(!blocks.isEnabled())
            ).size(170f, 40f).row();

            table.button(b -> b.label(() -> suicide.isEnabled() ? "Суицид: ON" : "Суицид: OFF").pad(4f),
                Styles.flatBordert, () -> suicide.setEnabled(!suicide.isEnabled())
            ).size(170f, 40f).padTop(4f).row();

            table.button(b -> b.label(() -> dump.isEnabled() ? "Выгрузка: ON" : "Выгрузка: OFF").pad(4f),
                Styles.flatBordert, () -> dump.setEnabled(!dump.isEnabled())
            ).size(170f, 40f).padTop(4f).row();

            table.button(b -> b.label(() -> "Очистить процессоры").pad(4f),
                Styles.flatBordert, blocks::clearProcessors
            ).size(170f, 40f);
        });
    }

    private void update(){
        if(Vars.player == null || !Vars.state.isGame() || Vars.state.isPaused()) return;

        if(dump.isEnabled()){
            dump.update();
        }else{
            itemValue.updateFlow(Vars.player);
        }

        blocks.update();
        suicide.update();
    }
}
