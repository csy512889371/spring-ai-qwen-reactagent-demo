package com.example.springaiqwen.controller;

import com.example.springaiqwen.dto.AgentChatRequest;
import com.example.springaiqwen.dto.AgentInvokeReply;
import com.example.springaiqwen.dto.AgentMemoryReply;
import com.example.springaiqwen.dto.AgentReply;
import com.example.springaiqwen.dto.ChatReply;
import com.example.springaiqwen.dto.ChatRequest;
import com.example.springaiqwen.dto.HitlAgentReply;
import com.example.springaiqwen.dto.HitlFeedbackRequest;
import com.example.springaiqwen.dto.InterceptorAgentRequest;
import com.example.springaiqwen.dto.LongTermMemoryReply;
import com.example.springaiqwen.dto.RagAnswerReply;
import com.example.springaiqwen.dto.RagDocumentReply;
import com.example.springaiqwen.dto.SchemaContentReply;
import com.example.springaiqwen.dto.SkillInfoReply;
import com.example.springaiqwen.dto.StructuredWeatherReply;
import com.example.springaiqwen.dto.UserPreferenceReply;
import com.example.springaiqwen.dto.WorkflowReply;
import com.example.springaiqwen.service.ReactAgentService;
import com.example.springaiqwen.service.AgentMemoryService;
import com.example.springaiqwen.service.AgentToolDemoService;
import com.example.springaiqwen.service.MultiAgentDemoService;
import com.example.springaiqwen.service.RagDemoService;
import com.example.springaiqwen.service.SimpleChatService;
import com.example.springaiqwen.service.StructuredOutputService;
import com.example.springaiqwen.service.WorkflowDemoService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/learning")
public class LearningController {

    private final SimpleChatService simpleChatService;
    private final ReactAgentService reactAgentService;
    private final AgentMemoryService agentMemoryService;
    private final StructuredOutputService structuredOutputService;
    private final RagDemoService ragDemoService;
    private final MultiAgentDemoService multiAgentDemoService;
    private final AgentToolDemoService agentToolDemoService;
    private final WorkflowDemoService workflowDemoService;

    public LearningController(SimpleChatService simpleChatService,
                              ReactAgentService reactAgentService,
                              AgentMemoryService agentMemoryService,
                              StructuredOutputService structuredOutputService,
                              RagDemoService ragDemoService,
                              MultiAgentDemoService multiAgentDemoService,
                              AgentToolDemoService agentToolDemoService,
                              WorkflowDemoService workflowDemoService) {
        this.simpleChatService = simpleChatService;
        this.reactAgentService = reactAgentService;
        this.agentMemoryService = agentMemoryService;
        this.structuredOutputService = structuredOutputService;
        this.ragDemoService = ragDemoService;
        this.multiAgentDemoService = multiAgentDemoService;
        this.agentToolDemoService = agentToolDemoService;
        this.workflowDemoService = workflowDemoService;
    }

    @GetMapping("/ping")
    public Map<String, Object> ping() {
        return Map.of(
                "project", "spring-ai-qwen-reactagent-demo",
                "message", "service is running"
        );
    }

    @PostMapping("/chat")
    public ChatReply chat(@Valid @RequestBody ChatRequest request) {
        return simpleChatService.chat(request);
    }

    @PostMapping("/agent")
    public AgentReply agent(@Valid @RequestBody AgentChatRequest request) {
        return reactAgentService.chat(request);
    }

    @PostMapping("/agent/hook-demo")
    public AgentReply agentHookDemo(@Valid @RequestBody AgentChatRequest request) {
        return reactAgentService.hookDemoChat(request);
    }

    @PostMapping("/agent/interceptor-demo")
    public AgentReply agentInterceptorDemo(@Valid @RequestBody InterceptorAgentRequest request) {
        return reactAgentService.interceptorDemoChat(request);
    }

    @PostMapping("/agent/long-memory-demo")
    public AgentReply agentLongMemoryDemo(@Valid @RequestBody AgentChatRequest request) {
        return reactAgentService.longTermMemoryChat(request);
    }

    @PostMapping("/agent/preference-demo")
    public AgentReply agentPreferenceDemo(@Valid @RequestBody AgentChatRequest request) {
        return reactAgentService.preferenceLearningChat(request);
    }

    @PostMapping("/agent/skills-demo")
    public AgentReply agentSkillsDemo(@Valid @RequestBody AgentChatRequest request) {
        return reactAgentService.skillsDemoChat(request);
    }

    @PostMapping("/agent/hitl-demo/start")
    public HitlAgentReply agentHitlDemoStart(@Valid @RequestBody AgentChatRequest request) {
        return reactAgentService.hitlDemoStart(request);
    }

    @PostMapping("/agent/hitl-demo/feedback")
    public HitlAgentReply agentHitlDemoFeedback(@Valid @RequestBody HitlFeedbackRequest request) {
        return reactAgentService.hitlDemoFeedback(request);
    }

    @PostMapping("/agent/invoke")
    public AgentInvokeReply agentInvoke(@Valid @RequestBody AgentChatRequest request) {
        return reactAgentService.invoke(request);
    }

    @GetMapping("/agent/memory")
    public AgentMemoryReply agentMemory(@RequestParam String threadId) {
        return agentMemoryService.history(threadId);
    }

    @GetMapping("/agent/long-memory")
    public LongTermMemoryReply agentLongMemory(@RequestParam String userId) {
        return reactAgentService.listLongTermMemory(userId);
    }

    @GetMapping("/agent/preferences")
    public UserPreferenceReply agentPreferences(@RequestParam String userId) {
        return reactAgentService.listUserPreferences(userId);
    }

    @GetMapping("/agent/skills")
    public List<SkillInfoReply> agentSkills() {
        return reactAgentService.listSkills();
    }

    @PostMapping("/rag/two-step")
    public RagAnswerReply twoStepRag(@Valid @RequestBody AgentChatRequest request) {
        return ragDemoService.twoStepRag(request);
    }

    @GetMapping("/rag/search-preview")
    public List<RagDocumentReply> ragSearchPreview(@RequestParam String query) {
        return ragDemoService.searchPreview(query);
    }

    @PostMapping("/agent/rag-demo")
    public AgentReply agentRagDemo(@Valid @RequestBody AgentChatRequest request) {
        return ragDemoService.agenticRag(request);
    }

    @PostMapping("/agent/multi-agent/sequential")
    public AgentReply sequentialMultiAgent(@Valid @RequestBody AgentChatRequest request) {
        return multiAgentDemoService.sequential(request);
    }

    @PostMapping("/agent/multi-agent/routing")
    public AgentReply routingMultiAgent(@Valid @RequestBody AgentChatRequest request) {
        return multiAgentDemoService.routing(request);
    }

    @PostMapping("/agent/agent-tool-demo")
    public AgentReply agentToolDemo(@Valid @RequestBody AgentChatRequest request) {
        return agentToolDemoService.chat(request);
    }

    @PostMapping("/workflow/demo")
    public WorkflowReply workflowDemo(@Valid @RequestBody AgentChatRequest request) {
        return workflowDemoService.run(request);
    }

    @PostMapping("/agent/structured-weather")
    public StructuredWeatherReply structuredWeather(@Valid @RequestBody AgentChatRequest request) {
        return structuredOutputService.structuredWeather(request);
    }

    @PostMapping("/agent/schema-content")
    public SchemaContentReply schemaContent(@Valid @RequestBody ChatRequest request) {
        return structuredOutputService.schemaContent(request);
    }
}
