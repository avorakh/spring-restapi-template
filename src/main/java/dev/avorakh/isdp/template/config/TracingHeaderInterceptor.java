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

    public static final String TRACEPARENT_HEADER = "traceparent";
    public static final String TRACESTATE_HEADER = "tracestate";
    private static final String TRACE_CONTEXT_VERSION = "00";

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

    @Nullable private String buildTraceparent(HttpServletRequest request) {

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

    @Nullable private String extractTracestate(HttpServletRequest request) {

        String incomingTracestate = request.getHeader(TRACESTATE_HEADER);
        if (isNotBlank(incomingTracestate)) {
            return incomingTracestate;
        }

        SpanContext spanContext = Span.current().getSpanContext();
        if (spanContext.isValid() && !spanContext.getTraceState().isEmpty()) {
            return spanContext.getTraceState().asMap().entrySet().stream()
                    .map(e -> e.getKey() + "=" + e.getValue())
                    .reduce((a, b) -> a + "," + b)
                    .orElse(null);
        }

        return null;
    }

    private String formatTraceparent(SpanContext spanContext) {

        String traceFlags = spanContext.getTraceFlags().equals(TraceFlags.getSampled()) ? "01" : "00";
        return String.format(
                "%s-%s-%s-%s", TRACE_CONTEXT_VERSION, spanContext.getTraceId(), spanContext.getSpanId(), traceFlags);
    }

    private boolean isNotBlank(@Nullable String value) {

        return value != null && !value.isBlank();
    }
}
