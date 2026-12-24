package dvizhyha.modules.api;

import arc.Core;
import arc.struct.Seq;
import java.util.Locale;

public abstract class Module{
    private final String name;
    private final String enabledKey;
    private final Seq<Setting<?>> settings = new Seq<>();
    private boolean enabled;

    protected Module(String name){
        this.name = name;
        this.enabledKey = "dvizhyha-module-" + id(getClass()) + "-enabled";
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
            onEnabled();
        }else{
            onDisabled();
        }
    }

    public final void reset(){
        setEnabled(false);
        onReset();
    }

    public abstract void onUpdate();

    public void onDraw(){
    }

    protected void onEnabled(){
    }

    protected void onDisabled(){
    }

    protected void onReset(){
    }
}
