package evernight.modules.api;

public abstract class Setting<T>{
    protected final String key;
    protected final String name;
    protected final String description;
    protected final T defaultValue;
    protected T value;

    protected Setting(String key, String name, String description, T defaultValue){
        this.key = key;
        this.name = name == null ? key : name;
        this.description = description == null ? "" : description;
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    public String key(){
        return key;
    }

    public String name(){
        return name;
    }

    public String description(){
        return description;
    }

    public T get(){
        return value;
    }

    public void set(T next){
        T normalized = normalize(next);

        if(java.util.Objects.equals(value, normalized)) return;

        value = normalized;
        save();
    }

    public void reset(){
        set(defaultValue);
    }

    public abstract void load();

    public abstract String displayValue();

    protected abstract T normalize(T next);

    protected abstract void save();
}
