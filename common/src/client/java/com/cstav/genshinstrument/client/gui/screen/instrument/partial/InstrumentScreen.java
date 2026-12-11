package com.cstav.genshinstrument.client.gui.screen.instrument.partial;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.client.config.ModClientConfigs;
import com.cstav.genshinstrument.client.gui.screen.instrument.GenshinConsentScreen;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButton;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.label.NoteLabelSupplier;
import com.cstav.genshinstrument.client.gui.screen.options.instrument.partial.AbstractInstrumentOptionsScreen;
import com.cstav.genshinstrument.client.gui.screen.options.instrument.partial.InstrumentOptionsScreen;
import com.cstav.genshinstrument.client.gui.widget.IconToggleButton;
import com.cstav.genshinstrument.client.gui.widget.TransposeButton;
import com.cstav.genshinstrument.client.midi.InstrumentMidiReceiver;
import com.cstav.genshinstrument.client.util.ClientUtil;
import com.cstav.genshinstrument.event.InstrumentPlayedEvent.InstrumentPlayedEventArgs;
import com.cstav.genshinstrument.networking.GIPacketHandler;
import com.cstav.genshinstrument.networking.buttonidentifier.NoteButtonIdentifier;
import com.cstav.genshinstrument.networking.packet.instrument.c2s.CloseInstrumentPacket;
import com.cstav.genshinstrument.sound.NoteSound;
import com.cstav.genshinstrument.util.InstrumentEntityData;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.systems.RenderSystem;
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
import org.jetbrains.annotations.NotNull;

