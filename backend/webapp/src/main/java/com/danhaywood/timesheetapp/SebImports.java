package com.danhaywood.timesheetapp;

import org.springframework.stereotype.Service;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.causeway.applib.services.user.UserService;

@Service
public class SebImports extends ImportSession<SebImport.Review, SebImportView> {
    private final SebImport importer;

    public SebImports(UserService users, HttpServletRequest request, SebImport importer) {
        super(users, request, SebImports.class);
        this.importer = importer;
    }

    @Override SebImportView view(String id) { return new SebImportView(id, this); }

    @Override SebImport.Review plan(Access access, InvoicingPeriod.Scope period, String cells) {
        return importer.preview(access, period, cells);
    }

    @Override String save(Access access, InvoicingPeriod.Scope period, SebImport.Review review) {
        var result = importer.confirm(access, period, review, review.source());
        int ignored = review.preview().ignored().size();
        return "Saved " + result.added()
                + (result.added() == 1 ? " activity (" : " activities (") + result.hours()
                + " h). Created " + result.tickets() + (result.tickets() == 1 ? " ticket." : " tickets.")
                + " Skipped in period · " + result.skipped() + " · Ignored outside period · " + ignored;
    }
}
