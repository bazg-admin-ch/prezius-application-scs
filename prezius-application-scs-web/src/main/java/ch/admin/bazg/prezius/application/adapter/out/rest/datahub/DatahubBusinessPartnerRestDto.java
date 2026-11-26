package ch.admin.bazg.prezius.application.adapter.out.rest.datahub;

import javax.annotation.Nullable;
import java.util.List;

record DatahubBusinessPartnerRestDto(
        String id,
        String businessPartnerType,
        @Nullable
        PersonRestDto person,
        @Nullable
        CompanyRestDto company,
        AddressRestDto address,
        @Nullable
        String phoneNumber,
        @Nullable
        String email,
        @Nullable
        String correspondenceLanguage,
        @Nullable
        List<RoleRestDto> roles
){
         record PersonRestDto(
                String firstName,
                String lastName

        ) {}

        record CompanyRestDto(String name)
        {}

        record AddressRestDto(
                @Nullable
                String street,
                @Nullable
                String number,
                @Nullable
                String zipCode,
                @Nullable
                String city,
                String country
        ) {}

        record RoleRestDto(
                String businessId
        ) {}
}
