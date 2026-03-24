package com.omnitrust.policy.service;

import com.omnitrust.policy.model.*;
import com.omnitrust.policy.opa.OPAService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 决策服务
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class DecisionService {

    private final OPAService opaService;
    private final PolicyService policyService;

    /**
     * 评估安全事件，返回决策结果
     * 
     * @param event 安全事件
     * @return 决策结果 (ALLOW/BLOCK/SANDBOX)
     */
    public DecisionResult decide(SecurityEvent event) {
        log.debug("Evaluating event: id={}, type={}", 
                event.getEventId(), event.getEventType());

        // 调用 OPA 评估
        DecisionResult result = opaService.evaluate(event);

        log.info("Decision made: eventId={}, action={}, reason={}, duration={}ms",
                event.getEventId(), result.getAction(), result.getReason(), 
                result.getDurationMs());

        return result;
    }

    /**
     * 批量决策
     */
    public List<DecisionResult> decideBatch(List<SecurityEvent> events) {
        return events.stream()
                .map(this::decide)
                .toList();
    }

    /**
     * 检查是否允许
     */
    public boolean isAllowed(SecurityEvent event) {
        DecisionResult result = decide(event);
        return result.getAction() == DecisionAction.ALLOW;
    }

    /**
     * 检查是否应该阻断
     */
    public boolean shouldBlock(SecurityEvent event) {
        DecisionResult result = decide(event);
        return result.getAction() == DecisionAction.BLOCK;
    }

    /**
     * 检查是否应该沙箱模式
     */
    public boolean shouldSandbox(SecurityEvent event) {
        DecisionResult result = decide(event);
        return result.getAction() == DecisionAction.SANDBOX;
    }
}
