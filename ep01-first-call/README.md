# Episode 1: setup and your first ChatClient call

Spring AI 2.1.0, Spring Boot 4.2.0, Java 21.

Run:

    export LLM_API_KEY=your-key        # PowerShell: $env:LLM_API_KEY="your-key"
    mvn -q package -DskipTests
    java -jar target/ep01-first-call-0.0.1.jar

`src/main/resources/application.properties` reads the key from `LLM_API_KEY`. The base URL and model name are set in that file (Gemini's OpenAI-compatible endpoint). Model names change often: if one is retired, use a current small model.

`extras/` has two more examples from the episode (response metadata and token usage, streaming). Copy one over `App.java` (rename the file and class to `App`) to run it.
