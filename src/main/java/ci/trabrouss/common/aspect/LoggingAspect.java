package ci.trabrouss.repertoire.common.aspect;

import ci.trabrouss.repertoire.common.advice.APIException;
import ci.trabrouss.repertoire.common.constant.LogSymbols;
import ci.trabrouss.repertoire.common.contract.response.ErrorCode;
import ci.trabrouss.repertoire.common.contract.response.Response;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.stereotype.Component;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@Aspect
@Component
public class LoggingAspect {

    private static final String ERROR_STATUS_MDC = "errorStatus";
    private static final String TRACE_ID_KEY = "traceId";
    private static final String UNKNOWN_TRACE = "UNKNOWN";
    private static final String SERVICE_TYPE = "SERVICE";
    private static final String ASYNC_TYPE = "ASYNC";
    private static final String CONTROLLER_TYPE = "CONTROLLER";

    private static final ThreadLocal<Boolean> errorLogged = ThreadLocal.withInitial(() -> false);

    private final ObjectMapper objectMapper;
    private final LoggingAspectConfig config;

    private final Map<String, Pattern> securityPatternsCache = new ConcurrentHashMap<>();

    public LoggingAspect(@Qualifier("loggingObjectMapper") ObjectMapper objectMapper, LoggingAspectConfig config) {
        this.objectMapper = objectMapper;
        this.config = config;
    }

    @Pointcut("within(@org.springframework.web.bind.annotation.RestController *)")
    public void controllerPointcut() {
    }

    @Pointcut("within(@org.springframework.stereotype.Service *)")
    public void servicePointcut() {
    }

    @Pointcut("@annotation(org.springframework.scheduling.annotation.Async)")
    public void asyncPointcut() {
    }

    @Around("(controllerPointcut() || servicePointcut()) && !asyncPointcut()")
    public Object aroundSynchronousLogging(ProceedingJoinPoint jp) throws Throwable {
        return aroundLogging(jp, true);
    }

    @Around("asyncPointcut()")
    public Object aroundAsyncLogging(ProceedingJoinPoint jp) throws Throwable {
        return aroundLogging(jp, false);
    }

    private Object aroundLogging(ProceedingJoinPoint jp, boolean isSync) throws Throwable {
        if (isController(jp)) {
            if (!config.isEnableControllerLogging()) {
                return jp.proceed();
            }
        } else {
            if (!config.isEnableServiceLogging()) {
                return jp.proceed();
            }
        }

        String className = jp.getSignature().getDeclaringTypeName();
        if (config.getIgnoredServices().contains(className)) {
            return jp.proceed();
        }

        if (!isController(jp)) {
            errorLogged.set(false);
        }

        long startTime = System.currentTimeMillis();
        LogContext logContext = isSync ? buildSyncLogContext(jp) : buildAsyncLogContext(jp);

        try {
            logMethodEntry(jp, logContext);
            Object result = jp.proceed();
            logMethodExit(result, logContext, System.currentTimeMillis() - startTime);
            return result;
        } catch (Throwable e) {
            if (!errorLogged.get()) {
                logException(e, logContext);
                errorLogged.set(true);
            }
            throw e;
        } finally {
            if (isController(jp)) {
                errorLogged.remove();
                MDC.remove(ERROR_STATUS_MDC);
            }
        }
    }

    private void logMethodEntry(JoinPoint jp, LogContext logContext) {
        try {
            String simpleClassName = getSimpleClassName(logContext.getClassName());
            String maskedArgs = config.getHideRequestServices().contains(logContext.getClassName())
                    ? "***HIDDEN***"
                    : serializeAndMaskArgs(jp.getArgs());

            switch (logContext.getType()) {
                case ASYNC_TYPE -> log.debug("{} Async {}.{} - début - args: {}",
                        LogSymbols.DEBUG, simpleClassName, logContext.getMethodName(), maskedArgs);

                case SERVICE_TYPE -> log.info("{} {}.{} - args: {}",
                        LogSymbols.SERVICE_IN, simpleClassName, logContext.getMethodName(), maskedArgs);

                default -> getCurrentRequest().ifPresent(req -> log.info("{} {} {} - args: {}",
                        LogSymbols.IN, req.getMethod(), logContext.getPath(), maskedArgs));
            }
        } catch (Exception e) {
            log.error("{} Erreur de logging", LogSymbols.ERROR, e);
        }
    }

