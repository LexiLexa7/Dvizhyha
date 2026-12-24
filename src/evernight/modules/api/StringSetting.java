package evernight.modules.api;

import arc.Core;
import arc.func.Cons;

public final class StringSetting extends Setting<String>{
    private final int maxLength;
    private final Cons<String> listener;

    private StringSetting(Builder builder){
        super(builder.key, builder.name, builder.description, builder.defaultValue);
        this.maxLength = builder.maxLength;
        this.listener = builder.listener;
        this.value = normalize(builder.defaultValue);
    }

    public int maxLength(){
        return maxLength;
    }

    @Override
    public void set(String next){
        String normalized = normalize(next);

        if(java.util.Objects.equals(value, normalized)) return;

        value = normalized;
        save();

        if(listener != null){
            listener.get(value);
        }
    }

    @Override
    public void load(){
        if(Core.settings == null) return;

        Object stored = Core.settings.get(key, null);
        value = normalize(stored == null ? defaultValue : stored.toString());
    }

    @Override
    public String displayValue(){
        return value == null ? "" : value;
    }

    @Override
    protected String normalize(String next){
        String text = next == null ? defaultValue : next;

        if(text == null) text = "";

        if(maxLength > 0 && text.length() > maxLength){
            text = text.substring(0, maxLength);
        }

        return text;
    }

    @Override
    protected void save(){
        if(Core.settings == null) return;

        Core.settings.put(key, value == null ? "" : value);
    }

    public static Builder builder(String key, String defaultValue){
        return new Builder(key, defaultValue);
    }

    public static final class Builder{
        private final String key;
        private final String defaultValue;
        private String name;
        private String description = "";
        private int maxLength;
        private Cons<String> listener;

        private Builder(String key, String defaultValue){
            this.key = key;
            this.defaultValue = defaultValue == null ? "" : defaultValue;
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

        public Builder maxLength(int maxLength){
            this.maxLength = Math.max(0, maxLength);
            return this;
        }

        public Builder onChange(Cons<String> listener){
            this.listener = listener;
            return this;
        }

        public StringSetting build(){
            return new StringSetting(this);
        }
    }
}
