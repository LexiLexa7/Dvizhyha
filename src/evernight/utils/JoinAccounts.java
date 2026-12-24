package evernight.utils;

import arc.*;
import arc.scene.*;
import arc.scene.ui.*;
import arc.scene.ui.layout.*;
import mindustry.*;
import mindustry.game.EventType.*;
import mindustry.ui.dialogs.*;

public class JoinAccounts{
    private static JoinDialog join;
    private static Table row;
    private static AccountsDialog dialog;

    public static void install(){
        if(Vars.ui == null || Vars.ui.join == null) return;

        join = Vars.ui.join;
        join.shown(JoinAccounts::inject);
        Events.on(ResizeEvent.class, event -> {
            if(join.isShown()) inject();
        });
    }

    public static void apply(String name){
        Core.settings.put("name", name);

        if(Vars.player != null){
            Vars.player.name(name);
        }

        if(join == null || join.cont.getChildren().size == 0) return;
        if(!(join.cont.getChildren().first() instanceof Table first)) return;

        for(Element child : first.getChildren()){
            if(child instanceof TextField field){
                field.setText(name);
                return;
            }
        }
    }

    private static void inject(){
        if(join.cont.getChildren().size == 0) return;
        if(!(join.cont.getChildren().first() instanceof Table first)) return;
        if(first == row) return;

        row = first;
        first.button("Аккаунты", JoinAccounts::show).size(150f, 54f);
    }

    private static void show(){
        if(dialog == null){
            dialog = new AccountsDialog();
        }

        dialog.show();
    }
}
