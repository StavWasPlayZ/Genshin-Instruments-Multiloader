package com.cstav.genshinstrument.client.gui.screen.instrument.partial;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.client.config.ModClientConfigs;
import com.cstav.genshinstrument.client.gui.screen.instrument.GenshinConsentScreen;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButton;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.label.NoteLabelSupplier;
import com.cstav.genshinstrument.client.gui.screen.options.instrument.partial.AbstractInstrumentOptionsScreen;
import com.cstav.genshinstrument.client.gui.screen.options.instrument.partial.InstrumentOptionsScreen;
import com.cstav.genshinstrument.client.gui.widget.IconToggleButton;
import com.cstav.genshinstrument.client.midi.InstrumentMidiReceiver;
import com.cstav.genshinstrument.event.InstrumentPlayedEvent.InstrumentPlayedEventArgs;
import com.cstav.genshinstrument.event.NoteSoundPlayedEvent.NoteSoundPlayedEventArgs;
import com.cstav.genshinstrument.networking.GIPacketHandler;
import com.cstav.genshinstrument.networking.buttonidentifier.NoteButtonIdentifier;
import com.cstav.genshinstrument.networking.packet.instrument.c2s.CloseInstrumentPacket;
import com.cstav.genshinstrument.sound.NoteSound;
import com.cstav.genshinstrument.util.InstrumentEntityData;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.logging.LogUtils;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import java.util.Iterator;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.function.Predicate;
import org.jetbrains.annotations.NotNull;

@Environment(EnvType.CLIENT)
public abstract class InstrumentScreen extends Screen {
    private static final int VISIBILITY_BUTTON_MARGIN = 6;
    private static final String VISIBILITY_SPRITE_LOC = "textures/gui/sprites/icon/visibility/";

    public int getNoteSize() {
        return switch (Minecraft.getInstance().options.guiScale().get()) {
            case 1 -> 36;
            case 2 -> 46;
            case 3 -> 48;
            case 4 -> 40;
            case 5 -> 35;
            case 6 -> 30;

            default -> 35;
        };
    }
    

    private final ResourceLocation instrumentId;

    private InstrumentResources resources;
    private final Transposition transposition;

    /**
     * @return The textures and theme of this instrument
     */
    public InstrumentResources resources() {
        if (resources == null) {
            resources = createResources();
        }

        return resources;
    }
    /**
     * Creates the textures and theme of this instrument.
     * Called once, upon first use.
     */
    protected InstrumentResources createResources() {
        return new InstrumentResources(getInstrumentId(), getSourcePath(), getThemeLoader());
    }

    /**
     * @return The pitch of this instrument and its transposition
     */
    public Transposition transposition() {
        return transposition;
    }
    /**
     * Creates the pitch of this instrument, defaulting to the one set in {@link ModClientConfigs#PITCH}.
     * Called during construction.
     */
    protected Transposition createTransposition() {
        return new Transposition(() -> ModClientConfigs.PITCH.get());
    }

    /**
     * @deprecated Use {@link Transposition#getPitch()} of {@link #transposition()}
     */
    @Deprecated
    public int getPitch() {
        return transposition.getPitch();
    }
    /**
     * @deprecated Use {@link Transposition#setPitch(int)} of {@link #transposition()}
     */
    @Deprecated
    public void setPitch(final int pitch) {
        transposition.setPitch(pitch);
    }
    /**
     * @deprecated Use {@link Transposition#resetPitch()} of {@link #transposition()}
     */
    @Deprecated
    public void resetPitch() {
        transposition.resetPitch();
    }


    /**
     * Represents the volume of this instrument in percentages (0% - 100%)
     */
    public int volume = (int)(ModClientConfigs.VOLUME.get() * 100);
    /**
     * Convenience method to get the {@link InstrumentScreen#volume volume}
     * of this instrument as a {@code float} percentage
     */
    public float volume() {
        return volume / 100f;
    }
    /**
     * Convenience method to set the {@link InstrumentScreen#volume volume}
     * of this instrument via a float percentage
     */
    public void setVolume(float volume) {
        this.volume = (int)(volume * 100);
    }


