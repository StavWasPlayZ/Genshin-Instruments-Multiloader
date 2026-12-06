package gidriver;

import com.cstav.genshinstrument.client.config.ModClientConfigs;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.InstrumentScreen;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButton;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButtonRenderer;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteRing;
import com.cstav.genshinstrument.client.midi.MidiController;
import com.cstav.genshinstrument.event.MidiEvent;
import com.cstav.genshinstrument.sound.held.HeldNoteSoundInstance;
import com.cstav.genshinstrument.util.InstrumentEntityData;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.lwjgl.glfw.GLFW;

import javax.sound.midi.MidiDevice;
import javax.sound.midi.ShortMessage;
import java.io.*;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;

/** FIFO-driven test driver. Loader independent; only vanilla + GI common APIs. */
public final class Driver {
    private static PrintWriter out;
    private static final Minecraft MC = Minecraft.getInstance();
    private static final long T0 = System.currentTimeMillis();

    private static volatile boolean sampling = false;
    private static final Map<NoteButton, String> prevState = new IdentityHashMap<>();
    private static final Set<Object> seenRings = Collections.newSetFromMap(new IdentityHashMap<>());
    private static final List<SoundInstance> trackedSounds = new ArrayList<>();
    private static final Map<SoundInstance, Boolean> soundActive = new IdentityHashMap<>();
    private static boolean listenerAdded = false;