    private void logMethodExit(Object result, LogContext logContext, long executionTime) {
        try {
            String simpleClassName = getSimpleClassName(logContext.getClassName());
            String maskedResult = config.getHideResponseServices().contains(logContext.getClassName())
                    ? "***HIDDEN***"
                    : serializeAndMaskResult(result);

            switch (logContext.getType()) {
                case ASYNC_TYPE -> log.debug("{} Async {}.{} - fin - durée: {}ms - résultat: {}",
                        LogSymbols.DEBUG, simpleClassName, logContext.getMethodName(), executionTime, maskedResult);
                case SERVICE_TYPE -> log.info("{} {}.{} - durée: {}ms - résultat: {}",
                        LogSymbols.SERVICE_OUT, simpleClassName, logContext.getMethodName(), executionTime, maskedResult);
                default -> getCurrentRequest().ifPresent(req -> log.info("{} {} {} - status: {} - durée: {}ms",
                        LogSymbols.OUT, req.getMethod(), logContext.getPath(), extractStatusCode(result),
                        executionTime));
            }

            checkPerformance(executionTime, logContext);
        } catch (Exception e) {
            log.error("{} Erreur de logging", LogSymbols.ERROR, e);
        }
    }

    private void logException(Throwable e, LogContext logContext) {
        try {
            ErrorCode errorCode = determineErrorCode(e);
            HttpStatus httpStatus = determineHttpStatus(e);
            String simpleClassName = getSimpleClassName(logContext.getClassName());

            MDC.put(ERROR_STATUS_MDC, errorCode.getCode());

            if (ASYNC_TYPE.equals(logContext.getType())) {
                log.error("{} Async {}.{} - Erreur: {} - Message: {} - Détails: {}",
                        LogSymbols.ERROR,
                        simpleClassName,
                        logContext.getMethodName(),
                        errorCode.getCode(),
                        httpStatus.getReasonPhrase(),
                        extractDetailedErrorMessage(e));
            } else {
                getCurrentRequest()
                        .ifPresent(req -> log.error("{} {} {} - Code: {} - Message: {} - Source: {}.{} - Détails: {}",
                                LogSymbols.ERROR,
                                req.getMethod(),
                                logContext.getPath(),
                                errorCode.getCode(),
                                httpStatus.getReasonPhrase(),
                                simpleClassName,
                                logContext.getMethodName(),
                                extractDetailedErrorMessage(e)));
            }
        } catch (Exception ex) {
            log.error("{} Erreur de logging", LogSymbols.ERROR, ex);
        }
    }

    private LogContext buildSyncLogContext(JoinPoint jp) {
        if (jp.getSignature().getDeclaringType().getPackage().getName().contains("sms")) {
            return LogContext.builder()
                    .type(SERVICE_TYPE)
                    .className(jp.getSignature().getDeclaringTypeName())
                    .methodName(jp.getSignature().getName())
                    .path("rabbitmq/" + jp.getSignature().getName())
                    .traceId(UUID.randomUUID().toString())
                    .build();
        }

        String path = getCurrentRequest()
                .map(HttpServletRequest::getRequestURI)
                .orElse("unknown");

        return LogContext.builder()
                .type(isController(jp) ? CONTROLLER_TYPE : SERVICE_TYPE)
                .className(jp.getSignature().getDeclaringTypeName())
                .methodName(jp.getSignature().getName())
                .path(path)
                .traceId(Optional.ofNullable(MDC.get(TRACE_ID_KEY)).orElse(UNKNOWN_TRACE))
                .build();
    }

