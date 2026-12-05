package dvizhyha;

import arc.*;
import arc.util.*;
import mindustry.game.EventType.*;
import mindustry.mod.*;
import mindustry.ui.dialogs.*;

public class DvizhyhaMod extends Mod{

    public DvizhyhaMod(){
        Log.info("Loaded DvizhyhaMod constructor.");

        //listen for game load event
        Events.on(ClientLoadEvent.class, e -> {
            //show dialog upon startup
            Time.runTask(10f, () -> {
                BaseDialog dialog = new BaseDialog("dvizhyha");
                dialog.cont.add("Dvizhyha is here").row();
                //mod sprites are prefixed with the mod name (this mod is called 'dvizhyha' in its config)
                dialog.cont.image(Core.atlas.find("dvizhyha-frog")).pad(20f).row();
                dialog.cont.button("Nice", dialog::hide).size(100f, 50f);
                dialog.show();
            });
        });
    }

    @Override
    public void loadContent(){
        Log.info("Loading Dvizhyha content.");
    }
}
