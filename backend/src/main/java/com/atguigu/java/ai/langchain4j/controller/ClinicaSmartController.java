package com.atguigu.java.ai.langchain4j.controller;

import com.atguigu.java.ai.langchain4j.assistant.ClinicaSmartAgent;
import com.atguigu.java.ai.langchain4j.bean.ChatForm;
import java.time.LocalDate;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@Tag(name = "Clinica Smart Roma")
@RestController
@RequestMapping("/clinica-smart")
public class ClinicaSmartController {
    @Autowired
    private ClinicaSmartAgent clinicaSmartAgent;
    @Operation(summary = "Chat")
    @PostMapping(value = "/chat", produces = "text/stream;charset=utf-8")
    public Flux<String> chat(@RequestBody ChatForm chatForm) {
        return clinicaSmartAgent.chat(chatForm.getMemoryId(), chatForm.getMessage(), LocalDate.now().toString());
    }
}
