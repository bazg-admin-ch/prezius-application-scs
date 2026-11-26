package ch.admin.bazg.prezius.application.application.ports.in.usecase;

/**
 * Interface defining the use cases for synchronizing business partners.
 */
public interface SynchronizeBusinessPartnersUseCase {

    /**
     * Synchronizes all business partners from the external datahub into the local database.
     * This operation typically involves fetching all relevant business partners and
     * either creating new entries or updating existing ones.
     */
    void synchronizeAll();

    /**
     * Synchronizes a single business partner identified by its ID from the external datahub
     * into the local database.
     *
     * @param businessPartnerId The unique identifier of the business partner to synchronize.
     */
    void synchronizeOne(String businessPartnerId);
}
