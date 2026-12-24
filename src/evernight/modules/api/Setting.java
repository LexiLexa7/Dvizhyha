package evernight.modules.api;

import arc.Core;
import arc.func.Cons;
import arc.struct.Seq;
import arc.util.Strings;
import java.util.Objects;

public final class Setting<T>{
    public enum Type{
        bool, integer, decimal, text, choice
    }

    private final Type type;
    private final String key;
    private final String name;
    private final String description;
    private final T defaultValue;
    private final T minValue;
    private final T maxValue;
    private final T stepValue;
    private final Seq<T> options;
    private final int maxLength;
    private final Cons<T> listener;
    private T value;

    private Setting(Builder<T> builder){
        this.type = builder.type;
        this.key = builder.key;
        this.name = builder.name;
        this.description = builder.description;
        this.defaultValue = builder.defaultValue;
        this.minValue = builder.minValue;
        this.maxValue = builder.maxValue;
        this.stepValue = builder.stepValue;
        this.maxLength = builder.maxLength;
        this.listener = builder.listener;
        this.options = new Seq<>();

        for(T option : builder.options){
            this.options.add(option);
        }

        if(type == Type.choice && options.size == 0 && defaultValue != null){
            options.add(defaultValue);
        }

        this.value = normalize(defaultValue);
    }

    public Type type(){
        return type;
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

    public T defaultValue(){
        return defaultValue;
    }

    public T minValue(){
        return minValue;
    }

    public T maxValue(){
        return maxValue;
    }

    public T stepValue(){
        return stepValue;
    }

    public Seq<T> options(){
        return options;
    }

    public int maxLength(){
        return maxLength;
    }

    public T get(){
        return value;
    }

    public void set(T next){
        T normalized = normalize(next);

        if(Objects.equals(value, normalized)) return;

        value = normalized;
        save();

        if(listener != null){
            listener.get(value);
        }
    }

    public void reset(){
        set(defaultValue);
    }

    public void load(){
        if(Core.settings == null) return;

        T loaded;

        switch(type){
            case bool -> loaded = cast(Boolean.valueOf(Core.settings.getBool(key, Boolean.TRUE.equals(defaultValue))));
            case integer -> loaded = cast(Integer.valueOf(Core.settings.getInt(key, ((Number)defaultValue).intValue())));
            case decimal -> loaded = cast(Float.valueOf(Core.settings.getFloat(key, ((Number)defaultValue).floatValue())));
            case text -> loaded = cast(Core.settings.getString(key, (String)defaultValue));
            case choice -> {
                String stored = Core.settings.getString(key, defaultValue == null ? "" : defaultValue.toString());
                T found = defaultValue;

                for(T option : options){
                    if(option != null && option.toString().equals(stored)){
                        found = option;
                        break;
                    }
                }

                loaded = found;
            }
            default -> loaded = defaultValue;
        }

        value = normalize(loaded);
    }

    public String displayValue(){
        switch(type){
            case integer -> {
                return Integer.toString(((Number)value).intValue());
            }
            case decimal -> {
                return Strings.fixed(((Number)value).floatValue(), 2);
            }
            default -> {
                return value == null ? "" : value.toString();
            }
        }
    }

    private void save(){
        if(Core.settings == null) return;

        switch(type){
            case bool -> Core.settings.put(key, Boolean.TRUE.equals(value));
            case integer -> Core.settings.put(key, ((Number)value).intValue());
            case decimal -> Core.settings.put(key, ((Number)value).floatValue());
            case text, choice -> Core.settings.put(key, value == null ? "" : value.toString());
        }
    }

    @SuppressWarnings("unchecked")
    private T normalize(T next){
        if(next == null) return defaultValue;

        switch(type){
            case integer -> {
                int v = ((Number)next).intValue();

                if(minValue != null) v = Math.max(v, ((Number)minValue).intValue());
                if(maxValue != null) v = Math.min(v, ((Number)maxValue).intValue());

                return (T)Integer.valueOf(v);
            }
            case decimal -> {
                float v = ((Number)next).floatValue();

                if(minValue != null) v = Math.max(v, ((Number)minValue).floatValue());
                if(maxValue != null) v = Math.min(v, ((Number)maxValue).floatValue());

                return (T)Float.valueOf(v);
            }
            case text -> {
                String text = next.toString();

                if(maxLength > 0 && text.length() > maxLength){
                    text = text.substring(0, maxLength);
                }

                return (T)text;
            }
            case choice -> {
                for(T option : options){
                    if(Objects.equals(option, next)) return option;
                }

                return defaultValue;
            }
            default -> {
                return next;
            }
        }
    }

    @SuppressWarnings("unchecked")
    private T cast(Object value){
        return (T)value;
    }

    public static Builder<Boolean> bool(String key, boolean defaultValue){
        return new Builder<>(Type.bool, key, defaultValue);
    }

    public static Builder<Integer> integer(String key, int defaultValue){
        return new Builder<>(Type.integer, key, defaultValue);
    }

    public static Builder<Float> decimal(String key, float defaultValue){
        return new Builder<>(Type.decimal, key, defaultValue);
    }

    public static Builder<String> text(String key, String defaultValue){
        return new Builder<>(Type.text, key, defaultValue == null ? "" : defaultValue);
    }

    @SafeVarargs
    public static <T> Builder<T> choice(String key, T defaultValue, T... optionValues){
        Builder<T> builder = new Builder<>(Type.choice, key, defaultValue);

        for(T option : optionValues){
            builder.options(option);
        }

        return builder;
    }

    public static final class Builder<T>{
        private final Type type;
        private final String key;
        private final T defaultValue;
        private String name;
        private String description = "";
        private T minValue;
        private T maxValue;
        private T stepValue;
        private final Seq<T> options = new Seq<>();
        private int maxLength;
        private Cons<T> listener;

        private Builder(Type type, String key, T defaultValue){
            this.type = type;
            this.key = key;
            this.defaultValue = defaultValue;
            this.name = key;
        }

        public Builder<T> name(String name){
            this.name = name == null ? key : name;
            return this;
        }

        public Builder<T> description(String description){
            this.description = description == null ? "" : description;
            return this;
        }

        public Builder<T> range(T min, T max){
            this.minValue = min;
            this.maxValue = max;
            return this;
        }

        public Builder<T> step(T step){
            this.stepValue = step;
            return this;
        }

        public Builder<T> maxLength(int maxLength){
            this.maxLength = maxLength;
            return this;
        }

        public Builder<T> options(T option){
            this.options.add(option);
            return this;
        }

        public Builder<T> onChange(Cons<T> listener){
            this.listener = listener;
            return this;
        }

        public Setting<T> build(){
            return new Setting<>(this);
        }
    }
}
