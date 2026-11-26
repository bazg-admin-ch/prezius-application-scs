package ch.admin.bazg.prezius.application.adapter.out.jpa;

import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class BusinessPartnersJpaAdapterIT extends ITBase {

    private static final String EXISTING_BP_ID = "21304539408";
    private static final String EXISTING_BP_NAME = "Partnerro di Businesso";

    private final BusinessPartnerRepository businessPartnerRepository;
    private final BusinessPartnersJpaAdapter adapterUnderTest;

    @BeforeEach
    void setUp() {
        businessPartnerRepository.save(BusinessPartnerGenerator.generate(bp -> bp.id(EXISTING_BP_ID).name(EXISTING_BP_NAME)));
    }

    @Test
    void getById_whenBpExists_thenReturnBusinessPartner() {
        assertThat(adapterUnderTest.getById(EXISTING_BP_ID))
                .get().satisfies(businessPartner -> {
            assertThat(businessPartner.getId()).isEqualTo(EXISTING_BP_ID);
        });
    }

    @Test
    void getById_whenBpNotExists_thenReturnEmpty() {
        assertThat(adapterUnderTest.getById("not-existing-bp-id")).isEmpty();
    }

    @Test
    void store_whenCalledWithNewBp_thenBpStored() {
        final var newBusinessPartner = BusinessPartnerGenerator.generate(bp -> bp.id("18275231"));
        adapterUnderTest.store(newBusinessPartner);
        assertThat(businessPartnerRepository.findById(newBusinessPartner.getId())).isNotEmpty();
    }

    @Test
    void storeAll_whenCalledWithNewBps_thenBpsStored() {
        final var newBusinessPartner1 = BusinessPartnerGenerator.generate(bp -> bp.id("714566"));
        final var newBusinessPartner2 = BusinessPartnerGenerator.generate(bp -> bp.id("2573435"));

        //when
        adapterUnderTest.storeAll(List.of(newBusinessPartner1, newBusinessPartner2));

        // then
        assertThat(businessPartnerRepository.findById(newBusinessPartner1.getId())).isNotEmpty();
        assertThat(businessPartnerRepository.findById(newBusinessPartner2.getId())).isNotEmpty();

    }

    @Test
    void findAll_whenMultipleBusinessPartnersExist_thenReturnAll() {
        // given
        final var bp1 = BusinessPartnerGenerator.generate(bp -> bp.id("bp1").name("BP One"));
        final var bp2 = BusinessPartnerGenerator.generate(bp -> bp.id("bp2").name("BP Two"));
        businessPartnerRepository.save(bp1);
        businessPartnerRepository.save(bp2);

        // when
        final var allPartners = adapterUnderTest.getAll();

        // then
        assertThat(allPartners).extracting("id").contains("bp1", "bp2");
        assertThat(allPartners.size()).isGreaterThanOrEqualTo(2);
    }

}