    public static void start() {
        final String fifo = System.getProperty("gidriver.fifo", "gidriver.fifo");
        final String outPath = System.getProperty("gidriver.out", "gidriver.out");
        try {
            if (!new File(fifo).exists() && new ProcessBuilder("mkfifo", fifo).inheritIO().start().waitFor() != 0) {
                throw new IOException("mkfifo " + fifo + " failed");
            }
            if (!Files.readAttributes(Path.of(fifo), BasicFileAttributes.class).isOther()) {
                throw new IOException(fifo + " is not a FIFO: delete it and restart the client");
            }
            out = new PrintWriter(new OutputStreamWriter(new FileOutputStream(outPath, true), StandardCharsets.UTF_8), true);
        } catch (IOException | InterruptedException e) {
            throw new IllegalStateException("gidriver: cannot set up " + fifo + " / " + outPath, e);
        }
        log("driver started fifo=" + fifo);

        final Thread reader = new Thread(() -> {
            while (true) {
                try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(fifo), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        final String l = line.trim();
                        if (l.isEmpty()) continue;
                        if (l.startsWith("sleep ")) { // sleep on the reader thread, in ms
                            Thread.sleep(Long.parseLong(l.substring(6).trim()));
                            continue;
                        }
                        MC.execute(() -> {
                            try {
                                handle(l);
                            } catch (Throwable t) {
                                log("ERR " + l + " -> " + t);
                                t.printStackTrace();
                            }
                        });
                    }
                } catch (Exception e) {
                    log("reader error " + e);
                    try { Thread.sleep(500); } catch (InterruptedException ignored) {}
                }
            }
        }, "gidriver-reader");
        reader.setDaemon(true);
        reader.start();

        final Thread sampler = new Thread(() -> {
            while (true) {
                try { Thread.sleep(3); } catch (InterruptedException ignored) {}
                if (sampling) {
                    MC.execute(Driver::sample);
                }
            }
        }, "gidriver-sampler");
        sampler.setDaemon(true);
        sampler.start();
    }

    static synchronized void log(String s) {
        final long t = System.currentTimeMillis() - T0;
        final int gt = (MC != null && MC.gui != null) ? MC.gui.getGuiTicks() : -1;
        out.println("[" + t + "ms gt" + gt + "] " + s);
    }

    private static void handle(String line) throws Exception {
        log("> " + line);
        final String[] a = line.split(" ");
        final String rest = line.contains(" ") ? line.substring(line.indexOf(' ') + 1) : "";
        final Screen screen = MC.screen;
        switch (a[0]) {
            case "cmd" -> runCommand(rest);
            case "chat" -> MC.player.connection.sendChat(rest);
            case "slot" -> MC.player.getInventory().selected = Integer.parseInt(a[1]);
            case "use" -> log("use -> " + MC.gameMode.useItem(MC.player, a.length > 1 && a[1].equals("off") ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND));
            case "kd" -> { int k = key(a[1]); log("keyPressed " + a[1] + "=" + k + " -> " + screen.keyPressed(k, GLFW.glfwGetKeyScancode(k), 0)); }
            case "ku" -> { int k = key(a[1]); log("keyReleased " + a[1] + "=" + k + " -> " + screen.keyReleased(k, GLFW.glfwGetKeyScancode(k), 0)); }
            case "md" -> log("mouseClicked -> " + screen.mouseClicked(Double.parseDouble(a[1]), Double.parseDouble(a[2]), 0));
            case "mu" -> log("mouseReleased -> " + screen.mouseReleased(Double.parseDouble(a[1]), Double.parseDouble(a[2]), 0));
            case "nmd", "nmu" -> { // mouse down/up at the center of note i
                final NoteButton n = note(Integer.parseInt(a[1]));
                final double x = n.getInitX() + n.getInitWidth() / 2.0, y = n.getInitY() + n.getInitHeight() / 2.0;
                if (a[0].equals("nmd")) log("note mouseClicked @" + x + "," + y + " -> " + screen.mouseClicked(x, y, 0));
                else log("note mouseReleased @" + x + "," + y + " -> " + screen.mouseReleased(x, y, 0));
            }
            case "shot" -> {
                Screenshot.grab(MC.gameDirectory, a[1] + ".png", MC.getMainRenderTarget(), c -> log("shot " + c.getString()));
            }
            case "state" -> dumpState(a.length > 1);
            case "widgets" -> {
                int i = 0;
                for (GuiEventListener c : screen.children()) {
                    if (c instanceof AbstractWidget w) {
                        log("w" + i + " " + w.getClass().getSimpleName() + " '" + w.getMessage().getString() + "' " + w.getX() + "," + w.getY() + " " + w.getWidth() + "x" + w.getHeight() + " active=" + w.active + " visible=" + w.visible);
                    } else {
                        log("w" + i + " " + c.getClass().getName());
                    }
                    i++;
                }
            }
            case "wclick" -> {
                final AbstractWidget w = (AbstractWidget) screen.children().get(Integer.parseInt(a[1]));
                final double x = w.getX() + w.getWidth() / 2.0, y = w.getY() + w.getHeight() / 2.0;
                log("click '" + w.getMessage().getString() + "' -> " + screen.mouseClicked(x, y, 0) + "/" + screen.mouseReleased(x, y, 0));
            }
            case "screen" -> log("screen " + (screen == null ? "null" : screen.getClass().getName()) + " title='" + (screen == null ? "" : screen.getTitle().getString()) + "'");
            case "cfg" -> setCfg(a[1], a[2]);
            case "cfgsave" -> ModClientConfigs.CONFIGS.save();
            case "cfgget" -> log("cfg " + a[1] + " = " + cfgValue(a[1]).get());
            case "opts" -> ((InstrumentScreen) screen).onOptionsOpen();
            case "sample" -> {
                sampling = a[1].equals("on");
                if (sampling) { prevState.clear(); seenRings.clear(); }
            }
            case "sounds" -> {
                if (!listenerAdded) {
                    listenerAdded = true;
                    MC.getSoundManager().addListener((inst, events, range) -> {
                        if (!inst.getLocation().getNamespace().equals("minecraft") || inst.getLocation().getPath().contains("note")) {
                            log("SOUND play " + inst.getLocation() + " " + inst.getClass().getSimpleName() + " src=" + inst.getSource()
                                + (inst instanceof HeldNoteSoundInstance h ? " held phase=" + h.phase + " pitch=" + h.notePitch + " initiator=" + h.initiatorId : ""));
                            trackedSounds.add(inst);
                        }
                    });
                }
                trackedSounds.clear();
                soundActive.clear();
            }
            case "soundstate" -> {
                for (SoundInstance s : trackedSounds) {
                    log("  " + s.getLocation() + " " + s.getClass().getSimpleName() + " active=" + MC.getSoundManager().isActive(s)
                        + (s instanceof HeldNoteSoundInstance h ? " released=" + h.isReleased() + " stopped=" + h.isStopped() : ""));
                }
            }
            case "midi" -> { // midi on|off note vel [channel]
                final int cmd = a[1].equals("on") ? ShortMessage.NOTE_ON : ShortMessage.NOTE_OFF;
                final int ch = a.length > 4 ? Integer.parseInt(a[4]) : 0;
                MidiEvent.EVENT.invoker().onMidi(new MidiEvent.MidiEventArgs(new ShortMessage(cmd, ch, Integer.parseInt(a[2]), Integer.parseInt(a[3])), -1));
            }
            case "mididev" -> {
                MidiController.reloadDevices();
                for (MidiDevice.Info i : MidiController.DEVICES.keySet()) log("  dev '" + MidiController.getDeviceId(i) + "'");
                log("transmitting=" + MidiController.isTransmitting() + " curr=" + (MidiController.getCurrDevice() == null ? null : MidiController.getCurrDevice().getDeviceInfo().getName()));
            }
            case "midiselect" -> {
                MidiController.reloadDevices();
                for (MidiDevice.Info i : MidiController.DEVICES.keySet()) {
                    if (i.getName().contains(rest)) {
                        ModClientConfigs.MIDI_DEVICE.set(MidiController.getDeviceId(i));
                        ModClientConfigs.MIDI_ENABLED.set(true);
                        MidiController.loadByConfigs();
                        log("selected " + MidiController.getDeviceId(i) + " transmitting=" + MidiController.isTransmitting());
                    }
                }
            }
            case "vol" -> MC.options.getSoundSourceOptionInstance(SoundSource.valueOf(a[1].toUpperCase())).set(Double.parseDouble(a[2]));
            case "guiscale" -> {
                MC.options.guiScale().set(Integer.parseInt(a[1]));
                MC.options.save();
                MC.resizeDisplay();
            }
            case "pos" -> log("pos " + MC.player.position() + " yrot=" + MC.player.getYRot());
            case "openstate" -> MC.level.players().forEach((p) -> log("openstate " + p.getName().getString() + " " + InstrumentEntityData.getOpenState(p)));
            case "sopenstate" -> MC.getSingleplayerServer().getPlayerList().getPlayers().forEach((p) -> log("sopenstate " + p.getName().getString() + " " + InstrumentEntityData.getOpenState(p)));
            case "disconnect" -> {
                MC.level.disconnect();
                MC.disconnect(new net.minecraft.client.gui.screens.TitleScreen());
            }
            case "world" -> MC.createWorldOpenFlows().openWorld(rest, () -> log("world " + rest + " failed to open"));
            case "join" -> net.minecraft.client.gui.screens.ConnectScreen.startConnecting(screen, MC,
                net.minecraft.client.multiplayer.resolver.ServerAddress.parseString(rest),
                new net.minecraft.client.multiplayer.ServerData("test", rest, net.minecraft.client.multiplayer.ServerData.Type.OTHER), false, null);
            case "quit" -> MC.stop();
            case "eval" -> log("ok");
            case "creative" -> MC.setScreen(new CreativeModeInventoryScreen(
                MC.player, MC.player.connection.enabledFeatures(), MC.options.operatorItemsTab().get()
            ));
            case "tabs" -> { // tabs [id]: item counts of every creative tab, or the items of one
                for (var e : BuiltInRegistries.CREATIVE_MODE_TAB.entrySet()) {
                    final ResourceLocation id = e.getKey().location();
                    if (a.length > 1 && !id.toString().equals(a[1])) continue;
                    final CreativeModeTab tab = e.getValue();
                    final StringBuilder sb = new StringBuilder();
                    if (a.length > 1) {
                        for (ItemStack st : tab.getDisplayItems()) {
                            sb.append(' ').append(BuiltInRegistries.ITEM.getKey(st.getItem()));
                        }
                    } else {
                        sb.append(" n=").append(tab.getDisplayItems().size());
                    }
                    log("tab " + id + " '" + tab.getDisplayName().getString() + "' visible=" + tab.shouldDisplay() + " items:" + sb);
                }
            }
            case "seltab" -> { // seltab <id> on an open creative inventory
                final CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.get(ResourceLocation.parse(a[1]));
                final Method select = CreativeModeInventoryScreen.class.getDeclaredMethod("selectTab", CreativeModeTab.class);
                select.setAccessible(true);
                select.invoke(screen, tab);
                log("seltab " + a[1]);
            }
            default -> log("unknown command " + a[0]);
        }
    }

    private static void runCommand(String cmd) {
        final IntegratedServer srv = MC.getSingleplayerServer();
        if (srv != null) {
            final UUID id = MC.player.getUUID();
            srv.execute(() -> {
                final ServerPlayer sp = srv.getPlayerList().getPlayer(id);
                srv.getCommands().performPrefixedCommand(sp.createCommandSourceStack().withPermission(4), cmd);
            });
        } else {
            MC.player.connection.sendCommand(cmd);
        }
    }

    private static int key(String name) {
        if (name.matches("\\d+")) return Integer.parseInt(name);
        return InputConstants.getKey("key.keyboard." + name).getValue();
    }

    private static NoteButton note(int i) {
        final InstrumentScreen s = InstrumentScreen.getCurrentScreen().orElseThrow();
        return s.notes().stream().skip(i).findFirst().orElseThrow();
    }

    @SuppressWarnings("unchecked")
    private static ModConfigSpec.ConfigValue<Object> cfgValue(String name) throws Exception {
        return (ModConfigSpec.ConfigValue<Object>) ModClientConfigs.class.getField(name).get(null);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void setCfg(String name, String v) throws Exception {
        final ModConfigSpec.ConfigValue<Object> cv = cfgValue(name);
        final Object cur = cv.get();
        final Object nv;
        if (cur instanceof Boolean) nv = Boolean.parseBoolean(v);
        else if (cur instanceof Integer) nv = Integer.parseInt(v);
        else if (cur instanceof Double) nv = Double.parseDouble(v);
        else if (cur instanceof Enum<?> e) nv = Enum.valueOf((Class) e.getDeclaringClass(), v);
        else nv = v;
        cv.set(nv); // in memory only: rapid saves race the config file watcher, which then resets the file
        log("cfg " + name + " " + cur + " -> " + cv.get());
    }

    private static Object field(Object o, Class<?> owner, String name) {
        try {
            final Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            return f.get(o);
        } catch (Exception e) {
            return "?" + e;
        }
    }

    private static List<?> rings(NoteButton n) {
        final NoteButtonRenderer r = n.getRenderer();
        if (r == null) return List.of();
        return (List<?>) field(r, NoteButtonRenderer.class, "rings");
    }

    private static String ringDesc(Object ring) {
        final StringBuilder sb = new StringBuilder(ring.getClass().getSimpleName());
        sb.append(" foreign=").append(field(ring, NoteRing.class, "isForeign"));
        for (Class<?> c = ring.getClass(); c != NoteRing.class && c != Object.class; c = c.getSuperclass()) {
            try {
                final Field f = c.getDeclaredField("isConsecutive");
                f.setAccessible(true);
                sb.append(" consecutive=").append(f.get(ring));
            } catch (Exception ignored) {}
        }
        sb.append(" alpha=").append(String.format("%.2f", ((NoteRing) ring).alpha));
        return sb.toString();
    }

    private static String noteState(NoteButton n) {
        final NoteButtonRenderer r = n.getRenderer();
        if (r == null) return "noRenderer";
        return "pressed=" + r.noteAnimation.isPressed() + " held=" + r.noteAnimation.isHeld() + " foreign=" + r.noteAnimation.isForeign()
            + " w=" + n.getWidth() + " playing=" + n.isPlaying();
    }

    private static void dumpState(boolean verbose) {
        final Optional<InstrumentScreen> os = InstrumentScreen.getCurrentScreen();
        log("screen=" + (MC.screen == null ? null : MC.screen.getClass().getSimpleName()));
        if (os.isEmpty()) return;
        final InstrumentScreen s = os.get();
        log("instrument=" + s.getInstrumentId() + " class=" + s.getClass().getSimpleName() + " pitch=" + s.transposition().getPitch()
            + " transposed=" + s.transposition().isTransposed() + " volume=" + s.volume + " renders=" + s.instrumentRenders()
            + " labelSupplier=" + s.getNoteLabelSupplier() + " noteSize=" + s.getNoteSize() + " layout=" + s.layout().getClass().getSimpleName()
            + " midi=" + (s.midiReceiver == null ? null : s.midiReceiver.getClass().getSimpleName()) + " notes=" + s.notes().size());
        final Map<Integer, String> keys = new HashMap<>();
        s.notes().keyMap().forEach((k, n) -> keys.put(System.identityHashCode(n), k.getName()));
        int i = 0;
        for (NoteButton n : s.notes()) {
            final String line = "n" + i + " " + n.getClass().getSimpleName() + " label='" + n.getMessage().getString() + "' key=" + keys.get(System.identityHashCode(n))
                + " name=" + n.getFormattedNoteName() + " pitch=" + n.getPitch() + " id=" + n.getIdentifier()
                + " behavior=" + n.getPlayBehavior().getClass().getSimpleName() + " sound=" + n.getSound().getMono().getLocation()
                + " " + noteState(n) + " rings=" + rings(n).size() + " pos=" + n.getX() + "," + n.getY();
            if (verbose || !rings(n).isEmpty() || (n.getRenderer() != null && n.getRenderer().noteAnimation.isPressed())) log(line);
            i++;
        }
    }

    private static void sample() {
        final Optional<InstrumentScreen> os = InstrumentScreen.getCurrentScreen();
        if (os.isPresent()) {
            int i = 0;
            for (NoteButton n : os.get().notes()) {
                final String st = noteState(n);
                final String prev = prevState.put(n, st);
                if (!st.equals(prev) && prev != null) log("NOTE n" + i + " " + st);
                for (Object ring : rings(n)) {
                    if (seenRings.add(ring)) log("RING n" + i + " " + ringDesc(ring));
                }
                i++;
            }
        }
        for (SoundInstance s : trackedSounds) {
            final boolean act = MC.getSoundManager().isActive(s);
            final Boolean prev = soundActive.put(s, act);
            if (prev == null || prev != act) log("SOUND " + (act ? "active " : "inactive ") + s.getLocation() + " " + s.getClass().getSimpleName());
        }
    }
}
