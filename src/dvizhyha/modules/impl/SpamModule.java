package dvizhyha.modules.impl;

import arc.Core;
import arc.scene.ui.Dialog;
import dvizhyha.modules.api.Module;
import mindustry.Vars;
import mindustry.gen.Call;
import arc.util.Time;

public class SpamModule extends Module{

    private static final String TEXT_KEY = "dvizhyha-spam-text";
    private static final long SPAM_INTERVAL = 110L;

    private long lastSent;

    public SpamModule(){
        super("Автоспам");
    }

    @Override
    public void onUpdate(){
        if(Vars.player == null || !Vars.state.isGame() || Vars.state.isPaused() || !Vars.net.client()){
            return;
        }

        String text = Core.settings.getString(TEXT_KEY, "");
        if(text.isEmpty() || Time.millis() - lastSent < SPAM_INTERVAL){
            return;
        }

        lastSent = Time.millis();
        Call.sendChatMessage(text);
    }

    @Override
    public void config(){
        showTextDialog();
    }

    private void showTextDialog(){
        new Dialog("Автоспам"){
            {
                setFillParent(false);
                cont.add("Текст автоспама:").left().pad(4f);
                cont.row();
                cont.field(Core.settings.getString(TEXT_KEY, ""), text ->
                    Core.settings.put(TEXT_KEY, text == null ? "" : text))
                    .width(380f)
                    .maxTextLength(Vars.maxTextLength);
                cont.row();
                cont.button("ОК", this::hide).size(120f, 42f).padTop(6f).right();
            }
        }.show();
    }
}
