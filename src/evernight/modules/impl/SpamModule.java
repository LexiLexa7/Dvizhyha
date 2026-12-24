package evernight.modules.impl;

import arc.util.Time;
import evernight.modules.api.Category;
import evernight.modules.api.Module;
import evernight.modules.api.Setting;
import evernight.services.impl.ChatHistoryService;
import mindustry.Vars;
import mindustry.gen.Call;

public class SpamModule extends Module{
    private static final int defaultIntervalMs = 110;
    private static final int maxIntervalMs = 2000;

    private final Setting<String> text = setting(Setting.text("evernight-spam-text", "")
        .name("Auto spam text")
        .description("If empty, sends the last chat message")
        .maxLength(Vars.maxTextLength)
        .build());
    private final Setting<Integer> interval = setting(Setting.integer("evernight-spam-interval", defaultIntervalMs)
        .name("Interval, ms")
        .range(defaultIntervalMs, maxIntervalMs)
        .step(10)
        .build());
    private final ChatHistoryService chat;

    private long lastSent;

    public SpamModule(ChatHistoryService chat){
        super("Auto Spam", "Automatically sends a message to chat", Category.PLAYER);
        this.chat = chat;
    }

    @Override
    public void onUpdate(){
        if(Vars.player == null || !Vars.state.isGame() || Vars.state.isPaused() || !Vars.net.client()){
            return;
        }

        String message = text.get();
        if(message == null || message.isEmpty()) message = chat.lastMessage();
        if(message.isEmpty() || Time.millis() - lastSent < interval.get()){
            return;
        }

        lastSent = Time.millis();
        Call.sendChatMessage(message);
    }
}
