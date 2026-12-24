package evernight.ui;

import arc.*;
import arc.input.*;
import arc.scene.event.*;
import arc.scene.ui.*;
import arc.scene.ui.layout.*;
import evernight.modules.api.BooleanSetting;
import evernight.modules.api.DoubleSetting;
import evernight.modules.api.Module;
import evernight.modules.api.Setting;
import evernight.modules.api.SettingGroup;
import evernight.modules.api.StringSetting;
import mindustry.graphics.Pal;
import mindustry.ui.Styles;

public class ModuleSettingsWindow extends Dialog{
    private static final float windowWidth = 420f;
    private static final float screenMargin = 60f;
    private static final float minWindowWidth = 280f;
    private static final float sliderMinWidth = 150f;
    private static final float valueMinWidth = 52f;
    private static final float closeSize = 34f;
    private static final float bindHeight = 46f;

    private final Module module;
    private TextButton bindButton;
    private boolean listening;

    public ModuleSettingsWindow(Module module){
        super(module.name(), Styles.defaultDialog);
        this.module = module;

        setMovable(true);
        setKeepWithinStage(true);
        setFillParent(false);
        titleTable.button("X", Styles.grayt, () -> hide(null)).size(closeSize).padLeft(8f);

        buildContent();

        addCaptureListener(new InputListener(){
            @Override
            public boolean keyDown(InputEvent event, KeyCode key){
                if(listening){
                    event.cancel();

                    if(key == KeyCode.escape || key == KeyCode.unset){
                        finishBind(KeyCode.unset);
                    }else{
                        finishBind(key);
                    }

                    return true;
                }

                if(key == KeyCode.escape || key == KeyCode.back){
                    event.cancel();
                    hide(null);
                    return true;
                }

                return false;
            }
        });
    }

    private float contentWidth(){
        float screenWidth = Core.graphics.getWidth() / Scl.scl();
        return Math.max(minWindowWidth, Math.min(windowWidth, screenWidth - screenMargin));
    }

    private void buildContent(){
        float width = contentWidth();
        boolean any = false;

        for(SettingGroup group : module.groups()){
            if(group.settings().size == 0) continue;

            any = true;
            cont.add(group.name()).left().color(Pal.accent).padTop(8f).padBottom(2f).row();

            for(Setting<?> setting : group.settings()){
                Table block = new Table();
                block.left();
                buildSetting(block, setting, width);
                cont.add(block).width(width).left().padTop(4f).padBottom(4f).row();
            }
        }

        if(!any){
            cont.add("[gray]This module has no settings").width(width).center().pad(8f).row();
        }

        cont.row();
        cont.check("Toggle on leave", module.isToggleOnLeave(), value -> module.setToggleOnLeave(value))
            .left().padTop(8f).padBottom(4f).row();

        bindButton = buttons.button("", Styles.grayt, this::startListening).growX().height(bindHeight).pad(4f).get();
        refreshBindText();
    }

    private void buildSetting(Table block, Setting<?> setting, float width){
        if(setting instanceof BooleanSetting bool){
            block.check(bool.name(), bool.get(), value -> bool.set(value)).left().pad(4f);
            addDescription(block, setting, width, 1);
        }else if(setting instanceof DoubleSetting number){
            block.add(number.name()).left().padRight(8f);
            block.slider((float)number.minValue(), (float)number.maxValue(), (float)number.stepValue(), number.floatValue(),
                value -> number.set((double)value)).growX().minWidth(sliderMinWidth);
            block.label(() -> number.displayValue()).right().minWidth(valueMinWidth).padLeft(8f);
            addDescription(block, setting, width, 3);
        }else if(setting instanceof StringSetting text){
            int maxLength = text.maxLength() > 0 ? text.maxLength() : Integer.MAX_VALUE;
            block.add(text.name()).left().padBottom(2f);
            block.row();
            block.field(text.get(), value -> text.set(value == null ? "" : value)).growX().maxTextLength(maxLength);
            addDescription(block, setting, width, 1);
        }
    }

    private void addDescription(Table block, Setting<?> setting, float width, int colspan){
        if(setting.description().isEmpty()) return;

        block.row();
        block.add("[gray]" + setting.description()).left().width(width).wrap().padTop(2f).colspan(colspan);
    }

    private void startListening(){
        listening = true;
        refreshBindText();

        if(Core.scene != null){
            Core.scene.setKeyboardFocus(this);
        }
    }

    private void finishBind(KeyCode key){
        module.setBind(key);
        listening = false;
        refreshBindText();

        if(Core.scene != null){
            Core.scene.setKeyboardFocus(this);
        }
    }

    private void refreshBindText(){
        if(bindButton == null) return;

        if(listening){
            bindButton.setText("Press a key... (Escape to clear)");
            return;
        }

        KeyCode key = module.bind();
        bindButton.setText(key == null || key == KeyCode.unset ? "Bind: None" : "Bind: " + key.getName());
    }
}
