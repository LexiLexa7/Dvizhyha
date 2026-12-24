package dvizhyha.ui;

import arc.*;
import arc.graphics.Color;
import arc.input.KeyCode;
import arc.scene.ui.layout.*;
import arc.struct.Seq;
import dvizhyha.modules.api.Module;
import dvizhyha.modules.api.ModuleManager;
import dvizhyha.modules.api.Setting;
import dvizhyha.utils.ProcessorWipe;
import mindustry.Vars;
import mindustry.ui.Styles;
import mindustry.ui.dialogs.BaseDialog;
import java.util.Objects;

public class HudController{
    private static final float buttonWidth = 170f;
    private static final float buttonHeight = 40f;
    private static final float marginTop = 170f;
    private static final float marginRight = 10f;
    private static final float settingsMaxWidth = 420f;
    private static final float settingsMinWidth = 260f;
    private static final float settingsSideMargin = 40f;
    private static final float sliderMinWidth = 140f;
    private static final float valueMinWidth = 48f;

    private final ModuleManager modules;
    private boolean installed;
    private BaseDialog settingsDialog;
    private Module settingsTarget;

    public HudController(ModuleManager modules){
        this.modules = modules;
    }

    public void install(){
        if(installed || Vars.ui == null || Vars.ui.hudGroup == null) return;

        installed = true;

        Vars.ui.hudGroup.fill(table -> {
            table.top().right();
            table.marginTop(marginTop);
            table.marginRight(marginRight);
            table.visible(() -> Vars.state.isGame());

            for(Module module : modules.modules()){
                table.button(b -> {
                    b.label(() -> module.name() + (module.isEnabled() ? ": ON" : ": OFF")).pad(4f);
                    b.clicked(KeyCode.mouseRight, () -> openSettings(module));
                }, Styles.flatBordert, () -> module.setEnabled(!module.isEnabled()))
                .size(buttonWidth, buttonHeight).padTop(4f).row();
            }

            table.button(b -> b.label(() -> "Очистить логику").pad(4f),
                Styles.flatBordert, ProcessorWipe::clear
            ).size(buttonWidth, buttonHeight);

            table.row();
            table.label(this::activeText).width(buttonWidth).wrap().padTop(6f).color(Color.lightGray);
        });
    }

    public void openSettings(Module module){
        if(module == null) return;

        if(settingsDialog == null){
            settingsDialog = new BaseDialog("Настройки");
            settingsDialog.setFillParent(false);
            settingsDialog.addCloseButton();
            settingsDialog.shown(this::rebuildSettings);
        }

        settingsTarget = module;
        settingsDialog.title.setText("Настройки — " + module.name());
        settingsDialog.show();
    }

    private String activeText(){
        StringBuilder builder = new StringBuilder("Активно: ");
        boolean any = false;

        for(Module module : modules.modules()){
            if(!module.isEnabled()) continue;

            if(any) builder.append(", ");
            builder.append(module.name());
            any = true;
        }

        return any ? builder.toString() : "Активно: нет";
    }

    private void rebuildSettings(){
        Table cont = settingsDialog.cont;
        cont.clear();

        if(settingsTarget == null) return;

        float screenWidth = Core.graphics.getWidth() / Scl.scl();
        float width = Math.max(settingsMinWidth, Math.min(screenWidth - settingsSideMargin * 2f, settingsMaxWidth));

        if(settingsTarget.settings().size == 0){
            cont.add("[gray]У модуля нет настроек").width(width).pad(12f);
            return;
        }

        for(Setting<?> setting : settingsTarget.settings()){
            Table block = new Table();
            block.left();
            buildWidget(block, setting);

            if(!setting.description().isEmpty()){
                block.row();
                block.add("[gray]" + setting.description()).left().width(width).wrap().padTop(2f);
            }

            cont.add(block).width(width).left().padTop(6f).padBottom(6f).row();
        }
    }

    private void buildWidget(Table block, Setting<?> raw){
        switch(raw.type()){
            case bool -> {
                Setting<Boolean> setting = cast(raw);
                block.check(raw.name(), setting.get(), value -> setting.set(value)).left().pad(4f);
            }
            case integer -> {
                Setting<Integer> setting = cast(raw);
                float min = setting.minValue() == null ? 0f : setting.minValue().floatValue();
                float max = setting.maxValue() == null ? Math.max(min + 100f, setting.get().floatValue() + 1f) : setting.maxValue().floatValue();
                float step = setting.stepValue() == null ? 1f : Math.max(1f, setting.stepValue().floatValue());

                block.add(raw.name()).left().padRight(8f);
                block.slider(min, max, step, setting.get().floatValue(), value -> setting.set(Math.round(value)))
                    .growX().minWidth(sliderMinWidth);
                block.label(() -> raw.displayValue()).right().minWidth(valueMinWidth).padLeft(8f);
            }
            case decimal -> {
                Setting<Float> setting = cast(raw);
                float min = setting.minValue() == null ? 0f : setting.minValue();
                float max = setting.maxValue() == null ? Math.max(min + 1f, setting.get() + 0.1f) : setting.maxValue();
                float step = setting.stepValue() == null ? 0.01f : Math.max(0.001f, setting.stepValue());

                block.add(raw.name()).left().padRight(8f);
                block.slider(min, max, step, setting.get(), value -> setting.set(value))
                    .growX().minWidth(sliderMinWidth);
                block.label(() -> raw.displayValue()).right().minWidth(valueMinWidth).padLeft(8f);
            }
            case text -> {
                Setting<String> setting = cast(raw);
                int maxLength = raw.maxLength() > 0 ? raw.maxLength() : Integer.MAX_VALUE;

                block.add(raw.name()).left().padBottom(2f).row();
                block.field(setting.get(), value -> setting.set(value == null ? "" : value))
                    .growX().maxTextLength(maxLength).get();
            }
            case choice -> {
                block.add(raw.name()).left().padRight(8f);
                block.button(b -> b.label(() -> raw.displayValue()).pad(4f), Styles.grayt, () -> cycleChoice(raw))
                    .growX().minWidth(sliderMinWidth);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void cycleChoice(Setting<?> raw){
        Setting<Object> setting = (Setting<Object>)raw;
        Seq<Object> options = (Seq<Object>)raw.options();

        if(options.size == 0) return;

        int index = 0;

        for(int i = 0; i < options.size; i++){
            if(Objects.equals(options.get(i), setting.get())){
                index = (i + 1) % options.size;
                break;
            }
        }

        setting.set(options.get(index));
    }

    @SuppressWarnings("unchecked")
    private static <T> Setting<T> cast(Setting<?> setting){
        return (Setting<T>)setting;
    }
}
