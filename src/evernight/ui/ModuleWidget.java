package evernight.ui;

import arc.func.Cons;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.input.KeyCode;
import arc.scene.event.InputEvent;
import arc.scene.event.InputListener;
import arc.scene.event.Touchable;
import arc.scene.ui.Label;
import arc.scene.ui.layout.Table;
import evernight.modules.api.Module;
import mindustry.gen.Tex;
import mindustry.graphics.Pal;

public class ModuleWidget extends Table{
    private final Module module;
    private final Cons<Module> openSettings;
    private final Label label;
    private boolean styledEnabled;

    public ModuleWidget(Module module, Cons<Module> openSettings){
        this.module = module;
        this.openSettings = openSettings;
        this.label = new Label("");

        touchable = Touchable.enabled;
        label.touchable = Touchable.disabled;
        add(label).growX().left().pad(4f);
        addListener(new InputListener(){
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, KeyCode button){
                if(button == KeyCode.mouseLeft){
                    module.toggle();
                    refreshStyle();
                    event.cancel();
                    return true;
                }

                if(button == KeyCode.mouseRight){
                    openSettings.get(module);
                    event.cancel();
                    return true;
                }

                return false;
            }
        });

        refreshStyle();
    }

    public Module module(){
        return module;
    }

    public void refreshStyle(){
        styledEnabled = module.isEnabled();
        label.setText(module.name() + (styledEnabled ? "  ON" : "  OFF"));
        label.setColor(styledEnabled ? Color.black : Color.lightGray);
    }

    @Override
    public void act(float delta){
        super.act(delta);

        if(styledEnabled != module.isEnabled()){
            refreshStyle();
        }
    }

    @Override
    protected void drawBackground(float x, float y){
        Draw.color(module.isEnabled() ? Pal.accent : Color.darkGray);
        Tex.whiteui.draw(x, y, getWidth(), getHeight());
        Draw.color();
    }
}
