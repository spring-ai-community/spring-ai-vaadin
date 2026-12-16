package org.spring.framework.ai.vaadin.service;

import java.io.InputStream;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.InputStreamResource;
import org.springframework.stereotype.Service;

/**
 * Service for managing contextual data for Retrieval-Augmented Generation (RAG) processes. This
 * service allows the addition of file data to a context that can be utilized for document retrieval
 * and text processing operations.
 *
 * <p>Files are managed in an in-memory list for simplicity.
 */
@Service
public class RagContextService {

  private final VectorStore vectorStore;
  private final List<String> filesInContext = new CopyOnWriteArrayList<>();

  public RagContextService(VectorStore vectorStore) {
    this.vectorStore = vectorStore;
  }

  public void addFileToContext(String filename, InputStream input) {
    // Tika uses the resource filename as the document's source metadata.
    var file =
        new InputStreamResource(input) {
          @Override
          public String getFilename() {
            return filename;
          }
        };
    var documents = new TikaDocumentReader(file).read();
    vectorStore.write(TokenTextSplitter.builder().build().apply(documents));
    filesInContext.add(filename);
  }

  public List<String> getFilesInContext() {
    return List.copyOf(filesInContext);
  }
}
