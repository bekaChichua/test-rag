package ge.homespot.lib.testrag;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class RagService {

    private final VectorStore vectorStore;
    private final ChatClient chatClient;

    public void loadPdfs(Resource... resources) {
        for (Resource resource : resources) {
            try (PDDocument document = Loader.loadPDF(resource.getFile())) {
                var arr = new ArrayList<Document>();

                MarkdownPdfStripper stripper = new MarkdownPdfStripper();
                stripper.setSortByPosition(true);

                int totalPages = document.getNumberOfPages();

                for (int i = 0; i < totalPages; i++) {
                    int pageNumber = i + 1;

                    stripper.setStartPage(pageNumber);
                    stripper.setEndPage(pageNumber);

                    String markdownText = stripper.getText(document);

                    String cleanText = markdownText.replaceAll("[\\t\\p{Zs}]+", " ")
                            .replaceAll("\\n{3,}", "\n\n")
                            .trim();

                    if (cleanText.isEmpty()) continue;

                    Map<String, Object> metadata = new HashMap<>();
                    metadata.put("file_name", resource.getFilename());
                    metadata.put("page_number", pageNumber);

                    Document pageDoc = new Document(cleanText, metadata);
                    arr.add(pageDoc);
                    log.info("Processed Page {}", pageNumber);
                }

                int batchSize = 100;

                for (int i = 0; i < arr.size(); i += batchSize) {
                    int end = Math.min(arr.size(), i + batchSize);
                    List<Document> batch = arr.subList(i, end);
                    vectorStore.add(batch);
                    log.info("Added batch of {} documents to vector store", batch.size());
                }
                log.info("Finished processing PDF {}", resource.getFilename());
            } catch (IOException e) {
                throw new RuntimeException("Failed to parse PDF", e);
            }
        }
    }

    public Flux<String> chat(String query) {
        return chatClient.prompt()
                .user(query)
                .stream()
                .content();
    }
}
