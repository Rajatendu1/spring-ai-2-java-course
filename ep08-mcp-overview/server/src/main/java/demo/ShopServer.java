package demo;

import io.modelcontextprotocol.spec.McpSchema.GetPromptResult;
import io.modelcontextprotocol.spec.McpSchema.PromptMessage;
import io.modelcontextprotocol.spec.McpSchema.Role;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import java.util.List;
import org.springframework.ai.mcp.annotation.McpArg;
import org.springframework.ai.mcp.annotation.McpPrompt;
import org.springframework.ai.mcp.annotation.McpResource;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.stereotype.Component;

@SpringBootApplication
public class ShopServer {

    public static void main(String[] args) {
        SpringApplication.run(ShopServer.class, args);
    }

    @Component
    static class ShopCapabilities {

        /** A tool: the model can ask the server to do something. */
        @McpTool(name = "order_status", description = "Look up the status of an order by its id")
        public String orderStatus(@McpToolParam(description = "The order id, for example 4412", required = true) String orderId) {
            return "Order " + orderId + " shipped on 28 November and arrives on 3 December.";
        }

        /** A resource: data the application can read by URI. */
        @McpResource(uri = "policy://returns", name = "returns-policy", description = "The returns policy text")
        public String returnsPolicy() {
            return "You can return any item within 30 days of purchase if you have the receipt.";
        }

        /** A prompt: a reusable message template the user can pick. */
        @McpPrompt(name = "order-help", description = "Ask for help with an order")
        public GetPromptResult orderHelp(@McpArg(name = "orderId", description = "The order id", required = true) String orderId) {
            String text = "Check order " + orderId + " and explain its status in one friendly sentence.";
            return new GetPromptResult("Order help", List.of(new PromptMessage(Role.USER, new TextContent(text))));
        }
    }
}
