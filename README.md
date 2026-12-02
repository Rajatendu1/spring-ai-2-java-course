# Spring AI 2 for Java developers: course code

Code for the video course on building AI features in Java with Spring AI 2.1 (Spring Boot 4.2, Java 21). Every demo in the videos was run against a real model (Google Gemini free tier, through its OpenAI-compatible endpoint). Model answers differ between runs.

## Episodes

| # | Topic | Folder | Video |
|---|-------|--------|-------|
| 1 | Setup and your first ChatClient call | `ep01-first-call` | (link added when public) |
| 2 | Prompts, templates and structured output | coming | |
| 3 | Providers and options | coming | |
| 4 | Tool calling | coming | |
| 5 | Advisors and memory | coming | |
| 6 | Embeddings, vector stores and ETL | coming | |
| 7 | RAG | coming | |
| 8 | MCP overview | coming | |
| 9 | MCP security | coming | |
| 10 | Agents | coming | |

## Setup

You need Java 21, Maven and an API key for a model provider. Put the key in an environment variable. Do not put it in a file you commit. `.env.example` shows the variable names; `.env` is git-ignored.

Each episode folder is a standalone Maven project with its own README.