    /**
     * Sets the sounds of this instrument.
     * @apiNote This method should generally be overwritten by subclasses to keep their respected order of notes
     */
    public void setNoteSounds(final NoteSound[] sounds) {
        final Iterator<NoteButton> noteIterator = notesIterable().iterator();

        int i = 0;
        while (noteIterator.hasNext() && (i < sounds.length)) {
            noteIterator.next().setSound(sounds[i++]);
        }


        if (noteIterator.hasNext() || (i < sounds.length)) {
            LogUtils.getLogger().warn("Not all sounds were set for instrument {}!", getInstrumentId());
        }
    }

    private NoteLabelSupplier noteLabelSupplier;
    /**
     * Updates all buttons in this instrument to use
     * the specified label supplier
     * @param supplier The new supplier to use
     */
    public void setLabelSupplier(final NoteLabelSupplier supplier) {
        noteLabelSupplier = supplier;
        notesIterable().forEach((note) -> note.setLabelSupplier(supplier));
    }
    public NoteLabelSupplier getNoteLabelSupplier() {
        return noteLabelSupplier;
    }


    public ResourceLocation getInstrumentId() {
        return instrumentId;
    }

    /**
     * @deprecated Use {@link InstrumentResources#themeLoader()} of {@link #resources()}.
     * To change it, override {@link #createResources()}.
     */
    @Deprecated
    public InstrumentThemeLoader getThemeLoader() {
        return (resources != null)
            ? resources.themeLoader()
            : InstrumentThemeLoader.of(getInstrumentId());
    }

    protected abstract InstrumentOptionsScreen initInstrumentOptionsScreen();


    /**
     * @return The layout of the note names across the instrument's rows.
     * Null for when this instrument does not support note names.
     * @implNote All built-in instruments' layouts are derived from
     * <a href=https://github.com/Specy/genshin-music/blob/19dfe0e2fb8081508bd61dd47289dcb2d89ad5e3/src/Config.ts#L114>
     * Specy's Genshin Music app
     * </a>
     */
    public String[] noteLayout() {
        return null;
    }

    /**
     * Handles this instrument being closed by either receiving a false signal from {@link InstrumentEntityData#isOpen}
     * or, if it is an item, if the item has been ripped out of the player's hands.
     */
    public void handleAbruptClosing() {
        final Player player = Minecraft.getInstance().player;
        if (player != null && !InstrumentEntityData.isOpen(player)) {
            onClose(false);
        }
    }
    

    /**
     * @return Whether this instrument is derived from Genshin Impact
     * @apiNote This value will help the mod determine whether a disclaimer pop-up should appear upon opening this
     * instrument.
     */
    public boolean isGenshinInstrument() {
        return true;
    }


    public final InstrumentMidiReceiver midiReceiver;
    /**
     * Initiates the MIDI handler of this instrument.
     * Override to implement MIDI support.
     */
    public InstrumentMidiReceiver initMidiReceiver() {
        return null;
    }

    /**
     * @return Whether this instrument can support MIDI input
     */
    public boolean isMidiInstrument() {
        return midiReceiver != null;
    }


    /**
     * Uses either {@link InstrumentScreen#getNoteButton(NoteButtonIdentifier)}
     * or {@link InstrumentScreen#getNoteButton(NoteSound, int)}
     * based on whether the provided {@code noteIdentifier} is empty
     *
     * @see InstrumentScreen#identifyByPitch()
     */
    public NoteButton getNoteButton(Optional<NoteButtonIdentifier> noteIdentifier,
            NoteSound noteSound, int pitch) throws NoSuchElementException {

        if (noteIdentifier.isEmpty()) {
            return getNoteButton(noteSound, pitch);
        } else {
            return getNoteButton(noteIdentifier.get());
        }

    }

    /**
     * @return The first {@link NoteButton} that matches the description of the given {@code noteIdentifier}.
     */
    public NoteButton getNoteButton(final NoteButtonIdentifier noteIdentifier) {
        return findNoteButton((note) -> noteIdentifier.matches(note.getIdentifier()));
    }
    /**
     * @param noteSound The sound of the note button to find.
     * @param pitch The sound of the pitch to find.
     *
     * @return The first note button in this instrument
     * that matches the sound of the given {@code sound}.
     */
    public NoteButton getNoteButton(final NoteSound noteSound, final int pitch) {
        return findNoteButton((note) -> noteSound.equals(note.getSound()) && pitchMatches(note, pitch));
    }

