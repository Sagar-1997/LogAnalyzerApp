package com.loganalyzer.backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AiAnswerService {

    private final ChatClient.Builder chatClientBuilder;

    public String generateAnswer(String question, String context) {

        ChatClient chatClient = chatClientBuilder.build();

        String prompt = """
                You are a Log Analyzer AI assistant.

                Answer the user's question using only the log context below.

                Important rules:
                1. Do not assume anything outside the log context.
                2. If the user asks for top issues, recurring issues, frequent errors, or repeated problems:
                   - List only top 3 issues.
                   - Show number of occurrences.
                   - Use this emoji rule:
                     🔴 if count is greater than 5
                     🟠 if count is greater than 3
                     🟡 if count is greater than 2
                     🟢 if count is 1 or 2
                   - Format exactly like:
                     🔴 Issue name - occurred 8 times
                     🟠 Issue name - occurred 4 times
                     🟡 Issue name - occurred 3 times
                3. If root cause is clear, explain it simply after the list.
                4. Use simple language.

                Log Context:
                %s

                User Question:
                %s
                """.formatted(context, question);

        return chatClient
                .prompt(prompt)
                .call()
                .content();
    }
}
