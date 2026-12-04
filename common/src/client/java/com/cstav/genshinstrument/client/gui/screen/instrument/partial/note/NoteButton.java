package com.cstav.genshinstrument.client.gui.screen.instrument.partial.note;

import java.awt.Point;
import java.util.Optional;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.client.config.ModClientConfigs;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.InstrumentScreen;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.label.NoteLabelSupplier;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.behavior.INotePlayBehavior;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.behavior.TapPlayBehavior;
import com.cstav.genshinstrument.client.util.ClientUtil;
import com.cstav.genshinstrument.networking.buttonidentifier.NoteButtonIdentifier;
import com.cstav.genshinstrument.networking.packet.instrument.NoteSoundMetadata;
import com.cstav.genshinstrument.sound.NoteSound;
import com.cstav.genshinstrument.util.InstrumentEntityData;
import com.cstav.genshinstrument.util.LabelUtil;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.NotNull;

/**
 * The abstract implementation of an instrument's note button.
 */
@Environment(EnvType.CLIENT)
public abstract class NoteButton extends AbstractButton {

    /**
     * Returns the UI identifier of this button.
    */
    @Nullable
    public NoteButtonIdentifier getIdentifier() {
        return null;
    }


    public final InstrumentScreen instrumentScreen;
    protected final Minecraft minecraft = Minecraft.getInstance();
    
    private INotePlayBehavior playBehavior;
    private NoteLabelSupplier labelSupplier;

    protected NoteButtonRenderer noteRenderer;
    protected abstract NoteButtonRenderer initNoteRenderer();

    
    public NoteButton(NoteSound sound,
                      NoteLabelSupplier labelSupplier, InstrumentScreen instrumentScreen, int pitch) {

        super(0, 0, 42, 42, Component.empty());

        width = height = instrumentScreen.getNoteSize();

        this.playBehavior = new TapPlayBehavior(sound);
        this.labelSupplier = labelSupplier;
        this.instrumentScreen = instrumentScreen;
        this.pitch = pitch;
    }
    public NoteButton(NoteSound sound, NoteLabelSupplier labelSupplier, InstrumentScreen instrumentScreen) {
        this(sound, labelSupplier, instrumentScreen, instrumentScreen.transposition().getPitch());
    }


    public NoteButtonRenderer getRenderer() {
        return noteRenderer;
    }

    public void setLabelSupplier(final NoteLabelSupplier labelSupplier) {
        this.labelSupplier = labelSupplier;
        updateNoteLabel();
    }
    public NoteLabelSupplier getLabelSupplier() {
        return labelSupplier;
    }
    public void updateNoteLabel() {
        setMessage(getLabelSupplier().get(this));
    }
    


    /**
     * @return How this note sounds; tapped by default
     */
    public INotePlayBehavior getPlayBehavior() {
        return playBehavior;
    }
    /**
     * Changes how this note sounds. Must be set before {@link #init()}.
     */
    public void setPlayBehavior(final INotePlayBehavior playBehavior) {
        this.playBehavior = playBehavior;
    }

    public NoteSound getSound() {
        return playBehavior.getSound();
    }
    public void setSound(NoteSound sound) {
        playBehavior.setSound(sound);
    }


    /**
     * @return The position of the sounds
     * to be produced from this note button.
     */
    public BlockPos getSoundSourcePos() {
        final Player player = Minecraft.getInstance().player;

        final BlockPos blockPos = InstrumentEntityData.isItem(player) ? null : InstrumentEntityData.getBlockPos(player);
        return (blockPos != null) ? blockPos : player.blockPosition();
    }


    private int initX, initY;
    private int initWidth, initHeight;
    /**
     * Initializes the button's initial position.
     * This is done for the animations to work properly - for them to stick to the same position.
     */
    public void initPos() {
        initX = getX();
        initY = getY();
        initWidth = getWidth();
        initHeight = getHeight();
    }

    public int getInitX() {
        return initX;
    }
    public int getInitY() {
        return initY;
    }
    public int getInitWidth() {
        return initWidth;
    }
    public int getInitHeight() {
        return initHeight;
    }

    public Point getCenter() {
        return ClientUtil.getInitCenter(initX, initY, instrumentScreen.getNoteSize(), width);
    }
    public void moveToCenter() {
        final Point center = getCenter();
        setPosition(center.x, center.y);
    }


    private int pitch;
    public int getPitch() {
        return pitch;
    }
    public void setPitch(final int pitch) {
        this.pitch = NoteSound.clampPitch(pitch);
        updateNoteLabel();
    }

    /**
     * @return The sound index of this note
     */
    public int soundIndex() {
        return getSound().index;
    }

