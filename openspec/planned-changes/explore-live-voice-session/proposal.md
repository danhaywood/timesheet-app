# Test live voice independently

[Roadmap](../README.md) · Outline proposal 5 of 17

## Why

Conversation quality, tool reliability and reconnects could change the provider choice. Test these before investing in persistence.

## Proposed scope

Run a screen-on conversation with synthetic projects and a disposable tool for reading or changing a sample day. Start with Gemini Live via Firebase AI Logic as a candidate. Evaluate OpenAI Realtime or a speech pipeline if needed. Check provider terms, authentication, usage and retention. Keep unrestricted credentials out of the app. This experiment needs neither Room nor the production tool set.

## Demonstration

Talk for 20 minutes on a phone. Use a project alias, interrupt a reply, correct an entry and force a reconnect after a tool call. Check for lost context and duplicate edits. Record latency, measured cost and a provider recommendation. Only use real work data under terms excluding training.
