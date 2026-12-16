package org.spring.framework.ai.vaadin.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.vaadin.flow.component.ai.common.AiAttachment;
import com.vaadin.flow.component.ai.provider.LlmProvider;
import com.vaadin.flow.component.ai.provider.SpringAiLlmProvider;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.spring.framework.ai.vaadin.service.Assistant.ChatOptions;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.ChatGenerationMetadata;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import reactor.core.publisher.Flux;

class AssistantTests {
  private final RecordingModel model = new RecordingModel();
  private final SimpleVectorStore store = SimpleVectorStore.builder(new TestEmbeddings()).build();
  private final AtomicReference<ChatOptions> options =
      new AtomicReference<>(new ChatOptions("", false));

  @Test
  void rejectedMessageDoesNotBlockLaterTurns() {
    var provider = newProvider(newAssistant(null));

    assertThat(send(provider, "Tell me about PHP")).contains("sensitive content");
    assertThat(model.prompt).isNull();
    assertThat(send(provider, "What is Spring?")).isEqualTo("Answer");
    assertThat(model.prompt.getUserMessages())
        .extracting(UserMessage::getText)
        .containsExactly("What is Spring?");
  }

  @Test
  void uploadedDocumentRetainsItsFilenameAndReachesTheModel() {
    var context = new RagContextService(store);
    var content = "Our release is on Friday.";
    context.addFileToContext(
        "notes.txt", new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8)));

    assertThat(context.getFilesInContext()).containsExactly("notes.txt");
    assertThat(store.similaritySearch("release"))
        .singleElement()
        .satisfies(doc -> assertThat(doc.getMetadata()).containsEntry("source", "notes.txt"));
    send(newProvider(newAssistant(null)), "When is the release?");
    assertThat(model.prompt.getUserMessage().getText()).contains(content);
  }

  @Test
  void settingsApplyToTheNextTurnAndHistoryIsLocalToEachProvider() {
    var tool =
        FunctionToolCallback.builder("lookup", () -> "result")
            .description("Look up documentation")
            .build();
    var mcp =
        SyncMcpToolCallbackProvider.builder()
            .modernToolCallbackProvider(ToolCallbackProvider.from(tool))
            .build();
    var assistant = newAssistant(mcp);
    var provider = newProvider(assistant);

    send(provider, "First");
    assertThat(model.tools().getToolCallbacks()).isNullOrEmpty();

    options.set(new ChatOptions("Keep it short.", true));
    send(provider, "Second");
    assertThat(model.prompt.getSystemMessage().getText()).isEqualTo("Keep it short.");
    assertThat(model.tools().getToolCallbacks()).containsExactly(tool);
    assertThat(model.prompt.getUserMessages())
        .extracting(UserMessage::getText)
        .containsExactly("First", "Second");

    options.set(new ChatOptions("", false));
    send(provider, "Third");
    assertThat(model.prompt.getSystemMessage().getText())
        .isEqualTo(Assistant.DEFAULT_SYSTEM_MESSAGE.trim());
    assertThat(model.tools().getToolCallbacks()).isNullOrEmpty();

    send(newProvider(assistant), "New chat");
    assertThat(model.prompt.getUserMessages())
        .extracting(UserMessage::getText)
        .containsExactly("New chat");
  }

  private Assistant newAssistant(SyncMcpToolCallbackProvider mcp) {
    return new Assistant(ChatClient.builder(model), store, mcp);
  }

  private LlmProvider newProvider(Assistant assistant) {
    return new SpringAiLlmProvider(assistant.createChatClient(options::get));
  }

  private String send(LlmProvider provider, String message) {
    return provider.stream(new Request(message)).blockLast(Duration.ofSeconds(5));
  }

  private record Request(String userMessage) implements LlmProvider.LlmRequest {
    @Override
    public String systemPrompt() {
      return Assistant.DEFAULT_SYSTEM_MESSAGE;
    }

    @Override
    public List<AiAttachment> attachments() {
      return List.of();
    }
  }

  private static class RecordingModel implements ChatModel {
    private Prompt prompt;

    @Override
    public ToolCallingChatOptions getOptions() {
      return ToolCallingChatOptions.builder().build();
    }

    ToolCallingChatOptions tools() {
      return (ToolCallingChatOptions) prompt.getOptions();
    }

    @Override
    public ChatResponse call(Prompt queryRewrite) {
      return new ChatResponse(List.of(new Generation(new AssistantMessage("Search query"))));
    }

    @Override
    public Flux<ChatResponse> stream(Prompt prompt) {
      this.prompt = prompt;
      var metadata = ChatGenerationMetadata.builder().finishReason("stop").build();
      return Flux.just(
          new ChatResponse(List.of(new Generation(new AssistantMessage("Answer"), metadata))));
    }
  }

  private static class TestEmbeddings implements EmbeddingModel {
    @Override
    public EmbeddingResponse call(EmbeddingRequest request) {
      return new EmbeddingResponse(List.of(new Embedding(new float[] {1}, 0)));
    }

    @Override
    public float[] embed(Document document) {
      return new float[] {1};
    }
  }
}
