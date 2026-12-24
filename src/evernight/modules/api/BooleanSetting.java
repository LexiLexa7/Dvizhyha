package evernight.modules.api;

import arc.Core;

public final class BooleanSetting extends Setting<Boolean>{
    private BooleanSetting(Builder builder){
        super(builder.key, builder.name, builder.description, builder.defaultValue);
    }

    @Override
    public void load(){
        if(Core.settings == null) return;

        Object stored = Core.settings.get(key, null);
        value = stored instanceof Boolean bool ? bool : Boolean.TRUE.equals(defaultValue);
    }

    @Override
    public String displayValue(){
        return Boolean.toString(Boolean.TRUE.equals(value));
    }

    @Override
    protected Boolean normalize(Boolean next){
        return next == null ? defaultValue : next;
    }

    @Override
    protected void save(){
        if(Core.settings == null) return;

        Core.settings.put(key, Boolean.TRUE.equals(value));
    }

    public static Builder builder(String key, boolean defaultValue){
        return new Builder(key, defaultValue);
    }

    public static final class Builder{
        private final String key;
        private final boolean defaultValue;
        private String name;
        private String description = "";

        private Builder(String key, boolean defaultValue){
            this.key = key;
            this.defaultValue = defaultValue;
            this.name = key;
        }

        public Builder name(String name){
            this.name = name == null ? key : name;
            return this;
        }

        public Builder description(String description){
            this.description = description == null ? "" : description;
            return this;
        }

        public BooleanSetting build(){
            return new BooleanSetting(this);
        }
    }
}
