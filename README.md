# Spring AI 2 for Java developers: course code

Code for the video course on building AI features in Java with Spring AI 2.1 (Spring Boot 4.2, Java 21). Every demo in the videos was run against a real model (Google Gemini free tier, through its OpenAI-compatible endpoint). Model answers differ between runs.

## Episodes

| # | Topic | Folder | Video |
|---|-------|--------|-------|
| 1 | Setup and your first ChatClient call | `ep01-first-call` | (link added when public) |
| 2 | Prompts, templates and structured output | `ep02-prompts-structured-output` | (link added when public) |
| 3 | Providers and options | `ep03-providers-and-options` | (link added when public) |
| 4 | Tool calling | `ep04-tool-calling` | (link added when public) |
| 5 | Advisors and memory | `ep05-advisors-and-memory` | (link added when public) |
| 6 | Embeddings, vector stores and ETL | `ep06-embeddings-vector-stores-etl` | (link added when public) |
| 7 | RAG | `ep07-rag` | (link added when public) |
| 8 | MCP overview | `ep08-mcp-overview` | (link added when public) |
| 9 | MCP security | `ep09-mcp-security` | (link added when public) |
| 10 | Agents | `ep10-agents` | (link added when public) |

## Setup

You need Java 21, Maven and an API key for a model provider. Put the key in an environment variable. Do not put it in a file you commit. `.env.example` shows the variable names; `.env` is git-ignored.

Each episode folder is a standalone Maven project with its own README.