    private LogContext buildAsyncLogContext(JoinPoint jp) {
        return LogContext.builder()
                .type(ASYNC_TYPE)
                .className(jp.getSignature().getDeclaringTypeName())
                .methodName(jp.getSignature().getName())
                .path("async-operation")
                .traceId(Optional.ofNullable(MDC.get(TRACE_ID_KEY)).orElse(UNKNOWN_TRACE))
                .build();
    }

    private void checkPerformance(long executionTime, LogContext logContext) {
        if (config.isEnablePerformanceLogging() &&
                executionTime > config.getSlowExecutionThresholdMs()) {

            log.warn("{} Performance - {}.{} - durée: {}ms",
                    LogSymbols.WARN,
                    getSimpleClassName(logContext.getClassName()),
                    logContext.getMethodName(),
                    executionTime);
        }
    }

    private String extractDetailedErrorMessage(Throwable e) {
        if (e instanceof MethodArgumentNotValidException validationException) {
            return validationException.getBindingResult()
                    .getFieldErrors().stream()
                    .map(err -> err.getField() + ": " + err.getDefaultMessage())
                    .collect(Collectors.joining(", "));
        }
        return e.getMessage();
    }

    private ErrorCode determineErrorCode(Throwable e) {
        if (e instanceof APIException apiException) {
            return mapHttpStatusToErrorCode(apiException.getStatus());
        }
        return switch (e) {
//            case BadCredentialsException ignored -> ErrorCode.UNAUTHORIZED;
//            case UsernameNotFoundException ignored -> ErrorCode.UNAUTHORIZED;
//            case AccessDeniedException ignored -> ErrorCode.ACCESS_DENIED;
            case MethodArgumentNotValidException ignored -> ErrorCode.VALIDATION_ERROR;
            case HttpRequestMethodNotSupportedException ignored -> ErrorCode.METHOD_NOT_ALLOWED;
            case HttpMediaTypeNotSupportedException ignored -> ErrorCode.UNSUPPORTED_MEDIA_TYPE;
            case DataIntegrityViolationException ignored -> ErrorCode.RESOURCE_ALREADY_EXISTS;
            case HttpMessageNotReadableException ignored -> ErrorCode.BAD_REQUEST;
            case OptimisticLockingFailureException ignored -> ErrorCode.RESOURCE_ALREADY_EXISTS;
            default -> ErrorCode.INTERNAL_SERVER_ERROR;
        };
    }

