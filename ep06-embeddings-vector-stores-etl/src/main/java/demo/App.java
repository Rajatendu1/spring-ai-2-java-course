package demo;

import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.springframework.ai.document.Document;
import org.springframework.ai.document.DocumentTransformer;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ClassPathResource;

@SpringBootApplication
public class App {

    public static void main(String[] args) {
        SpringApplication.run(App.class, args);
    }

    @Bean
    CommandLineRunner run(EmbeddingModel embeddingModel) {
        return args -> {
            // 1. An embedding is a list of numbers
            float[] v = embeddingModel.embed("refund policy");
            System.out.println("embed> dims=" + v.length + " first=" + v[0]);

            // 2. A vector store keeps documents and their vectors
            SimpleVectorStore store = SimpleVectorStore.builder(embeddingModel).build();
            store.add(List.of(
                new Document("Refunds are accepted within 30 days of purchase with a receipt."),
                new Document("Shipping inside India takes 3 to 5 business days."),
                new Document("Our support desk is open Monday to Friday, 9 am to 6 pm IST.")));

            // 3. Search by meaning, not by words
            var hits = store.similaritySearch(SearchRequest.builder()
                .query("How long do I have to return an item?").topK(2).build());
            for (Document d : hits) {
                System.out.println("hit> " + d.getText() + " score=" + String.format("%.2f", d.getScore()));
            }

            // 4. Metadata and a filter expression
            SimpleVectorStore tagged = SimpleVectorStore.builder(embeddingModel).build();
            tagged.add(List.of(
                new Document("Refunds are accepted within 30 days.", Map.of("topic", "refunds")),
                new Document("Shipping takes 3 to 5 business days.", Map.of("topic", "shipping"))));
            var filtered = tagged.similaritySearch(SearchRequest.builder()
                .query("How long does it take?").topK(2)
                .filterExpression("topic == 'shipping'").build());
            System.out.println("filter> " + filtered.size() + " hit: " + filtered.get(0).getText());

            // 5. A similarity threshold drops weak matches
            var weak = store.similaritySearch(SearchRequest.builder()
                .query("What is the capital of France?").topK(3).similarityThreshold(0.75).build());
            System.out.println("threshold> hits=" + weak.size());

            // 6. ETL: read a file, split it into chunks, write the chunks to the store
            List<Document> docs = new TextReader(new ClassPathResource("policy.txt")).get();
            System.out.println("etl> read " + docs.size() + " document");

            // A token splitter cuts by size, so a small size can cut in the middle of a sentence
            List<Document> cut = TokenTextSplitter.builder().withChunkSize(60).build().apply(docs);
            System.out.println("etl> token splitter, size 60: " + cut.size() + " chunks");
            System.out.println("etl> a chunk starts: " + cut.get(1).getText().substring(0, 40).replace('\n', ' '));

            // Our own transformer: one chunk per paragraph
            DocumentTransformer paragraphs = in -> in.stream()
                .flatMap(d -> Arrays.stream(d.getText().split("\\n\\s*\\n")))
                .map(Document::new).toList();
            List<Document> chunks = paragraphs.apply(docs);
            System.out.println("etl> paragraph transformer: " + chunks.size() + " chunks");
            SimpleVectorStore policy = SimpleVectorStore.builder(embeddingModel).build();
            policy.add(chunks);
            var answer = policy.similaritySearch(SearchRequest.builder()
                .query("Is a weekend message answered?").topK(1).build());
            System.out.println("etl> best chunk: " + answer.get(0).getText().replace('\n', ' '));

            // 7. Save the store to a file and load it back, so you do not embed twice
            File file = new File("target/policy-store.json");
            policy.save(file);
            SimpleVectorStore loaded = SimpleVectorStore.builder(embeddingModel).build();
            loaded.load(file);
            var again = loaded.similaritySearch(SearchRequest.builder().query("water damage").topK(1).build());
            System.out.println("saved> " + file.length() + " bytes, loaded search: " + again.get(0).getText().replace('\n', ' '));
        };
    }
}
