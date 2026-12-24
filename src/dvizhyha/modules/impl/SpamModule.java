package dvizhyha.modules.impl;

import arc.util.Time;
import dvizhyha.modules.api.Category;
import dvizhyha.modules.api.Module;
import dvizhyha.modules.api.Setting;
import dvizhyha.services.impl.ChatHistoryService;
import mindustry.Vars;
import mindustry.gen.Call;

public class SpamModule extends Module{
    private static final int defaultIntervalMs = 110;
    private static final int maxIntervalMs = 2000;

    private final Setting<String> text = setting(Setting.text("dvizhyha-spam-text", "")
        .name("Текст автоспама")
        .description("Если поле пустое — шлётся последнее сообщение из чата")
        .maxLength(Vars.maxTextLength)
        .build());
    private final Setting<Integer> interval = setting(Setting.integer("dvizhyha-spam-interval", defaultIntervalMs)
        .name("Интервал, мс")
        .range(defaultIntervalMs, maxIntervalMs)
        .step(10)
        .build());
    private final ChatHistoryService chat;

    private long lastSent;

    public SpamModule(ChatHistoryService chat){
        super("Автоспам", "Автоматически отправляет сообщение в чат", Category.PLAYER);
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
