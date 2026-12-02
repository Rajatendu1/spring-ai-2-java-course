package demo;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class App {

    /** An advisor wraps every call: it can read or change the request, and read the response. */
    static class TimingAdvisor implements CallAdvisor {
        @Override
        public String getName() { return "timing"; }

        @Override
        public int getOrder() { return 0; }

        @Override
        public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
            long start = System.nanoTime();
            ChatClientResponse response = chain.nextCall(request);
            long ms = (System.nanoTime() - start) / 1_000_000;
            System.out.println("[timing] model call took " + ms + " ms");
            return response;
        }
    }

    /** An advisor can also stop a request before it reaches the model. */
    static class BlockWordAdvisor implements CallAdvisor {
        @Override
        public String getName() { return "blockWord"; }

        @Override
        public int getOrder() { return -10; }

        @Override
        public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
            String text = request.prompt().getUserMessage().getText();
            if (text.toLowerCase().contains("password")) {
                throw new IllegalArgumentException("blocked: request mentions a password");
            }
            return chain.nextCall(request);
        }
    }

    public static void main(String[] args) {
        SpringApplication.run(App.class, args);
    }

    @Bean
    CommandLineRunner run(ChatClient.Builder builder) {
        return args -> {
            // 1. Memory: a window of recent messages, keyed by conversation id
            ChatMemory memory = MessageWindowChatMemory.builder().maxMessages(10).build();
            ChatClient chat = builder.clone()
                    .defaultAdvisors(MessageChatMemoryAdvisor.builder(memory).build())
                    .build();

            System.out.println("mem 1> " + chat.prompt()
                    .user("My name is Asha. Remember it. One short sentence.")
                    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, "asha"))
                    .call().content());
            System.out.println("mem 2> " + chat.prompt()
                    .user("What is my name? One short sentence.")
                    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, "asha"))
                    .call().content());
            System.out.println("mem other> " + chat.prompt()
                    .user("What is my name? One short sentence.")
                    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, "ravi"))
                    .call().content());
            System.out.println("stored> asha=" + memory.get("asha").size()
                    + " messages, ravi=" + memory.get("ravi").size() + " messages");

            // 2. A small window forgets the oldest messages
            ChatMemory tiny = MessageWindowChatMemory.builder().maxMessages(2).build();
            ChatClient small = builder.clone()
                    .defaultAdvisors(MessageChatMemoryAdvisor.builder(tiny).build())
                    .build();
            small.prompt().user("My name is Asha. One short sentence.")
                    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, "t")).call().content();
            small.prompt().user("I live in Kolkata. One short sentence.")
                    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, "t")).call().content();
            System.out.println("window> " + small.prompt()
                    .user("What is my name? One short sentence.")
                    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, "t"))
                    .call().content());
            System.out.println("window stored> " + tiny.get("t").size() + " messages");

            // 3. Custom advisors
            ChatClient guarded = builder.clone()
                    .defaultAdvisors(new BlockWordAdvisor(), new TimingAdvisor())
                    .build();
            System.out.println("custom ok> " + guarded.prompt()
                    .user("Say hi in three words.").call().content());
            try {
                guarded.prompt().user("What is my password?").call().content();
            } catch (IllegalArgumentException e) {
                System.out.println("custom blocked> " + e.getMessage());
            }

            // 4. The built-in logging advisor (needs DEBUG level, see application.properties)
            ChatClient logged = builder.clone().defaultAdvisors(new SimpleLoggerAdvisor()).build();
            System.out.println("logged> " + logged.prompt().user("Say hi in three words.").call().content());
        };
    }
}