    public NoteNotation getNotation() {
        return ModClientConfigs.ACCURATE_NOTES.get()
            ? NoteNotation.getNotation(getNoteName())
            : NoteNotation.NONE;
    }

    public String getFormattedNoteName() {
        return LabelUtil.formatNoteName(getNoteName(), true);
    }
    public String getNoteName() {
        if (instrumentScreen.noteLayout() == null)
            return "";

        return LabelUtil.getNoteName(instrumentScreen.transposition().getPitch(), instrumentScreen.noteLayout(), getNoteOffset());
    }
    /**
     * Defines the offset of this note relative to this screen's {@link InstrumentScreen#noteLayout() note layout}
     */
    public abstract int getNoteOffset();


    public void init() {
        noteRenderer = initNoteRenderer();
        initPos();
        setLabelSupplier(labelSupplier);
    }

    public boolean isPlaying() {
        return (noteRenderer != null) && noteRenderer.noteAnimation.isPressed();
    }


    @Override
    public void renderWidget(@NotNull GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        noteRenderer.render(gui, mouseX, mouseY, partialTick, instrumentScreen.resources().themeLoader());
    }
    private boolean locked = false;
    public void release() {
        playBehavior.release(this);
    }


    protected void lockInput() {
        locked = true;
    }
    public void unlockInput() {
        locked = false;
    }


    /**
     * Plays this note button.
     * @return Whether the operation succeed
     * @implNote Overriders should call {@link NoteButton#lockInput}
     * before a true signal.
     */
    public boolean play(final NoteSound sound, final int pitch) {
        if (locked)
            return false;

        playLocalSound(sound, pitch);
        sendNotePlayPacket(sound, pitch);
        playNoteAnimation(false);

        lockInput();
        return true;
    }
    public boolean play() {
        return play(getSound(), getPitch());
    }

    @Override
    public void onPress() {
        play();
    }

    protected void playLocalSound(final NoteSound sound, final int pitch) {
        playBehavior.playLocally(this, sound, pitch);
    }
    protected void sendNotePlayPacket(final NoteSound sound, final int pitch) {
        playBehavior.sendPlayPacket(this, sound, pitch);
    }

    /**
     * @return The metadata of this note's sound when played at the given {@code pitch}
     */
    public NoteSoundMetadata getSoundMetadata(final int pitch) {
        return new NoteSoundMetadata(
            getSoundSourcePos(),
            pitch, instrumentScreen.volume,
            instrumentScreen.getInstrumentId(),
            Optional.ofNullable(getIdentifier())
        );
    }


    public void playNoteAnimation(final boolean isForeign) {
        if (animationPlays()) {
            noteRenderer.playNoteAnimation(isForeign);
        }
    }
    public void playReleaseAnimation(final boolean isForeign) {
        if (animationPlays()) {
            noteRenderer.playRelease(isForeign);
        }
    }
    private boolean animationPlays() {
        return instrumentScreen.instrumentRenders() || noteRenderer.noteAnimation.playsWhileHidden();
    }


    /**
     * @return The index position of this note relative to the note {@code C}
     */
    public int getABCOffset() {
        final ResourceLocation instrumentId = instrumentScreen.getInstrumentId();
        final String noteName = getNoteName();

        if (noteName.isEmpty()) {
            GInstrumentMod.LOGGER.warn("Cannot get ABC offset for an instrument without a note layout! ({})", instrumentId);
            return 0;
        }

        final char note = noteName.charAt(0);

        for (int i = 0; i < LabelUtil.ABC.length; i++) {
            if (note == LabelUtil.ABC[i])
                return i;
        }

        GInstrumentMod.LOGGER.warn("Could not get note {} for instrument {}!", note, instrumentScreen.getInstrumentId());
        return 0;
    }


    @Override
    public boolean mouseReleased(double pMouseX, double pMouseY, int pButton) {
        setFocused(false);
        return super.mouseReleased(pMouseX, pMouseY, pButton);
    }


    @Override
    public void playDownSound(@NotNull SoundManager pHandler) {}
    

    @Override
    protected void updateWidgetNarration(final NarrationElementOutput neo) {
        neo.add(NarratedElementType.TITLE, getMessage());
    }


    /**
     * <p>Check whether an object is equal to this {@link NoteButton}.</p>
     * 
     * An object will only be equal to this note if it is of type {@link NoteButton}
     * and both their identifiers {@link NoteButtonIdentifier#matches match}.
     * A note without an identifier only equals itself.
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (!(obj instanceof NoteButton btn))
            return false;

        final NoteButtonIdentifier identifier = getIdentifier(), otherIdentifier = btn.getIdentifier();
        return (identifier != null) && (otherIdentifier != null)
            && identifier.matches(otherIdentifier);
    }



    // Doesn't exist for some reason
    public void setHeight(final int height) {
        this.height = height;
    }
}