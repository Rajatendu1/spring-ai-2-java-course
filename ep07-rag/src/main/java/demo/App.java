package demo;

import java.util.Arrays;
import java.util.List;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.document.Document;
import org.springframework.ai.document.DocumentTransformer;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.rag.Query;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import org.springframework.ai.rag.generation.augmentation.ContextualQueryAugmenter;
import org.springframework.ai.rag.preretrieval.query.transformation.RewriteQueryTransformer;
import org.springframework.ai.rag.retrieval.search.VectorStoreDocumentRetriever;
import org.springframework.ai.reader.TextReader;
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
    CommandLineRunner run(ChatClient.Builder builder, EmbeddingModel embeddingModel) {
        return args -> {
            // Load: read the policy file, one chunk per paragraph, write to the store
            DocumentTransformer paragraphs = in -> in.stream()
                .flatMap(d -> Arrays.stream(d.getText().split("\\n\\s*\\n")))
                .map(Document::new).toList();
            List<Document> chunks = paragraphs.apply(new TextReader(new ClassPathResource("policy.txt")).get());
            SimpleVectorStore store = SimpleVectorStore.builder(embeddingModel).build();
            store.add(chunks);
            System.out.println("loaded> " + chunks.size() + " chunks");

            String question = "How long do I have to return an item?";

            // 1. Without retrieval, the model cannot know our policy
            ChatClient plain = builder.clone().build();
            String a0 = plain.prompt().user(question).call().content();
            System.out.println("plain> " + a0.substring(0, Math.min(140, a0.length())).replace('\n', ' '));

            // 2. The simple way: QuestionAnswerAdvisor
            ChatClient simple = builder.clone().defaultAdvisors(QuestionAnswerAdvisor.builder(store).build()).build();
            System.out.println("qa> " + simple.prompt().user(question).call().content());

            // 3. The modular way: RetrievalAugmentationAdvisor
            VectorStoreDocumentRetriever retriever = VectorStoreDocumentRetriever.builder()
                .vectorStore(store).topK(2).build();
            for (Document d : retriever.retrieve(new Query(question))) {
                System.out.println("retrieved> " + d.getText().substring(0, 60));
            }
            ChatClient rag = builder.clone().defaultAdvisors(
                RetrievalAugmentationAdvisor.builder().documentRetriever(retriever).build()).build();
            System.out.println("rag> " + rag.prompt().user("When is the support desk open?").call().content());

            // 4. Nothing relevant found: refuse instead of guessing
            ChatClient strict = builder.clone().defaultAdvisors(RetrievalAugmentationAdvisor.builder()
                .documentRetriever(VectorStoreDocumentRetriever.builder()
                    .vectorStore(store).topK(2).similarityThreshold(0.75).build())
                .queryAugmenter(ContextualQueryAugmenter.builder().allowEmptyContext(false).build())
                .build()).build();
            System.out.println("strict> " + strict.prompt().user("What is the capital of France?").call().content());

            // 5. Rewrite a messy question before searching
            ChatClient rewrite = builder.clone().defaultAdvisors(RetrievalAugmentationAdvisor.builder()
                .queryTransformers(RewriteQueryTransformer.builder().chatClientBuilder(builder.clone()).build())
                .documentRetriever(retriever).build()).build();
            System.out.println("rewrite> " + rewrite.prompt().user("um so can i like send stuff back after a few weeks??").call().content());
        };
    }
}
