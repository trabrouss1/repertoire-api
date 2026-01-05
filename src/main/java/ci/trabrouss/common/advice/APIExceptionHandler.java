package ci.trabrouss.repertoire.common.advice;

import lombok.extern.slf4j.Slf4j;
import org.hibernate.LazyInitializationException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.lang.NonNull;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.AbstractMap;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class APIExceptionHandler extends ResponseEntityExceptionHandler {

    private static String getString(HttpMessageNotReadableException ex) {
        Throwable mostSpecificCause = ex.getMostSpecificCause();

        if (mostSpecificCause instanceof com.fasterxml.jackson.core.JsonParseException) {
            return "Le format JSON de la requête n'est pas valide. Veuillez vérifier la syntaxe.";
        }

        if (mostSpecificCause instanceof com.fasterxml.jackson.databind.JsonMappingException jme) {
            String fieldName = jme.getPath().isEmpty() ? "" : jme.getPath().getLast().getFieldName();

            if (fieldName.isEmpty()) {
                return "La structure de la requête est invalide. Veuillez vérifier le format des données.";
            }

            return String.format("Le champ '%s' n'est pas au bon format ou contient une valeur invalide.", fieldName);
        }

        return "Le corps de la requête contient des données invalides. Détail: " + mostSpecificCause.getMessage();
    }

    @Override
    protected ResponseEntity<Object> handleHttpRequestMethodNotSupported(@NonNull HttpRequestMethodNotSupportedException ex, @NonNull HttpHeaders headers, @NonNull HttpStatusCode status, @NonNull WebRequest request) {

        String message = String.format("Méthode %s non supportée. Utilisez : %s", ex.getMethod(), ex.getSupportedHttpMethods());
        String uri = ((ServletWebRequest) request).getRequest().getRequestURI();

        log.warn("Method not allowed - URI: {}, Method: {}, Supported: {}", 
                uri, ex.getMethod(), ex.getSupportedHttpMethods(), ex);

        return createErrorResponse(HttpStatus.METHOD_NOT_ALLOWED, "Méthode non autorisée", message, null);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex, @NonNull HttpHeaders headers, @NonNull HttpStatusCode status, @NonNull WebRequest request) {

        String uri = ((ServletWebRequest) request).getRequest().getRequestURI();

        String message = String.format("Type de média '%s' non supporté. Types supportés : %s", ex.getContentType(), ex.getSupportedMediaTypes().stream().map(MediaType::toString).collect(Collectors.joining(", ")));

        log.warn("Media type not supported - URI: {}, Content type: {}, Supported: {}", 
                uri, ex.getContentType(), ex.getSupportedMediaTypes(), ex);

        return createErrorResponse(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Type de média non supporté", message, null);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex, @NonNull HttpHeaders headers, @NonNull HttpStatusCode status, @NonNull WebRequest request) {

        String uri = ((ServletWebRequest) request).getRequest().getRequestURI();

        Map<String, String> validationErrors = ex.getBindingResult().getFieldErrors().stream().collect(Collectors.toMap(error -> error.getField(), error -> error.getDefaultMessage() != null ? error.getDefaultMessage() : "Erreur de validation", (existing, replacement) -> existing));

        List<String> errorMessages = validationErrors.entrySet().stream().map(entry -> String.format("%s: %s", entry.getKey(), entry.getValue())).collect(Collectors.toList());

        log.warn("Validation error - URI: {}, Object: {}, Errors: {}", 
                uri, ex.getBindingResult().getObjectName(), errorMessages, ex);

        return createErrorResponse(HttpStatus.BAD_REQUEST, "Erreur de validation", errorMessages, validationErrors);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex, @NonNull HttpHeaders headers, @NonNull HttpStatusCode status, @NonNull WebRequest request) {
        String uri = ((ServletWebRequest) request).getRequest().getRequestURI();

        Map<String, String> validationErrors = ex.getBeanResults().stream().flatMap(result -> result.getResolvableErrors().stream().map(error -> {
            String paramName = result.getMethodParameter().getParameterName();
            String errorMessage = error.getDefaultMessage() != null ? error.getDefaultMessage() : "Erreur de validation";
            return new AbstractMap.SimpleEntry<>(paramName, errorMessage);
        })).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (existing, replacement) -> existing));

        List<String> errorMessages = validationErrors.entrySet().stream().map(entry -> String.format("%s: %s", entry.getKey(), entry.getValue())).collect(Collectors.toList());

        log.warn("Validation error - URI: {}, Errors: {}", uri, errorMessages, ex);

        return createErrorResponse(HttpStatus.BAD_REQUEST, "Erreur de validation", errorMessages, validationErrors);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(@NonNull HttpMessageNotReadableException ex, @NonNull HttpHeaders headers, @NonNull HttpStatusCode status, @NonNull WebRequest request) {

        String uri = ((ServletWebRequest) request).getRequest().getRequestURI();

        String message = getString(ex);
        log.warn("HttpMessageNotReadableException - URI: {}, Message: {}, Details: {}", 
                uri, message, ex.getMessage(), ex);

        return createErrorResponse(HttpStatus.BAD_REQUEST, "Données invalides", Collections.singletonList(message), null);
    }

    @Override
    protected ResponseEntity<Object> handleNoResourceFoundException(NoResourceFoundException ex, @NonNull HttpHeaders headers, @NonNull HttpStatusCode status, @NonNull WebRequest request) {
        String uri = ((ServletWebRequest) request).getRequest().getRequestURI();

        // Spécifique pour ignorer silencieusement les requêtes Actuator/Prometheus si non configuré
        if (uri != null && uri.contains("/actuator/prometheus")) {
            log.debug("No resource found for Actuator/Prometheus - URI: {}", uri);
            return createErrorResponse(HttpStatus.NOT_FOUND, "Ressource non trouvée", Collections.singletonList("Endpoint Prometheus non configuré"), null);
        }

        String message = String.format("Route non définie : aucun mapping ne correspond à [%s]", ex.getResourcePath());
        log.warn("No resource found - URI: {}, Resource path: {}", uri, ex.getResourcePath(), ex);

        return createErrorResponse(HttpStatus.NOT_FOUND, "Ressource non trouvée", Collections.singletonList(message), null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Object> handleMethodArgumentTypeMismatch(MethodArgumentTypeMismatchException ex, WebRequest request) {
        String message = String.format("Paramètre '%s' doit être de type '%s'", ex.getName(), ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "inconnu");
        String uri = ((ServletWebRequest) request).getRequest().getRequestURI();

        log.warn("Type mismatch error - URI: {}, Parameter: {}, Required type: {}", 
                uri, ex.getName(), ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "inconnu", ex);

        return createErrorResponse(HttpStatus.BAD_REQUEST, "Type de paramètre invalide", Collections.singletonList(message), null);
    }

//    @ExceptionHandler({UsernameNotFoundException.class, BadCredentialsException.class})
//    @ResponseStatus(HttpStatus.UNAUTHORIZED)
//    public ResponseEntity<Object> handleAuthenticationException(Exception ex, WebRequest request) {
//        String uri = ((ServletWebRequest) request).getRequest().getRequestURI();
//
//        log.warn("Authentication error - URI: {}, Status: {}, Message: {}",
//                uri, HttpStatus.UNAUTHORIZED.value(), ex.getMessage(), ex);
//
//        return createErrorResponse(HttpStatus.UNAUTHORIZED, "Non autorisé", Collections.singletonList("Identifiants invalides"), null);
//    }
//
//    @ExceptionHandler(AccessDeniedException.class)
//    @ResponseStatus(HttpStatus.FORBIDDEN)
//    public ResponseEntity<Object> handleAccessDeniedException(AccessDeniedException ex, WebRequest request) {
//        String uri = ((ServletWebRequest) request).getRequest().getRequestURI();
//
//        log.warn("Access denied - URI: {}, Status: {}, Message: {}",
//                uri, HttpStatus.FORBIDDEN.value(), ex.getMessage(), ex);
//
//        return createErrorResponse(HttpStatus.FORBIDDEN, "Accès refusé", Collections.singletonList("Vous n'avez pas les permissions nécessaires pour effectuer cette action"), null);
//    }
//
//    @ExceptionHandler(InsufficientAuthenticationException.class)
//    @ResponseStatus(HttpStatus.UNAUTHORIZED)
//    public ResponseEntity<Object> handleInsufficientAuthenticationException(InsufficientAuthenticationException ex, WebRequest request) {
//        String uri = ((ServletWebRequest) request).getRequest().getRequestURI();
//
//        // Spécifique pour ignorer silencieusement les requêtes Actuator/Prometheus si non configuré
//        if (uri != null && uri.contains("/actuator/prometheus")) {
//            log.debug("Insufficient authentication for Actuator/Prometheus - URI: {}", uri);
//            return createErrorResponse(HttpStatus.NOT_FOUND, "Ressource non trouvée", Collections.singletonList("Endpoint Prometheus non configuré"), null);
//        }
//
//        log.warn("Insufficient authentication - URI: {}, Status: {}, Message: {}",
//                uri, HttpStatus.UNAUTHORIZED.value(), ex.getMessage(), ex);
//
//        return createErrorResponse(HttpStatus.UNAUTHORIZED, "Non autorisé", Collections.singletonList("Authentification requise pour accéder à cette ressource"), null);
//    }

    @ExceptionHandler(APIException.class)
    public ResponseEntity<Object> handleAPIException(APIException ex, WebRequest request) {
        String message = ex.getMessage() != null ? ex.getMessage() : "Une erreur est survenue";
        log.warn(message, ex);
        return createErrorResponse(ex.getStatus(), ex.getStatus().getReasonPhrase(), Collections.singletonList(message), null);
    }

    @ExceptionHandler(LazyInitializationException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ResponseEntity<Object> handleLazyInitializationException(LazyInitializationException ex, WebRequest request) {
        String uri = ((ServletWebRequest) request).getRequest().getRequestURI();

        log.error("LazyInitializationException - URI: {}, Message: {}", uri, ex.getMessage(), ex);

        return createErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur d'initialisation", Collections.singletonList("Erreur lors de l'accès aux données associées. Veuillez contacter l'administrateur."), null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleAllUncaughtException(Exception ex, WebRequest request) {
        String uri = ((ServletWebRequest) request).getRequest().getRequestURI();

        log.error("Internal server error - URI: {}, Message: {}", uri, ex.getMessage(), ex);

        String errorMessage = ex.getMessage() != null ? ex.getMessage() : "Une erreur interne est survenue";
        return createErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur interne du serveur", Collections.singletonList(errorMessage), null);
    }

    private ResponseEntity<Object> createErrorResponse(HttpStatus status, String title, Object message, Map<String, String> error) {
        APIError<Object> apiError = APIError.<Object>builder().status(status.value()).title(title).message(message).error(error != null ? error.toString() : null).build();
        return new ResponseEntity<>(apiError, new HttpHeaders(), status);
    }
}