package ci.trabrouss.repertoire.common.utils;

import ci.trabrouss.repertoire.common.contract.request.PaginationSortItemDTO;
import ci.trabrouss.repertoire.common.contract.request.RequestBase;
import ci.trabrouss.repertoire.common.contract.response.PageResponse;
import com.querydsl.core.types.Order;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.dsl.EntityPathBase;
import com.querydsl.core.types.dsl.PathBuilder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.hateoas.server.mvc.WebMvcLinkBuilder;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PaginationUtil {

    public static <T, R> PageResponse<List<R>> buildPageResponse(
            Page<T> page,
            List<R> responseData,
            WebMvcLinkBuilder linkBuilder) {

        Map<String, Object> links = PaginationUtil.generatePaginationLinks(page, linkBuilder);

        return PageResponse.<List<R>>builder()
                .status(200)
                .success(true)
                .message("Data retrieved successfully")
                .data(responseData)
                .page(PaginationUtil.generatePageInfo(page))
                .links(links)
                .build();
    }

    public static Pageable createPageable(int page, int size, List<PaginationSortItemDTO> sortItems) {
        int validatedPage = Math.max(page, 0);
        int validatedSize = size > 0 ? size : 10;
        Sort sort = null;
        if (sortItems != null && !sortItems.isEmpty()) {
            sort = Sort.by(
                    sortItems.stream()
                            .map(i -> i.getOrder().name().equalsIgnoreCase("asc")
                                    ? Sort.Order.asc(i.getField())
                                    : Sort.Order.desc(i.getField()))
                            .toList());
        } else {
            sort = Sort.by(Sort.Order.desc("createdAt"));
        }

        return PageRequest.of(validatedPage, validatedSize, sort);
    }

    public static Pageable createPageable(RequestBase searchRequest) {
        return createPageable(
                searchRequest.getPage(),
                searchRequest.getSize(),
                searchRequest.getSortItems());
    }

    public static <T> Map<String, Object> generatePaginationLinks(Page<T> page, WebMvcLinkBuilder linkBuilder) {
        Map<String, Object> links = new HashMap<>();

        links.put("first", linkBuilder.slash("?page=0&size=" + page.getSize()).withRel("first").toUri());
        links.put("self",
                linkBuilder.slash("?page=" + page.getNumber() + "&size=" + page.getSize()).withSelfRel().toUri());

        if (page.hasNext()) {
            links.put("next", linkBuilder.slash("?page=" + (page.getNumber() + 1) + "&size=" + page.getSize())
                    .withRel("next").toUri());
        }

        if (page.hasPrevious()) {
            links.put("prev", linkBuilder.slash("?page=" + (page.getNumber() - 1) + "&size=" + page.getSize())
                    .withRel("prev").toUri());
        }

        links.put("last", linkBuilder.slash("?page=" + (page.getTotalPages() - 1) + "&size=" + page.getSize())
                .withRel("last").toUri());

        return links;
    }

    public static <T> Map<String, Object> generatePageInfo(Page<T> page) {
        Map<String, Object> pageInfo = new HashMap<>();
        pageInfo.put("size", page.getSize());
        pageInfo.put("totalElements", page.getTotalElements());
        pageInfo.put("totalPages", page.getTotalPages());
        pageInfo.put("number", page.getNumber());
        return pageInfo;
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    public static <T> OrderSpecifier<?>[] buildOrderSpecifiers(Pageable pageable, EntityPathBase<T> qEntity) {
        return pageable.getSort().stream()
                .map(order -> {
                    PathBuilder<?> path = new PathBuilder(qEntity.getType(), qEntity.getMetadata());
                    return order.isAscending()
                            ? new OrderSpecifier(Order.ASC, path.get(order.getProperty()))
                            : new OrderSpecifier(Order.DESC, path.get(order.getProperty()));
                })
                .toArray(OrderSpecifier[]::new);
    }
}
