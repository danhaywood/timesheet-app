package com.danhaywood.timesheetapp;

import java.util.List;

import org.apache.causeway.applib.CausewayModuleApplibMixins;
import org.apache.causeway.core.config.presets.CausewayPresets;
import org.apache.causeway.core.runtimeservices.CausewayModuleCoreRuntimeServices;
import org.apache.causeway.persistence.jpa.eclipselink.CausewayModulePersistenceJpaEclipselink;
import org.apache.causeway.security.simple.CausewayModuleSecuritySimple;
import org.apache.causeway.security.simple.realm.SimpleRealm;
import org.apache.causeway.viewer.wicket.applib.CausewayModuleViewerWicketApplibMixins;
import org.apache.causeway.viewer.wicket.viewer.CausewayModuleViewerWicketViewer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.PropertySource;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

// Only the loopback comparison test enables raw viewer access with fixture credentials.
@EnableAutoConfiguration
@EntityScan
@PropertySource(CausewayPresets.NoTranslations)
@Import({
        Projects.class, WorkingDays.class, InvoicingPeriods.class,
        CausewayModuleApplibMixins.class,
        CausewayModuleCoreRuntimeServices.class,
        CausewayModulePersistenceJpaEclipselink.class,
        CausewayModuleSecuritySimple.class,
        CausewayModuleViewerWicketApplibMixins.class,
        CausewayModuleViewerWicketViewer.class
})
class TrialConfiguration {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SimpleRealm realm(PasswordEncoder encoder, @Value("${timesheet.password}") String password) {
        if (password.isBlank()) {
            throw new IllegalArgumentException("Set TIMESHEET_PASSWORD to a non-blank password");
        }
        return new SimpleRealm()
                .addRole("owner", id -> SimpleRealm.Grant.CHANGE)
                .addUser("owner", encoder.encode(password), List.of("owner"));
    }
}
