package dvizhyha.services.impl;

import dvizhyha.modules.api.EventHandler;
import dvizhyha.services.api.Service;
import mindustry.game.EventType.ClientChatEvent;

public class ChatHistoryService extends Service{
    private String lastMessage = "";

    @EventHandler
    private void onChat(ClientChatEvent event){
        lastMessage = event.message == null ? "" : event.message;
    }

    public String lastMessage(){
        return lastMessage;
    }

    @Override
    public void onUpdate(){
    }

    @Override
    public void reset(){
        lastMessage = "";
    }
}