    private HttpStatus determineHttpStatus(Throwable e) {
        if (e instanceof APIException apiException) {
            return apiException.getStatus();
        }
        return switch (e) {
//            case BadCredentialsException ignored -> HttpStatus.UNAUTHORIZED;
//            case UsernameNotFoundException ignored -> HttpStatus.UNAUTHORIZED;
//            case AccessDeniedException ignored -> HttpStatus.FORBIDDEN;
            case MethodArgumentNotValidException ignored -> HttpStatus.BAD_REQUEST;
            case HttpRequestMethodNotSupportedException ignored -> HttpStatus.METHOD_NOT_ALLOWED;
            case HttpMediaTypeNotSupportedException ignored -> HttpStatus.UNSUPPORTED_MEDIA_TYPE;
            case DataIntegrityViolationException ignored -> HttpStatus.CONFLICT;
            case HttpMessageNotReadableException ignored -> HttpStatus.BAD_REQUEST;
            case OptimisticLockingFailureException ignored -> HttpStatus.CONFLICT;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }

    private ErrorCode mapHttpStatusToErrorCode(HttpStatus status) {
        return switch (status) {
            case BAD_REQUEST -> ErrorCode.BAD_REQUEST;
            case UNAUTHORIZED -> ErrorCode.UNAUTHORIZED;
            case FORBIDDEN -> ErrorCode.FORBIDDEN;
            case NOT_FOUND -> ErrorCode.RESOURCE_NOT_FOUND;
            case METHOD_NOT_ALLOWED -> ErrorCode.METHOD_NOT_ALLOWED;
            case NOT_ACCEPTABLE -> ErrorCode.NOT_ACCEPTABLE;
            case UNSUPPORTED_MEDIA_TYPE -> ErrorCode.UNSUPPORTED_MEDIA_TYPE;
            case UNPROCESSABLE_ENTITY -> ErrorCode.UNPROCESSABLE_ENTITY;
            case CONFLICT -> ErrorCode.RESOURCE_ALREADY_EXISTS;
            case SERVICE_UNAVAILABLE -> ErrorCode.SERVICE_UNAVAILABLE;
            case GATEWAY_TIMEOUT -> ErrorCode.GATEWAY_TIMEOUT;
            default -> ErrorCode.INTERNAL_SERVER_ERROR;
        };
    }

    private Integer extractStatusCode(Object result) {
        if (result instanceof ResponseEntity<?> responseEntity) {
            return responseEntity.getStatusCode().value();
        } else if (result instanceof Response<?> response) {
            return response.getStatus();
        }
        return HttpStatus.OK.value();
    }

    private String serializeAndMaskArgs(Object[] args) {
        try {
            if (args == null || args.length == 0) {
                return "[]";
            }
            String argsJson = objectMapper.writer()
                    .without(com.fasterxml.jackson.databind.SerializationFeature.FAIL_ON_EMPTY_BEANS)
                    .writeValueAsString(args);
            return applySecurityPatterns(argsJson);
        } catch (Exception e) {
            return Arrays.toString(args);
        }
    }

    private String serializeAndMaskResult(Object result) {
        try {
            if (shouldSkipSerialization(result)) {
                return "[Large response - serialization skipped]";
            }
            String resultJson = objectMapper.writer()
                    .without(com.fasterxml.jackson.databind.SerializationFeature.FAIL_ON_EMPTY_BEANS)
                    .writeValueAsString(result);

            if (resultJson != null && resultJson.length() > config.getMaxResponseLength()) {
                resultJson = resultJson.substring(0, config.getMaxResponseLength()) + "... (truncated)";
            }
            return applySecurityPatterns(resultJson);
        } catch (Exception e) {
            return String.valueOf(result);
        }
    }

    private String applySecurityPatterns(String data) {
        if (data == null || data.isEmpty()) {
            return data;
        }
        // JWT Token
        data = getOrCreateSecurityPattern("jwt", "eyJ[a-zA-Z0-9-_=]+\\.[a-zA-Z0-9-_=]+\\.?[a-zA-Z0-9-_.+/=]*")
                .matcher(data).replaceAll("***JWT***");

        // Carte bancaire
        data = getOrCreateSecurityPattern("card", "\\b(?:\\d{4}[- ]){3}\\d{4}\\b")
                .matcher(data).replaceAll("****-****-****-****");

        // Email
        data = getOrCreateSecurityPattern("email", "\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\\b")
                .matcher(data).replaceAll("***@***.***");

        // UUID
        data = getOrCreateSecurityPattern("uuid", "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
                .matcher(data).replaceAll("***UUID***");

        return data;
    }

    private Pattern getOrCreateSecurityPattern(String key, String regex) {
        return securityPatternsCache.computeIfAbsent(key, k -> Pattern.compile(regex));
    }

    private boolean shouldSkipSerialization(Object result) {
        if (result instanceof org.springframework.data.domain.Page<?> page) {
            return page.getContent().size() > 50;
        }
        if (result instanceof List<?> list) {
            return list.size() > 100;
        }
        return false;
    }

    private boolean isController(JoinPoint jp) {
        Class<?> declaringType = jp.getSignature().getDeclaringType();
        return declaringType.isAnnotationPresent(RestController.class);
    }

    private String getSimpleClassName(String fullClassName) {
        return fullClassName.substring(fullClassName.lastIndexOf('.') + 1);
    }

    private Optional<HttpServletRequest> getCurrentRequest() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder
                    .getRequestAttributes();
            if (attributes != null) {
                return Optional.of(attributes.getRequest());
            }
        } catch (IllegalStateException e) {
            // Ignored
        }
        return Optional.empty();
    }

    @Data
    @Builder
    private static class LogContext {
        private String type;
        private String className;
        private String methodName;
        private String path;
        private String traceId;
    }
}