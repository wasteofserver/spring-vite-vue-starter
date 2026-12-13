package com.castro.castro_modulith.error;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.web.error.ErrorAttributeOptions;
import org.springframework.boot.webmvc.error.ErrorAttributes;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.context.request.ServletWebRequest;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Controller
class CastroErrorController implements ErrorController {

    private static final List<String> MESSAGES_4XX = List.of(
            "This transmission is garbled; check your order parameters before re-transmitting.",
            "You do not have clearance for that sector. Desk permissions restrict this action.",
            "That route is not on any star chart — or this desk module was decommissioned.",
            "State collision detected: another operator updated this resource first. Refresh and reconcile.",
            "Rate limit engaged. Slow your cadence - even an X-wing needs a moment between bursts."
    );

    private static final List<String> MESSAGES_5XX = List.of(
            "A core subsystem just threw a motivator fault. Engineering has been alerted.",
            "Upstream feed or execution bridge returned an invalid signal.",
            "This service is temporarily standing down for maintenance or load shedding.",
            "Subspace relay timed out waiting on an upstream response. Verify order state before retrying."
    );

    private static final List<String> HEADLINES_4XX = List.of(
            "Transmission Rejected",
            "Sector Clearance Denied",
            "Chart Coordinates Unknown",
            "Order Payload Out of Spec",
            "State Desync on the Bridge",
            "Thruster Cadence Throttled"
    );

    private static final List<String> HEADLINES_5XX = List.of(
            "Hyperdrive Motivator Fault",
            "Subspace Relay Offline",
            "Deck Subsystem Standing Down",
            "Core Telemetry Interrupted",
            "Execution Bridge Degraded"
    );

    private final ErrorAttributes errorAttributes;

    public CastroErrorController(ErrorAttributes errorAttributes) {
        this.errorAttributes = errorAttributes;
    }

    @RequestMapping(value = "${spring.web.error.path:${error.path:/error}}", produces = MediaType.TEXT_HTML_VALUE)
    public String handleHtmlError(HttpServletRequest request, Model model) {
        int statusCode = resolveStatusCode(request);
        Map<String, Object> attrs = errorAttributes.getErrorAttributes(new ServletWebRequest(request),
                ErrorAttributeOptions.of(
                        ErrorAttributeOptions.Include.EXCEPTION,
                        ErrorAttributeOptions.Include.MESSAGE,
                        ErrorAttributeOptions.Include.STACK_TRACE
                )
        );

        model.addAllAttributes(attrs);
        model.addAttribute("status", statusCode);

        if (statusCode >= 400 && statusCode < 500) {
            model.addAttribute("headline", pickRandom(HEADLINES_4XX));
            model.addAttribute("flavorMessage", pickRandom(MESSAGES_4XX));
            return "error/error_page";
        }

        model.addAttribute("headline", pickRandom(HEADLINES_5XX));
        model.addAttribute("flavorMessage", pickRandom(MESSAGES_5XX));
        return "error/error_page";
    }

    private int resolveStatusCode(HttpServletRequest request) {
        Object statusAttr = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        if (statusAttr instanceof Integer code) {
            return code;
        }
        if (statusAttr != null) {
            try {
                return Integer.parseInt(statusAttr.toString());
            } catch (NumberFormatException ignored) {
                // Fall back below
            }
        }
        return HttpStatus.INTERNAL_SERVER_ERROR.value();
    }

    private String pickRandom(List<String> messages) {
        return messages.get(ThreadLocalRandom.current().nextInt(messages.size()));
    }
}
