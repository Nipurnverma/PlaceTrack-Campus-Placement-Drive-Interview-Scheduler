# PlaceTrack acceptance checklist

Use this checklist after starting the backend, MySQL and frontend.

- [ ] Eligibility preview totals match a manual evaluation of the current seed profiles. Every excluded student has one or more failure reasons.
- [ ] Applying after the deadline returns HTTP 422 with reasons.
- [ ] Applying while academically ineligible returns HTTP 422 with reasons.
- [ ] A placed student cannot apply to a standard drive below 1.5 times their current offer; a DREAM drive remains allowed.
- [ ] Submitting the same application twice is rejected by both the service check and the database unique constraint.
- [ ] Moving an applicant backwards requires a note and the change persists after refresh.
- [ ] Uploading scores stores draft results. Student endpoints do not expose them before publication.
- [ ] Publishing results changes application stages and produces the student result/shortlist notification.
- [ ] The scheduler does not double-book a student across drives or a panelist across interviews.
- [ ] Back-to-back interview slots are accepted.
- [ ] Applicants that cannot be scheduled are included in the scheduler response with a reason.
- [ ] Rescheduling rechecks both student and panelist conflicts.
- [ ] Final selection stores the offered package and updates the student placed status.
- [ ] Dashboard and analytics values use database records and match the CSV/XLSX export.
- [ ] Student CSV import reports invalid rows with line numbers.
- [ ] The six PRD pages remain responsive at desktop and mobile widths.
