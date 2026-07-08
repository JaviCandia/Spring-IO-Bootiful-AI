package com.example.javiersillo.doghouse;

import java.util.List;

import javax.sql.DataSource;

import org.springaicommunity.agent.tools.SkillsTool;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.memory.repository.jdbc.JdbcChatMemoryRepository;
import org.springframework.ai.document.Document;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.annotation.Id;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

@SpringBootApplication
public class DoghouseApplication {

    public static void main(String[] args) {
        SpringApplication.run(DoghouseApplication.class, args);
    }

    // This is like a conversation history for the llm
    @Bean
    MessageChatMemoryAdvisor chatMemoryAdvisor(DataSource dataSource) {
        var jdbc = JdbcChatMemoryRepository
                .builder()
                .dataSource(dataSource)
                .build();

        var mwa = MessageWindowChatMemory
                .builder()
                .chatMemoryRepository(jdbc)
                .build();

        return MessageChatMemoryAdvisor
                .builder(mwa)
                .build();
    }

    // This is like an interceptor for the calls to the llm
    @Bean
    ToolCallingAdvisor toolCallAdvisor(ToolCallingManager toolCallingManager) {
        return ToolCallingAdvisor.builder()
                .toolCallingManager(toolCallingManager)
                .conversationHistoryEnabled(true)
                .build();
    }

    @Bean
    QuestionAnswerAdvisor questionAnswerAdvisor(VectorStore vectorStore) {
        return QuestionAnswerAdvisor.builder(vectorStore).build();
    }
}


record Dog(@Id int id, String name, String description) {
}

interface DogRepository extends ListCrudRepository<Dog, Integer> {
}

@Controller
@ResponseBody
class AssistantController {
    private final ChatClient chatClient;

    AssistantController(
            ToolCallbackProvider dogAdoptionScheduler,
            QuestionAnswerAdvisor questionAnswerAdvisor,
            DogRepository dogRepository,
            VectorStore vectorStore,
            MessageChatMemoryAdvisor chatMemoryAdvisor,
            ToolCallingAdvisor toolCallAdvisor,
            ChatClient.Builder chatClient) {


        dogRepository.findAll().forEach(dog -> {
            var dogument = new Document("id: %s, name: %s, description: %s".formatted(
                    dog.id(), dog.name(), dog.description()
            ));
            vectorStore.add(List.of(dogument));
        });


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
                .defaultTools(dogAdoptionScheduler)
                .defaultAdvisors(chatMemoryAdvisor, questionAnswerAdvisor, toolCallAdvisor)
                .defaultTools(skill)
                .build();
    }

    @GetMapping("/ask")
    String ask(@RequestParam String question) {
        // Normal Response (method type should be string):
        return this.chatClient
               .prompt()
               .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, "javi-sesion-1"))
               .user(question)
               .call()
               .content();

        // Formatted response (method type should be DogAdoptionSuggestion):
        // return this.chatClient
        //         .prompt()
        //         .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, "javi-sesion-1"))
        //         .user(question)
        //         .call()
        //         .entity(DogAdoptionSuggestion.class);
    }
}



// This record help us to format the response
record DogAdoptionSuggestion(int id, String name) {
}