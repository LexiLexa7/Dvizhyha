package dvizhyha;

public abstract class Module{
    private boolean enabled;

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

    public final void update(){
        if(enabled) onUpdate();
    }

    public final void reset(){
        setEnabled(false);
        onReset();
    }

    protected abstract void onUpdate();

    protected void onEnabled(){
    }

    protected void onDisabled(){
    }

    protected void onReset(){
    }
}
