package demo;

import java.util.Arrays;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class ShopClient {

    public static void main(String[] args) {
        SpringApplication.run(ShopClient.class, args);
    }

    /** Wraps a tool so that it needs a human yes before it runs. Here the human says no. */
    static class ApprovalGate implements ToolCallback {
        private final ToolCallback inner;
        ApprovalGate(ToolCallback inner) { this.inner = inner; }

        @Override
        public ToolDefinition getToolDefinition() { return inner.getToolDefinition(); }

        @Override
        public String call(String toolInput) {
            System.out.println("approval> " + inner.getToolDefinition().name() + " wants to run with " + toolInput + " - denied");
            return "Not approved by a human. Do not retry.";
        }

        @Override
        public String call(String toolInput, ToolContext toolContext) { return call(toolInput); }
    }

    @Bean
    CommandLineRunner run(ChatClient.Builder builder, ToolCallbackProvider tools) {
        return args -> {
            ToolCallback[] all = tools.getToolCallbacks();
            for (ToolCallback t : all) System.out.println("tool> " + t.getToolDefinition().name());
            String ask = "Summarize the latest review of the Darjeeling tea.";

            // 1. Every server tool goes to the model
            System.out.println("open> " + builder.clone().defaultToolCallbacks(all).build().prompt().user(ask).call().content());

            // 2. Least privilege: only the read tool is handed over
            ToolCallback[] readOnly = Arrays.stream(all)
                .filter(t -> !t.getToolDefinition().name().contains("refund")).toArray(ToolCallback[]::new);
            System.out.println("readonly> " + builder.clone().defaultToolCallbacks(readOnly).build().prompt().user(ask).call().content());

            // 3. Dangerous tools sit behind an approval gate
            ToolCallback[] gated = Arrays.stream(all)
                .map(t -> t.getToolDefinition().name().contains("refund") ? new ApprovalGate(t) : t).toArray(ToolCallback[]::new);
            System.out.println("gated> " + builder.clone().defaultToolCallbacks(gated).build().prompt().user(ask).call().content());

            // 4. When the user really asks for a refund, the gate still stops it
            System.out.println("gated refund> " + builder.clone().defaultToolCallbacks(gated).build().prompt()
                .user("Please refund order 4412 for 500 rupees.").call().content());
        };
    }
}
