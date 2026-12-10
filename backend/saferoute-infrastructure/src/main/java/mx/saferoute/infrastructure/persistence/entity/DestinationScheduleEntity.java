package mx.saferoute.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.jspecify.annotations.Nullable;

/**
 * Fila de la tabla destination_schedule; days_of_week guarda los días ISO 1 (lunes) a 7 (domingo).
 */
@Entity
@Table(name = "destination_schedule")
public class DestinationScheduleEntity {

  @Id
  @Column(name = "destination_schedule_id", nullable = false, updatable = false)
  private UUID destinationScheduleId;

  @Column(name = "destination_id", nullable = false, updatable = false)
  private UUID destinationId;

  @Column(name = "recurrence_type", nullable = false, updatable = false)
  private String recurrenceType;

  @Column(name = "specific_date", updatable = false)
  private @Nullable LocalDate specificDate;

  @JdbcTypeCode(SqlTypes.ARRAY)
  @Column(name = "days_of_week", updatable = false)
  private @Nullable Short[] daysOfWeek;

  @Column(name = "window_start_time", nullable = false, updatable = false)
  private LocalTime windowStartTime;

  @Column(name = "window_end_time", nullable = false, updatable = false)
  private LocalTime windowEndTime;

  @Column(name = "expected_arrival_time", updatable = false)
  private @Nullable LocalTime expectedArrivalTime;

  @Column(name = "tolerance_minutes", nullable = false, updatable = false)
  private short toleranceMinutes;

  @Column(name = "is_active", nullable = false)
  private boolean isActive;

  public UUID getDestinationScheduleId() {
    return destinationScheduleId;
  }

  public void setDestinationScheduleId(UUID destinationScheduleId) {
    this.destinationScheduleId = destinationScheduleId;
  }

  public UUID getDestinationId() {
    return destinationId;
  }

  public void setDestinationId(UUID destinationId) {
    this.destinationId = destinationId;
  }

  public String getRecurrenceType() {
    return recurrenceType;
  }

  public void setRecurrenceType(String recurrenceType) {
    this.recurrenceType = recurrenceType;
  }

  public @Nullable LocalDate getSpecificDate() {
    return specificDate;
  }

  public void setSpecificDate(@Nullable LocalDate specificDate) {
    this.specificDate = specificDate;
  }

  public @Nullable Short[] getDaysOfWeek() {
    return daysOfWeek;
  }

  public void setDaysOfWeek(@Nullable Short[] daysOfWeek) {
    this.daysOfWeek = daysOfWeek;
  }

  public LocalTime getWindowStartTime() {
    return windowStartTime;
  }

  public void setWindowStartTime(LocalTime windowStartTime) {
    this.windowStartTime = windowStartTime;
  }

  public LocalTime getWindowEndTime() {
    return windowEndTime;
  }

  public void setWindowEndTime(LocalTime windowEndTime) {
    this.windowEndTime = windowEndTime;
  }

  public @Nullable LocalTime getExpectedArrivalTime() {
    return expectedArrivalTime;
  }

  public void setExpectedArrivalTime(@Nullable LocalTime expectedArrivalTime) {
    this.expectedArrivalTime = expectedArrivalTime;
  }

  public short getToleranceMinutes() {
    return toleranceMinutes;
  }

  public void setToleranceMinutes(short toleranceMinutes) {
    this.toleranceMinutes = toleranceMinutes;
  }

  public boolean isActive() {
    return isActive;
  }

  public void setIsActive(boolean isActive) {
    this.isActive = isActive;
  }
}
