package com.cstav.genshinstrument.networking.buttonidentifier;

import net.minecraft.network.FriendlyByteBuf;

public class NoteGridButtonIdentifier extends NoteButtonIdentifier {

    public final int row, column;
    
    public NoteGridButtonIdentifier(final int row, final int column) {
        this.row = row;
        this.column = column;
    }

    public NoteGridButtonIdentifier(FriendlyByteBuf buf) {
        row = buf.readInt();
        column = buf.readInt();
    }
    @Override
    public void writeToNetwork(FriendlyByteBuf buf) {
        super.writeToNetwork(buf);
        buf.writeInt(row);
        buf.writeInt(column);
    }


    @Override
    public boolean matches(NoteButtonIdentifier other) {
        return MatchType.forceMatch(other, this::gridMatch);
    }
    private boolean gridMatch(final NoteGridButtonIdentifier other) {
        return (row == other.row) && (column == other.column);
    }

}