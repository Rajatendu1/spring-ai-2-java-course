# Episode 2: prompts, templates and structured output

Spring AI 2.1.0, Spring Boot 4.2.0, Java 21.

    export LLM_API_KEY=your-key
    mvn -q package -DskipTests
    java -jar target/ep02-prompts-structured-output-0.0.1.jar

`App.java` runs ten small demos in order: no memory between requests, a prompt as a list of messages, a default system prompt, templates (inline and from `prompts/recipe.st`), `entity()` with a record, a list, an enum, the format instructions Spring AI adds, a few-shot prompt, and validation of the result.

Model answers differ between runs.
