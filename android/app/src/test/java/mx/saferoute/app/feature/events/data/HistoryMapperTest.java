package mx.saferoute.app.feature.events.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.time.Instant;
import java.util.List;
import mx.saferoute.app.core.data.EventEntity;
import org.junit.Test;

/** Conversión del historial entre JSON, modelo y caché (RF-052). */
public class HistoryMapperTest {

  @Test
  public void toModel_pagina_descartaElementosIncompletos() {
    HistoryDto dto = new HistoryDto();
    HistoryDto.ItemDto noId = HistoryFixtures.item(null, "ARRIVAL", "c1", "2026-11-09T13:40:00Z");
    HistoryDto.ItemDto badTime = HistoryFixtures.item("e3", "ARRIVAL", "c1", "ayer");
    HistoryDto.ItemDto noChild = HistoryFixtures.item("e4", "ARRIVAL", null, "2026-11-09T13:40:00Z");
    dto.items =
        List.of(
            HistoryFixtures.item("e1", "ARRIVAL", "c1", "2026-11-09T13:40:00Z"),
            HistoryFixtures.item("e2", "TELEPORT", "c1", "2026-11-09T13:41:00Z"),
            noId,
            badTime,
            noChild);
    dto.nextCursor = "abc";
    dto.availableFrom = "2026-10-10T18:00:00Z";
    dto.isRangeTruncated = true;

    HistoryPage page = HistoryMapper.toModel(dto);

    assertEquals(2, page.events().size());
    assertEquals(EventType.ARRIVAL, page.events().get(0).type());
    assertEquals("geofence", page.events().get(0).detectedBy());
    assertEquals(EventType.UNKNOWN, page.events().get(1).type());
    assertEquals("abc", page.nextCursor());
    assertEquals(Instant.parse("2026-10-10T18:00:00Z"), page.availableFrom());
    assertTrue(page.isRangeTruncated());
  }

  @Test
  public void toModel_sinElementos_paginaVacia() {
    HistoryPage page = HistoryMapper.toModel(new HistoryDto());
    assertTrue(page.events().isEmpty());
    assertNull(page.availableFrom());
  }

  @Test
  public void entidades_idaYVuelta_omitenTiposDesconocidos() {
    HistoryEvent arrival =
        new HistoryEvent(
            "e1", EventType.LOCATION_QUERY, "c1", null, Instant.parse("2026-11-09T13:40:00Z"),
            "manual", true, true, "guardian-1");
    HistoryEvent unknown =
        HistoryFixtures.event("e2", EventType.UNKNOWN, "c1", Instant.parse("2026-11-09T13:41:00Z"));

    List<EventEntity> entities = HistoryMapper.toEntities("g", List.of(arrival, unknown));

    assertEquals(1, entities.size());
    assertEquals("g", entities.get(0).familyGroupId);
    assertEquals(List.of(arrival), HistoryMapper.fromEntities(entities));
  }
}
