// FullCalendar emits href="null" for events without a URL in Causeway 4.0.0-M2.
// Let Wicket open the working day without racing a second navigation to /object/null.
document.addEventListener("click", event => {
    if (event.target.closest('a.fullCalendar2-event-Work[href="null"]')) {
        event.preventDefault();
    }
});
