package com.daino.app.academic.db.catalog;

import com.daino.app.academic.domain.catalog.AcademicPeriod;
import com.daino.app.academic.domain.catalog.StudentGroup;
import com.daino.app.academic.domain.repository.AcademicCatalogRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcAcademicCatalogRepository implements AcademicCatalogRepository {

  private static final String GROUP_SELECT = """
      SELECT id, faculty_id, label, section_number, term_number, active
        FROM student_group
      """;
  private static final String PERIOD_SELECT = """
      SELECT id, year_value, code, name, start_date, end_date, active
        FROM academic_period
      """;

  private final JdbcTemplate jdbc;

  public JdbcAcademicCatalogRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public List<StudentGroup> findGroups() {
    return jdbc.query(GROUP_SELECT + " ORDER BY faculty_id, term_number, section_number",
        (rs, row) -> mapGroup(rs));
  }

  @Override
  public List<StudentGroup> findGroupsByFacultyId(long facultyId) {
    return jdbc.query(GROUP_SELECT
            + " WHERE faculty_id = ? ORDER BY term_number, section_number",
        (rs, row) -> mapGroup(rs), facultyId);
  }

  @Override
  public Optional<StudentGroup> findGroupById(long id) {
    return jdbc.query(GROUP_SELECT + " WHERE id = ?", (rs, row) -> mapGroup(rs), id)
        .stream().findFirst();
  }

  @Override
  public List<AcademicPeriod> findPeriods() {
    return jdbc.query(PERIOD_SELECT + " ORDER BY start_date DESC",
        (rs, row) -> mapPeriod(rs));
  }

  @Override
  public Optional<AcademicPeriod> findPeriodById(long id) {
    return jdbc.query(PERIOD_SELECT + " WHERE id = ?", (rs, row) -> mapPeriod(rs), id)
        .stream().findFirst();
  }

  private StudentGroup mapGroup(java.sql.ResultSet rs) throws java.sql.SQLException {
    return StudentGroup.restore(rs.getLong("id"), rs.getLong("faculty_id"),
        rs.getString("label"), rs.getInt("section_number"), rs.getInt("term_number"),
        rs.getBoolean("active"));
  }

  private AcademicPeriod mapPeriod(java.sql.ResultSet rs) throws java.sql.SQLException {
    return AcademicPeriod.restore(rs.getLong("id"), rs.getInt("year_value"),
        rs.getString("code"), rs.getString("name"),
        rs.getObject("start_date", LocalDate.class), rs.getObject("end_date", LocalDate.class),
        rs.getBoolean("active"));
  }
}
