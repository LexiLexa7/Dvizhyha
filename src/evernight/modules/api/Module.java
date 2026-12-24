package evernight.modules.api;

import arc.Core;
import arc.struct.Seq;
import java.util.Locale;

public abstract class Module{
    public final String name;
    public final String description;
    public final Category category;
    public boolean enabled;
    private final String enabledKey;
    private final Seq<Setting<?>> settings = new Seq<>();

    protected Module(String name, String description, Category category){
        this.name = name;
        this.description = description == null ? "" : description;
        this.category = category;
        this.enabledKey = "evernight-module-" + id(getClass()) + "-enabled";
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

    public final Seq<Setting<?>> settings(){
        return settings;
    }

    protected final <T> Setting<T> setting(Setting<T> setting){
        settings.add(setting);
        return setting;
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
        setEnabled(false);
        onReset();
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