    /**
     * @return The first note button in this instrument that matches the provided {@code matcher}
     * @throws NoSuchElementException If no note button matches
     */
    protected NoteButton findNoteButton(final Predicate<NoteButton> matcher) {
        for (final NoteButton note : notesIterable()) {
            if (matcher.test(note))
                return note;
        }

        throw new NoSuchElementException("Could not find a note in "+getInstrumentId()+" based on the given identifier");
    }
    /**
     * @return Whether the provided note is of the provided {@code pitch},
     * or always true if this instrument does not {@link InstrumentScreen#identifyByPitch() identify by pitch}.
     */
    protected boolean pitchMatches(final NoteButton note, final int pitch) {
        return !identifyByPitch() || (note.getPitch() == pitch);
    }

    /**
     * Upon {@link InstrumentScreen#getNoteButton(NoteSound, int) retrieving a note button},
     * defines whether the notes' pitch will be taken account by the comparator.
     *
     * @see InstrumentScreen#getNoteButton(NoteSound, int)
     */
    protected boolean identifyByPitch() {
        return false;
    }


    /**
     * @return A map holding an integer key as its keycode and a {@link NoteButton} as its value.
     */
    public abstract Map<Key, NoteButton> noteMap();
    public Iterable<NoteButton> notesIterable() {
        return noteMap().values();
    }

    /**
     * @deprecated Use {@link InstrumentResources#getGlobalRootPath()}
     */
    @Deprecated
    public static String getGlobalRootPath() {
        return InstrumentResources.getGlobalRootPath();
    }
    /**
     * @deprecated Use {@link InstrumentResources#getResourceFromGlob(String)} of {@link #resources()}
     */
    @Deprecated
    public ResourceLocation getResourceFromGlob(final String path) {
        return resources().getResourceFromGlob(path);
    }
    /**
     * @deprecated Use {@link InstrumentResources#getInternalResourceFromGlob(String)}
     */
    @Deprecated
    public static ResourceLocation getInternalResourceFromGlob(final String path) {
        return InstrumentResources.getInternalResourceFromGlob(path);
    }
    /**
     * @deprecated Use {@link InstrumentResources#getInstrumentRootPath(ResourceLocation)}
     */
    @Deprecated
    public static ResourceLocation getInstrumentRootPath(final ResourceLocation instrumentId) {
        return InstrumentResources.getInstrumentRootPath(instrumentId);
    }

    /**
     * @deprecated Use {@link InstrumentResources#sourceId()} of {@link #resources()}.
     * To change it, override {@link #createResources()}.
     */
    @Deprecated
    public ResourceLocation getSourcePath() {
        return (resources != null)
            ? resources.sourceId()
            : getThemeLoader().subjectInstrumentId;
    }

    public String getModId() {
        return getInstrumentId().getNamespace();
    }

    /**
     * @deprecated Use {@link InstrumentResources#getResourceFromRoot(String, boolean)} of {@link #resources()}
     */
    @Deprecated
    public ResourceLocation getResourceFromRoot(final String path, final boolean considerGlobal) {
        return resources().getResourceFromRoot(path, considerGlobal);
    }
    /**
     * @deprecated Use {@link InstrumentResources#getResourceFromRoot(String)} of {@link #resources()}
     */
    @Deprecated
    public ResourceLocation getResourceFromRoot(final String path) {
        return resources().getResourceFromRoot(path);
    }


    public final InstrumentOptionsScreen optionsScreen = initInstrumentOptionsScreen();

    /**
     * @param instrumentId The ID of this instrument
     */
    protected InstrumentScreen(final ResourceLocation instrumentId) {
        super(CommonComponents.EMPTY);
        this.instrumentId = instrumentId;

        transposition = createTransposition();
        transposition.addListener((t) -> notesIterable().forEach((note) -> note.setPitch(t.getPitch())));

        midiReceiver = initMidiReceiver();
    }
    /**
     * @deprecated Pass the instrument ID to {@link #InstrumentScreen(ResourceLocation)}
     * instead of overriding {@link #getInstrumentId()}
     */
    @Deprecated
    public InstrumentScreen() {
        this(null);
    }


    protected IconToggleButton visibilityButton;

    @Override
    protected void init() {
        transposition.resetPitch();
        optionsScreen.init(Minecraft.getInstance(), width, height);

        boolean wasEnabled = false;
        // Could be not null on screen refresh event
        if (visibilityButton != null) {
            wasEnabled = visibilityButton.enabled();
        }

        visibilityButton = initVisibilityButton();
        addRenderableWidget(visibilityButton);
        visibilityButton.setEnabled(wasEnabled);

        if (isGenshinInstrument() && !ModClientConfigs.ACCEPTED_GENSHIN_CONSENT.get()) {
            Minecraft.getInstance().setScreen(new GenshinConsentScreen(this));
        }
    }

