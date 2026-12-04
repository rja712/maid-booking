package com.maidbooking.service.discovery.filter;

import com.maidbooking.model.entity.WorkingHours;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.enums.BookingPlanStatus;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.enums.BookingVisitStatus;
import com.maidbooking.model.enums.Gender;
import com.maidbooking.model.enums.ServiceType;
import com.maidbooking.model.request.SearchMaidsRequest;
import com.maidbooking.repository.MaidRepository;
import com.maidbooking.repository.BookingPlanRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class MaidFiltersTest {

    private static final String LOCALITY = "Testville";
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 7);
    private static final LocalDate SATURDAY = MONDAY.plusDays(5);

    private final List<MaidFilter> filters = List.of(
            new LocalityFilter(),
            new ServiceTypeFilter(),
            new MinRatingFilter(),
            new MaxPriceFilter(),
            new GenderFilter(),
            new WorkingHoursFilter(),
            new AvailabilityFilter());

    @Autowired
    private MaidRepository maidRepository;

    @Autowired
    private BookingPlanRepository bookingPlanRepository;

    private long governmentIdCounter = 900000000000L;

    @Test
    void findsOnlyMaidsInRequestedLocalityIgnoringCase() {
        saveMaid("local");
        Maid faraway = newMaid("faraway");
        faraway.setLocality("Otherville");
        maidRepository.save(faraway);

        List<String> found = search(new SearchMaidsRequest(List.of("testville"), List.of(ServiceType.CLEANING), null, null, null, null, null, null));

        assertThat(found).containsExactly("local");
    }

    @Test
    void findsOnlyMaidsWhoOfferRequestedService() {
        saveMaidOffering("cleaner", ServiceType.CLEANING);
        saveMaidOffering("cook", ServiceType.COOKING);
        saveMaidOffering("both", ServiceType.CLEANING, ServiceType.COOKING);

        List<String> found = search(new SearchMaidsRequest(List.of(LOCALITY), List.of(ServiceType.COOKING), null, null, null, null, null, null));

        assertThat(found).containsExactlyInAnyOrder("cook", "both");
    }

    @Test
    void skipsMaidsBelowMinimumRating() {
        saveMaidWithRating("low", 3.9);
        saveMaidWithRating("exact", 4.0);
        saveMaidWithRating("high", 4.8);

        List<String> found = search(new SearchMaidsRequest(List.of(LOCALITY), List.of(ServiceType.CLEANING), null, null, null, 4.0, null, null));

        assertThat(found).containsExactlyInAnyOrder("exact", "high");
    }

    @Test
    void skipsMaidsAboveMaximumPrice() {
        saveMaidWithPrice("cheap", 150);
        saveMaidWithPrice("exact", 200);
        saveMaidWithPrice("costly", 300);

        List<String> found = search(new SearchMaidsRequest(List.of(LOCALITY), List.of(ServiceType.CLEANING), null, null, null, null, BigDecimal.valueOf(200), null));

        assertThat(found).containsExactlyInAnyOrder("cheap", "exact");
    }

    @Test
    void findsOnlyMaidsOfPreferredGender() {
        Maid woman = newMaid("woman");
        woman.setGender(Gender.FEMALE);
        maidRepository.save(woman);
        Maid man = newMaid("man");
        man.setGender(Gender.MALE);
        maidRepository.save(man);

        List<String> found = search(new SearchMaidsRequest(List.of(LOCALITY), List.of(ServiceType.CLEANING), null, null, null, null, null, Gender.MALE));

        assertThat(found).containsExactly("man");
    }

    @Test
    void findsMaidsInAnyOfTheRequestedLocalities() {
        saveMaid("local");
        Maid nearby = newMaid("nearby");
        nearby.setLocality("Nearville");
        maidRepository.save(nearby);
        Maid faraway = newMaid("faraway");
        faraway.setLocality("Otherville");
        maidRepository.save(faraway);

        List<String> found = search(new SearchMaidsRequest(List.of(LOCALITY, "nearville"), List.of(ServiceType.CLEANING), null, null, null, null, null, null));

        assertThat(found).containsExactlyInAnyOrder("local", "nearby");
    }

    @Test
    void findsMaidsWhoOfferAnyOfTheRequestedServices() {
        saveMaidOffering("cleaner", ServiceType.CLEANING);
        saveMaidOffering("cook", ServiceType.COOKING);
        saveMaidOffering("dishwasher", ServiceType.DISHWASHING);
        saveMaidOffering("both", ServiceType.CLEANING, ServiceType.COOKING);

        List<String> found = search(new SearchMaidsRequest(List.of(LOCALITY), List.of(ServiceType.CLEANING, ServiceType.COOKING), null, null, null, null, null, null));

        assertThat(found).containsExactlyInAnyOrder("cleaner", "cook", "both");
    }

    @Test
    void emptyLocalitiesAndServiceTypesMatchEveryMaid() {
        saveMaidOffering("cook", ServiceType.COOKING);
        Maid faraway = newMaid("faraway");
        faraway.setLocality("Otherville");
        maidRepository.save(faraway);

        List<String> found = search(new SearchMaidsRequest(List.of(), List.of(), null, null, null, null, null, null));

        assertThat(found).contains("cook", "faraway");
    }

    @Test
    void returnsEveryMatchingMaidWhenOptionalFiltersAreNotGiven() {
        saveMaid("first");
        saveMaid("second");

        List<String> found = search(new SearchMaidsRequest(List.of(LOCALITY), List.of(ServiceType.CLEANING), null, null, null, null, null, null));

        assertThat(found).containsExactlyInAnyOrder("first", "second");
    }

    @Test
    void findsMaidWhoWorksOnRequestedDate() {
        saveMaid("weekday-maid");

        List<String> found = search(cleaningRequestOn(MONDAY));

        assertThat(found).containsExactly("weekday-maid");
    }

    @Test
    void skipsMaidWhoDoesNotWorkOnRequestedDate() {
        saveMaid("weekday-maid");

        List<String> found = search(cleaningRequestOn(SATURDAY));

        assertThat(found).isEmpty();
    }

    @Test
    void findsMaidForRequestedDateEvenWhenSheHasABookingThatDay() {
        Maid maid = saveMaid("part-booked");
        saveVisit(maid, at(10), at(12), BookingPlanStatus.CONFIRMED);

        List<String> found = search(cleaningRequestOn(MONDAY));

        assertThat(found).containsExactly("part-booked");
    }

    @Test
    void findsMaidWhoOffersManyServicesOnlyOnce() {
        saveMaidOffering("all-rounder", ServiceType.CLEANING, ServiceType.COOKING, ServiceType.DISHWASHING);

        List<String> found = search(cleaningRequestBetween(at(10), at(12)));

        assertThat(found).containsExactly("all-rounder");
    }

    @Test
    void findsOnlyMaidsWhoseWorkingHoursCoverTheRequestedTime() {
        Maid morningMaid = newMaid("morning");
        morningMaid.setWorkingHours(weekdayWorkingHours(9, 17));
        maidRepository.save(morningMaid);
        Maid eveningMaid = newMaid("evening");
        eveningMaid.setWorkingHours(weekdayWorkingHours(14, 20));
        maidRepository.save(eveningMaid);

        List<String> found = search(cleaningRequestBetween(at(10), at(12)));

        assertThat(found).containsExactly("morning");
    }

    @Test
    void skipsMaidWhenRequestedTimeStartsBeforeWorkingHours() {
        saveMaid("maid");

        List<String> found = search(cleaningRequestBetween(at(8), at(10)));

        assertThat(found).isEmpty();
    }

    @Test
    void skipsMaidWhenRequestedTimeEndsAfterWorkingHours() {
        saveMaid("maid");

        List<String> found = search(cleaningRequestBetween(at(16), at(18)));

        assertThat(found).isEmpty();
    }

    @Test
    void skipsMaidWhoDoesNotWorkOnRequestedDay() {
        saveMaid("maid");

        List<String> found = search(cleaningRequestBetween(SATURDAY.atTime(10, 0), SATURDAY.atTime(12, 0)));

        assertThat(found).isEmpty();
    }

    @Test
    void skipsMaidWithConfirmedBookingOverlappingRequestedTime() {
        Maid maid = saveMaid("maid");
        saveVisit(maid, at(10), at(12), BookingPlanStatus.CONFIRMED);

        List<String> found = search(cleaningRequestBetween(at(11), at(13)));

        assertThat(found).isEmpty();
    }

    @Test
    void skipsMaidWithPendingPaymentBookingOverlappingRequestedTime() {
        Maid maid = saveMaid("maid");
        saveVisit(maid, at(10), at(12), BookingPlanStatus.RESERVED);

        List<String> found = search(cleaningRequestBetween(at(11), at(13)));

        assertThat(found).isEmpty();
    }

    @Test
    void keepsMaidWhenHerPendingPaymentHoldHasExpired() {
        Maid maid = saveMaid("maid");
        BookingPlan bookingPlan = newBookingPlan(maid, BookingType.SCHEDULED, List.of(newVisit(at(10), at(12))));
        bookingPlan.setStatus(BookingPlanStatus.RESERVED);
        bookingPlan.setHoldExpiresAt(LocalDateTime.now().minusMinutes(1));
        bookingPlanRepository.save(bookingPlan);

        List<String> found = search(cleaningRequestBetween(at(11), at(13)));

        assertThat(found).containsExactly("maid");
    }

    @Test
    void skipsMaidWhosePaymentIsInProgressEvenWhenHoldHasExpired() {
        Maid maid = saveMaid("maid");
        BookingPlan bookingPlan = newBookingPlan(maid, BookingType.SCHEDULED, List.of(newVisit(at(10), at(12))));
        bookingPlan.setHoldExpiresAt(LocalDateTime.now().minusMinutes(1));
        bookingPlan.setStatus(BookingPlanStatus.PAYMENT_IN_PROGRESS);
        bookingPlanRepository.save(bookingPlan);

        List<String> found = search(cleaningRequestBetween(at(11), at(13)));

        assertThat(found).isEmpty();
    }

    @Test
    void keepsMaidWhenHerBookingEndsExactlyWhenRequestedTimeStarts() {
        Maid maid = saveMaid("maid");
        saveVisit(maid, at(10), at(12), BookingPlanStatus.CONFIRMED);

        List<String> found = search(cleaningRequestBetween(at(12), at(14)));

        assertThat(found).containsExactly("maid");
    }

    @Test
    void keepsMaidWhenHerBookingStartsExactlyWhenRequestedTimeEnds() {
        Maid maid = saveMaid("maid");
        saveVisit(maid, at(12), at(14), BookingPlanStatus.CONFIRMED);

        List<String> found = search(cleaningRequestBetween(at(10), at(12)));

        assertThat(found).containsExactly("maid");
    }

    @Test
    void keepsMaidWhoseOverlappingBookingIsCancelled() {
        Maid maid = saveMaid("maid");
        saveCancelledVisit(maid, at(10), at(12));

        List<String> found = search(cleaningRequestBetween(at(11), at(13)));

        assertThat(found).containsExactly("maid");
    }

    @Test
    void keepsMaidWhenOnlyAnotherMaidIsBooked() {
        Maid busyMaid = saveMaid("busy");
        saveMaid("free");
        saveVisit(busyMaid, at(10), at(12), BookingPlanStatus.CONFIRMED);

        List<String> found = search(cleaningRequestBetween(at(11), at(13)));

        assertThat(found).containsExactly("free");
    }

    @Test
    void skipsMaidWhenOneVisitOfARecurringPlanOverlaps() {
        Maid maid = saveMaid("maid");
        LocalDate wednesday = MONDAY.plusDays(2);
        LocalDate tuesday = MONDAY.plusDays(1);
        BookingVisit mondayVisit = newVisit(at(10), at(12));
        BookingVisit wednesdayVisit = newVisit(wednesday.atTime(10, 0), wednesday.atTime(12, 0));
        bookingPlanRepository.save(newBookingPlan(maid, BookingType.RECURRING, List.of(mondayVisit, wednesdayVisit)));

        List<String> wednesdaySearch = search(cleaningRequestBetween(wednesday.atTime(10, 0), wednesday.atTime(12, 0)));
        List<String> tuesdaySearch = search(cleaningRequestBetween(tuesday.atTime(10, 0), tuesday.atTime(12, 0)));

        assertThat(wednesdaySearch).isEmpty();
        assertThat(tuesdaySearch).containsExactly("maid");
    }

    @Test
    void appliesAllFiltersTogether() {
        saveMaid("match");
        saveMaidOffering("wrong-service", ServiceType.COOKING);
        saveMaidWithRating("low-rating", 3.0);
        Maid bookedMaid = saveMaid("booked");
        saveVisit(bookedMaid, at(10), at(12), BookingPlanStatus.CONFIRMED);

        List<String> found = search(new SearchMaidsRequest(List.of(LOCALITY), List.of(ServiceType.CLEANING), MONDAY, LocalTime.of(11, 0), LocalTime.of(13, 0), 4.0, null, null));

        assertThat(found).containsExactly("match");
    }

    private List<String> search(SearchMaidsRequest request) {
        Specification<Maid> specification = Specification.allOf(filters.stream()
                .map(filter -> filter.toSpecification(request))
                .toList());
        return maidRepository.findAll(specification).stream().map(Maid::getName).toList();
    }

    private SearchMaidsRequest cleaningRequestBetween(LocalDateTime start, LocalDateTime end) {
        return new SearchMaidsRequest(List.of(LOCALITY), List.of(ServiceType.CLEANING), start.toLocalDate(), start.toLocalTime(), end.toLocalTime(), null, null, null);
    }

    private SearchMaidsRequest cleaningRequestOn(LocalDate date) {
        return new SearchMaidsRequest(List.of(LOCALITY), List.of(ServiceType.CLEANING), date, null, null, null, null, null);
    }

    private LocalDateTime at(int hour) {
        return MONDAY.atTime(hour, 0);
    }

    private Maid newMaid(String name) {
        Maid maid = new Maid();
        maid.setGovernmentId(String.valueOf(++governmentIdCounter));
        maid.setName(name);
        maid.setGender(Gender.FEMALE);
        maid.setLocality(LOCALITY);
        maid.setPricePerHour(BigDecimal.valueOf(200));
        maid.setRating(4.0);
        maid.setServiceTypes(new HashSet<>(Set.of(ServiceType.CLEANING)));
        maid.setWorkingHours(weekdayWorkingHours(9, 17));
        return maid;
    }

    private Maid saveMaid(String name) {
        return maidRepository.save(newMaid(name));
    }

    private void saveMaidOffering(String name, ServiceType... serviceTypes) {
        Maid maid = newMaid(name);
        maid.setServiceTypes(new HashSet<>(Set.of(serviceTypes)));
        maidRepository.save(maid);
    }

    private void saveMaidWithRating(String name, double rating) {
        Maid maid = newMaid(name);
        maid.setRating(rating);
        maidRepository.save(maid);
    }

    private void saveMaidWithPrice(String name, int pricePerHour) {
        Maid maid = newMaid(name);
        maid.setPricePerHour(BigDecimal.valueOf(pricePerHour));
        maidRepository.save(maid);
    }

    private List<WorkingHours> weekdayWorkingHours(int fromHour, int toHour) {
        return EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY).stream()
                .map(day -> new WorkingHours(day, LocalTime.of(fromHour, 0), LocalTime.of(toHour, 0)))
                .toList();
    }

    private void saveVisit(Maid maid, LocalDateTime start, LocalDateTime end, BookingPlanStatus planStatus) {
        BookingPlan bookingPlan = newBookingPlan(maid, BookingType.SCHEDULED, List.of(newVisit(start, end)));
        bookingPlan.setStatus(planStatus);
        bookingPlanRepository.save(bookingPlan);
    }

    private void saveCancelledVisit(Maid maid, LocalDateTime start, LocalDateTime end) {
        BookingVisit visit = newVisit(start, end);
        visit.setStatus(BookingVisitStatus.CANCELLED);
        bookingPlanRepository.save(newBookingPlan(maid, BookingType.SCHEDULED, List.of(visit)));
    }

    private BookingPlan newBookingPlan(Maid maid, BookingType bookingType, List<BookingVisit> visits) {
        BookingPlan bookingPlan = new BookingPlan();
        bookingPlan.setCustomerId("customer-1");
        bookingPlan.setMaidId(maid.getId());
        bookingPlan.setServiceType(ServiceType.CLEANING);
        bookingPlan.setBookingType(bookingType);
        bookingPlan.setStatus(BookingPlanStatus.CONFIRMED);
        bookingPlan.setCronExpression("0 0 9 * * MON");
        bookingPlan.setStartDate(MONDAY);
        bookingPlan.setEndDate(MONDAY);
        bookingPlan.setCreatedAt(LocalDateTime.now());
        bookingPlan.setHoldExpiresAt(LocalDateTime.now().plusMinutes(15));
        bookingPlan.setVisits(visits);
        return bookingPlan;
    }

    private BookingVisit newVisit(LocalDateTime start, LocalDateTime end) {
        BookingVisit visit = new BookingVisit();
        visit.setStartTime(start);
        visit.setEndTime(end);
        visit.setAmount(BigDecimal.valueOf(400));
        visit.setStatus(BookingVisitStatus.BOOKED);
        return visit;
    }
}
