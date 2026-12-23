package dvizhyha.utils;

import arc.*;
import arc.scene.ui.*;
import arc.scene.ui.layout.*;
import arc.struct.*;
import mindustry.gen.*;
import mindustry.ui.*;
import mindustry.ui.dialogs.*;

import static mindustry.Vars.*;

public class AccountsDialog extends BaseDialog{
    private static final String settingKey = "dvizhyha-accounts";

    private final Seq<String> names = new Seq<>();
    private final Table list = new Table();
    private TextField input;

    public AccountsDialog(){
        super("Аккаунты");

        load();
        addCloseButton();

        cont.table(row -> {
            input = row.field(Core.settings.getString("name", ""), text -> {}).growX().maxTextLength(maxNameLength).get();
            row.button("Добавить", this::addCurrent).size(120f, 54f);
        }).growX().row();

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

    private void addCurrent(){
        String name = input.getText().trim();

        if(name.isEmpty() || names.contains(name)) return;

        names.add(name);
        save();
        refresh();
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
