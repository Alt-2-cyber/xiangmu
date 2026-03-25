package com.omnitrust.policy.service;

import com.omnitrust.policy.model.*;
import com.omnitrust.policy.opa.OPAService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
@Slf4j
@RequiredArgsConstructor
public class DecisionService {

    private final OPAService opaService;
    private final PolicyService policyService;

    public DecisionResult decide(SecurityEvent event) {
        log.debug("Evaluating event: id={}, type={}", 
                event.getEventId(), event.getEventType());

        DecisionResult result = simpleRuleDecision(event);
        if (result != null) {
            return result;
        }

        DecisionResult opaResult = opaService.evaluate(event);

        log.info("Decision made: eventId={}, action={}, reason={}, duration={}ms",
                event.getEventId(), opaResult.getAction(), opaResult.getReason(), 
                opaResult.getDurationMs());

        return opaResult;
    }

    public List<DecisionResult> decideBatch(List<SecurityEvent> events) {
        return events.stream()
                .map(this::decide)
                .toList();
    }

    public boolean isAllowed(SecurityEvent event) {
        DecisionResult result = decide(event);
        return result.getAction() == DecisionAction.ALLOW;
    }

    public boolean shouldBlock(SecurityEvent event) {
        DecisionResult result = decide(event);
        return result.getAction() == DecisionAction.BLOCK;
    }

    public boolean shouldSandbox(SecurityEvent event) {
        DecisionResult result = decide(event);
        return result.getAction() == DecisionAction.SANDBOX;
    }

    private DecisionResult simpleRuleDecision(SecurityEvent event) {
        String attackType = value(event.getAttackType()).toLowerCase(Locale.ROOT);
        String uri = value(event.getUri());
        Double confidence = event.getConfidence() == null ? 0.0 : event.getConfidence();

        if (attackType.contains("sql") && confidence >= 0.7) {
            return DecisionResult.builder()
                    .action(DecisionAction.BLOCK)
                    .reason("sql injection high confidence")
                    .confidence(confidence)
                    .build();
        }
        if (attackType.contains("xss") && confidence >= 0.7) {
            return DecisionResult.builder()
                    .action(DecisionAction.BLOCK)
                    .reason("xss high confidence")
                    .confidence(confidence)
                    .build();
        }
        if (attackType.contains("path") && confidence >= 0.6) {
            return DecisionResult.builder()
                    .action(DecisionAction.SANDBOX)
                    .reason("path traversal medium confidence")
                    .confidence(confidence)
                    .build();
        }
        if (uri.startsWith("/api/v1/admin") && confidence >= 0.5) {
            return DecisionResult.builder()
                    .action(DecisionAction.SANDBOX)
                    .reason("admin path risk")
                    .confidence(confidence)
                    .build();
        }
        return null;
    }

    private String value(String v) {
        return v == null ? "" : v;
    }
}
