package dvizhyha.utils;

import arc.*;
import arc.graphics.*;
import arc.scene.ui.*;
import arc.scene.ui.layout.*;
import arc.struct.*;
import arc.util.*;
import mindustry.gen.*;
import mindustry.ui.*;
import mindustry.ui.dialogs.*;

import static mindustry.Vars.*;

public class AccountsDialog extends BaseDialog{
    private static final String settingKey = "dvizhyha-accounts";
    private static final float hueStep = 15f;
    private static final float shadeStep = 0.1f;

    private final Seq<String> names = new Seq<>();
    private final Table list = new Table();
    private final Color color = Color.white.cpy();
    private BaseDialog colorDialog;
    private TextField input;
    private Slider hueSlider;
    private Slider shadeSlider;
    private float hue;
    private float sat;

    public AccountsDialog(){
        super("Аккаунты");

        load();
        addCloseButton();
        setFillParent(false);

        onResize(() -> {
            if(isShown()) pack();
        });

        cont.table(body -> {
            body.table(row -> {
                ImageButton swatch = row.button(Tex.whiteui, Styles.squarei, 40, this::pick).size(54f).get();
                swatch.update(() -> swatch.getStyle().imageUpColor = color);

                input = row.field(Core.settings.getString("name", ""), text -> {}).growX().pad(8f).maxTextLength(maxNameLength).get();
                row.button(Icon.add, Styles.emptyi, this::addCurrent).size(44f).pad(4f);
            }).growX().padLeft(8f).padRight(4f).row();

            ScrollPane scroll = body.pane(pane -> {
                pane.left().top();
                pane.add(list).growX().pad(4f);
            }).grow().get();

            scroll.setFadeScrollBars(false);
            scroll.setScrollbarsOnTop(true);
            scroll.setScrollingDisabled(true, false);
        }).grow();

        shown(() -> {
            input.setText(Core.settings.getString("name", ""));
            refresh();
        });
    }

    @Override
    public void pack(){
        super.pack();

        float targetWidth = Core.graphics.getWidth() / Scl.scl() * 0.5f;
        float targetHeight = Core.graphics.getHeight() / Scl.scl() * 0.65f;

        setSize(Math.max(targetWidth, 380f), Math.max(targetHeight, 280f));
        validate();
    }

    private void pick(){
        if(colorDialog == null){
            colorDialog = new BaseDialog("Цвет ника");
            colorDialog.setFillParent(false);
            colorDialog.addCloseButton();

            Image preview = new Image(Tex.whiteui);
            preview.update(() -> preview.setColor(color));
            colorDialog.cont.add(preview).size(140f).pad(8f).row();

            colorDialog.cont.table(row -> {
                row.add("Оттенок").padRight(8f);
                hueSlider = row.slider(0f, 360f, hueStep, 0f, this::updateHue).growX().get();
            }).width(300f).row();

            colorDialog.cont.table(row -> {
                row.add("Яркость").padRight(8f);
                shadeSlider = row.slider(0f, 1f, shadeStep, 1f, this::updateShade).growX().get();
            }).width(300f).padBottom(4f).row();

            colorDialog.shown(this::syncSliders);
        }

        colorDialog.show();
    }

    private void rememberHsv(){
        float[] hsv = color.toHsv(new float[3]);

        if(hsv[2] > 0.001f){
            hue = hsv[0];
            sat = hsv[1];
        }
    }

    private void updateHue(float value){
        rememberHsv();
        hue = value;

        color.fromHsv(hue, sat < 0.001f ? 1f : sat, color.value());
    }

    private void updateShade(float value){
        rememberHsv();

        color.fromHsv(hue, sat, value);
    }

    private void syncSliders(){
        rememberHsv();

        hueSlider.setValue(hue, false);
        shadeSlider.setValue(color.value(), false);
    }

    private void addCurrent(){
        String name = compose();

        if(Strings.stripColors(name).trim().isEmpty()){
            ui.showInfoFade("[scarlet]Ник не может быть пустым");
            return;
        }

        if(bytes(name) > maxNameLength){
            ui.showInfoFade("[scarlet]Ник слишком длинный: " + bytes(name) + " / " + maxNameLength);
            return;
        }

        if(names.contains(name)){
            ui.showInfoFade("[scarlet]Такой ник уже есть в списке");
            return;
        }

        names.add(name);
        save();
        refresh();
    }

    private String compose(){
        String name = input.getText().trim();

        if(color.equals(Color.white)) return name;

        return "[#" + color.toString().substring(0, 6).toUpperCase() + "]" + name + "[]";
    }

    private int bytes(String text){
        return text.getBytes(Strings.utf8).length;
    }

    private void refresh(){
        list.clear();

        for(String name : names){
            list.table(row -> {
                row.button(name, () -> {
                    JoinAccounts.apply(name);
                    hide();
                }).growX().left().pad(4f);

                row.button(Icon.trash, Styles.emptyi, () -> {
                    names.remove(name);
                    save();
                    refresh();
                }).size(44f).pad(4f);
            }).growX().row();
        }

        if(names.size == 0){
            list.add("[gray]Список пуст").pad(8f);
        }
    }

    private void load(){
        String raw = Core.settings.getString(settingKey, "");

        if(raw.isEmpty()) return;

        for(String line : raw.split("\n")){
            if(!line.isEmpty()){
                names.add(line);
            }
        }
    }

    private void save(){
        StringBuilder builder = new StringBuilder();

        for(String name : names){
            if(builder.length() > 0){
                builder.append('\n');
            }

            builder.append(name);
        }

        Core.settings.put(settingKey, builder.toString());
    }
}
