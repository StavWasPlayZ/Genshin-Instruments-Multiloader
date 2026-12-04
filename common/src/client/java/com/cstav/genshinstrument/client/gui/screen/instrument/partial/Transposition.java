package com.cstav.genshinstrument.client.gui.screen.instrument.partial;

import com.cstav.genshinstrument.client.keyMaps.InstrumentKeyMappings;
import com.cstav.genshinstrument.sound.NoteSound;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntSupplier;

/**
 * The pitch of an instrument, and its temporary transposition
 * while a transpose key is held.
 */
@Environment(EnvType.CLIENT)
public class Transposition {
    private final IntSupplier defaultPitch;
    private final boolean fixed;
    private final List<Consumer<Transposition>> listeners = new ArrayList<>();

    private int pitch;
    private int transposeOffset;

    /**
     * @param defaultPitch The pitch to reset to
     */
    public Transposition(final IntSupplier defaultPitch) {
        this(defaultPitch, false);
    }
    protected Transposition(final IntSupplier defaultPitch, final boolean fixed) {
        this.defaultPitch = defaultPitch;
        this.fixed = fixed;
    }

    /**
     * @return A transposition whose pitch stays at 0, for instruments whose notes carry their own pitch.
     * Its transpose keys are still consumed.
     */
    public static Transposition fixed() {
        return new Transposition(() -> 0, true);
    }


    /**
     * Calls the given listener whenever the pitch is set or the transposition changes
     */
    public void addListener(final Consumer<Transposition> listener) {
        listeners.add(listener);
    }
    protected void notifyListeners() {
        listeners.forEach((listener) -> listener.accept(this));
    }


    /**
     * @return Whether the pitch is fixed (hence transposition is unmodifiable)
     */
    public boolean isFixed() {
        return fixed;
    }


    public int getPitch() {
        return pitch;
    }
    public void setPitch(final int pitch) {
        if (fixed)
            return;

        this.pitch = NoteSound.clampPitch(pitch);
        notifyListeners();
    }

    /**
     * Sets the pitch back to the default pitch
     */
    public void resetPitch() {
        setPitch(defaultPitch.getAsInt());
    }


    /**
     * @return Whether the pitch is being transposed up/down
     */
    public boolean isTransposed() {
        return transposeOffset != 0;
    }
    /**
     * @return 1 if transposed up, -1 if transposed down, 0 if not transposed
     */
    public int getTransposeOffset() {
        return transposeOffset;
    }

    public void transposeUp() {
        transposeOffset = 1;
        setPitch(pitch + 1);
    }
    public void transposeDown() {
        transposeOffset = -1;
        setPitch(pitch - 1);
    }

    public void resetTransposition() {
        transposeOffset = 0;
        resetPitch();
    }


    /**
     * Transposes up or down if a transpose key was pressed
     * @return Whether the key was consumed
     */
    public boolean keyPressed(final int keyCode, final int scanCode) {
        if (isTransposed())
            return false;

        if (isUpKey(keyCode, scanCode)) {
            transposeUp();
            return true;
        }
        if (isDownKey(keyCode, scanCode)) {
            transposeDown();
            return true;
        }

        return false;
    }
    /**
     * Resets the transposition if a transpose key was released
     * @return Whether the key was consumed
     */
    public boolean keyReleased(final int keyCode, final int scanCode) {
        if (!isTransposed())
            return false;

        if (isTransposeKey(keyCode, scanCode)) {
            resetTransposition();
            return true;
        }

        return false;
    }

    public boolean isTransposeKey(final int keyCode, final int scanCode) {
        return isUpKey(keyCode, scanCode) || isDownKey(keyCode, scanCode);
    }

    protected boolean isUpKey(final int keyCode, final int scanCode) {
        return InstrumentKeyMappings.TRANSPOSE_UP_MODIFIER.matches(keyCode, scanCode);
    }
    protected boolean isDownKey(final int keyCode, final int scanCode) {
        return InstrumentKeyMappings.TRANSPOSE_DOWN_MODIFIER.matches(keyCode, scanCode);
    }
}