import java.awt.*;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.function.Predicate;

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
    private final IInstrumentDefaults defaults;

    private InstrumentResources resources;
    private final Transposition transposition;

    private final InstrumentNotes notes = new InstrumentNotes();
    private boolean notesAdded = false;
    private IInstrumentLayout layout;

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
     * Creates the pitch of this instrument, defaulting to the {@link IInstrumentDefaults#pitch() default pitch}.
     * Called during construction.
     */
    protected Transposition createTransposition() {
        return new Transposition(defaults::pitch);
    }


    /**
     * Represents the volume of this instrument in percentages (0% - 100%)
     */
    public int volume;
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
     * @return The note buttons of this instrument
     */
    public InstrumentNotes notes() {
        if (!notesAdded) {
            notesAdded = true;
            addNotes(new NoteFactory(this, notes));
        }

        return notes;
    }
    /**
     * Adds the notes of this instrument, choosing how each one sounds.
     * Called once, upon first use; after construction.
     */
    protected abstract void addNotes(NoteFactory notes);

    /**
     * @return The layout placing the notes of this instrument
     */
    public IInstrumentLayout layout() {
        if (layout == null) {
            layout = createLayout();
        }

        return layout;
    }
    /**
     * Creates the layout placing the notes of this instrument.
     * Called once, upon first use.
     */
    protected abstract IInstrumentLayout createLayout();


    private NoteLabelSupplier noteLabelSupplier;
    /**
     * Updates all buttons in this instrument to use
     * the specified label supplier
     * @param supplier The new supplier to use
     */
    public void setLabelSupplier(final NoteLabelSupplier supplier) {
        noteLabelSupplier = supplier;
        notes().setLabelSupplier(supplier);
    }
    public NoteLabelSupplier getNoteLabelSupplier() {
        return noteLabelSupplier;
    }


    public ResourceLocation getInstrumentId() {
        return instrumentId;
    }


    /**
     * Creates the options screen of this instrument.
     * Called during construction.
     */
    protected abstract InstrumentOptionsScreen createOptionsScreen();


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
     * Creates the MIDI handler of this instrument, or null for no MIDI support.
     * Called during construction.
     */
    protected InstrumentMidiReceiver createMidiReceiver() {
        return null;
    }

    /**
     * @return Whether this instrument can support MIDI input
     */
    public boolean isMidiInstrument() {
        return midiReceiver != null;
    }


    public String getModId() {
        return getInstrumentId().getNamespace();
    }


    public final InstrumentOptionsScreen optionsScreen = createOptionsScreen();

    private boolean isConsentScreenActive;


    /**
     * @param instrumentId The ID of this instrument
     */
    protected InstrumentScreen(final ResourceLocation instrumentId) {
        this(instrumentId, IInstrumentDefaults.CONFIGS);
    }
    /**
     * @param defaults The values this instrument starts with
     */
    protected InstrumentScreen(final ResourceLocation instrumentId, final IInstrumentDefaults defaults) {
        super(CommonComponents.EMPTY);
        this.instrumentId = instrumentId;
        this.defaults = defaults;

        volume = (int)(defaults.volume() * 100);

        transposition = createTransposition();
        transposition.addListener((t) -> notes().setPitch(t.getPitch()));

        midiReceiver = createMidiReceiver();
    }


    protected IconToggleButton visibilityButton;

    @Override
    protected void init() {
        // Potentially back from the consent screen
        isConsentScreenActive = false;

        final int optionsButtonY = layout().arrange(this);
        notes().forEach((note) -> {
            addRenderableWidget(note);
            note.init();
        });
        initOptionsButton(optionsButtonY);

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

        if (!transposition.isFixed()) {
            addRenderableWidget(initTransposeButton());
        }

        if (isGenshinInstrument() && !ModClientConfigs.ACCEPTED_GENSHIN_CONSENT.get()) {
            isConsentScreenActive = true;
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
            GInstrumentMod.loc(VISIBILITY_SPRITE_LOC + "enabled.png"),
            GInstrumentMod.loc(VISIBILITY_SPRITE_LOC + "disabled.png"),
            (btn) -> onInstrumentRenderStateChanged(instrumentRenders())
        );
    }


    /**
     * Initializes a new button that cycles the transposition, and whose tooltip hints the transposition keys.
     * Not called for an instrument that cannot be transposed.
     * <p>
     * Exists because people were not aware that you could transpose the instrument.
     *
     * @return A new transpose button
     */
    protected Button initTransposeButton() {
        return new TransposeButton(
            visibilityButton.getX() + visibilityButton.getWidth() + VISIBILITY_BUTTON_MARGIN / 2,
            visibilityButton.getY(),
            transposition
        );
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
            notes().forEach((note) -> note.getRenderer().resetAnimations());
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
        if (ModClientConfigs.RENDER_BACKGROUND.get()) {
            RenderSystem.enableBlend();

            ClientUtil.setShaderColor(Color.WHITE, .6f);
            layout().renderBackground(this, pGuiGraphics);
            ClientUtil.resetShaderColor();

            RenderSystem.disableBlend();
        }

        super.render(pGuiGraphics, pMouseX, pMouseY, pPartialTick);
    }

    /**
     * Instruments are played over the world, so no menu background or blur
     */
    @Override
    public void renderBackground(@NotNull GuiGraphics pGuiGraphics, int pMouseX, int pMouseY, float pPartialTick) {}


    @Override
    public boolean keyPressed(int pKeyCode, int pScanCode, int pModifiers) {
        if (transposition.keyPressed(pKeyCode, pScanCode))
            return true;

        final Optional<NoteButton> note = notes().byKey(pKeyCode);
        if (note.isPresent()) {
            note.get().play();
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
        notes().byKey(pKeyCode).ifPresent(NoteButton::release);

        return super.keyReleased(pKeyCode, pScanCode, pModifiers);
    }


    /**
     * @return {@code true} if the given key is being used by this instrument.
     * Otherwise, {@code false}.
     */
    public boolean isKeyConsumed(final int keyCode, final int scanCode) {
        return notes().byKey(keyCode).isPresent() || transposition.isTransposeKey(keyCode, scanCode);
    }


    @Override
    public boolean mouseReleased(double pMouseX, double pMouseY, int pButton) {
        unlockFocused();
        return super.mouseReleased(pMouseX, pMouseY, pButton);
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
        HeldNotes.releaseAll(notes());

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
        if (isOptionsScreenActive || isConsentScreenActive)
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


    //#region Deprecated

    /**
     * @deprecated Use {@link Transposition#getPitch()} of {@link #transposition()}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    public int getPitch() {
        return transposition.getPitch();
    }

    /**
     * @deprecated Use {@link Transposition#setPitch(int)} of {@link #transposition()}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    public void setPitch(final int pitch) {
        transposition.setPitch(pitch);
    }

    /**
     * @deprecated Use {@link Transposition#resetPitch()} of {@link #transposition()}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    public void resetPitch() {
        transposition.resetPitch();
    }

    /**
     * @deprecated Use {@link InstrumentNotes#setSounds(NoteSound[])} of {@link #notes()}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    public void setNoteSounds(final NoteSound[] sounds) {
        notes().setSounds(sounds);
    }

    /**
     * @deprecated Use {@link InstrumentResources#themeLoader()} of {@link #resources()}.
     * To change it, override {@link #createResources()}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    @SuppressWarnings("DeprecatedIsStillUsed")
    public InstrumentThemeLoader getThemeLoader() {
        return (resources != null)
            ? resources.themeLoader()
            : InstrumentThemeLoader.of(getInstrumentId());
    }

    /**
     * @deprecated Use {@link InstrumentNotes#find(Optional, NoteSound, int)} of {@link #notes()}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    public NoteButton getNoteButton(Optional<NoteButtonIdentifier> noteIdentifier,
            NoteSound noteSound, int pitch) throws NoSuchElementException {
        return orThrow(notes().find(noteIdentifier, noteSound, pitch));
    }

    /**
     * @deprecated Use {@link InstrumentNotes#byIdentifier(NoteButtonIdentifier)} of {@link #notes()}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    public NoteButton getNoteButton(final NoteButtonIdentifier noteIdentifier) {
        return orThrow(notes().byIdentifier(noteIdentifier));
    }

    /**
     * @deprecated Use {@link InstrumentNotes#bySound(NoteSound, int)} of {@link #notes()}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    public NoteButton getNoteButton(final NoteSound noteSound, final int pitch) {
        return orThrow(notes().bySound(noteSound, pitch));
    }

    /**
     * @deprecated Use {@link InstrumentNotes#find(Predicate)} of {@link #notes()}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    protected NoteButton findNoteButton(final Predicate<NoteButton> matcher) {
        return orThrow(notes().find(matcher));
    }

    /**
     * @deprecated Use {@link InstrumentNotes#keyMap()} of {@link #notes()}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    public Map<Key, NoteButton> noteMap() {
        return notes().keyMap();
    }

    /**
     * @deprecated Use {@link #notes()}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    public Iterable<NoteButton> notesIterable() {
        return notes();
    }

    /**
     * @deprecated Use {@link InstrumentResources#getGlobalRootPath()}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    public static String getGlobalRootPath() {
        return InstrumentResources.getGlobalRootPath();
    }

    /**
     * @deprecated Use {@link InstrumentResources#getResourceFromGlob(String)} of {@link #resources()}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    public ResourceLocation getResourceFromGlob(final String path) {
        return resources().getResourceFromGlob(path);
    }

    /**
     * @deprecated Use {@link InstrumentResources#getInternalResourceFromGlob(String)}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    public static ResourceLocation getInternalResourceFromGlob(final String path) {
        return InstrumentResources.getInternalResourceFromGlob(path);
    }

    /**
     * @deprecated Use {@link InstrumentResources#getInstrumentRootPath(ResourceLocation)}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    public static ResourceLocation getInstrumentRootPath(final ResourceLocation instrumentId) {
        return InstrumentResources.getInstrumentRootPath(instrumentId);
    }

    /**
     * @deprecated Use {@link InstrumentResources#sourceId()} of {@link #resources()}.
     * To change it, override {@link #createResources()}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    @SuppressWarnings("DeprecatedIsStillUsed")
    public ResourceLocation getSourcePath() {
        return (resources != null)
            ? resources.sourceId()
            : getThemeLoader().subjectInstrumentId;
    }

    /**
     * @deprecated Use {@link InstrumentResources#getResourceFromRoot(String, boolean)} of {@link #resources()}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    public ResourceLocation getResourceFromRoot(final String path, final boolean considerGlobal) {
        return resources().getResourceFromRoot(path, considerGlobal);
    }

    /**
     * @deprecated Use {@link InstrumentResources#getResourceFromRoot(String)} of {@link #resources()}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    public ResourceLocation getResourceFromRoot(final String path) {
        return resources().getResourceFromRoot(path);
    }

    /**
     * @deprecated Pass the instrument ID to {@link #InstrumentScreen(ResourceLocation)}
     * instead of overriding {@link #getInstrumentId()}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    public InstrumentScreen() {
        this(null);
    }

    /**
     * @deprecated Use {@link SharedScreen#play(InstrumentNotes, InstrumentPlayedEventArgs)}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    public void foreignPlay(final InstrumentPlayedEventArgs<?> event) {
        SharedScreen.play(notes(), event);
    }

    /**
     * @deprecated Use {@link SharedScreen#findNote(InstrumentNotes, InstrumentPlayedEventArgs, NoteSound)}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    protected Optional<NoteButton> findForeignNoteButton(final InstrumentPlayedEventArgs<?> event, final NoteSound sound) {
        return SharedScreen.findNote(notes(), event, sound);
    }

    /**
     * @deprecated Use {@link Transposition#transposeUp()} of {@link #transposition()}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    public void transposeUp() {
        transposition.transposeUp();
    }

    /**
     * @deprecated Use {@link Transposition#transposeDown()} of {@link #transposition()}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    public void transposeDown() {
        transposition.transposeDown();
    }

    /**
     * @deprecated Use {@link Transposition#resetTransposition()} of {@link #transposition()}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    public void resetTransposition() {
        transposition.resetTransposition();
    }

    /**
     * @deprecated Use {@link Transposition#isTransposed()} of {@link #transposition()}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    public boolean isTransposed() {
        return transposition.isTransposed();
    }

    /**
     * @deprecated Use {@link InstrumentNotes#byKey(int)} of {@link #notes()}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    public NoteButton getNoteByKey(final int keyCode) {
        return notes().byKey(keyCode).orElse(null);
    }

    private NoteButton orThrow(final Optional<NoteButton> note) {
        return note.orElseThrow(() ->
            new NoSuchElementException("Could not find a note in "+getInstrumentId()+" based on the given identifier")
        );
    }

    //#endregion
}
