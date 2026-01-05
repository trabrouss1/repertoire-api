package ci.trabrouss.repertoire.common.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.lang.NonNull;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Configuration
public class TraceConfig {

    @Bean
    public FilterRegistrationBean<TraceIdFilter> traceIdFilter() {
        FilterRegistrationBean<TraceIdFilter> registrationBean = new FilterRegistrationBean<>();
        registrationBean.setFilter(new TraceIdFilter());
        registrationBean.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registrationBean;
    }

    public static class TraceIdFilter extends OncePerRequestFilter {
        private static final String TRACE_ID_HEADER  = "X-Trace-Id";
        private static final String TRACE_ID_MDC_KEY = "traceId";

        @Override
        protected void doFilterInternal(@NonNull HttpServletRequest request,
                                        @NonNull HttpServletResponse response,
                                        @NonNull FilterChain filterChain) throws ServletException, IOException {
            try {
                String traceId = request.getHeader(TRACE_ID_HEADER);
                if (traceId == null || traceId.trim().isEmpty()) {
                    traceId = generateTraceId();
                }

                MDC.put(TRACE_ID_MDC_KEY, traceId);
                response.setHeader(TRACE_ID_HEADER, traceId);

                filterChain.doFilter(request, response);
            } finally {
                MDC.clear();
            }
        }

        private String generateTraceId() {
            return UUID.randomUUID().toString();
        }
    }
}