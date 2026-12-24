package com.danhaywood.timesheetapp;

import java.util.List;

import org.apache.causeway.applib.CausewayModuleApplibMixins;
import org.apache.causeway.core.config.presets.CausewayPresets;
import org.apache.causeway.core.runtimeservices.CausewayModuleCoreRuntimeServices;
import org.apache.causeway.extensions.fullcalendar.applib.spi.CalendarableDereferencingService;
import org.apache.causeway.extensions.fullcalendar.wkt.ui.CausewayModuleExtFullcalendarWicketUi;
import org.apache.causeway.persistence.jpa.eclipselink.CausewayModulePersistenceJpaEclipselink;
import org.apache.causeway.security.simple.authentication.SimpleAuthenticator;
import org.apache.causeway.security.simple.realm.SimpleRealm;
import org.apache.causeway.testing.fixtures.applib.CausewayModuleTestingFixturesApplib;
import org.apache.causeway.testing.fixtures.applib.fixturescripts.FixtureScripts;
import org.apache.causeway.viewer.wicket.applib.CausewayModuleViewerWicketApplibMixins;
import org.apache.causeway.viewer.wicket.viewer.CausewayModuleViewerWicketViewer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;
import org.springframework.context.annotation.PropertySource;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootApplication
@EntityScan
@PropertySource(CausewayPresets.NoTranslations)
@Import({
        CausewayModuleExtFullcalendarWicketUi.class,
        org.apache.causeway.viewer.graphql.viewer.CausewayModuleViewerGraphqlViewer.class,
        CausewayModuleApplibMixins.class,
        CausewayModuleCoreRuntimeServices.class,
        CausewayModulePersistenceJpaEclipselink.class,
        SimpleAuthenticator.class,
        CausewayModuleViewerWicketApplibMixins.class,
        CausewayModuleViewerWicketViewer.class
})
public class TimesheetApplication {
    private static final String DEMO = "demo & !prod & !production";

    public static void main(String[] args) {
        SpringApplication.run(TimesheetApplication.class, args);
    }

    @Configuration(proxyBeanMethods = false)
    @Profile(DEMO)
    @Import(CausewayModuleTestingFixturesApplib.class)
    static class DemoConfiguration {}

    @Bean
    @Profile(DEMO)
    ApplicationRunner seedDemo(FixtureScripts scripts) {
        return args -> scripts.run(new TimesheetDemo());
    }

    @Bean
    @org.springframework.context.annotation.Primary
    org.apache.causeway.viewer.graphql.applib.auth.UserMementoProvider editorIdentity() {
        return (context, params) -> context.getGraphQLContext().get(EditorAccess.OPERATOR);
    }

    @Bean
    WeekGrants weekGrants(MobileAccess mobile) {
        return login -> {
            if (!"owner".equals(login)) return mobile.recheck(login);
            return WeekGrants.Scope.OPERATOR;
        };
    }

    @Bean
    CalendarableDereferencingService workingDayLinks() {
        return item -> item instanceof PeriodWorkingDay row ? row.getDay() : item;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SimpleRealm realm(PasswordEncoder encoder, org.springframework.core.env.Environment environment, @Value("${timesheet.password}") String password) {
        if (environment.matchesProfiles("prod", "production") && password.equals("local-demo")) {
            throw new IllegalArgumentException("Development credentials are disabled");
        }
        if (password.isBlank()) {
            throw new IllegalArgumentException("Set TIMESHEET_PASSWORD to a non-blank password");
        }
        return new SimpleRealm()
                .addRole("owner", id -> SimpleRealm.Grant.CHANGE)
                .addRole("mobile", id -> switch (id.logicalTypeName()) {
                    // SimpleRealm requires CHANGE to invoke even a SAFE action. Restrict the action names here too.
                    case "timesheet.WeeklyEditor" -> java.util.Arrays.asList("myWeek", "myCatalogue", "applyCatalogueChange",
                            "myActivitySnapshot", "myActivityChanges", "applyActivityChange").contains(id.memberLogicalName())
                            ? SimpleRealm.Grant.CHANGE : SimpleRealm.Grant.NONE;
                    case "timesheet.Catalogue", "timesheet.CatalogueClient", "timesheet.CatalogueProject",
                         "timesheet.CatalogueTicket", "timesheet.CatalogueDeletion",
                         "timesheet.TypedWeek", "timesheet.WeekOwner", "timesheet.WeekClient",
                         "timesheet.WeekProject", "timesheet.WeekTicket", "timesheet.WeekAlias",
                         "timesheet.WeekDay", "timesheet.WeekActivity" -> SimpleRealm.Grant.READ;
                    default -> SimpleRealm.Grant.NONE;
                })
                .addUser("owner", encoder.encode(password), List.of("owner"));
    }
}