    /**
     * Initializes a new button responsible for popping up the options menu for this instrument.
     * Called during {@link Screen#init}.
     * @param vertOffset The vertical offset at which this button will be rendered.
     * @return A new Instrument Options button
     */
    @SuppressWarnings("UnusedReturnValue")
    protected Button initOptionsButton(final int vertOffset) {
        final Button button = Button.builder(
            Component.translatable("button.genshinstrument.instrumentOptions").append("..."), (btn) -> onOptionsOpen()
        )
            .width(150)
            .build();

        button.setPosition((width - button.getWidth())/2, vertOffset - button.getHeight()/2);

        addRenderableWidget(button);
        return button;
    }
    /**
     * Initialized a new button responsible for hiding the screen's GUI.
     * If enabled, the screen is hidden.
     * @return A new visibility toggle button
     */
    protected IconToggleButton initVisibilityButton() {
        return new IconToggleButton(
            VISIBILITY_BUTTON_MARGIN, VISIBILITY_BUTTON_MARGIN,
            new ResourceLocation(GInstrumentMod.MODID, VISIBILITY_SPRITE_LOC + "enabled.png"),
            new ResourceLocation(GInstrumentMod.MODID, VISIBILITY_SPRITE_LOC + "disabled.png"),
            (btn) -> onInstrumentRenderStateChanged(instrumentRenders())
        );
    }


    /**
     * Play a note button as a foreign
     * player. "Shared instrument screen".
     * @param event The event referring to this function
     */
    public void foreignPlay(final InstrumentPlayedEventArgs<?> event) {
        if (!(event instanceof NoteSoundPlayedEventArgs e))
            return;

        findForeignNoteButton(event, e.sound())
            .ifPresent((note) -> note.playNoteAnimation(true));
    }

    /**
     * @param sound The sound to look the note up by, if the event has no note identifier
     * @return The note button a foreign player played, if this instrument has it
     */
    protected Optional<NoteButton> findForeignNoteButton(final InstrumentPlayedEventArgs<?> event, final NoteSound sound) {
        try {
            return Optional.of(getNoteButton(
                event.soundMeta().noteIdentifier(),
                sound, event.soundMeta().pitch()
            ));
        } catch (Exception ignore) {
            // Button was prolly just not found
            return Optional.empty();
        }
    }


    /**
     * @return True whether this instrument's GUI
     * is to be rendered
     */
    public boolean instrumentRenders() {
        return !visibilityButton.enabled();
    }
    protected void onInstrumentRenderStateChanged(final boolean isVisible) {
        if (!isVisible) {
            notesIterable().forEach((note) -> note.getRenderer().resetAnimations());
        }

        children().forEach((renderable) -> {
            if (renderable instanceof AbstractWidget widget) {
                widget.active = isVisible;
            }
        });
        visibilityButton.active = true;
    }

    /**
     * @apiNote Prefer overwriting {@link InstrumentScreen#renderInstrument} instead.
     */
    @Override
    public void render(@NotNull GuiGraphics pGuiGraphics, int pMouseX, int pMouseY, float pPartialTick) {
        if (!instrumentRenders()) {
            visibilityButton.render(pGuiGraphics, pMouseX, pMouseY, pPartialTick);
            return;
        }

        renderInstrument(pGuiGraphics, pMouseX, pMouseY, pPartialTick);
    }
    public void renderInstrument(GuiGraphics pGuiGraphics, int pMouseX, int pMouseY, float pPartialTick) {
        super.render(pGuiGraphics, pMouseX, pMouseY, pPartialTick);
    }


    @Override
    public boolean keyPressed(int pKeyCode, int pScanCode, int pModifiers) {
        if (transposition.keyPressed(pKeyCode, pScanCode))
            return true;

        final NoteButton note = getNoteByKey(pKeyCode);
        
        if (note != null) {
            note.play();
            return true;
        }

        return super.keyPressed(pKeyCode, pScanCode, pModifiers);
    }
    @Override
    public boolean keyReleased(int pKeyCode, int pScanCode, int pModifiers) {
        if (transposition.keyReleased(pKeyCode, pScanCode))
            return true;

        // Release a focused note (in case pressed Enter)
        if (isFocused() && (getFocused() instanceof NoteButton btn)) {
            btn.release();
        }

        // Filter non-instrument keys
        if (!isKeyConsumed(pKeyCode, pScanCode))
            return false;

        unlockFocused();

        final NoteButton note = getNoteByKey(pKeyCode);
        if (note != null) {
            note.release();
        }

        return super.keyReleased(pKeyCode, pScanCode, pModifiers);
    }

