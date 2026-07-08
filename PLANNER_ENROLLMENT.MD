# Planner: Enrollment and Group Calendar Correction

## Purpose

Correct the current enrollment/calendar model so student enrollment only represents the student's assigned group. Calendar publishing is handled separately by administrators through a group-scoped PDF upload.

## Corrected Flow

1. Admin opens the calendar edit/upload screen.
2. Admin selects a group.
3. Admin uploads a valid PDF.
4. The system validates the PDF requirements. The detailed requirements will be defined later.
5. If valid, the system creates or replaces the calendar attached to the selected group.
6. Every student assigned to that group can see that group calendar.
7. Students from other groups cannot see that calendar.

## Enrollment Rule

Student group enrollment can only be created during registration and can only be changed later by an admin.

Enrollment must not be used for:

- Student self-enrollment into subjects.
- Student self-enrollment into teachers.
- Student self-enrollment into events.
- Calendar upload permissions.
- Any other feature outside student-to-group membership.

## Target Data Meaning

`enrollment` should mean:

- `studentId`: the student user.
- `groupId`: the student's assigned academic group.
- Optional derived metadata such as career, term, or cohort if the backend needs it for filtering.

It should not mean a student-subject relationship. Subject visibility can be derived from the student's group and the group's academic plan when needed.

## Backend Plan

### Registration

- Add group selection to student registration.
- Validate that the selected group exists and is active.
- Store the student's group assignment when registration is completed.
- Reject registration without a valid group.
- Keep this as the only non-admin path that creates a group assignment.

### Admin Student Management

- Add an admin-only way to update a student's group.
- Validate the target group before saving.
- Recalculate or update group student counts when a student changes groups.
- Ensure changing the group immediately changes which group calendar the student can access.

### Remove Subject Enrollment Behavior

- Remove or disable endpoints that allow students to enroll in or leave individual subjects.
- Replace per-subject enrollment logic with group membership checks.
- Update filters such as "my subjects" and "my teachers" so they derive results from the student's assigned group instead of subject enrollment rows.

### Group Calendar Upload

- Add an admin-only endpoint to upload a PDF for a selected group.
- Validate:
  - The group exists.
  - The file is present.
  - The file is a PDF.
  - The file passes the later PDF calendar requirements.
- Save the calendar as the current calendar for that group.
- If a calendar already exists for the group, replace it or version it according to the final storage decision.
- Return metadata such as `groupId`, filename, upload date, uploadedBy, and validation status.

### Official PDF Scan/Import Process

Reference sample reviewed: `horarioay26 (1).pdf`.

Observed characteristics of the official PDF:

- 9 pages.
- A4 page size.
- PDF 1.7.
- Not encrypted.
- Not tagged for structured extraction.
- Produced by Microsoft Print to PDF.
- Period shown: `mayo-agosto 2026`.
- Program shown: `ING. EN TECNOLOGIAS DE LA INFORMACION`.
- Each page appears to be one group schedule.
- Groups visible in the sample: `TIID3-1`, `TIID3-2`, `TIID3-3`, `TIID3-4`, `TIID3-5`, `TI9-1`, `TI9-2`, `TI9-3`, `TI9-4`.
- Each page contains the official header, group/tutor metadata, weekly schedule grid, subject legend, and controlled-document footer.

Import steps:

1. Admin opens calendar edit.
2. Admin selects the target group.
3. Admin uploads the official PDF.
4. Backend validates the basic file requirements:
   - File is present.
   - File extension and detected content are PDF.
   - PDF is readable.
   - PDF is not encrypted.
   - PDF has at least one page.
   - PDF size is within the configured upload limit.
5. Backend scans page metadata:
   - Render each page to an image preview.
   - Extract text as a best-effort helper.
   - Detect official markers such as `HORARIO DE GRUPO`, `DPE-RG-14`, `PERIODO`, `Programa Educativo`, and `GRUPO/GRADO`.
   - Normalize the detected group name.
6. Backend finds the page that matches the group selected by the admin.
7. If exactly one page matches, show a preview and save it after admin confirmation.
8. If no page matches, reject the upload with a useful message.
9. If multiple pages match, require admin review and manual page selection.
10. Parse the selected page into structured schedule slots.
11. Save the structured slots and upload metadata.
12. Publish the parsed calendar as the current calendar for that group.
13. Students assigned to that group can view the published calendar in the app grid.

For this official multi-page PDF, the system should not blindly attach the entire PDF to one group. It should find the matching page, parse its schedule grid, and populate the app calendar grid. Rendered page images should not be saved.

### Scanner Limitations

The official PDF should be treated as a visual source of truth. Text extraction is useful for suggestions, but it is not reliable enough to be the only validation method.

Known extraction limitations from the sample:

