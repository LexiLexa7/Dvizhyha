package dvizhyha;

import arc.Events;
import arc.util.Log;
import mindustry.game.EventType.ClientLoadEvent;
import mindustry.mod.Mod;
import dvizhyha.modules.api.ModuleManager;
import dvizhyha.modules.impl.*;
import dvizhyha.services.impl.ChatHistoryService;
import dvizhyha.services.impl.ItemRankingService;
import dvizhyha.ui.HudController;
import dvizhyha.utils.JoinAccounts;

public class DvizhyhaMod extends Mod{
    private final ModuleManager modules = new ModuleManager();
    private final HudController hud;

    public DvizhyhaMod(){
        Log.info("Loaded DvizhyhaMod constructor.");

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
