package demo;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.ReadResourceRequest;
import io.modelcontextprotocol.spec.McpSchema.TextResourceContents;
import java.util.List;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class ShopClient {

    public static void main(String[] args) {
        SpringApplication.run(ShopClient.class, args);
    }

    @Bean
    CommandLineRunner run(ChatClient.Builder builder, List<McpSyncClient> mcpClients, ToolCallbackProvider tools) {
        return args -> {
            McpSyncClient mcp = mcpClients.get(0);

            // 1. Ask the server what it offers
            mcp.listTools().tools().forEach(t -> System.out.println("tool> " + t.name() + " - " + t.description()));
            mcp.listResources().resources().forEach(r -> System.out.println("resource> " + r.uri() + " - " + r.name()));
            mcp.listPrompts().prompts().forEach(p -> System.out.println("prompt> " + p.name() + " - " + p.description()));

            // 2. Read a resource
            var res = mcp.readResource(new ReadResourceRequest("policy://returns"));
            System.out.println("read> " + ((TextResourceContents) res.contents().get(0)).text());

            // 3. Give the server's tools to the model
            ChatClient chat = builder.defaultToolCallbacks(tools).build();
            System.out.println("answer> " + chat.prompt().user("Where is my order 4412?").call().content());
        };
    }
}
