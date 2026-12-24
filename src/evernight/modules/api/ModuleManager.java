package evernight.modules.api;

import arc.Core;
import arc.Events;
import arc.input.KeyCode;
import arc.struct.Seq;
import arc.util.Log;
import evernight.services.api.Service;
import java.lang.reflect.Method;
import mindustry.game.EventType.Trigger;
import mindustry.game.EventType.WorldLoadEvent;

public class ModuleManager{
    private final Seq<Module> modules = new Seq<>();
    private final Seq<Service> services = new Seq<>();
    private boolean initialized;

    public <T extends Module> T register(T module){
        if(modules.contains(module)) return module;

        modules.add(module);
        module.load();
        bindEvents(module, module);

        if(Core.settings != null && Core.settings.getBool(module.enabledKey(), false)){
            module.setEnabled(true);
        }

        return module;
    }

    public <T extends Service> T register(T service){
        if(services.contains(service)) return service;

        services.add(service);
        bindEvents(service, null);

        return service;
    }

    public void init(){
        if(initialized) return;

        initialized = true;
        Events.on(WorldLoadEvent.class, event -> resetAll());
        Events.run(Trigger.update, this::update);
        Events.run(Trigger.draw, this::draw);
    }

    public Seq<Module> modules(){
        return modules;
    }

    public Seq<Module> modulesByCategory(Category category){
        Seq<Module> result = new Seq<>();

        for(Module module : modules){
            if(module.category == category){
                result.add(module);
            }
        }

        return result;
    }

    public Seq<Service> services(){
        return services;
    }

    private void update(){
        for(Service service : services){
            service.onUpdate();
        }

        for(Module module : modules){
            if(module.isEnabled()){
                module.onUpdate();
            }
        }

        if(Core.scene == null || Core.scene.hasDialog() || Core.scene.hasField()) return;

        for(Module module : modules){
            KeyCode key = module.bind();

            if(key != null && key != KeyCode.unset && Core.input.keyTap(key)){
                module.onBindPressed();
            }
        }
    }

    private void draw(){
        for(Module module : modules){
            if(module.isEnabled()){
                module.onDraw();
            }
        }
    }

    private void resetAll(){
        for(Service service : services){
            service.reset();
        }

        for(Module module : modules){
            module.reset();
        }
    }

    private void bindEvents(Object owner, Module gate){
        for(Class<?> type = owner.getClass(); type != null && type != Object.class; type = type.getSuperclass()){
            for(Method method : type.getDeclaredMethods()){
                if(!method.isAnnotationPresent(EventHandler.class)) continue;

                if(method.getParameterCount() != 1){
                    Log.err("EventHandler method must have exactly one parameter: " + method);
                    continue;
                }

                method.setAccessible(true);
                subscribe(owner, gate, method, method.getParameterTypes()[0]);
            }
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void subscribe(Object owner, Module gate, Method method, Class eventType){
        Events.on(eventType, event -> {
            if(gate != null && !gate.isEnabled()) return;

            try{
                method.invoke(owner, event);
            }catch(ReflectiveOperationException e){
                Log.err(e);
            }
        });
    }
}
