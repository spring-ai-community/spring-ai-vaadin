package org.spring.framework.ai.vaadin.service;

import java.util.List;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.SafeGuardAdvisor;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.client.advisor.api.AdvisorChain;
import org.springframework.ai.chat.client.advisor.api.BaseAdvisor;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import org.springframework.ai.rag.generation.augmentation.ContextualQueryAugmenter;
import org.springframework.ai.rag.preretrieval.query.transformation.RewriteQueryTransformer;
import org.springframework.ai.rag.retrieval.search.VectorStoreDocumentRetriever;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Service;

@Service
public class Assistant {
  public record ChatOptions(String systemMessage, boolean useMcp) {}

  public static final String DEFAULT_SYSTEM_MESSAGE =
      """
        You are an expert on all things Java and Spring related.
        Answer questions in a friendly manner and give clear explanations.
        Always give example code snippets when explaining code.
        """;

  private final ChatClient chatClient;
  private final @Nullable SyncMcpToolCallbackProvider mcpTools;

  public Assistant(
      ChatClient.Builder builder,
      VectorStore vectorStore,
      @Nullable SyncMcpToolCallbackProvider mcpTools) {
    this.mcpTools = mcpTools;

    chatClient =
        builder
            .defaultAdvisors(

                // Absolutely don't let people ask about PHP 😆
                SafeGuardAdvisor.builder()
                    .sensitiveWords(List.of("PHP"))
                    // Keep rejected messages out of chat memory.
                    .order(Advisor.DEFAULT_CHAT_MEMORY_PRECEDENCE_ORDER - 1)
                    .build(),

                // Define RAG pipeline
                // See
                // https://docs.spring.io/spring-ai/reference/api/retrieval-augmented-generation.html#modules
                RetrievalAugmentationAdvisor.builder()
                    .queryTransformers(
                        // Rewrite the query for better search results
                        RewriteQueryTransformer.builder()
                            .chatClientBuilder(builder.build().mutate())
                            .build())
                    // Allow empty context (so you can try the assistant without context and
                    // compare)
                    .queryAugmenter(
                        ContextualQueryAugmenter.builder().allowEmptyContext(true).build())

                    // Use the vector store to retrieve documents
                    .documentRetriever(
                        VectorStoreDocumentRetriever.builder()
                            .similarityThreshold(0.50)
                            .vectorStore(vectorStore)
                            .build())
                    .build())
            .build();
  }

  public boolean isMcpAvailable() {
    return mcpTools != null;
  }

  /**
   * Creates the chat client for one conversation. The options are read on every request, so a
   * change applies from the next message on.
   *
   * @param options supplies the current options, called from any thread
   * @return the chat client
   */
  public ChatClient createChatClient(Supplier<ChatOptions> options) {
    ToolCallbackProvider enabledMcpTools =
        () ->
            mcpTools != null && options.get().useMcp()
                ? mcpTools.getToolCallbacks()
                : new ToolCallback[0];

    return chatClient
        .mutate()
        .defaultAdvisors(new SystemMessageAdvisor(options))
        .defaultTools(enabledMcpTools)
        .build();
  }

  /** Replaces the system message of a request with the one from the options, if there is one. */
  private record SystemMessageAdvisor(Supplier<ChatOptions> options) implements BaseAdvisor {

    @Override
    public ChatClientRequest before(ChatClientRequest request, AdvisorChain chain) {
      var systemMessage = options.get().systemMessage();
      if (systemMessage.isBlank()) {
        return request;
      }
      return request.mutate().prompt(request.prompt().augmentSystemMessage(systemMessage)).build();
    }

    @Override
    public ChatClientResponse after(ChatClientResponse response, AdvisorChain chain) {
      return response;
    }

    @Override
    public int getOrder() {
      return Ordered.HIGHEST_PRECEDENCE;
    }
  }
}
