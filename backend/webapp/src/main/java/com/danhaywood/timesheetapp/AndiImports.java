package com.danhaywood.timesheetapp;

import org.springframework.stereotype.Service;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.causeway.applib.services.user.UserService;

@Service
public class AndiImports extends ImportSession<AndiImport.Review, AndiImportView> {
    private final AndiImport importer;

    public AndiImports(UserService users, HttpServletRequest request, AndiImport importer) {
        super(users, request, AndiImports.class);
        this.importer = importer;
    }

    @Override AndiImportView view(String id) { return new AndiImportView(id, this); }

    @Override AndiImport.Review plan(Access access, InvoicingPeriod.Scope period, String cells) {
        return importer.preview(access, period, cells);
    }

    @Override String save(Access access, InvoicingPeriod.Scope period, AndiImport.Review review) {
        importer.confirm(access, period, review, review.source());
        var added = review.additions();
        return "Saved " + added.size() + (added.size() == 1 ? " activity" : " activities") + " · "
                + AndiSheet.total(added.stream().mapToInt(AndiSheet.Row::minutes).sum())
                + " · " + review.removals().size() + " removed\n" + review.counts();
    }
}
