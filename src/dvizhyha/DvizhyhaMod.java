package dvizhyha;

import arc.*;
import arc.util.*;
import mindustry.*;
import mindustry.game.EventType.*;
import mindustry.mod.*;
import mindustry.ui.*;

public class DvizhyhaMod extends Mod{
    /** Whether Dvizhyha is currently enabled. */
    public static boolean enabled = false;

    public DvizhyhaMod(){
        Log.info("Loaded DvizhyhaMod constructor.");

        Events.on(ClientLoadEvent.class, e -> buildHud());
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
            ).size(170f, 40f);
        });
    }

    @Override
    public void loadContent(){
        Log.info("Loading Dvizhyha content.");
    }
}
