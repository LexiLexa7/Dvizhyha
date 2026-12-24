package evernight.ui;

import arc.func.Cons;
import arc.scene.ui.Image;
import arc.scene.ui.layout.Table;
import evernight.modules.api.Category;
import evernight.modules.api.Module;
import evernight.modules.api.ModuleManager;
import evernight.utils.ProcessorWipe;
import mindustry.gen.Tex;
import mindustry.graphics.Pal;
import mindustry.ui.Styles;

public class CategoryWindow extends Table{
    public static final float columnWidth = 180f;
    private static final float widgetHeight = 42f;
    private static final float contentWidth = columnWidth - 8f;

    public CategoryWindow(Category category, ModuleManager modules, Cons<Module> openSettings){
        left();
        top();

        add(title(category)).left().color(Pal.accent).pad(6f, 4f, 2f, 4f);
        row();

        Image separator = new Image(Tex.whiteui);
        separator.setColor(Pal.accent);
        add(separator).growX().height(2f).padBottom(6f);
        row();

        for(Module module : modules.modulesByCategory(category)){
            add(new ModuleWidget(module, openSettings)).width(contentWidth).height(widgetHeight).padBottom(5f).row();
        }

        if(category == Category.WORLD){
            add().height(3f).row();
            button("Clear logic", Styles.flatBordert, ProcessorWipe::clear)
                .width(contentWidth).height(widgetHeight).padBottom(5f).row();
        }
    }

    private static String title(Category category){
        return switch(category){
            case WORLD -> "World";
            case RENDER -> "Render";
            case PLAYER -> "Player";
            case EXPLOIT -> "Exploit";
        };
    }
}
