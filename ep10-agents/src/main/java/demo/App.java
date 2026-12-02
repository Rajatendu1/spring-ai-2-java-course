package demo;

import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class App {

    static class ShopTools {
        @Tool(description = "Find the id of the most recent order for a customer name")
        String latestOrderId(String customerName) {
            System.out.println("[tool] latestOrderId(\"" + customerName + "\")");
            return "4412";
        }

        @Tool(description = "Get the status and price in rupees of an order by id")
        String orderDetails(String orderId) {
            System.out.println("[tool] orderDetails(\"" + orderId + "\")");
            return "order " + orderId + ": status=delivered-damaged, price=500";
        }

        @Tool(description = "Refund an order. Money moves, so this is a sensitive action")
        String refund(String orderId, int rupees) {
            System.out.println("[tool] refund(\"" + orderId + "\", " + rupees + ")  <- would move money");
            return "refunded " + rupees;
        }
    }

    /** Budget: stop the loop after a fixed number of tool calls. */
    static class Budget implements ToolCallback {
        private final ToolCallback inner;
        private final AtomicInteger used;
        private final int max;
        Budget(ToolCallback inner, AtomicInteger used, int max) { this.inner = inner; this.used = used; this.max = max; }

        @Override public ToolDefinition getToolDefinition() { return inner.getToolDefinition(); }

        @Override public String call(String in) {
            if (used.incrementAndGet() > max) {
                System.out.println("budget> call " + used.get() + " refused, limit is " + max);
                return "Tool budget used up. Stop and answer with what you know.";
            }
            return inner.call(in);
        }

        @Override public String call(String in, ToolContext ctx) { return call(in); }
    }

    /** Approval: a human must say yes before the tool runs. Here the human says no. */
    static class Approval implements ToolCallback {
        private final ToolCallback inner;
        Approval(ToolCallback inner) { this.inner = inner; }
        @Override public ToolDefinition getToolDefinition() { return inner.getToolDefinition(); }
        @Override public String call(String in) {
            System.out.println("approval> " + inner.getToolDefinition().name() + " " + in + " - waiting for a human, answer: no");
            return "Not approved by a human. Do not retry. Tell the user a person will follow up.";
        }
        @Override public String call(String in, ToolContext ctx) { return call(in); }
    }

    public static void main(String[] args) { SpringApplication.run(App.class, args); }

    @Bean
    CommandLineRunner run(ChatClient.Builder builder) {
        return args -> {
            String goal = "Asha says her last order arrived damaged. Check it and refund her if it is damaged. Answer in two short sentences.";
            String system = "You are a support agent. Use the tools. Think step by step, one tool at a time, and stop when the goal is done.";
            ToolCallback[] raw = ToolCallbacks.from(new ShopTools());

            // 1. The agent loop: the model picks a tool, sees the result, picks the next, until it can answer
            System.out.println("loop> " + builder.clone().defaultSystem(system).defaultToolCallbacks(
                    java.util.Arrays.stream(raw).filter(t -> !t.getToolDefinition().name().equals("refund")).toArray(ToolCallback[]::new))
                    .build().prompt().user("Asha says her last order arrived damaged. What is its status and price? One sentence.")
                    .call().content());

            // 2. Budget of one call: the agent cannot finish the chain
            AtomicInteger used = new AtomicInteger();
            ToolCallback[] budgeted = java.util.Arrays.stream(raw).map(t -> new Budget(t, used, 1)).toArray(ToolCallback[]::new);
            System.out.println("budget> " + builder.clone().defaultSystem(system).defaultToolCallbacks(
                    java.util.Arrays.stream(budgeted).filter(t -> !t.getToolDefinition().name().equals("refund")).toArray(ToolCallback[]::new))
                    .build().prompt().user("Asha says her last order arrived damaged. What is its status and price? One sentence.")
                    .call().content());

            // 3. Full goal with a human approval gate on the money tool
            ToolCallback[] gated = java.util.Arrays.stream(raw)
                    .map(t -> t.getToolDefinition().name().equals("refund") ? new Approval(t) : t).toArray(ToolCallback[]::new);
            System.out.println("gated> " + builder.clone().defaultSystem(system).defaultToolCallbacks(gated)
                    .build().prompt().user(goal).call().content());
        };
    }
}
