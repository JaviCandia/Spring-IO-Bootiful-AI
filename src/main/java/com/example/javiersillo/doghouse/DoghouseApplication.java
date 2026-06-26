package com.example.javiersillo.doghouse;

import org.springaicommunity.agent.tools.SkillsTool;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

@SpringBootApplication
public class DoghouseApplication {

    public static void main(String[] args) {
        SpringApplication.run(DoghouseApplication.class, args);
    }

    // This is like an interceptor for the calls to the llm
    @Bean
    ToolCallingAdvisor toolCallAdvisor(ToolCallingManager toolCallingManager) {
        return ToolCallingAdvisor.builder()
                .toolCallingManager(toolCallingManager)
                .conversationHistoryEnabled(true)
                .build();
    }
}

@Controller
@ResponseBody
class AssistantController {
    private final ChatClient chatClient;

    AssistantController(
            ToolCallingAdvisor toolCallAdvisor,
            ChatClient.Builder chatClient) {
        // System prompt: gives personality to the llm
        var system = """
                You are an AI powered assistant to help people adopt a dog from the adoptions agency named Pooch Palace\\s
                with locations in Lyon, Seoul, Tokyo, Singapore, Paris, Mumbai, New Delhi, Barcelona, San Francisco,\\s
                and London. Information about the dogs availables will be presented below. If there is no information,\\s
                then return a polite response suggesting we don't have any dogs available.
                
                If somebody asks you about animals, and there's no information in the context, then feel free to source the answer from other places.
                
                If somebody asks for a time to pick up the dog, don't ask other questions: simply provide a time by consulting the tools you have available.
                
                """;

        // Adding tools to the llm tool belt
        var skill = SkillsTool
                .builder()
                .addSkillsResource(new ClassPathResource("META-INF/skills"))
                .build();

        // We add the system prompt and the tools available to the llm.
        // So when you ask something like "should I adopt a dog or a cat?"
        // Then the llm thinks "hey, looks like you are asking about cats, let me fetch the cat markdown from the skill"
        // Note: dependency pooch-palace is a skill that contains facts about cats
        this.chatClient = chatClient
                .defaultSystem(system)
                .defaultAdvisors(toolCallAdvisor)
                .defaultTools(skill)
                .build();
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