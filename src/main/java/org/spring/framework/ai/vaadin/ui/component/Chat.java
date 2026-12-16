package org.spring.framework.ai.vaadin.ui.component;

import com.vaadin.flow.component.ai.orchestrator.AiOrchestrator;
import com.vaadin.flow.component.ai.provider.LlmProvider;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.messages.MessageInput;
import com.vaadin.flow.component.messages.MessageList;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.upload.UploadButton;
import com.vaadin.flow.component.upload.UploadDropZone;
import com.vaadin.flow.component.upload.UploadFileList;
import com.vaadin.flow.component.upload.UploadFileListVariant;
import com.vaadin.flow.component.upload.UploadManager;

/**
 * A chat component that provides message list, input field, and file upload functionality. This
 * component is used for interactions between user and AI assistant. Supports text messaging in
 * Markdown and file attachments, which can also be dropped anywhere on the chat.
 */
public class Chat extends UploadDropZone {
  private static final int MAX_FILE_COUNT = 10;
  private static final int MAX_FILE_SIZE = 10 * 1024 * 1024; // 10MB
  private static final String[] ACCEPTED_MIME_TYPES = {"image/*", "text/*", "application/pdf"};
  private static final String UPLOAD_LABEL = "Upload files";

  /**
   * Creates a chat for one conversation with the given LLM provider.
   *
   * @param provider The LLM provider that answers the messages
   * @param systemPrompt The system prompt of the conversation
   */
  public Chat(LlmProvider provider, String systemPrompt) {
    // Lets the chat shrink to the available height, so the message list scrolls instead
    setMinHeight("0");

    // Message list
    var messageList = new MessageList();
    messageList.setMarkdown(true);
    messageList.setWidthFull();

    // File uploads
    var uploadManager = new UploadManager(this);
    uploadManager.setMaxFiles(MAX_FILE_COUNT);
    uploadManager.setMaxFileSize(MAX_FILE_SIZE);
    uploadManager.setAcceptedMimeTypes(ACCEPTED_MIME_TYPES);
    setUploadManager(uploadManager);

    var uploadButton = new UploadButton(uploadManager);
    uploadButton.setIcon(VaadinIcon.UPLOAD.create());
    uploadButton.setAriaLabel(UPLOAD_LABEL);
    uploadButton.setTooltipText(UPLOAD_LABEL);

    var uploadFileList = new UploadFileList(uploadManager);
    uploadFileList.addThemeVariants(UploadFileListVariant.THUMBNAILS);
    uploadFileList.setWidthFull();
    // Keep the input visible when attachments wrap onto several rows.
    uploadFileList.setMaxHeight("40%");

    // Message input
    var messageInput = new MessageInput();

    // Connect the components to the LLM
    AiOrchestrator.builder(provider, systemPrompt)
        .withMessageList(messageList)
        .withInput(messageInput)
        .withFileReceiver(uploadManager)
        .withUserName("User")
        .build();

    // Layout components
    var inputLayout = new HorizontalLayout(uploadButton, messageInput);
    inputLayout.setWidthFull();
    inputLayout.expand(messageInput);

    var layout = new VerticalLayout(messageList, uploadFileList, inputLayout);
    layout.setSizeFull();
    layout.expand(messageList);
    layout.setFlexShrink(0, uploadFileList, inputLayout);
    setContent(layout);
  }
}
