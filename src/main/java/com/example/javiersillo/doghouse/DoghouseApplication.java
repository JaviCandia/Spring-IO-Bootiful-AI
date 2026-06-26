package com.example.javiersillo.doghouse;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

@SpringBootApplication
public class DoghouseApplication {

    public static void main(String[] args) {
        SpringApplication.run(DoghouseApplication.class, args);
    }

}

@Controller
@ResponseBody
class AssistantController {
    private final ChatClient chatClient;

    AssistantController(ChatClient.Builder chatClient) {
        this.chatClient = chatClient.build();
    }

    @GetMapping("/ask")
    String ask(@RequestParam String question) {
        return this.chatClient
                .prompt()
                .user(question)
                .call()
                .content();
    }
}