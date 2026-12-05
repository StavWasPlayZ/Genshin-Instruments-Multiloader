package com.cstav.genshinstrument.client.gui.screen.instrument.partial.note;

import java.awt.Color;
import java.util.ArrayList;
import java.util.function.Supplier;

import com.cstav.genshinstrument.client.gui.screen.instrument.partial.InstrumentScreen;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.InstrumentResources;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.InstrumentThemeLoader;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.animation.NoteAnimationController;
import com.cstav.genshinstrument.client.util.ClientUtil;
import com.cstav.genshinstrument.util.CommonUtil;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

@Environment(EnvType.CLIENT)
public class NoteButtonRenderer {
    protected static final Minecraft MINECRAFT = Minecraft.getInstance();

    private static final double SHARP_MULTIPLIER = .9;
    /**
     * White fill and outline layers of the accidental glyphs, laid out like {@code accidentals.png}.
     * Tinted by the theme when the instrument has no {@code accidentals.png}.
     */
    private static final Identifier
        ACCIDENTALS_FILL_LOCATION = InstrumentResources.getInternalResourceFromGlob("note/accidentals/fill.png"),
        ACCIDENTALS_OUTLINE_LOCATION = InstrumentResources.getInternalResourceFromGlob("note/accidentals/outline.png");
    public static final double NOTE_DUR = .15, NOTE_TARGET_VAL = 9;
    
    public final NoteButton noteButton;
    protected final InstrumentScreen instrumentScreen;

    // Resources
    protected final Identifier rootLocation, accidentalsLocation;
    /**
     * Whether a resource pack or addon provides an accidentals PNG.
     * Otherwise, the accidentals are drawn from the default sprite in the theme's note colors.
     */
    protected final boolean hasAccidentalsTexture;

    protected final Identifier notePressedLocation, noteReleasedLocation, noteHoverLocation;

    protected Supplier<Identifier> labelTextureProvider;

    // Animations
    public final NoteAnimationController noteAnimation;
    protected final ArrayList<NoteRing> rings = new ArrayList<>();

    protected NoteAnimationController initNoteAnimation() {
        return noteButton.getPlayBehavior().createAnimation(noteButton);
    }


    public NoteButtonRenderer(NoteButton noteButton, Supplier<Identifier> labelTextureProvider) {
        this.noteButton = noteButton;
        this.labelTextureProvider = labelTextureProvider;
        this.instrumentScreen = noteButton.instrumentScreen;

        noteAnimation = initNoteAnimation();

        
        rootLocation = instrumentScreen.resources().getResourceFromRoot("note");
        accidentalsLocation = getResourceFromRoot("accidentals.png");
        hasAccidentalsTexture = MINECRAFT.getResourceManager().getResource(accidentalsLocation).isPresent();

        notePressedLocation = getResourceFromRoot("note/pressed.png");
        noteReleasedLocation = getResourceFromRoot("note/released.png");
        noteHoverLocation = getResourceFromRoot("note/hovered.png");
    }


    protected Identifier getNotePressedLocation() {
        return notePressedLocation;
    }
    protected Identifier getNoteReleasedLocation() {
        return noteReleasedLocation;
    }
    protected Identifier getNoteHoverLocation() {
        return noteHoverLocation;
    }


    public void render(GuiGraphicsExtractor gui, int mouseX, int mouseY, float partialTick, InstrumentThemeLoader themeLoader) {
        noteAnimation.ringForFrame(partialTick).ifPresent(this::addRing);

        rings.removeIf((ring) -> !ring.isPlaying());
        rings.forEach((ring) -> ring.render(gui, themeLoader));


        renderNoteButton(gui, themeLoader);
        renderNote(gui, themeLoader);
        renderLabel(gui, themeLoader);
        
        renderAccidentals(gui, themeLoader);


        noteAnimation.update();
    }

    protected void renderNoteButton(final GuiGraphicsExtractor gui, final InstrumentThemeLoader themeLoader) {
        Identifier noteLocation;

        if (noteButton.isPlaying()) {

            if (noteAnimation.isForeign()) {
                noteLocation = getNoteHoverLocation();
            } else {
                noteLocation = getNotePressedLocation();
            }

        } else if (noteButton.isHoveredOrFocused()) {
            noteLocation = getNoteHoverLocation();
        } else {
            noteLocation = getNoteReleasedLocation();
        }
            
        
        gui.blit(RenderPipelines.GUI_TEXTURED, noteLocation,
            noteButton.getX(), noteButton.getY(),
            0, 0,

            noteButton.getWidth(), noteButton.getHeight(),
            noteButton.getWidth(), noteButton.getHeight()
        );
    }

