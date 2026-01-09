package dev.avorakh.isdp.template.config;

import java.time.Duration;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.NonNull;
import org.slf4j.MDC;
import org.springframework.boot.ConfigurableBootstrapContext;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.SpringApplicationRunListener;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;

/**
 * SpringApplicationRunListener that initializes startup tracing at the earliest point.
 * Adds a "startup-" prefix to trace IDs in MDC during the entire startup phase.
 */
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class StartupTracingRunListener implements SpringApplicationRunListener {

    private static final String STARTUP_PREFIX = "startup-";
    private static final String TRACE_ID_MDC_KEY = "trace_id";
    private static final String SPAN_ID_MDC_KEY = "span_id";
    private static final String MINUS = "-";
    private static final int PARENT_ID_SIZE = 16;
    private static final int BEGIN_INDEX = 0;

    @NonNull String startupTraceId;

    @NonNull String startupSpanId;

    public StartupTracingRunListener(SpringApplication application, String[] args) {

        this.startupTraceId = STARTUP_PREFIX + generateTraceId();
        this.startupSpanId = generateSpanId();
    }

    @Override
    public void starting(ConfigurableBootstrapContext bootstrapContext) {

        MDC.put(TRACE_ID_MDC_KEY, startupTraceId);
        MDC.put(SPAN_ID_MDC_KEY, startupSpanId);
    }

    @Override
    public void environmentPrepared(
            ConfigurableBootstrapContext bootstrapContext, ConfigurableEnvironment environment) {

        // Keep MDC values during environment preparation
    }

    @Override
    public void contextPrepared(ConfigurableApplicationContext context) {

        // Keep MDC values during context preparation
    }

    @Override
    public void contextLoaded(ConfigurableApplicationContext context) {

        // Keep MDC values during context loading
    }

    @Override
    public void started(ConfigurableApplicationContext context, Duration timeTaken) {

        // Keep MDC values until ready
    }

    @Override
    public void ready(ConfigurableApplicationContext context, Duration timeTaken) {

        // Clear startup MDC values - runtime requests will have their own trace context
        MDC.remove(TRACE_ID_MDC_KEY);
        MDC.remove(SPAN_ID_MDC_KEY);
    }

    @Override
    public void failed(ConfigurableApplicationContext context, Throwable exception) {

        // Clear MDC on failure
        MDC.remove(TRACE_ID_MDC_KEY);
        MDC.remove(SPAN_ID_MDC_KEY);
    }

    private static @NonNull String generateTraceId() {

        return UUID.randomUUID().toString().replace(MINUS, StringUtils.EMPTY);
    }

    private static @NonNull String generateSpanId() {

        return UUID.randomUUID().toString().replace(MINUS, StringUtils.EMPTY).substring(BEGIN_INDEX, PARENT_ID_SIZE);
    }
}
