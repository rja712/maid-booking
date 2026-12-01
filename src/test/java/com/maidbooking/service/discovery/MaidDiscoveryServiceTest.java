package com.maidbooking.service.discovery;

import com.maidbooking.mapper.MaidMapper;
import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.enums.Gender;
import com.maidbooking.model.enums.ServiceType;
import com.maidbooking.model.request.SearchMaidsRequest;
import com.maidbooking.model.response.MaidResponse;
import com.maidbooking.repository.MaidRepository;
import com.maidbooking.service.discovery.filter.MaidFilter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MaidDiscoveryServiceTest {

    @Mock
    private MaidRepository maidRepository;

    @Mock
    private MaidFilter localityFilter;

    @Mock
    private MaidFilter genderFilter;

    @Mock
    private MaidMapper maidMapper;

    private MaidDiscoveryService discoveryService;

    private final SearchMaidsRequest request = new SearchMaidsRequest("Koramangala", ServiceType.CLEANING, null, null, null, null, null, null);
    private final Specification<Maid> anyCondition = (maid, query, builder) -> builder.conjunction();

    @BeforeEach
    void setUp() {
        discoveryService = new MaidDiscoveryService(maidRepository, List.of(localityFilter, genderFilter), maidMapper);
        when(localityFilter.toSpecification(request)).thenReturn(anyCondition);
        when(genderFilter.toSpecification(request)).thenReturn(anyCondition);
    }

    @Test
    void asksEveryFilterForItsCondition() {
        when(maidRepository.findAll(ArgumentMatchers.<Specification<Maid>>any())).thenReturn(List.of());

        discoveryService.searchMaids(request);

        verify(localityFilter).toSpecification(request);
        verify(genderFilter).toSpecification(request);
    }

    @Test
    void returnsResponseForEveryMaidFoundByTheQuery() {
        Maid asha = maidWithId(1L);
        Maid bina = maidWithId(2L);
        MaidResponse ashaResponse = responseWithId(1L);
        MaidResponse binaResponse = responseWithId(2L);
        when(maidRepository.findAll(ArgumentMatchers.<Specification<Maid>>any())).thenReturn(List.of(asha, bina));
        when(maidMapper.toResponse(asha)).thenReturn(ashaResponse);
        when(maidMapper.toResponse(bina)).thenReturn(binaResponse);

        List<MaidResponse> result = discoveryService.searchMaids(request);

        assertThat(result).containsExactly(ashaResponse, binaResponse);
    }

    @Test
    void returnsEmptyListWhenNoMaidMatches() {
        when(maidRepository.findAll(ArgumentMatchers.<Specification<Maid>>any())).thenReturn(List.of());

        List<MaidResponse> result = discoveryService.searchMaids(request);

        assertThat(result).isEmpty();
        verifyNoInteractions(maidMapper);
    }

    private Maid maidWithId(Long id) {
        Maid maid = new Maid();
        maid.setId(id);
        return maid;
    }

    private MaidResponse responseWithId(Long id) {
        return new MaidResponse(id, "Asha", Gender.FEMALE, "Koramangala", Set.of(ServiceType.CLEANING), BigDecimal.valueOf(250), 4.8, List.of());
    }
}
