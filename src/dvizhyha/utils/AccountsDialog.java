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

    private final Seq<String> names = new Seq<>();
    private final Table list = new Table();
    private final Color color = Color.white.cpy();
    private ColorPicker picker;
    private TextField input;
    private Label counter;

    public AccountsDialog(){
        super("Аккаунты");

        load();
        addCloseButton();
        setFillParent(false);

        onResize(() -> {
            if(isShown()) pack();
        });

        cont.table(row -> {
            ImageButton swatch = row.button(Tex.whiteui, Styles.squarei, 40, this::pick).size(54f).get();
            swatch.update(() -> swatch.getStyle().imageUpColor = color);

            input = row.field(Core.settings.getString("name", ""), text -> {}).growX().pad(8f).maxTextLength(maxNameLength).get();
            row.button("Добавить", this::addCurrent).size(120f, 54f);
        }).growX().row();

        counter = new Label("0 / " + maxNameLength);
        counter.update(() -> {
            int size = bytes(compose());

            counter.setText(size + " / " + maxNameLength);
            counter.setColor(size > maxNameLength ? Color.scarlet : Color.lightGray);
        });

        cont.add(counter).left().padLeft(6f).padBottom(2f);
        cont.row();

        ScrollPane scroll = cont.pane(pane -> {
            pane.left().top();
            pane.add(list).growX().pad(4f);
        }).grow().get();

        scroll.setFadeScrollBars(false);
        scroll.setScrollingDisabled(true, false);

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
        if(picker == null){
            picker = new ColorPicker();
        }

        picker.show(color, picked -> color.set(picked));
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

        return "[#" + color.toString().toUpperCase() + "]" + name + "[]";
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
