package evernight.modules.api;

import arc.Core;
import arc.input.KeyCode;
import arc.struct.Seq;
import java.util.Locale;

public abstract class Module{
    public final String name;
    public final String description;
    public final Category category;
    public boolean enabled;
    private final String moduleId;
    private final String enabledKey;
    private final String bindKey;
    private final Seq<SettingGroup> groups = new Seq<>();
    private final BooleanSetting toggleOnLeave;
    private SettingGroup defaultGroup;
    private KeyCode defaultBind = KeyCode.unset;
    private KeyCode bind = KeyCode.unset;

    protected Module(String name, String description, Category category){
        this.name = name;
        this.description = description == null ? "" : description;
        this.category = category;
        this.moduleId = id(getClass());
        this.enabledKey = "evernight-module-" + moduleId + "-enabled";
        this.bindKey = "evernight-module-" + moduleId + "-bind";
        this.toggleOnLeave = BooleanSetting.builder("evernight-module-" + moduleId + "-toggle-on-leave", true)
            .name("Toggle on leave")
            .description("Disable module when leaving or joining a world")
            .build();
    }

    private static String id(Class<?> type){
        String simple = type.getSimpleName();

        if(simple.endsWith("Module")){
            simple = simple.substring(0, simple.length() - "Module".length());
        }

        return simple.toLowerCase(Locale.ROOT);
    }

    public final String name(){
        return name;
    }

    public final String description(){
        return description;
    }

    public final Category category(){
        return category;
    }

    public final String enabledKey(){
        return enabledKey;
    }

    public final Seq<SettingGroup> groups(){
        return groups;
    }

    public final Seq<Setting<?>> settings(){
        Seq<Setting<?>> result = new Seq<>();

        for(SettingGroup group : groups){
            result.addAll(group.settings());
        }

        return result;
    }

    protected final SettingGroup group(String name){
        SettingGroup group = new SettingGroup(name);
        groups.add(group);
        return group;
    }

    protected final <S extends Setting<?>> S setting(S setting){
        if(defaultGroup == null){
            defaultGroup = group("General");
        }

        return defaultGroup.add(setting);
    }

    public final BooleanSetting toggleOnLeaveSetting(){
        return toggleOnLeave;
    }

    public final boolean isToggleOnLeave(){
        return toggleOnLeave.get();
    }

    public final void setToggleOnLeave(boolean state){
        toggleOnLeave.set(state);
    }

    public final KeyCode bind(){
        return bind == null ? KeyCode.unset : bind;
    }

    public final void setBind(KeyCode key){
        bind = key == null ? KeyCode.unset : key;

        if(Core.settings != null){
            Core.settings.put(bindKey, bind.name());
        }
    }

    protected final void defaultBind(KeyCode key){
        defaultBind = key == null ? KeyCode.unset : key;
    }

    public final void load(){
        for(SettingGroup group : groups){
            group.load();
        }

        toggleOnLeave.load();

        bind = defaultBind;

        if(Core.settings != null){
            Object stored = Core.settings.get(bindKey, null);

            if(stored != null){
                try{
                    bind = KeyCode.valueOf(stored.toString());
                }catch(IllegalArgumentException e){
                    bind = KeyCode.unset;
                }
            }
        }
    }

    public final boolean isEnabled(){
        return enabled;
    }

    public final void setEnabled(boolean state){
        if(enabled == state) return;

        enabled = state;

        if(Core.settings != null){
            Core.settings.put(enabledKey, state);
        }

        if(state){
            onEnable();
        }else{
            onDisable();
        }
    }

    public final void toggle(){
        setEnabled(!enabled);
    }

    public final void reset(){
        if(toggleOnLeave.get()){
            setEnabled(false);
        }

        onReset();
    }

    public void onBindPressed(){
        toggle();
    }

    public abstract void onUpdate();

    public void onDraw(){
    }

    public void onEnable(){
    }

    public void onDisable(){
    }

    protected void onReset(){
    }
}
