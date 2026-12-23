package com.danhaywood.timesheetapp;

import java.util.List;
import org.apache.causeway.applib.services.user.UserMemento;
import org.apache.causeway.security.simple.authorization.SimpleAuthorizor;
import org.apache.causeway.security.simple.realm.SimpleRealm;
import org.springframework.stereotype.Service;

/** SimpleAuthorizor normally looks up every user by name in the password realm. */
@Service
@jakarta.annotation.Priority(1)
public class TimesheetAuthorizor extends SimpleAuthorizor {
    public TimesheetAuthorizor(SimpleRealm realm) { super(realm); }

    @Override protected List<SimpleRealm.Role> roles(UserMemento user) {
        if (user.name().startsWith("mobile:")) return List.of(realm.lookupRoleByName("mobile").orElseThrow());
        return super.roles(user);
    }
}
