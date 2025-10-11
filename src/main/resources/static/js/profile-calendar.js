document.addEventListener('DOMContentLoaded', async () => {
  const calendarEl = document.getElementById('calendar');
  if (!calendarEl) return;

  try {
    // Fetch RSVP'd events for logged-in user
    const res = await fetch('/profile/calendar');
    const events = res.ok ? await res.json() : [];

    // Always render a base calendar grid
    const calendar = new FullCalendar.Calendar(calendarEl, {
      initialView: 'dayGridMonth',
      height: 'auto',
      headerToolbar: {
        left: 'prev,next today',
        center: 'title',
        right: 'dayGridMonth,timeGridWeek,timeGridDay'
      },
      events: events,
      nowIndicator: true,
      dayMaxEventRows: true,
      displayEventTime: true,

      // Handle event clicks
      eventClick: function(info) {
        if (info.event.url) {
          window.location.href = info.event.url;
          info.jsEvent.preventDefault();
        }
      },

      // Add placeholder message when there are no events
      datesSet: function() {
        if (events.length === 0) {
          const placeholder = document.createElement('div');
          placeholder.innerHTML = `
            <div style="text-align:center; padding:2rem; color:#888;">
              No RSVP events yet — upcoming events will appear here.
            </div>`;
          calendarEl.appendChild(placeholder);
        }
      }
    });

    calendar.render();
  } catch (err) {
    console.error("Error rendering calendar:", err);
  }
});
