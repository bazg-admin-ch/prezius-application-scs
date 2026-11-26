package ch.admin.bazg.prezius.application.application.implementation.getbusinesspartners;

import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class GetAllBusinessPartnersHandlerTest extends ITBase {

    private final GetAllBusinessPartnersHandler handlerUnderTest;

    @Test
    void getAll_whenBusinessPartnersExist_thenReturnList() {
        final BusinessPartner bp1 = storageHelper.store(BusinessPartnerGenerator.generate());
        final BusinessPartner bp2 = storageHelper.store(BusinessPartnerGenerator.generate());
        final List<BusinessPartner> expected = List.of(bp1, bp2);

        final List<BusinessPartner> result = handlerUnderTest.getAll();

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void getAll_whenNoBusinessPartnersExist_thenReturnEmptyList() {
        final List<BusinessPartner> result = handlerUnderTest.getAll();

        assertThat(result).isEmpty();
    }
}

