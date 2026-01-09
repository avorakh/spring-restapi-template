package dev.avorakh.isdp.template.config;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import io.opentelemetry.api.trace.TraceFlags;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Interceptor that handles W3C Trace Context headers for HTTP requests and responses.
 *
 * <p>Supports the W3C Trace Context standard headers:
 * <ul>
 * <li>{@code traceparent} - Format: {version}-{trace-id}-{parent-id}-{trace-flags}</li>
 * <li>{@code tracestate} - Vendor-specific trace information</li>
 * </ul>
 *
 * @see <a href="https://www.w3.org/TR/trace-context/">W3C Trace Context</a>
 */
@Component
public class TracingHeaderInterceptor implements HandlerInterceptor {

    private static final String TRACEPARENT_HEADER = "traceparent";
    private static final String TRACESTATE_HEADER = "tracestate";
    private static final String TRACE_CONTEXT_VERSION = "00";
    private static final String SAMPLED = "01";
    private static final String NOT_SAMPLED = "00";
    private static final String TRACEPARENT_FORMAT = "%s-%s-%s-%s";
    private static final String COMMA = ",";
    private static final String EQUAL = "=";

    @Override
    public boolean preHandle(
            @NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull Object handler) {

        String traceparent = buildTraceparent(request);
        if (traceparent != null) {
            response.setHeader(TRACEPARENT_HEADER, traceparent);
        }

        String tracestate = extractTracestate(request);
        if (tracestate != null) {
            response.setHeader(TRACESTATE_HEADER, tracestate);
        }

        return true;
    }

    private @Nullable String buildTraceparent(@NonNull HttpServletRequest request) {

        String incomingTraceparent = request.getHeader(TRACEPARENT_HEADER);
        if (isNotBlank(incomingTraceparent)) {
            return incomingTraceparent;
        }

        SpanContext spanContext = Span.current().getSpanContext();
        if (spanContext.isValid()) {
            return formatTraceparent(spanContext);
        }

        return null;
    }

    private @Nullable String extractTracestate(@NonNull HttpServletRequest request) {

        String incomingTracestate = request.getHeader(TRACESTATE_HEADER);
        if (isNotBlank(incomingTracestate)) {
            return incomingTracestate;
        }

        SpanContext spanContext = Span.current().getSpanContext();
        if (spanContext.isValid() && !spanContext.getTraceState().isEmpty()) {
            return spanContext.getTraceState().asMap().entrySet().stream()
                    .map(e -> e.getKey() + EQUAL + e.getValue())
                    .reduce((a, b) -> a + COMMA + b)
                    .orElse(null);
        }

        return null;
    }

    private @NonNull String formatTraceparent(@NonNull SpanContext spanContext) {

        String traceFlags = spanContext.getTraceFlags().equals(TraceFlags.getSampled()) ? SAMPLED : NOT_SAMPLED;
        return String.format(
                TRACEPARENT_FORMAT,
                TRACE_CONTEXT_VERSION,
                spanContext.getTraceId(),
                spanContext.getSpanId(),
                traceFlags);
    }

    private boolean isNotBlank(@Nullable String value) {

        return value != null && !value.isBlank();
    }
}