- The PDF is not tagged, so it has no reliable semantic table structure.
- Extracted text can concatenate labels and values, for example `GRUPO/GRADO:TIID3-1Nombre`.
- Subject code and room can be merged together, for example `E-POAO-1SF`.
- Table layout, colors, row spans, and break rows are visual and may be lost in text extraction.
- Some legend text can be clipped or truncated when extracted.
- Accents and spacing can vary in extracted text.
- A scanner can suggest the group/page mapping, but an admin preview/confirmation step is still required.

### Data We Should Save But Do Not Have Yet

To support these official PDFs properly, the backend should persist more than a `CalendarEvent`.

Required group calendar data:

- Calendar id.
- Group id.
- Source PDF file id/path.
- Source PDF checksum.
- Original filename.
- Uploaded by admin id.
- Uploaded at timestamp.
- Published at timestamp.
- Active/replaced status.
- Page number or page range inside the source PDF.
- Validation status.
- Validation errors or warnings.

Official document metadata:

- Document title, if available.
- Document code, for example `DPE-RG-14`.
- Revision, for example `02`.
- Emission date, for example `2015-08-28`.
- Period, for example `mayo-agosto 2026`.
- Program name.
- Group/grado.
- Tutor name.
- Source page count.

Optional structured schedule data, if we later decide to parse the grid:

- Day of week.
- Start time.
- End time.
- Subject code.
- Subject name.
- Teacher name.
- Room.
- Cell color or visual category.
- Break rows.
- Extraction confidence.
- Raw extracted text per page.

Current gaps:

- No group-calendar storage model exists.
- No original PDF file storage exists.
- No upload endpoint for calendar PDFs exists.
- No scanner/OCR pipeline exists.
- No page-to-group mapping exists.
- No version history exists for replaced calendars.
- No validation/audit trail exists for uploads.
- Current calendar data is event-based, not official schedule PDF based.

### Calendar Visibility

- Admins can see and manage all group calendars.
- Students can only see the calendar for their assigned group.
- Teachers should only see group calendars for groups assigned to them if teacher visibility is required.
- A missing group calendar should render an empty state, not an error.

## Frontend Plan

### Registration UI

- Add a required group selector to the student registration flow.
- Make the selected group part of the registration payload.
- Show clear validation when no group is selected.

### Admin Users UI

- Add group assignment to student user editing.
- Allow admins to change a student's group.
- Show current group on the student profile/user detail view.

### Subjects UI

- Remove student-facing subject enrollment controls:
  - "Inscribirme"
  - "Guardar inscripción"
  - "Desinscribirme"
  - Career/group enrollment controls inside subject detail
- Keep subject detail as read-only exploration unless the role has management permissions.
- Make "Mis materias" depend on the student's assigned group.

### Calendar UI

- Replace or extend event creation/editing for admins with a calendar upload flow:
  - Open calendar edit.
  - Select group.
  - Upload PDF.
  - Validate.
  - Save or replace the group calendar.
- Students should see the calendar attached to their own group.
- Do not expose upload/edit controls to students.
- Show an empty state when no PDF calendar has been uploaded for the student's group.

## API Shape Draft

Final names can change, but the contract should separate group assignment from calendar upload.

```http
POST /api/auth/register
{
  "name": "Student Name",
  "email": "student@example.com",
  "password": "Password123",
  "confirmPassword": "Password123",
  "groupId": 1
}
```

```http
PATCH /api/users/{studentId}/group
{
  "groupId": 2
}
```

```http
POST /api/groups/{groupId}/calendar
Content-Type: multipart/form-data

file=<calendar.pdf>
```

```http
GET /api/groups/{groupId}/calendar
```

```http
GET /api/calendar?role=student&userId={studentId}
```

For students, the backend should resolve `groupId` from the student's enrollment instead of trusting a group supplied by the client.

## Acceptance Criteria

- A student must select a valid group during registration.
- A student cannot change their own group after registration.
- An admin can change a student's group.
- Subject detail no longer allows students to enroll or unenroll.
- Enrollment data is not used as a generic subject registration feature.
- Admin calendar upload requires selecting a group and uploading a valid PDF.
- Uploading a PDF stores or replaces the calendar for that group.
- Students assigned to the group can see that group's uploaded calendar.
- Students not assigned to the group cannot see that group's uploaded calendar.
- A student whose group has no uploaded calendar sees a friendly empty state.

## Open Decisions

- Exact PDF validation requirements.
- Whether group calendars are replaced in place or versioned.
- Whether teachers should see uploaded group calendars.
- Whether groups should remain tied to subjects or become a standalone academic cohort entity.
- Whether career and term should be stored on the enrollment record or derived from the selected group.

## Implementation Notes From Current Code

- Current `Enrollment` is subject-based: `studentId`, `subjectId`, `groupId`, `career`.
- Current subject detail includes student self-enrollment controls.
- Current calendar visibility already checks group-aware enrollment for events.
- The correction should simplify this into one student-to-group assignment and use that assignment for calendar visibility.
