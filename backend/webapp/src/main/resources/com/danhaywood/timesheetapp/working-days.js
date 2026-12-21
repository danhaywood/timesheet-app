// FullCalendar emits href="null" for events without a URL in Causeway 4.0.0-M2.
// Let Wicket open the working day without racing a second navigation to /object/null.
document.addEventListener("click", event => {
    if (event.target.closest('a.fullCalendar2-event-Work[href="null"]')) {
        event.preventDefault();
    }
});

// Causeway 4.0.0-M2 builds CalendarConfig internally without initialDate or validRange.
// Supply these options before the plugin renders or requests its first batch of events.
(function ($) {
    const render = $.fn.fullCalendarExt;
    $.fn.fullCalendarExt = function (options) {
        const {periodStart, periodEnd} = this[0]?.dataset || {};
        if (periodStart && periodEnd && typeof options === "object") {
            options.initialDate = periodStart;
            options.validRange = {start: periodStart, end: periodEnd};
        }
        return render.apply(this, arguments);
    };
})(jQuery);
