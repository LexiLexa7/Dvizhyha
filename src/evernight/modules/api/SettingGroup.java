package evernight.modules.api;

import arc.struct.Seq;

public final class SettingGroup{
    private final String name;
    private final Seq<Setting<?>> settings = new Seq<>();

    public SettingGroup(String name){
        this.name = name == null ? "" : name;
    }

    public String name(){
        return name;
    }

    public Seq<Setting<?>> settings(){
        return settings;
    }

    public <S extends Setting<?>> S add(S setting){
        settings.add(setting);
        return setting;
    }

    public void load(){
        for(Setting<?> setting : settings){
            setting.load();
        }
    }
}
