package com.helpdesk.config;

import com.helpdesk.exceptions.BadRequestException;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/** Limite la pagination aux colonnes prévues : évite les tris arbitraires et les pages démesurées. */
public final class SortRules {

    private static final int MAX_SIZE = 100;

    private SortRules() {
    }

    public static Pageable check(Pageable pageable, Set<String> allowed) {
        pageable.getSort().forEach(order -> {
            if (!allowed.contains(order.getProperty())) {
                throw new BadRequestException("Unsupported sort: " + order.getProperty());
            }
        });
        // L'id départage les ex æquo pour que la pagination reste stable.
        return PageRequest.of(pageable.getPageNumber(), Math.min(pageable.getPageSize(), MAX_SIZE),
                pageable.getSort().and(Sort.by(Sort.Direction.DESC, "id")));
    }
}
