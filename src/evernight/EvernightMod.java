package evernight;

import arc.Events;
import arc.util.Log;
import mindustry.game.EventType.ClientLoadEvent;
import mindustry.mod.Mod;
import evernight.modules.api.ModuleManager;
import evernight.modules.impl.*;
import evernight.services.impl.ChatHistoryService;
import evernight.services.impl.ItemRankingService;
import evernight.ui.HudController;
import evernight.utils.JoinAccounts;

public class EvernightMod extends Mod{
    private final ModuleManager modules = new ModuleManager();
    private final HudController hud;

    public EvernightMod(){
        Log.info("Loaded EvernightMod constructor.");

        ItemRankingService itemRanking = new ItemRankingService();
        ChatHistoryService chatHistory = new ChatHistoryService();

        modules.register(itemRanking);
        modules.register(chatHistory);
        modules.register(new BlocksModule());
        modules.register(new SuicideModule());
        modules.register(new DumpModule(itemRanking));
        modules.register(new DemolitionModule());
        modules.register(new SpamModule(chatHistory));
        modules.register(new TeleportModule());
        modules.register(new TestExploit());
        modules.register(new FreeZoom());
        modules.init();

        hud = new HudController(modules);
        Events.on(ClientLoadEvent.class, event -> {
            JoinAccounts.install();
            hud.install();
        });
    }
}
