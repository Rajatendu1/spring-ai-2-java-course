package demo;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class App {

    public static void main(String[] args) {
        SpringApplication.run(App.class, args);
    }

    static void ask(String label, ChatClient client) {
        ChatResponse x = client.prompt().user("Say hi in three words.")
                .call().chatResponse();
        System.out.println(label + "> model=" + x.getMetadata().getModel()
                + " text=" + x.getResult().getOutput().getText());
    }

    @Bean
    CommandLineRunner run(ChatModel model, ChatClient.Builder builder) {
        return args -> {
            // 1. The low-level ChatModel: prompt in, ChatResponse out
            ChatResponse r = model.call(new Prompt("Say hi in four words."));
            System.out.println("model text> " + r.getResult().getOutput().getText());
            System.out.println("model name> " + r.getMetadata().getModel());

            // 2. Options per call: temperature
            ChatClient chat = builder.build();
            String q = "Invent a name for a pet goldfish. One word only.";
            for (int i = 1; i <= 3; i++) {
                System.out.println("temp 0.0 run " + i + "> " + chat.prompt().user(q)
                        .options(OpenAiChatOptions.builder().temperature(0.0))
                        .call().content());
            }
            for (int i = 1; i <= 3; i++) {
                System.out.println("temp 1.8 run " + i + "> " + chat.prompt().user(q)
                        .options(OpenAiChatOptions.builder().temperature(1.8))
                        .call().content());
            }

            // 3. Options per call: maxTokens
            ChatResponse cut = chat.prompt().user("Explain what a Java record is in four sentences.")
                    .options(OpenAiChatOptions.builder().maxTokens(25))
                    .call().chatResponse();
            System.out.println("maxTokens text> " + cut.getResult().getOutput().getText());
            System.out.println("maxTokens finish> " + cut.getResult().getMetadata().getFinishReason());

            // 4. Two clients from one ChatModel, different default options
            ChatClient lite = ChatClient.builder(model)
                    .defaultOptions(OpenAiChatOptions.builder()
                            .model("gemini-3.5-flash-lite")
                            .temperature(0.2))
                    .build();
            ChatClient other = ChatClient.builder(model)
                    .defaultOptions(OpenAiChatOptions.builder()
                            .model("gemini-3.1-flash-lite")
                            .temperature(0.2))
                    .build();
            ask("client lite", lite);
            ask("client other", other);

            // 5. Portable options: the ChatOptions interface works with any provider
            ChatResponse portable = chat.prompt().user("Say hi in three words.")
                    .options(ChatOptions.builder().temperature(0.2).maxTokens(200))
                    .call().chatResponse();
            System.out.println("portable> " + portable.getResult().getOutput().getText());
        };
    }
}
