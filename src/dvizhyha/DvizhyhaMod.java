package dvizhyha;

import arc.*;
import arc.scene.ui.layout.*;
import arc.util.*;
import mindustry.*;
import mindustry.game.EventType.*;
import mindustry.mod.*;
import mindustry.ui.*;
import dvizhyha.modules.*;

public class DvizhyhaMod extends Mod{
    public static boolean blocksEnabled = false;
    public static boolean unitsEnabled = false;
    public static boolean dumpEnabled = false;

    private final BlocksModule blocks = new BlocksModule();
    private final SuicideModule suicide = new SuicideModule();
    private final DumpModule dump = new DumpModule();

    public DvizhyhaMod(){
        Log.info("Loaded DvizhyhaMod constructor.");

        Events.on(ClientLoadEvent.class, e -> buildHud());
        Events.on(WorldLoadEvent.class, e -> resetAll());
        Events.run(Trigger.update, this::update);
    }

    private void resetAll(){
        blocksEnabled = false;
        unitsEnabled = false;
        dumpEnabled = false;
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

            table.button(b -> b.label(() -> blocksEnabled ? "Блоки: ON" : "Блоки: OFF").pad(4f),
                Styles.flatBordert, () -> blocksEnabled = !blocksEnabled
            ).size(170f, 40f).row();

            table.button(b -> b.label(() -> unitsEnabled ? "Суицид: ON" : "Суицид: OFF").pad(4f),
                Styles.flatBordert, () -> {
                    unitsEnabled = !unitsEnabled;
                    if(!unitsEnabled) suicide.reset();
                }
            ).size(170f, 40f).padTop(4f).row();

            table.button(b -> b.label(() -> dumpEnabled ? "Выгрузка: ON" : "Выгрузка: OFF").pad(4f),
                Styles.flatBordert, () -> dumpEnabled = !dumpEnabled
            ).size(170f, 40f).padTop(4f).row();

            table.button(b -> b.label(() -> "Очистить процессоры").pad(4f),
                Styles.flatBordert, blocks::clearProcessors
            ).size(170f, 40f);
        });
    }

    private void update(){
        if(Vars.player == null || !Vars.state.isGame() || Vars.state.isPaused()){
            blocks.pause();
            suicide.pause();
            dump.pause();
            return;
        }

        if(blocksEnabled){
            blocks.update();
        }else{
            blocks.pause();
        }

        if(unitsEnabled){
            suicide.update();
        }else{
            suicide.pause();
        }

        if(dumpEnabled){
            dump.update();
        }else{
            dump.pause();
            dump.updateFlow(Vars.player);
        }
    }
}
