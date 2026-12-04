package com.cstav.genshinstrument.client.gui.screen.instrument.partial.grid;

import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.grid.NoteGridButton;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * Iterates the notes of a {@link NoteGrid} column by column,
 * with the columns {@link NoteGrid#getFlippedColumn(int, int) flipped}
 */
@Environment(EnvType.CLIENT)
class NoteGridIterator implements Iterator<NoteGridButton> {
    private final NoteGridButton[][] notes;
    private final int rows, columns;

    private int column, row;

    NoteGridIterator(final NoteGridButton[][] notes, final int rows, final int columns) {
        this.notes = notes;
        this.rows = rows;
        this.columns = columns;
    }


    @Override
    public boolean hasNext() {
        return column < columns;
    }

    @Override
    public NoteGridButton next() {
        if (!hasNext())
            throw new NoSuchElementException();

        final NoteGridButton note = notes[NoteGrid.getFlippedColumn(column, columns)][row];

        if (row >= (rows - 1)) {
            row = 0;
            column++;
        } else {
            row++;
        }

        return note;
    }
}
