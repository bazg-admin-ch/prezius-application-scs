package ch.admin.bazg.prezius.application.config;


import org.togglz.core.Feature;
import org.togglz.core.annotation.Label;

public enum FeatureFlags implements Feature {

    @Label("Test feature flag")
    PREZIUS_TEST_FEATURE_FLAG,

    @Label("Inbox and preset filter tabs for EMK employees")
    DFEA_4162_INBOX_AND_PRESET_FILTER,

    @Label("This flag enables feature PREZIUS_3_0")
    PREZIUS_3_0;

}