    protected void renderNote(final GuiGraphicsExtractor gui, final InstrumentThemeLoader themeLoader) {
        final int noteWidth = noteButton.getWidth()/2, noteHeight = noteButton.getHeight()/2;
        
        final int color = ClientUtil.argb((noteButton.isPlaying() && !noteAnimation.isForeign())
            ? themeLoader.notePressed(noteButton)
            : themeLoader.noteReleased(noteButton)
        );

        gui.blit(RenderPipelines.GUI_TEXTURED, labelTextureProvider.get(),
            noteButton.getX() + noteWidth/2, noteButton.getY() + noteHeight/2,
            0, 0,

            noteWidth, noteHeight,
            noteWidth, noteButton.getHeight()/2,
            color
        );
    }

    protected void renderLabel(final GuiGraphicsExtractor gui, final InstrumentThemeLoader themeLoader) {
        gui.centeredText(
            MINECRAFT.font, noteButton.getMessage(),
            noteButton.getInitX() + noteButton.getInitWidth()/2,
            noteButton.getInitY() + noteButton.getInitHeight()/2 + 7,

            ((noteButton.isPlaying() && !noteAnimation.isForeign())
                ? themeLoader.labelPressed(noteButton)
                : themeLoader.labelReleased(noteButton)
            ).getRGB()
        );
    }


    /**
     * Renders the accidentals in the note's colors.
     * A {@code accidentals.png} is drawn as-is instead, if a pack provides one.
     */
    protected void renderAccidentals(final GuiGraphicsExtractor gui, final InstrumentThemeLoader themeLoader) {
        if (hasAccidentalsTexture) {
            renderAccidentals(gui, accidentalsLocation);
        } else {
            final Color pressed = themeLoader.notePressed(noteButton),
                released = themeLoader.noteReleased(noteButton);
            final boolean isPressed = noteButton.isPlaying() && !noteAnimation.isForeign();

            renderAccidentals(gui, ACCIDENTALS_OUTLINE_LOCATION, ClientUtil.argb(isPressed ? released : pressed));
            renderAccidentals(gui, ACCIDENTALS_FILL_LOCATION, ClientUtil.argb(isPressed ? pressed : released));
        }
    }

    /**
     * @param texture An accidentals texture spritesheet: 3 glyphs (flat, sharp, double sharp)
     * in a released and a pressed row.
     *
     * See the built-in pack for an example.
     */
    protected void renderAccidentals(GuiGraphicsExtractor gui, Identifier texture) {
        renderAccidentals(gui, texture, -1);
    }
    /**
     * @param texture An accidentals texture spritesheet, as in {@link #renderAccidentals(GuiGraphicsExtractor, Identifier)}
     * @param color The ARGB tint to draw it in
     */
    protected void renderAccidentals(GuiGraphicsExtractor gui, Identifier texture, int color) {
        switch (noteButton.getNotation()) {
            case NONE: break;

            case FLAT:
                renderAccidental(gui, texture, color, 0, 0, 0);
                break;
            case SHARP:
                renderAccidental(gui, texture, color, 1, 0, 0);
                break;
            case DOUBLE_FLAT:
                renderAccidental(gui, texture, color, 0, -6, -3);
                renderAccidental(gui, texture, color, 0, 5, 2);
                break;
            case DOUBLE_SHARP:
                renderAccidental(gui, texture, color, 2, -1, 0);
                break;

        }
    }

    protected void renderAccidental(GuiGraphicsExtractor gui, Identifier texture, int color, int index, int offsetX, int offsetY) {
        final double textureMultiplier = noteButton.getWidth() * (
            // Handle sharp size
            (index == 1) ? SHARP_MULTIPLIER : 1
        ) * 2;

        final int textureWidth = (int)(textureMultiplier),
            textureHeight = (int)(textureMultiplier) - 1;

        final int spritePartWidth = textureWidth/3 + 1;


        gui.blit(RenderPipelines.GUI_TEXTURED, texture,
            noteButton.getX() - 9 + offsetX, noteButton.getY() - 5 + offsetY,
            spritePartWidth * index, noteButton.isPlaying() ? (float)((textureHeight + 1) / 2) : 0,
            
            spritePartWidth - 1, textureHeight/2,
            textureWidth, textureHeight,
            color
        );
    }


    public void playNoteAnimation(final boolean isForeign) {
        noteAnimation.play(isForeign);
        addRing();
    }
    /**
     * Plays the release animation of a note that stays pressed while held
     */
    public void playRelease(final boolean isForeign) {
        noteAnimation.playRelease(isForeign);
    }

    public void addRing() {
        addRing(new NoteRing(noteButton, noteAnimation.isForeign()));
    }
    private void addRing(final NoteRing ring) {
        rings.add(ring);
        ring.playAnim();
    }

    public void resetAnimations() {
        rings.clear();
        noteAnimation.stop();
    }


    /**
     * Obtains a resource from this instrument's directory.
     * @param path The resource to obtain from this note's directory
     * @see CommonUtil#getResourceFrom(Identifier, String)
     */
    protected Identifier getResourceFromRoot(final String path) {
        return CommonUtil.getResourceFrom(rootLocation, path);
    }

}
