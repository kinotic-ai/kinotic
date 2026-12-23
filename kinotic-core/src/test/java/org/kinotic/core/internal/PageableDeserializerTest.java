package org.kinotic.core.internal;

import org.junit.jupiter.api.Test;
import org.kinotic.core.api.crud.CursorPageable;
import org.kinotic.core.api.crud.OffsetPageable;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.internal.serializer.PageableDeserializer;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PageableDeserializerTest {

    private final JsonMapper jsonMapper = JsonMapper.builder()
                                                    .addModule(new SimpleModule().addDeserializer(Pageable.class,
                                                                                                  new PageableDeserializer()))
                                                    .build();

    @Test
    void aPageSizeAloneAsksForTheFirstPage() {
        assertOffsetPage(0, 20, "{\"pageSize\": 20}");
        assertOffsetPage(0, 20, "{\"pageSize\": 20, \"pageNumber\": null}");
    }

    @Test
    void aPageNumberPagesByOffset() {
        assertOffsetPage(3, 20, "{\"pageSize\": 20, \"pageNumber\": 3}");
        assertOffsetPage(3, 20, "{\"pageSize\": 20, \"pageNumber\": 3, \"cursor\": null}");
    }

    @Test
    void aCursorPagesByCursorAndANullOneAsksForTheFirstPage() {
        assertEquals("next", assertInstanceOf(CursorPageable.class, read("{\"pageSize\": 20, \"cursor\": \"next\"}")).getCursor());
        assertNull(assertInstanceOf(CursorPageable.class, read("{\"pageSize\": 20, \"cursor\": null}")).getCursor());
    }

    @Test
    void refusesBothACursorAndAPageNumber() {
        assertThrows(IllegalArgumentException.class, () -> read("{\"pageSize\": 20, \"pageNumber\": 1, \"cursor\": \"next\"}"));
    }

    private void assertOffsetPage(int pageNumber, int pageSize, String json) {
        OffsetPageable pageable = assertInstanceOf(OffsetPageable.class, read(json));
        assertEquals(pageNumber, pageable.getPageNumber());
        assertEquals(pageSize, pageable.getPageSize());
    }

    private Pageable read(String json) {
        return jsonMapper.readValue(json, Pageable.class);
    }

}
