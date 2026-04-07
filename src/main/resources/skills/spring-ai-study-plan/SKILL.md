---
name: spring-ai-study-plan
description: Use this skill when the user wants a structured Spring AI learning plan, roadmap, or practice path.
---

# Spring AI Study Plan

Use this skill when the user asks for:

- a Spring AI study roadmap
- a phased learning plan
- practice suggestions for ReactAgent, tools, memory, hooks, interceptors, skills
- a compact checklist for progressing from beginner to hands-on usage

## Response Pattern

When this skill is used, structure the answer in this order:

1. Learning goal
2. Phased roadmap
3. Hands-on tasks
4. Suggested next step

## Roadmap Template

### Phase 1: Basics

- Understand `ChatModel`, prompt, options, and simple chat endpoint
- Learn how Spring Boot integrates with the model provider
- Verify parameter configuration such as model, temperature, top-p, and max tokens

### Phase 2: Agent Basics

- Understand `ReactAgent`
- Learn tools, `RunnableConfig`, `threadId`, and `user_id`
- Practice one tool-only scenario and one multi-tool scenario

### Phase 3: Structured Control

- Learn `outputType` and `outputSchema`
- Learn `invoke()` and inspect full state
- Observe message chain, tool calls, and token usage

### Phase 4: Agent Extension

- Learn hooks: limit, post-processing, HITL
- Learn interceptors: model request rewriting and tool tracing
- Learn skills and when to use them instead of long prompts

### Phase 5: Memory

- Distinguish short-term memory and long-term memory
- Use `MemorySaver` for thread-level continuity
- Use `Store` for cross-session user memory and preferences

## Hands-on Tasks

- Build one chat endpoint
- Build one weather-style multi-tool agent
- Add one structured output endpoint
- Add one hook example
- Add one interceptor example
- Add one HITL example
- Add one long-term memory example
- Add one skills example

## Constraints

- Keep the plan practical
- Prefer 3 to 5 phases
- Prefer concrete coding tasks over theory only
- If the user says they are a beginner, reduce jargon and suggest a smaller first step
