package dvizhyha.modules.api;

public abstract class Module{
    private final String name;
    private boolean enabled;

    protected Module(String name){
        this.name = name;
    }

    public final String name(){
        return name;
    }

    public final boolean isEnabled(){
        return enabled;
    }

    public final void setEnabled(boolean state){
        if(enabled == state) return;
        enabled = state;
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

    public void config(){
    }

    public abstract void onUpdate();

    protected void onEnabled(){
    }

    protected void onDisabled(){
    }

    protected void onReset(){
    }
}
