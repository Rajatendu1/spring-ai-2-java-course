package demo;

import java.util.Map;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class App {

    record Weather(String city, int celsius) {}

    static class OrderTools {

        @Tool(description = "Look up the status of an order by its id")
        String orderStatus(@ToolParam(description = "The order id, digits only") String orderId,
                           ToolContext ctx) {
            System.out.println("[tool] orderStatus(\"" + orderId + "\") user=" + ctx.getContext().get("user"));
            return "shipped";
        }

        @Tool(description = "Get the current temperature in celsius for a city")
        Weather weather(String city) {
            System.out.println("[tool] weather(\"" + city + "\")");
            return new Weather(city, 31);
        }

        @Tool(description = "Look up a customer's loyalty points by customer id")
        int loyaltyPoints(String customerId) {
            System.out.println("[tool] loyaltyPoints(\"" + customerId + "\") -> throwing");
            throw new IllegalStateException("customer database is down");
        }

        @Tool(description = "Say the final greeting text to the user", returnDirect = true)
        String greet(String name) {
            System.out.println("[tool] greet(\"" + name + "\")");
            return "Hello, " + name + "! (returned directly by the tool)";
        }
    }

    public static void main(String[] args) {
        SpringApplication.run(App.class, args);
    }

    @Bean
    CommandLineRunner run(ChatClient.Builder builder) {
        return args -> {
            ChatClient plain = builder.build();

            // 1. Without tools the model cannot know
            System.out.println("no tools> " + plain.prompt()
                    .user("Where is my order 4412? One short sentence.").call().content());

            // 2. With a tool
            ChatClient chat = builder.clone().defaultTools(new OrderTools()).build();
            System.out.println("with tool> " + chat.prompt()
                    .user("Where is order 4412? One short sentence.")
                    .toolContext(Map.of("user", "demo-user"))
                    .call().content());

            // 3. Two calls in one answer
            System.out.println("two calls> " + chat.prompt()
                    .user("What is the temperature in Kolkata and in Pune? One sentence.")
                    .call().content());

            // 4. A tool that throws
            try {
                System.out.println("tool error> " + chat.prompt()
                        .user("How many loyalty points does customer 77 have? One short sentence.")
                        .call().content());
            } catch (Exception e) {
                System.out.println("tool error> " + e.getClass().getSimpleName() + ": " + e.getMessage());
            }

            // 5. returnDirect
            System.out.println("direct> " + chat.prompt()
                    .user("Greet Asha using the greeting tool.")
                    .call().content());

            // 6. Tools for a single call only
            System.out.println("per call> " + plain.prompt()
                    .user("What is the temperature in Mumbai? One short sentence.")
                    .tools(new OrderTools())
                    .call().content());
        };
    }
}
