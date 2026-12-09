package org.delcom.ifs25042springbootcrisissim.framework.view;

import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;

public final class GridStyles {

    private GridStyles() {
    }

    public static <T> void apply(Grid<T> grid) {
        grid.addThemeVariants(
                GridVariant.LUMO_ROW_STRIPES,
                GridVariant.LUMO_NO_BORDER,
                GridVariant.LUMO_WRAP_CELL_CONTENT
        );
        grid.setWidthFull();
        grid.setAllRowsVisible(true);
    }
}

