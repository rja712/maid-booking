package com.maidbooking.service.discovery.filter;

import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.request.SearchMaidsRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.List;

@Component
public class LocalityFilter implements MaidFilter {

    @Override
    public Specification<Maid> toSpecification(SearchMaidsRequest request) {
        if (CollectionUtils.isEmpty(request.localities())) {
            return noCondition();
        }

        List<String> lowerCaseLocalities = request.localities().stream()
                .map(String::toLowerCase)
                .toList();

        return (maid, query, builder) -> builder.lower(maid.get("locality")).in(lowerCaseLocalities);
    }
}
