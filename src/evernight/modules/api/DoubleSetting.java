package evernight.modules.api;

import arc.Core;
import arc.func.Cons;
import arc.util.Strings;

public final class DoubleSetting extends Setting<Double>{
    private final double minValue;
    private final double maxValue;
    private final double stepValue;
    private final Cons<Double> listener;

    private DoubleSetting(Builder builder){
        super(builder.key, builder.name, builder.description, builder.defaultValue);

        double min = Double.isNaN(builder.minValue) ? Math.min(0.0, builder.defaultValue) : builder.minValue;
        double max = Double.isNaN(builder.maxValue) ? Math.max(builder.defaultValue, min + 1.0) : builder.maxValue;

        if(min > max){
            double swap = min;
            min = max;
            max = swap;
        }

        this.minValue = min;
        this.maxValue = max;
        this.stepValue = builder.stepValue > 0.0 ? builder.stepValue : 0.01;
        this.listener = builder.listener;
        this.value = normalize(builder.defaultValue);
    }

    public double minValue(){
        return minValue;
    }

    public double maxValue(){
        return maxValue;
    }

    public double stepValue(){
        return stepValue;
    }

    public float floatValue(){
        return value == null ? (float)defaultValue.doubleValue() : value.floatValue();
    }

    public int intValue(){
        return (int)Math.round(floatValue());
    }

    @Override
    public void set(Double next){
        Double normalized = normalize(next);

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
        double loaded;

        if(stored instanceof Number number){
            loaded = number.doubleValue();
        }else if(stored instanceof String text){
            try{
                loaded = Double.parseDouble(text);
            }catch(NumberFormatException e){
                loaded = defaultValue;
            }
        }else{
            loaded = defaultValue;
        }

        value = normalize(loaded);
    }

    @Override
    public String displayValue(){
        return Strings.fixed(floatValue(), decimals());
    }

    private int decimals(){
        double step = Math.abs(stepValue);
        int decimals = 0;

        while(decimals < 4 && Math.abs(step - Math.round(step)) > 0.000001){
            step *= 10.0;
            decimals++;
        }

        return decimals;
    }

    @Override
    protected Double normalize(Double next){
        double result = next == null ? defaultValue : next;
        result = Math.max(minValue, Math.min(maxValue, result));
        return result;
    }

    @Override
    protected void save(){
        if(Core.settings == null) return;

        Core.settings.put(key, floatValue());
    }

    public static Builder builder(String key, double defaultValue){
        return new Builder(key, defaultValue);
    }

    public static final class Builder{
        private final String key;
        private final double defaultValue;
        private String name;
        private String description = "";
        private double minValue = Double.NaN;
        private double maxValue = Double.NaN;
        private double stepValue = 0.01;
        private Cons<Double> listener;

        private Builder(String key, double defaultValue){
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

        public Builder range(double min, double max){
            this.minValue = min;
            this.maxValue = max;
            return this;
        }

        public Builder step(double step){
            this.stepValue = step;
            return this;
        }

        public Builder onChange(Cons<Double> listener){
            this.listener = listener;
            return this;
        }

        public DoubleSetting build(){
            return new DoubleSetting(this);
        }
    }
}
