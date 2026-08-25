package ra.demo.service;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class IngestionService {
    private final PgVectorStore  pgVectorStore;

    public String ingestDocument(Resource resource){
        if(resource==null || !resource.exists()){
            throw new IllegalArgumentException("File dữ liệu huấn luyện không tồn tại");
        }

        TikaDocumentReader reader = new TikaDocumentReader(resource);
        List<Document> documents = reader.get();

        TokenTextSplitter splitter = TokenTextSplitter.builder()
                .withChunkSize(800)
                .withMinChunkSizeChars(5)
                .withKeepSeparator(true)
                .withMaxNumChunks(10000)
                .build();

        List<Document> chunkedDocuments = splitter.apply(documents);

        pgVectorStore.accept(chunkedDocuments);

        return "Tài liệu đã được vector hóa và lưu vào csdl";
    }
}
