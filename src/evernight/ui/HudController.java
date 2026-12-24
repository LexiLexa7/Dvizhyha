package evernight.ui;

import arc.*;
import arc.input.*;
import arc.scene.event.*;
import arc.scene.ui.*;
import evernight.modules.api.Category;
import evernight.modules.api.Module;
import evernight.modules.api.ModuleManager;
import mindustry.Vars;
import mindustry.game.EventType.Trigger;
import mindustry.ui.Styles;

public class HudController{
    private static final String menuBindName = "evernight_menu";
    private static final String menuBindCategory = "evernight";
    private static final float titleCloseSize = 34f;

    private final ModuleManager modules;
    private final KeyBind menuBind;
    private boolean installed;
    private Dialog gui;
    private ModuleSettingsWindow settingsWindow;

    public HudController(ModuleManager modules){
        this.modules = modules;
        this.menuBind = registerMenuBind();
    }

    private static KeyBind registerMenuBind(){
        for(KeyBind existing : KeyBind.all){
            if(existing.name.equals(menuBindName)) return existing;
        }

        return KeyBind.add(menuBindName, KeyCode.shiftRight, menuBindCategory);
    }

    public void install(){
        if(installed || Vars.ui == null || Vars.ui.hudGroup == null) return;

        installed = true;
        gui = buildGui();
        Events.run(Trigger.update, this::update);
    }

    private Dialog buildGui(){
        Dialog dialog = new Dialog("Evernight", Styles.defaultDialog);
        dialog.setMovable(true);
        dialog.setKeepWithinStage(true);
        dialog.setFillParent(false);
        dialog.titleTable.button("X", Styles.grayt, () -> dialog.hide(null)).size(titleCloseSize).padLeft(8f);

        for(Category category : Category.values()){
            dialog.cont.add(new CategoryWindow(category, modules, this::openSettings))
                .width(CategoryWindow.columnWidth).top().pad(4f);
        }

        dialog.closeOnBack();
        return dialog;
    }

    public void openSettings(Module module){
        if(module == null) return;

        if(settingsWindow != null){
            settingsWindow.hide(null);
        }

        settingsWindow = new ModuleSettingsWindow(module);
        settingsWindow.show();
        settingsWindow.toFront();
    }

    private void update(){
        if(!installed || gui == null || Core.scene == null || Core.input == null) return;
        if(!Core.input.keyTap(menuBind) || Core.scene.hasField()) return;

        Dialog active = Core.scene.getDialog();
        boolean ours = active == gui || (settingsWindow != null && active == settingsWindow);

        if(ours){
            closeGui();
        }else if(!Core.scene.hasDialog() && !gui.isShown()){
            gui.show();
            gui.toFront();
        }
    }

    private void closeGui(){
        if(settingsWindow != null && settingsWindow.isShown()){
            settingsWindow.hide(null);
        }

        if(gui != null && gui.isShown()){
            gui.hide(null);
        }
    }
}
