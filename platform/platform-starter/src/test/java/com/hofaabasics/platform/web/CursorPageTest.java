package com.hofaabasics.platform.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.KeysetScrollPosition;
import org.springframework.data.domain.ScrollPosition;
import org.springframework.data.domain.Window;

class CursorPageTest {

    @Test void aFullPageCarriesTheCursorOfItsLastRow() {
        Window<String> window = Window.from(List.of("a", "b", "c"),
                i -> ScrollPosition.forward(Map.of("id", (long) i)), true);

        CursorPage<String> page = CursorPage.of(window, Cursors::encode);

        assertThat(page.items()).containsExactly("a", "b", "c");
        assertThat(page.page().hasMore()).isTrue();
        var next = (KeysetScrollPosition) Cursors.decode(page.page().nextCursor());
        assertThat(next.getKeys()).containsEntry("id", 2L);   // continue after the 3rd row (index 2)
    }

    @Test void theLastPageHasNoCursor() {
        Window<String> window = Window.from(List.of("x"), i -> ScrollPosition.forward(Map.of("id", (long) i)), false);

        CursorPage<String> page = CursorPage.of(window, Cursors::encode);

        assertThat(page.page().hasMore()).isFalse();
        assertThat(page.page().nextCursor()).isNull();
    }

    @Test void sizeDefaultsTo20AndIsCappedAt100() {
        assertThat(PageSizes.clamp(null)).isEqualTo(20);
        assertThat(PageSizes.clamp(0)).isEqualTo(20);
        assertThat(PageSizes.clamp(50)).isEqualTo(50);
        assertThat(PageSizes.clamp(10_000)).isEqualTo(100);
    }
}