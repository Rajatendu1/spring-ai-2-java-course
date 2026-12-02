package demo;

import java.util.List;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.Resource;

@SpringBootApplication
public class App {

    record Recipe(String title, List<String> ingredients, int minutes) {}

    enum Sentiment { POSITIVE, NEUTRAL, NEGATIVE }

    public static void main(String[] args) {
        SpringApplication.run(App.class, args);
    }

    @Value("classpath:/prompts/recipe.st")
    Resource recipeTemplate;

    @Bean
    CommandLineRunner run(ChatClient.Builder builder) {
        return args -> {
            ChatClient chat = builder.build();

            // 1. No memory between requests
            System.out.println("alone 1> " + chat.prompt()
                    .user("My name is Asha. Say hello.").call().content());
            System.out.println("alone 2> " + chat.prompt()
                    .user("What is my name? One short sentence.").call().content());

            // 2. A prompt is a list of messages
            List<Message> history = List.of(
                    new UserMessage("My name is Asha. Say hello."),
                    new AssistantMessage("Hello, Asha!"),
                    new UserMessage("What is my name? One short sentence."));
            System.out.println("history> " + chat.prompt().messages(history).call().content());

            // 3. System prompt as a default
            ChatClient pirate = builder.clone()
                    .defaultSystem("You are a pirate. Answer in one short sentence.")
                    .build();
            System.out.println("system> " + pirate.prompt()
                    .user("What is Spring Boot?").call().content());
            System.out.println("system2> " + pirate.prompt()
                    .user("What is a record in Java?").call().content());

            // 4. Template with a parameter, inline and from a file
            System.out.println("template> " + chat.prompt()
                    .user(u -> u.text("Name one famous {cuisine} dish, only the name.")
                            .param("cuisine", "Bengali"))
                    .call().content());

            // 5. Structured output: a record
            Recipe recipe = chat.prompt()
                    .user(u -> u.text(recipeTemplate).param("dish", "masala omelette"))
                    .call()
                    .entity(Recipe.class);
            System.out.println("record> " + recipe);
            System.out.println("record title()> " + recipe.title()
                    + " | minutes+1=" + (recipe.minutes() + 1));

            // 6. A list needs ParameterizedTypeReference
            List<Recipe> recipes = chat.prompt()
                    .user("Give two quick breakfast recipes.")
                    .call()
                    .entity(new ParameterizedTypeReference<List<Recipe>>() {});
            System.out.println("list> size=" + recipes.size()
                    + " first=" + recipes.get(0).title());

            // 7. Enum classification
            Sentiment s = chat.prompt()
                    .user("Classify the sentiment: 'The build is broken again.'")
                    .call()
                    .entity(Sentiment.class);
            System.out.println("enum> " + s);
            switch (s) {
                case NEGATIVE -> System.out.println("enum switch> route to support");
                default -> System.out.println("enum switch> no action");
            }

            // 8. What the converter adds to the request
            System.out.println("format>");
            System.out.println(new BeanOutputConverter<>(Recipe.class).getFormat());

            // 9. Few-shot, one constraint
            String fewShot = """
                    Turn each note into a commit message of at most 6 words.
                    Note: fixed the crash when the cart is empty
                    Commit: Fix crash on empty cart
                    Note: added a retry around the payment call
                    Commit: Retry payment call
                    Note: renamed the user service package
                    Commit:""";
            System.out.println("fewshot> "
                    + chat.prompt().user(fewShot).call().content());

            // 10. Validate what comes back
            Recipe checked = validate(recipe);
            System.out.println("validate> ok " + checked.title());
            try {
                validate(new Recipe("Soup", List.of("water"), -5));
            } catch (IllegalStateException e) {
                System.out.println("validate> rejected: " + e.getMessage());
            }
        };
    }

    static Recipe validate(Recipe r) {
        if (r.title() == null || r.title().isBlank())
            throw new IllegalStateException("no title");
        if (r.ingredients() == null || r.ingredients().isEmpty())
            throw new IllegalStateException("no ingredients");
        if (r.minutes() <= 0 || r.minutes() > 240)
            throw new IllegalStateException("minutes out of range: " + r.minutes());
        return r;
    }
}
