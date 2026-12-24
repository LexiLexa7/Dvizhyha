package evernight.modules.impl;

import arc.util.Time;
import evernight.modules.api.Category;
import evernight.modules.api.DoubleSetting;
import evernight.modules.api.Module;
import evernight.modules.api.SettingGroup;
import evernight.modules.api.StringSetting;
import evernight.services.impl.ChatHistoryService;
import mindustry.Vars;
import mindustry.gen.Call;

public class SpamModule extends Module{
    private static final int defaultIntervalMs = 110;
    private static final int maxIntervalMs = 2000;

    private final SettingGroup message = group("Message");
    private final SettingGroup timing = group("Timing");
    private final StringSetting text = message.add(StringSetting.builder("evernight-spam-text", "")
        .name("Auto spam text")
        .description("If empty, sends the last chat message")
        .maxLength(Vars.maxTextLength)
        .build());
    private final DoubleSetting interval = timing.add(DoubleSetting.builder("evernight-spam-interval", defaultIntervalMs)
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
        if(message.isEmpty() || Time.millis() - lastSent < interval.intValue()){
            return;
        }

        lastSent = Time.millis();
        Call.sendChatMessage(message);
    }
}
