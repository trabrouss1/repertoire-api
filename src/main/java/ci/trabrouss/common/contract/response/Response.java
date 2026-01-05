package ci.trabrouss.repertoire.common.contract.response;

import ci.trabrouss.repertoire.common.utils.PaginationUtil;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import org.springframework.data.domain.Page;
import org.springframework.hateoas.server.mvc.WebMvcLinkBuilder;
import org.springframework.http.HttpStatus;

import java.io.Serializable;
import java.util.Map;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@ToString
public class Response<T> implements Serializable {

    @Schema(description = "Code de statut HTTP", example = "200", requiredMode = Schema.RequiredMode.REQUIRED, minimum = "200", maximum = "505")
    private Integer status;

    @Schema(description = "Indicateur de succès de la requête", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    private Boolean success;

    @Schema(description = "Message descriptif du résultat de la requête", example = "Successful", requiredMode = Schema.RequiredMode.REQUIRED)
    private String message;

    @Schema(description = "Données de la réponse. Le type varie selon l'endpoint", nullable = true)
    private T data;

    @Schema(description = "Liens de pagination (first, prev, next, last)", nullable = true)
    private Map<String, Object> links;

    @Schema(description = "Métadonnées de pagination (totalElements, totalPages, currentPage, size)", nullable = true)
    private Map<String, Object> page;

    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private ErrorResponse error;

    public static <T> Response<T> buildResponse(T data, HttpStatus status, String message) {
        return Response.<T>builder()
                .status(status.value())
                .success(status.is2xxSuccessful())
                .message(message)
                .data(data)
                .build();
    }

    public static <T> Response<T> buildVoidResponse(HttpStatus status, String message) {
        return Response.<T>builder()
                .status(status.value())
                .success(status.is2xxSuccessful())
                .message(message)
                .build();
    }

    public static <T> Response<T> ok(T data, ResponseType type) {
        return Response.<T>builder()
                .status(type.getStatus().value())
                .success(true)
                .message(type.getMessage())
                .data(data)
                .build();
    }

    public static <T> Response<T> created(T data) {
        return Response.<T>builder()
                .status(HttpStatus.CREATED.value())
                .success(true)
                .message(ResponseType.CREATED.getMessage())
                .data(data)
                .build();
    }

    public static <T> Response<T> created() {
        return Response.<T>builder()
                .status(HttpStatus.CREATED.value())
                .success(true)
                .message(ResponseType.CREATED.getMessage())
                .data(null)
                .build();
    }

    public static <T> Response<T> deleted() {
        return Response.<T>builder()
                .status(HttpStatus.NO_CONTENT.value())
                .success(true)
                .message(ResponseType.DELETED.getMessage())
                .data(null)
                .build();
    }

    public static <T> Response<T> updated(T data) {
        return Response.<T>builder()
                .status(HttpStatus.OK.value())
                .success(true)
                .message(ResponseType.UPDATED.getMessage())
                .data(data)
                .build();
    }

    public static <T> Response<T> updated() {
        return Response.<T>builder()
                .status(HttpStatus.OK.value())
                .success(true)
                .message(ResponseType.UPDATED.getMessage())
                .data(null)
                .build();
    }

    public static <T> Response<T> ok(T data) {
        return Response.<T>builder()
                .status(HttpStatus.OK.value())
                .success(true)
                .message(ResponseType.SUCCESS.getMessage())
                .data(data)
                .build();
    }

    public static <T> Response<T> ok() {
        return Response.<T>builder()
                .status(HttpStatus.OK.value())
                .success(true)
                .message(ResponseType.SUCCESS.getMessage())
                .data(null)
                .build();
    }

    public static <T> Response<T> ok(String message) {
        return Response.<T>builder()
                .status(HttpStatus.OK.value())
                .success(true)
                .message(message)
                .data(null)
                .build();
    }

    public static <T> Response<T> ok(T data, String message) {
        return Response.<T>builder()
                .status(HttpStatus.OK.value())
                .success(true)
                .message(message)
                .data(data)
                .build();
    }

    public static <T> Response<T> paginated(T data, Page<?> page, WebMvcLinkBuilder linkBuilder) {
        Map<String, Object> links = PaginationUtil.generatePaginationLinks(page, linkBuilder);
        Map<String, Object> pageInfo = PaginationUtil.generatePageInfo(page);

        return Response.<T>builder()
                .status(HttpStatus.OK.value())
                .success(true)
                .message(ResponseType.SUCCESS.getMessage())
                .data(data)
                .links(links)
                .page(pageInfo)
                .build();
    }

    public static <T> Response<T> paginated(T data, Page<?> page, Map<String, Object> links) {
        Map<String, Object> pageInfo = PaginationUtil.generatePageInfo(page);

        return Response.<T>builder()
                .status(HttpStatus.OK.value())
                .success(true)
                .message(ResponseType.SUCCESS.getMessage())
                .data(data)
                .links(links)
                .page(pageInfo)
                .build();
    }

    public static <T> Response<T> error(int status, String message) {
        return Response.<T>builder()
                .status(status)
                .success(false)
                .message(message)
                .build();
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ErrorResponse {
        private ErrorCode code;
        private String message;
        private Object details;
    }
}
