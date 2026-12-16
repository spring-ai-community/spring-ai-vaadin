package org.spring.framework.ai.vaadin.ui.view;

import com.vaadin.flow.component.ai.provider.SpringAiLlmProvider;
import com.vaadin.flow.component.masterdetaillayout.MasterDetailLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.spring.framework.ai.vaadin.service.Assistant;
import org.spring.framework.ai.vaadin.service.RagContextService;
import org.spring.framework.ai.vaadin.ui.component.Chat;
import org.spring.framework.ai.vaadin.ui.component.ChatHeader;
import org.spring.framework.ai.vaadin.ui.component.SettingsPanel;

/**
 * Main view for the Spring AI Assistant application. Provides a chat interface with settings panel
 * in a master-detail layout.
 */
@Route("")
@PageTitle("Spring AI Assistant")
public class MainView extends MasterDetailLayout {

  private final SettingsPanel settingsPanel;
  private final Assistant assistant;
  private final VerticalLayout chatContent;
  private Chat chat;

  public MainView(Assistant assistant, RagContextService ragContextService) {
    this.assistant = assistant;

    setSizeFull();

    // Create chat header
    var chatHeader = new ChatHeader();
    chatHeader.addNewChatListener(e -> resetChat());
    chatHeader.addToggleSettingsListener(e -> toggleSettings());

    // Create settings panel
    this.settingsPanel = new SettingsPanel(ragContextService, assistant.isMcpAvailable());
    settingsPanel.setHeightFull();
    // Add close listener to settings panel
    settingsPanel.addCloseListener(e -> toggleSettings());

    // Create chat component
    this.chat = createChat();

    // Create chat layout
    chatContent = new VerticalLayout(chatHeader, chat);
    chatContent.setPadding(false);
    chatContent.setSpacing(false);
    chatContent.setSizeFull();

    setMaster(chatContent);
    setAnimationEnabled(false);
    setExpandMaster(true);
    setDetailSize("600px");
  }

  /** Creates a chat with a conversation of its own. */
  private Chat createChat() {
    var chatClient = assistant.createChatClient(settingsPanel::getChatOptions);
    var newChat = new Chat(new SpringAiLlmProvider(chatClient), Assistant.DEFAULT_SYSTEM_MESSAGE);
    newChat.setSizeFull();
    return newChat;
  }

  /** Resets the chat by replacing it with one that starts a new conversation. */
  private void resetChat() {
    var newChat = createChat();
    chatContent.replace(chat, newChat);
    chat = newChat;
  }

  /** Toggles the visibility of the settings panel. */
  private void toggleSettings() {
    setDetail(getDetail() == null ? settingsPanel : null);
  }
}
