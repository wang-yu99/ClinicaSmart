package com.atguigu.java.ai.langchain4j.assistant;
import dev.langchain4j.service.*;
import dev.langchain4j.service.spring.AiService;
import reactor.core.publisher.Flux;

import static dev.langchain4j.service.spring.AiServiceWiringMode.EXPLICIT;
@AiService(
    wiringMode = EXPLICIT,
    streamingChatModel = "ollamaStreamingChatModel",
    chatMemoryProvider = "chatMemoryProviderClinicaSmart",
    tools = "appointmentTools",
    contentRetriever = "contentRetrieverClinicaSmart" //配置向量存储
)
public interface ClinicaSmartAgent {
    @SystemMessage(fromResource = "xhaozhi-prompt-template.txt")
    Flux<String> chat(@MemoryId Long memoryId, @UserMessage String userMessage);
}
