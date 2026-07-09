package com.atguigu.java.ai.langchain4j.assistant;
import dev.langchain4j.service.*;
import dev.langchain4j.service.spring.AiService;
import reactor.core.publisher.Flux;

import static dev.langchain4j.service.spring.AiServiceWiringMode.EXPLICIT;
@AiService(
    wiringMode = EXPLICIT,
    streamingChatModel = "openAiStreamingChatModel",
    chatMemoryProvider = "chatMemoryProviderClinicaSmart",
    tools = "appointmentTools",
    contentRetriever = "contentRetrieverClinicaSmart"
)
public interface ClinicaSmartAgent {
    @SystemMessage(fromResource = "xhaozhi-prompt-template.txt")
    Flux<String> chat(@MemoryId Long memoryId, @UserMessage String userMessage, @V("current_date") String currentDate);
}
