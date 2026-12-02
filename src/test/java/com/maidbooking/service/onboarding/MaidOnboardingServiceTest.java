package com.maidbooking.service.onboarding;

import com.maidbooking.exception.ConflictException;
import com.maidbooking.mapper.MaidMapper;
import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.enums.Gender;
import com.maidbooking.model.enums.ServiceType;
import com.maidbooking.model.request.AddMaidRequest;
import com.maidbooking.model.request.WorkingHoursRequest;
import com.maidbooking.model.response.MaidResponse;
import com.maidbooking.repository.MaidRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MaidOnboardingServiceTest {

    @Mock
    private MaidRepository maidRepository;

    @Mock
    private MaidMapper maidMapper;

    @InjectMocks
    private MaidOnboardingService onboardingService;

    private final AddMaidRequest request = new AddMaidRequest("Asha", "123456789012", Gender.FEMALE, "Koramangala", Set.of(ServiceType.CLEANING), BigDecimal.valueOf(250),
            List.of(new WorkingHoursRequest(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(17, 0))));

    @Test
    void savesNewMaidAndReturnsItsResponse() {
        Maid maid = new Maid();
        Maid savedMaid = new Maid();
        MaidResponse response = new MaidResponse(1L, "Asha", Gender.FEMALE, "Koramangala", Set.of(ServiceType.CLEANING), BigDecimal.valueOf(250), 0, List.of());
        when(maidRepository.existsByGovernmentId("123456789012")).thenReturn(false);
        when(maidMapper.toEntity(request)).thenReturn(maid);
        when(maidRepository.save(maid)).thenReturn(savedMaid);
        when(maidMapper.toResponse(savedMaid)).thenReturn(response);

        MaidResponse result = onboardingService.addMaid(request);

        assertThat(result).isSameAs(response);
    }

    @Test
    void rejectsMaidWhoseGovernmentIdIsAlreadyOnboarded() {
        when(maidRepository.existsByGovernmentId("123456789012")).thenReturn(true);

        assertThatThrownBy(() -> onboardingService.addMaid(request))
                .isInstanceOf(ConflictException.class)
                .hasMessage("a maid with this governmentId is already onboarded");
        verify(maidRepository, never()).save(any());
    }
}
