package ci.trabrouss.repertoire.common.advice;

import ci.trabrouss.repertoire.common.contract.response.Response;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

@RestControllerAdvice
public class APIResponseBodyAdvice implements ResponseBodyAdvice
        <Response<?>> {

    @Override
    public boolean supports(MethodParameter returnType,
                            @NonNull Class<? extends HttpMessageConverter<?>> converterType) {
        return Response.class.isAssignableFrom(returnType.getParameterType());
    }

    @Override
    public Response<?> beforeBodyWrite(Response<?> body,
                                       @NonNull MethodParameter returnType,
                                       @NonNull MediaType selectedContentType,
                                       @NonNull Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                       @NonNull ServerHttpRequest request,
                                       @NonNull ServerHttpResponse response) {
        if (body != null) {
            response.setStatusCode(HttpStatus.valueOf(body.getStatus()));
            return body;
        }
        return null;
    }
}