    /**
     * @deprecated Use {@link Transposition#transposeUp()} of {@link #transposition()}
     */
    @Deprecated
    public void transposeUp() {
        transposition.transposeUp();
    }
    /**
     * @deprecated Use {@link Transposition#transposeDown()} of {@link #transposition()}
     */
    @Deprecated
    public void transposeDown() {
        transposition.transposeDown();
    }
    /**
     * @deprecated Use {@link Transposition#resetTransposition()} of {@link #transposition()}
     */
    @Deprecated
    public void resetTransposition() {
        transposition.resetTransposition();
    }
    /**
     * @deprecated Use {@link Transposition#isTransposed()} of {@link #transposition()}
     */
    @Deprecated
    public boolean isTransposed() {
        return transposition.isTransposed();
    }


    /**
     * @return {@code true} if the given key is being used by this instrument.
     * Otherwise, {@code false}.
     */
    public boolean isKeyConsumed(final int keyCode, final int scanCode) {
        return (getNoteByKey(keyCode) != null) || transposition.isTransposeKey(keyCode, scanCode);
    }


    @Override
    public boolean mouseReleased(double pMouseX, double pMouseY, int pButton) {
        unlockFocused();
        return super.mouseReleased(pMouseX, pMouseY, pButton);
    }

    public NoteButton getNoteByKey(final int keyCode) {
        final Key key = Type.KEYSYM.getOrCreate(keyCode);

        return noteMap().getOrDefault(key, null);
    }
    /**
     * Unlocks any focused {@link NoteButton}s
     */
    private void unlockFocused() {
        if ((getFocused() != null) && (getFocused() instanceof NoteButton)) {
            ((NoteButton)getFocused()).release();
            setFocused(null);
        }
    }


    private boolean isOptionsScreenActive;
    public boolean isOptionsScreenActive() {
        return isOptionsScreenActive;
    }

    public void onOptionsOpen() {
        isOptionsScreenActive = true;

        setFocused(null);
        Minecraft.getInstance().setScreen(optionsScreen);

        transposition.resetPitch();
    }
    public void onOptionsClose() {
        isOptionsScreenActive = false;
        Minecraft.getInstance().setScreen(this);
    }


    private boolean closed = false;

    /**
     * @apiNote Please override {@link InstrumentScreen#onClose(boolean)} instead.
     */
    @Override
    public final void onClose() {
        onClose(true);
    }
    public void onClose(final boolean notify) {
        if (!closed) {
            if (notify) {
                notifyClosed();
            }

            if (isOptionsScreenActive) {
                // Not optionsScreen.onClose(): that reopens this screen,
                // re-initializing it for an instrument that may be gone
                optionsScreen.saveOptions();
                isOptionsScreenActive = false;
            }

            closed = true;
        }

        super.onClose();
    }

    @Override
    public void removed() {
        // For when the screen was forcibly replaced
        // This is not true for if it is replacing the instrument screen.
        if (isOptionsScreenActive)
            return;

        if (!closed) {
            notifyClosed();
            closed = true;
        }

        super.removed();
    }

    private void notifyClosed() {
        final Player player = Minecraft.getInstance().player;
        if (player == null)
            return;

        InstrumentEntityData.setClosed(player);
        GIPacketHandler.sendToServer(new CloseInstrumentPacket());
    }


    /**
     * @return The current instrument screen, if present
     */
    public static Optional<InstrumentScreen> getCurrentScreen(final Minecraft minecraft) {
        if (minecraft.screen instanceof InstrumentScreen)
            return Optional.of((InstrumentScreen)minecraft.screen);

        if (minecraft.screen instanceof AbstractInstrumentOptionsScreen instrumentOptionsScreen)
            return instrumentOptionsScreen.instrumentScreen;

        return Optional.empty();
    }
    public static Optional<InstrumentScreen> getCurrentScreen() {
        return getCurrentScreen(Minecraft.getInstance());
    }
    

    @Override
    public boolean isPauseScreen() {
        return false;
    }

}