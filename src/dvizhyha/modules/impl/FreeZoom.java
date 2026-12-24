package dvizhyha.modules.impl;

import dvizhyha.modules.api.Category;
import dvizhyha.modules.api.Module;
import mindustry.*;
import mindustry.core.*;

public class FreeZoom extends Module{
    private static final float minZoom = 0.1f;
    private static final float maxZoom = 100f;

    private boolean captured;
    private float originalMinZoom;
    private float originalMaxZoom;

    public FreeZoom(){
        super("Свободный зум", "Снимает ограничения масштаба камеры", Category.RENDER);
    }

    @Override
    public void onEnable(){
        capture();
        apply();
    }

    @Override
    public void onDisable(){
        restore();
    }

    @Override
    public void onUpdate(){
        capture();
        apply();
    }

    private void capture(){
        Renderer renderer = Vars.renderer;
        if(renderer == null || captured) return;

        originalMinZoom = renderer.minZoom;
        originalMaxZoom = renderer.maxZoom;
        captured = true;
    }

    private void apply(){
        Renderer renderer = Vars.renderer;
        if(renderer == null) return;

        renderer.minZoom = minZoom;
        renderer.maxZoom = maxZoom;
    }

    private void restore(){
        Renderer renderer = Vars.renderer;

        if(renderer != null && captured){
            renderer.minZoom = originalMinZoom;
            renderer.maxZoom = originalMaxZoom;
        }

        captured = false;
    }
}
