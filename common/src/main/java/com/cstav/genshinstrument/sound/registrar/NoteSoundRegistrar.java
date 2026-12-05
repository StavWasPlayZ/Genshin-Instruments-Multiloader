package com.cstav.genshinstrument.sound.registrar;

import com.cstav.genshinstrument.sound.NoteSound;
import com.cstav.genshinstrument.sound.registrar.impl.ChainableNoteSoundRegistrar;
import com.cstav.genshinstrument.sound.registrar.impl.ChainedNoteSoundRegistrar;
import com.cstav.genshinstrument.sound.registrar.impl.RegistrarParam;
import com.mojang.logging.LogUtils;
import dev.architectury.registry.registries.DeferredRegister;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.IntFunction;

public class NoteSoundRegistrar extends ChainableNoteSoundRegistrar<NoteSound, NoteSoundRegistrar> {
    public static final String STEREO_SUFFIX = "_stereo";

    /**
     * The default grid size of a grid instrument
     */
    public static final int DEF_ROWS = 7, DEF_COLUMNS = 3;

    private static final Logger LOGGER = LogUtils.getLogger();

    public enum Param implements RegistrarParam {
        /** Also register a stereo variant of each sound - see {@link #stereo()} */
        HAS_STEREO,
        /** Skip registering the sound events - see {@link #alreadyRegistered()} */
        ALREADY_REGISTERED
    }

    /**
     * Sound event registers by namespace, so that addon sounds register under their own.
     * Concurrent because NeoForge constructs mods in parallel.
     */
    private static final Map<String, DeferredRegister<SoundEvent>> SOUND_EVENTS = new ConcurrentHashMap<>();

    private static final HashMap<ResourceLocation, NoteSound[]> SOUNDS_REGISTRY = new HashMap<>();
    public static NoteSound[] getSounds(final ResourceLocation baseSoundName) {
        return SOUNDS_REGISTRY.get(baseSoundName);
    }


    public NoteSoundRegistrar(ResourceLocation baseSoundLocation) {
        super(baseSoundLocation);
    }

    @Override
    public NoteSoundRegistrar getThis() {
        return this;
    }


    /**
     * Skips the process of registering this note's SoundEvents with Minecraft.
     * For use with already registered sounds.
     */
    public NoteSoundRegistrar alreadyRegistered() {
        paramsMap.put(Param.ALREADY_REGISTERED, true);
        return getThis();
    }
    /**
     * Defines that this note sound will support stereo.
     * Stereo sounds are suffixed with {@code "_stereo"}.
     */
    public NoteSoundRegistrar stereo() {
        paramsMap.put(Param.HAS_STEREO, true);
        return getThis();
    }


    @Override
    public NoteSound[] register(final NoteSound[] noteSounds) {
        SOUNDS_REGISTRY.put(baseSoundLocation, noteSounds);

        LOGGER.info("Successfully registered {} note sounds of {}", noteSounds.length, baseSoundLocation);
        return noteSounds;
    }

    /**
     * Registers a matrix of sounds for a grid instrument.
     */
    public NoteSound[] registerGrid(final int rows, final int columns) {
        final NoteSound[] sounds = new NoteSound[rows * columns];

        for (int i = 0; i < sounds.length; i++) {
            sounds[i] = createNote(i);
        }

        return register(sounds);
    }
    /**
     * Registers a matrix of sounds for a grid instrument, with the
     * default amount of {@link #DEF_ROWS rows} and {@link #DEF_COLUMNS columns}.
     */
    public NoteSound[] registerGrid() {
        return registerGrid(DEF_ROWS, DEF_COLUMNS);
    }

    protected NoteSound createNote(ResourceLocation soundLocation, int index, Map<RegistrarParam, Object> paramMap) {
        final NoteSound sound = new NoteSound(index, baseSoundLocation);

        setSoundField((soundEvent) -> sound.mono = soundEvent, soundLocation, paramMap);
        if (getBool(paramMap, Param.HAS_STEREO)) {
            setSoundField((soundEvent) -> sound.stereo = soundEvent, soundLocation.withSuffix(STEREO_SUFFIX), paramMap);
        }

        return sound;
    }
    protected NoteSound createNote(ResourceLocation soundLocation, int index) {
        return createNote(soundLocation, index, paramsMap);
    }
    /**
     * Registers a sound event if necessary,
     * and passes it to the consumer upon its registration.
     * @param paramMap The params of the note being created
     */
    protected void setSoundField(Function<SoundEvent, SoundEvent> fieldConsumer, ResourceLocation soundLocation,
                                 Map<RegistrarParam, Object> paramMap) {
        if (getBool(paramMap, Param.ALREADY_REGISTERED)) {
            fieldConsumer.apply(BuiltInRegistries.SOUND_EVENT.get(soundLocation));
        } else {
            SOUND_EVENTS.computeIfAbsent(soundLocation.getNamespace(), (namespace) -> {
                final DeferredRegister<SoundEvent> register = DeferredRegister.create(namespace, Registries.SOUND_EVENT);
                // Registered up front: entries added afterward are forwarded as they come
                register.register();
                return register;
            }).register(soundLocation.getPath(), () ->
                fieldConsumer.apply(SoundEvent.createVariableRangeEvent(soundLocation))
            );
        }
    }


    /**
     * <p>Chains a note sound to this registrar.</p>
     * <p>Call back {@link ChainedNoteSoundRegistrar#add()}
     * to perform the chain and return here.</p>
     *
     * <p>Call {@link NoteSoundRegistrar#registerAll()} after all registrations
     * are complete.</p>
     */
    public Chained chain(ResourceLocation soundLocation) {
        return new Chained(soundLocation);
    }
    public final class Chained extends ChainedNoteSoundRegistrar<NoteSound, NoteSoundRegistrar> {
        private final ResourceLocation soundLocation;
        /**
         * This chained note's own params, so they don't carry over to the registrar or later chains
         */
        private final Map<RegistrarParam, Object> chainParams = new HashMap<>();
        public Chained(ResourceLocation soundLocation) {
            super(NoteSoundRegistrar.this.getThis());
            this.soundLocation = soundLocation;
        }


        @Override
        protected NoteSound createNote() {
            return NoteSoundRegistrar.this.createNote(soundLocation, stackedSounds.size(), chainParams);
        }

        /**
         * Skips the process of registering this note's SoundEvents with Minecraft.
         * For use with already registered sounds.
         */
        public ChainedNoteSoundRegistrar<NoteSound, NoteSoundRegistrar> alreadyRegistered() {
            chainParams.put(Param.ALREADY_REGISTERED, true);
            return getThis();
        }
        /**
         * Defines that this note sound will support stereo.
         * Stereo sounds are suffixed with {@code "_stereo"}.
         */
        public ChainedNoteSoundRegistrar<NoteSound, NoteSoundRegistrar> stereo() {
            chainParams.put(Param.HAS_STEREO, true);
            return getThis();
        }
    }


    @Override
    protected IntFunction<NoteSound[]> noteArrayGenerator() {
        return NoteSound[]::new;
    }


    // Single register
    /**
     * Creates a singular {@link NoteSound} with null sounds, that will get filled
     * upon registration.
     */
    public NoteSound registerNote() {
        return createNote(baseSoundLocation, 0);
    }

    /**
     * Creates and registers a {@link NoteSound} with null sounds, that will get filled
     * upon registration.
     * The name of the registered sound entry will be suffixed by "_note{@code noteIndex}".
     * @param noteIndex The index of the note
     */
    public NoteSound createNote(int noteIndex) {
        return createNote(baseSoundLocation.withSuffix("_note_"+noteIndex), noteIndex);
    }
}
