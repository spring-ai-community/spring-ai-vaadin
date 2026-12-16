package org.spring.framework.ai.vaadin.ui.component;

import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.ComponentEventListener;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.ListItem;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.html.UnorderedList;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.dom.Style;
import com.vaadin.flow.server.streams.UploadEvent;
import com.vaadin.flow.shared.Registration;
import java.io.IOException;
import org.spring.framework.ai.vaadin.service.Assistant.ChatOptions;
import org.spring.framework.ai.vaadin.service.RagContextService;

public class SettingsPanel extends VerticalLayout {

  private final RagContextService ragContextService;
  private final TextArea systemMessageField;
  private final Checkbox useMcpField;
  private final UnorderedList filesList;
  private final Button closeButton;
  private final Upload upload;

  // Read by the chat client outside the UI thread
  private volatile ChatOptions chatOptions = new ChatOptions("", false);

  public SettingsPanel(RagContextService ragContextService, boolean mcpAvailable) {
    this.ragContextService = ragContextService;

    setPadding(true);
    setSpacing(true);
    getStyle().setOverflow(Style.Overflow.AUTO);

    // Create header
    var header = new HorizontalLayout();
    header.setWidthFull();
    header.setAlignItems(Alignment.CENTER);

    var title = new H3("Settings");

    closeButton = new Button(new Icon(VaadinIcon.CLOSE));
    closeButton.addThemeVariants(ButtonVariant.TERTIARY, ButtonVariant.SMALL);
    closeButton.setAriaLabel("Close settings");
    closeButton.setTooltipText("Close settings");

    header.add(title, closeButton);
    header.setFlexGrow(1, title);

    // Create general settings section
    var generalSettingsHeading = new H4("General settings");

    systemMessageField = new TextArea("System Message");
    systemMessageField.setWidthFull();
    systemMessageField.setMinHeight("100px");
    systemMessageField.addValueChangeListener(e -> updateChatOptions());

    useMcpField = new Checkbox("Use MCP");
    useMcpField.setVisible(mcpAvailable);
    useMcpField.addValueChangeListener(e -> updateChatOptions());

    // Create RAG data sources section
    var ragHeading = new H4("RAG data sources");

    // Files list
    filesList = new UnorderedList();

    // File upload
    upload = new Upload(this::uploadFile);
    upload.setMaxFiles(10);
    upload.setMaxFileSize(10 * 1024 * 1024);
    upload.setAcceptedFileExtensions(".txt", ".pdf", ".md", ".doc", ".docx");

    // Add everything to the layout
    add(
        header,
        generalSettingsHeading,
        systemMessageField,
        useMcpField,
        ragHeading,
        filesList,
        upload);

    updateFilesList();
  }

  private void uploadFile(UploadEvent event) throws IOException {
    try (var input = event.getInputStream()) {
      ragContextService.addFileToContext(event.getFileName(), input);
    }
    event.getUI().access(this::updateFilesList);
  }

  public Registration addCloseListener(ComponentEventListener<ClickEvent<Button>> listener) {
    return closeButton.addClickListener(listener);
  }

  private void updateFilesList() {
    filesList.removeAll();
    upload.clearFileList();

    for (var file : ragContextService.getFilesInContext()) {
      filesList.add(new ListItem(new Span(file)));
    }
  }

  private void updateChatOptions() {
    chatOptions = new ChatOptions(systemMessageField.getValue(), useMcpField.getValue());
  }

  /**
   * Gets the chat options selected in the panel.
   *
   * @return The current chat options, safe to read from any thread
   */
  public ChatOptions getChatOptions() {
    return chatOptions;
  }
}
