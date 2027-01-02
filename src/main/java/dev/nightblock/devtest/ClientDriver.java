package dev.nightblock.devtest;

import java.util.List;
import dev.nightblock.ClientHooks;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Development-only remote control for the test client: reads commands from nbdrive/in.txt, writes results to
 * nbdrive/out.log. Only started with -Dnightblock.debug=true and left out of the released jar.
 */
public final class ClientDriver {
    private ClientDriver() {}

    private static final Path DIR = FMLPaths.GAMEDIR.get().resolve("nbdrive");
    private static final Deque<String> queue = new ArrayDeque<>();
    private static int wait;
    private static int breakTicks;

    public static void init() {
        try {
            Files.createDirectories(DIR);
        } catch (IOException ignored) {}
        MinecraftForge.EVENT_BUS.addListener(ClientDriver::tick);
        log("driver loaded");
    }

    private static synchronized void log(String s) {
        try {
            Files.writeString(DIR.resolve("out.log"), s + "\n", StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) {}
    }

    private static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (breakTicks > 0 && mc.player != null && mc.gameMode != null) {
            breakTicks--;
            if (mc.hitResult instanceof BlockHitResult bhr && bhr.getType() == HitResult.Type.BLOCK) {
                mc.gameMode.continueDestroyBlock(bhr.getBlockPos(), bhr.getDirection());
                mc.player.swing(InteractionHand.MAIN_HAND);
            }
        }
        if (autofire && mc.player != null && mc.level != null && mc.screen == null) autofire(mc);
        if (rtimeUntil > 0 && mc.player != null) rtime(mc);
        if (wait > 0) {
            wait--;
            return;
        }
        if (queue.isEmpty()) {
            Path in = DIR.resolve("in.txt");
            if (Files.exists(in)) {
                try {
                    queue.addAll(Files.readAllLines(in, StandardCharsets.UTF_8));
                    Files.delete(in);
                } catch (IOException ignored) {}
            }
        }
        String line = queue.poll();
        if (line == null || line.isBlank()) return;
        try {
            run(mc, line.trim());
        } catch (Throwable t) {
            log("! " + line + " -> " + t);
        }
    }

    private static boolean autofire;
    private static long rtimeStart, rtimeUntil;
    private static String rtimeLast = "";

    /**
     * "rtime N" (Quickhands, 0.190.0): starts a reload and for N seconds logs, each time any of it changes, the ms since:
     * the synced reload state, the server's ammo in the gun, and the first-person animation each track is playing
     * ("name@progress", "/hold" once it has ended and holds its last frame).
     */
    private static void rtime(Minecraft mc) {
        long now = System.currentTimeMillis();
        if (now > rtimeUntil) {
            rtimeUntil = 0;
            log("  rtime end");
            return;
        }
        LocalPlayer p = mc.player;
        StringBuilder b = new StringBuilder();
        try {
            Object op = Class.forName("com.tacz.guns.api.entity.IGunOperator").getMethod("fromLivingEntity", LivingEntity.class).invoke(null, p);
            Object st = op.getClass().getMethod("getSynReloadState").invoke(op);
            b.append("sync=").append(st.getClass().getMethod("getStateType").invoke(st));
            IntegratedServer srv = mc.getSingleplayerServer();
            var sp = srv == null ? null : srv.getPlayerList().getPlayer(p.getUUID());
            net.minecraft.nbt.CompoundTag t = sp == null ? null : sp.getMainHandItem().getTag();
            if (t != null) b.append(" ammo=").append(t.getInt("GunCurrentAmmoCount")).append(t.getBoolean("HasBulletInBarrel") ? "+1" : "");
            Object disp = ((java.util.Optional<?>) Class.forName("com.tacz.guns.api.TimelessAPI").getMethod("getGunDisplay", ItemStack.class).invoke(null, p.getMainHandItem())).orElse(null);
            Object sm = disp == null ? null : disp.getClass().getMethod("getAnimationStateMachine").invoke(disp);
            Object ac = sm == null ? null : sm.getClass().getMethod("getAnimationController").invoke(sm);
            for (int track = 0; ac != null && track < 12; track++) {
                Object run;
                try {
                    run = ac.getClass().getMethod("getAnimation", int.class).invoke(ac, track);
                } catch (java.lang.reflect.InvocationTargetException ex) {
                    break;
                }
                if (run == null) continue;
                Object anim = run.getClass().getMethod("getAnimation").invoke(run);
                String name = (String) anim.getClass().getField("name").get(anim);
                boolean hold = (Boolean) run.getClass().getMethod("isHolding").invoke(run), stop = (Boolean) run.getClass().getMethod("isStopped").invoke(run);
                b.append(" t").append(track).append('=').append(name);
                if (name.startsWith("reload")) b.append(hold ? "/hold" : stop ? "/stop" : "");
            }
        } catch (ReflectiveOperationException | RuntimeException ex) {
            b.append(" ! ").append(ex);
        }
        String line = b.toString();
        if (!line.equals(rtimeLast)) log("  rt " + (now - rtimeStart) + "ms " + line);
        rtimeLast = line;
    }
    private static long shots, reloads;

    /**
     * The bench (BenchRun): each tick, face the nearest monster in sight within 40 blocks, aim at its middle, and pull the
     * real gun's trigger through TaCZ; reload when the magazine is empty. Standing still; perfect aim.
     */
    private static void autofire(Minecraft mc) {
        LocalPlayer p = mc.player;
        LivingEntity best = null;
        Vec3 eye = p.getEyePosition();
        for (Entity en : mc.level.entitiesForRendering()) {
            if (!(en instanceof LivingEntity le) || !(en instanceof net.minecraft.world.entity.monster.Enemy) || !le.isAlive() || en.distanceToSqr(p) > 40 * 40) continue;
            Vec3 mid = le.position().add(0, le.getBbHeight() * 0.5, 0);
            if (mc.level.clip(new net.minecraft.world.level.ClipContext(eye, mid, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE, p)).getType() != HitResult.Type.MISS) continue;
            if (best == null || en.distanceToSqr(p) < best.distanceToSqr(p)) best = le;
        }
        if (best == null) return;
        Vec3 to = best.position().add(0, best.getBbHeight() * 0.5, 0).subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)));
        p.setYRot(yaw);
        p.setXRot(pitch);
        p.yRotO = yaw;
        p.xRotO = pitch;
        if (archer(mc, p, Math.sqrt(to.x * to.x + to.z * to.z))) return;
        try {
            Class<?> op = Class.forName("com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator");
            Object o = op.getMethod("fromLocalPlayer", LocalPlayer.class).invoke(null, p);
            net.minecraft.nbt.CompoundTag t = p.getMainHandItem().getTag();
            if (t != null && t.getInt("GunCurrentAmmoCount") <= 0 && !t.getBoolean("HasBulletInBarrel")) {
                op.getMethod("reload").invoke(o);
                reloads++;
            } else if (String.valueOf(op.getMethod("shoot").invoke(o)).equals("SUCCESS")) {
                shots++;
            }
        } catch (ReflectiveOperationException ex) {
            log("  autofire failed: " + ex);
            autofire = false;
        }
    }

    /** Ticks of draw before a bow is let go (autofire): 20 is a full pull; less to try half-pulls. "bowdraw N". */
    private static int bowDraw = 20;

    /**
     * Autofire with a bow or crossbow (0.189.0, Archery), as fast as a player's hand can: the use key is held until the
     * bow is fully drawn (bowDraw) or the crossbow loaded, let go, and for a crossbow pressed again to shoot. The aim is
     * raised a little for the arrow's drop. Returns false for anything else, which autofire fires through TaCZ.
     */
    private static boolean archer(Minecraft mc, LocalPlayer p, double dist) {
        net.minecraft.world.item.ItemStack held = p.getMainHandItem();
        net.minecraft.client.KeyMapping use = mc.options.keyUse;
        if (!(held.getItem() instanceof net.minecraft.world.item.ProjectileWeaponItem)) return false;
        // An arrow falls about 0.05 of a block a tick and flies about 3 a tick fully drawn (3.15 from a crossbow, less
        // from a bow let go early): aim above by about how far it will fall.
        double speed = held.getItem() instanceof net.minecraft.world.item.BowItem ? 3.0 * net.minecraft.world.item.BowItem.getPowerForTime(bowDraw) : 3.15;
        double t = dist / Math.max(0.3, speed);
        p.setXRot(p.getXRot() - (float) Math.toDegrees(Math.atan2(0.025 * t * t, dist)));
        p.xRotO = p.getXRot();
        if (held.getItem() instanceof net.minecraft.world.item.BowItem) {
            if (p.isUsingItem() && p.getTicksUsingItem() >= bowDraw) {
                use.setDown(false);
                shots++;
            } else use.setDown(true);
            return true;
        }
        if (held.getItem() instanceof net.minecraft.world.item.CrossbowItem) {
            if (net.minecraft.world.item.CrossbowItem.isCharged(held)) {
                if (use.isDown() && !p.isUsingItem()) use.setDown(false);     // let go of the loading press first
                else if (!use.isDown()) {
                    use.setDown(true);                                         // the press that shoots
                    shots++;
                }
            } else if (p.isUsingItem() && p.getTicksUsingItem() >= net.minecraft.world.item.CrossbowItem.getChargeDuration(held)) {
                use.setDown(false);                                            // loaded: let go
                reloads++;
            } else use.setDown(true);                                          // hold to load
            return true;
        }
        return false;
    }

    private static void run(Minecraft mc, String line) throws Exception {
        String[] a = line.split(" ", 2);
        String arg = a.length > 1 ? a[1] : "";
        LocalPlayer p = mc.player;
        if (!a[0].equals("done") && !a[0].equals("wait")) log("> " + line);
        switch (a[0]) {
            case "wait" -> wait = Integer.parseInt(arg);
            case "done" -> log("DONE " + arg);
            case "quit" -> mc.tell(mc::stop);
            case "create" -> mc.tell(() -> CreateWorldScreen.openFresh(mc, new TitleScreen()));
            case "worldtype" -> {
                if (!(mc.screen instanceof CreateWorldScreen cws)) {
                    log("  not on the create world screen");
                    return;
                }
                WorldCreationUiState st = cws.getUiState();
                WorldCreationUiState.WorldTypeEntry pick = null;
                for (WorldCreationUiState.WorldTypeEntry en : st.getNormalPresetList()) {
                    String key = en.preset() == null ? "custom" : en.preset().unwrapKey().map(k -> k.location().toString()).orElse("?");
                    log("  world type: \"" + en.describePreset().getString() + "\" (" + key + ")");
                    if (key.contains(arg)) pick = en;
                }
                if (pick != null) {
                    st.setWorldType(pick);
                    st.setName("nbtest");
                    st.setAllowCheats(true);
                    log("  selected " + pick.describePreset().getString());
                }
            }
            case "tab" -> {
                for (Field f : CreateWorldScreen.class.getDeclaredFields()) {
                    if (f.getType() == TabNavigationBar.class) {
                        f.setAccessible(true);
                        ((TabNavigationBar) f.get(mc.screen)).selectTab(Integer.parseInt(arg), false);
                    }
                }
            }
            // What stands in the chat box, newest first.
            case "chat" -> {
                java.lang.reflect.Field f = net.minecraft.client.gui.components.ChatComponent.class.getDeclaredField("allMessages");
                f.setAccessible(true);
                List<?> l = (List<?>) f.get(mc.gui.getChat());
                log("  chat holds " + l.size());
                for (Object o : l) log("  chat: " + ((net.minecraft.client.GuiMessage) o).content().getString());
            }
            case "clearchat" -> mc.gui.getChat().clearMessages(true);
            case "widgets" -> {
                if (mc.screen == null) return;
                for (GuiEventListener c : mc.screen.children()) {
                    if (c instanceof AbstractWidget w) log("  [" + w.getClass().getSimpleName() + "] \"" + w.getMessage().getString() + "\" active=" + w.active);
                }
            }
            case "press" -> {
                Screen s = mc.screen;
                if (s == null) return;
                for (GuiEventListener c : s.children()) {
                    if (c instanceof AbstractWidget w && w.getMessage().getString().toLowerCase(Locale.ROOT).contains(arg.toLowerCase(Locale.ROOT))) {
                        log("  pressing \"" + w.getMessage().getString() + "\"");
                        mc.tell(() -> {
                            if (w instanceof Button b) b.onPress();
                            else w.onClick(w.getX() + 2, w.getY() + 2);
                        });
                        return;
                    }
                }
                log("  no widget matching " + arg);
            }
            case "load" -> mc.tell(() -> mc.createWorldOpenFlows().loadLevel(new TitleScreen(), arg));
            case "join" -> mc.tell(() -> net.minecraft.client.gui.screens.ConnectScreen.startConnecting(new TitleScreen(), mc,
                    net.minecraft.client.multiplayer.resolver.ServerAddress.parseString(arg),
                    new net.minecraft.client.multiplayer.ServerData("test", arg, false), false));
            // Opens the single-player world to LAN on the given port. The dev accounts are not real ones, so the
            // host stops checking them (a real "Open to LAN" keeps checking, and real accounts pass).
            case "lan" -> mc.tell(() -> {
                net.minecraft.client.server.IntegratedServer srv = mc.getSingleplayerServer();
                if (srv == null) {
                    log("  no single-player world is open");
                    return;
                }
                srv.setUsesAuthentication(false);
                log("  open to LAN -> " + srv.publishServer(net.minecraft.world.level.GameType.SURVIVAL, true, Integer.parseInt(arg)));
            });
            case "pause" -> mc.tell(() -> mc.pauseGame(false));
            case "closescreen" -> mc.tell(() -> {
                if (p != null && p.containerMenu != p.inventoryMenu) p.closeContainer();
                else mc.setScreen(null);
            });
            case "shot" -> Screenshot.grab(mc.gameDirectory, arg + ".png", mc.getMainRenderTarget(), c -> log("  " + c.getString()));
            case "server" -> {
                IntegratedServer s = mc.getSingleplayerServer();
                if (s == null) {
                    log("  no integrated server");
                    return;
                }
                s.execute(() -> {
                    CommandSource out = new CommandSource() {
                        @Override public void sendSystemMessage(Component c) { log("  " + c.getString()); }
                        @Override public boolean acceptsSuccess() { return true; }
                        @Override public boolean acceptsFailure() { return true; }
                        @Override public boolean shouldInformAdmins() { return false; }
                    };
                    CommandSourceStack src = new CommandSourceStack(out, Vec3.ZERO, Vec2.ZERO, s.overworld(), 4, "Driver", Component.literal("Driver"), s, null);
                    s.getCommands().performPrefixedCommand(src, arg);
                });
                wait = 3;
            }
            // Checks a bite of the Coil: "bite list", "bite mark cx,cz,level.. seconds", "bite snap", "bite diff".
            case "bite" -> {
                IntegratedServer s = mc.getSingleplayerServer();
                if (s != null) s.execute(() -> log("  " + dev.nightblock.SimRunBite.run(s, arg)));
                wait = 3;
            }
            case "cmd" -> p.connection.sendCommand(arg);
            case "look" -> {
                String[] v = arg.split(" ");
                p.setYRot(Float.parseFloat(v[0]));
                p.setXRot(Float.parseFloat(v[1]));
                p.yRotO = p.getYRot();
                p.xRotO = p.getXRot();
                p.setYHeadRot(p.getYRot());
            }
            // My body for this session: "body slim" or "body default" (outfits come for both).
            case "body" -> {
                java.lang.reflect.Method g = net.minecraft.client.player.AbstractClientPlayer.class.getDeclaredMethod("getPlayerInfo");
                g.setAccessible(true);
                Object info = g.invoke(p);
                java.lang.reflect.Field f = info.getClass().getDeclaredField("skinModel");
                f.setAccessible(true);
                f.set(info, arg);
                java.lang.reflect.Field tl = info.getClass().getDeclaredField("textureLocations");
                tl.setAccessible(true);
                @SuppressWarnings("unchecked") Map<Object, Object> skins = (Map<Object, Object>) tl.get(info);
                skins.put(com.mojang.authlib.minecraft.MinecraftProfileTexture.Type.SKIN, new net.minecraft.resources.ResourceLocation(
                        arg.equals("slim") ? "textures/entity/player/slim/alex.png" : "textures/entity/player/wide/steve.png"));
                log("  body=" + p.getModelName());
            }
            case "reload" -> mc.reloadResourcePacks();
            // Third person: 0 my own eyes, 1 from behind, 2 from the front.
            case "camera" -> mc.options.setCameraType(net.minecraft.client.CameraType.values()[Integer.parseInt(arg)]);
            case "slot" -> p.getInventory().selected = Integer.parseInt(arg);
            case "key" -> {
                String[] v = arg.split(" ");
                for (KeyMapping km : mc.options.keyMappings) {
                    if (km.getName().equals(v[0])) {
                        boolean down = v[1].equals("1");
                        km.setDown(down);
                        if (down) KeyMapping.click(km.getKey());
                    }
                }
            }
            // The inventory key, delivered through the game's own keyboard callback as GLFW would deliver it.
            case "invkey" -> {
                int key = mc.options.keyInventory.getKey().getValue();
                int action = arg.equals("1") ? GLFW.GLFW_PRESS : GLFW.GLFW_RELEASE;
                mc.tell(() -> mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), key, GLFW.glfwGetKeyScancode(key), action, 0));
            }
            // Any key, delivered through the game's own keyboard callback: rawkey <glfw key code> <1|0>
            // A mark of your own on the map, offset from where you stand by dx dz cells: mapmark <dx> <dz>
            case "mapmark" -> {
                String[] v = arg.split(" ");
                mc.tell(() -> dev.nightblock.MapClient.markNear(Double.parseDouble(v[0]), Double.parseDouble(v[1])));
            }
            case "rawkey" -> {
                String[] v = arg.split(" ");
                int key = Integer.parseInt(v[0]);
                int action = v[1].equals("1") ? GLFW.GLFW_PRESS : GLFW.GLFW_RELEASE;
                mc.tell(() -> mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), key, GLFW.glfwGetKeyScancode(key), action, 0));
            }
            case "mouse" -> {
                String[] v = arg.split(" ");
                Method m = MouseHandler.class.getDeclaredMethod("onPress", long.class, int.class, int.class, int.class);
                m.setAccessible(true);
                mc.tell(() -> {
                    try {
                        m.invoke(mc.mouseHandler, mc.getWindow().getWindow(), Integer.parseInt(v[0]), Integer.parseInt(v[1]), 0);
                    } catch (ReflectiveOperationException ex) {
                        log("! mouse " + ex);
                    }
                });
            }
            // Tells the game the cursor is there (in window pixels) without touching the real one; "scroll <n>" turns the wheel.
            case "cursor" -> {
                String[] v = arg.split(" ");
                for (int i = 0; i < 2; i++) {
                    java.lang.reflect.Field f = MouseHandler.class.getDeclaredField(i == 0 ? "xpos" : "ypos");
                    f.setAccessible(true);
                    f.setDouble(mc.mouseHandler, Double.parseDouble(v[i]));
                }
            }
            case "scroll" -> {
                if (mc.screen != null) mc.screen.mouseScrolled(mc.screen.width / 2.0, mc.screen.height / 2.0, Double.parseDouble(arg));
            }
            // One notch of the wheel in the world, as the game gets it: wheel <1|-1>
            case "wheel" -> {
                double d = Double.parseDouble(arg);
                if (!net.minecraftforge.client.ForgeHooksClient.onMouseScroll(mc.mouseHandler, d)) p.getInventory().swapPaint(d);
            }
            case "grab" -> mc.mouseHandler.grabMouse();
            case "ungrab" -> mc.mouseHandler.releaseMouse();
            // The window of a driven client never has focus, so the game would not let a held attack key dig.
            case "fakegrab" -> {
                java.lang.reflect.Field f = MouseHandler.class.getDeclaredField("mouseGrabbed");
                f.setAccessible(true);
                f.setBoolean(mc.mouseHandler, arg.equals("1"));
            }
            case "dig" -> {
                java.lang.reflect.Field f = net.minecraft.client.multiplayer.MultiPlayerGameMode.class.getDeclaredField("destroyProgress");
                f.setAccessible(true);
                log(String.format(Locale.ROOT, "  digging=%s progress=%.3f", mc.gameMode.isDestroying(), f.getFloat(mc.gameMode)));
            }
            case "focus" -> GLFW.glfwFocusWindow(mc.getWindow().getWindow());
            case "bowdraw" -> bowDraw = Integer.parseInt(arg);
            case "autofire" -> {
                autofire = arg.equals("on");
                if (!autofire) mc.options.keyUse.setDown(false);
                log("  autofire " + autofire + " shots=" + shots + " reloads=" + reloads);
            }
            // Turns to face the nearest monster (within 48 blocks), aiming at its middle.
            case "aimnear" -> {
                LivingEntity best = null;
                for (Entity en : mc.level.entitiesForRendering()) {
                    if (!(en instanceof LivingEntity le) || !(en instanceof net.minecraft.world.entity.monster.Enemy) || !le.isAlive()) continue;
                    if (best == null || en.distanceToSqr(p) < best.distanceToSqr(p)) best = le;
                }
                if (best == null || best.distanceToSqr(p) > 48 * 48) {
                    log("  no monster near");
                } else {
                    Vec3 to = best.position().add(0, best.getBbHeight() * 0.5, 0).subtract(p.getEyePosition());
                    float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
                    float pitch = (float) -Math.toDegrees(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)));
                    p.setYRot(yaw);
                    p.setXRot(pitch);
                    p.yRotO = yaw;
                    p.xRotO = pitch;
                    log(String.format(Locale.ROOT, "  aiming at %s (hp %.0f) %.1f blocks away", best.getName().getString(), best.getHealth(), Math.sqrt(best.distanceToSqr(p))));
                }
            }
            // TaCZ jam (0.106.0): "resync" makes TaCZ agree a new clock with this player, as lag does online;
            // "info" logs the server's clocks and the held gun's rounds; "guardoff" stops Nightblock's jam guard.
            // A stuck trigger on this game (TaczUnstick, 0.140.0): TaCZ's "shot recorded" flag left false.
            case "cjam" -> {
                try {
                    for (java.lang.reflect.Field f : LocalPlayer.class.getDeclaredFields()) {
                        if (!f.getType().getName().endsWith("LocalPlayerDataHolder")) continue;
                        f.setAccessible(true);
                        Object d = f.get(p);
                        if (arg.equals("future")) d.getClass().getField("clientShootTimestamp").setLong(d, System.currentTimeMillis() + 600000L);
                        else d.getClass().getField("isShootRecorded").setBoolean(d, false);
                        log("  client trigger jammed, last shot " + d.getClass().getField("clientShootTimestamp").getLong(d));
                    }
                } catch (ReflectiveOperationException ex) {
                    log("  cjam failed: " + ex);
                }
            }
            // Lobber crater (0.140.0): "tcrater x y z" blows a crater there with the nearest Sentry and lists the 3x3x3 left.
            case "tcrater" -> {
                IntegratedServer srv = mc.getSingleplayerServer();
                String[] v = arg.split(" ");
                net.minecraft.core.BlockPos c = new net.minecraft.core.BlockPos(Integer.parseInt(v[0]), Integer.parseInt(v[1]), Integer.parseInt(v[2]));
                srv.execute(() -> {
                    try {
                        net.minecraft.server.level.ServerLevel lv = srv.getPlayerList().getPlayer(p.getUUID()).serverLevel();
                        var list = lv.getEntitiesOfClass(dev.nightblock.ModMobs.Sentry.class, new net.minecraft.world.phys.AABB(c).inflate(20000));
                        if (list.isEmpty()) { log("  no sentry"); return; }
                        java.lang.reflect.Method m = dev.nightblock.ModMobs.Sentry.class.getDeclaredMethod("crater", net.minecraft.server.level.ServerLevel.class, net.minecraft.core.BlockPos.class);
                        m.setAccessible(true);
                        m.invoke(list.get(0), lv, c);
                        StringBuilder b = new StringBuilder();
                        for (net.minecraft.core.BlockPos q : net.minecraft.core.BlockPos.betweenClosed(c.offset(-1, -1, -1), c.offset(1, 1, 1)))
                            b.append(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(lv.getBlockState(q).getBlock()).getPath()).append(' ');
                        log("  left: " + b);
                    } catch (ReflectiveOperationException ex) {
                        log("  tcrater failed: " + ex);
                    }
                });
            }
            case "tjam" -> {
                IntegratedServer srv = mc.getSingleplayerServer();
                net.minecraft.server.level.ServerPlayer sp = srv.getPlayerList().getPlayer(p.getUUID());
                srv.execute(() -> {
                    try {
                        switch (arg) {
                            case "resync" -> {
                                Object ch = Class.forName("com.tacz.guns.network.NetworkHandler").getField("CHANNEL").get(null);
                                Object msg = Class.forName("com.tacz.guns.network.message.ServerMessageSyncBaseTimestamp").getConstructor().newInstance();
                                Object target = net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> sp);
                                ch.getClass().getMethod("send", net.minecraftforge.network.PacketDistributor.PacketTarget.class, Object.class).invoke(ch, target, msg);
                                log("  resync sent");
                            }
                            case "guardoff" -> {
                                java.lang.reflect.Field f = Class.forName("dev.nightblock.TaczJam").getDeclaredField("broken");
                                f.setAccessible(true);
                                f.setBoolean(null, true);
                                log("  jam guard off");
                            }
                            default -> {
                                Object op = Class.forName("com.tacz.guns.api.entity.IGunOperator").getMethod("fromLivingEntity", LivingEntity.class).invoke(null, sp);
                                Object d = op.getClass().getMethod("getDataHolder").invoke(op);
                                long base = d.getClass().getField("baseTimestamp").getLong(d), shot = d.getClass().getField("shootTimestamp").getLong(d);
                                net.minecraft.nbt.CompoundTag t = sp.getMainHandItem().getTag();
                                log("  server clock " + (System.currentTimeMillis() - base) + " last shot " + shot + " rounds " + (t == null ? -1 : t.getInt("GunCurrentAmmoCount")));
                            }
                        }
                    } catch (ReflectiveOperationException ex) {
                        log("  tjam failed: " + ex);
                    }
                });
            }
            // Bomber blast (0.112.0): "tblast <x> <y> <z> <front block> <back block>" builds a wall 3 thick along +x
            // (first layer of the front block, then two of the back), 3x3 across, marks it as players' blocks, sets
            // off a Bomber's blast 1.5 blocks in front of it and logs what is left of each layer (of 9).
            case "tblast" -> {
                String[] v = arg.split(" ");
                IntegratedServer srv = mc.getSingleplayerServer();
                srv.execute(() -> {
                    try {
                        net.minecraft.server.level.ServerLevel lv = srv.overworld();
                        int x = Integer.parseInt(v[0]), y = Integer.parseInt(v[1]), z = Integer.parseInt(v[2]);
                        net.minecraft.world.level.block.state.BlockState front = BuiltInRegistries.BLOCK.get(new net.minecraft.resources.ResourceLocation(v[3])).defaultBlockState();
                        net.minecraft.world.level.block.state.BlockState back = BuiltInRegistries.BLOCK.get(new net.minecraft.resources.ResourceLocation(v[4])).defaultBlockState();
                        dev.nightblock.GameState gs = dev.nightblock.GameState.get(srv);
                        for (int dx = 0; dx < 3; dx++) for (int dy = 0; dy < 3; dy++) for (int dz = -1; dz <= 1; dz++) {
                            net.minecraft.core.BlockPos bp = new net.minecraft.core.BlockPos(x + dx, y + dy, z + dz);
                            lv.setBlock(bp, dx == 0 ? front : back, 3);
                            gs.placedBlocks.add(bp.asLong());
                        }
                        Method blast = Class.forName("dev.nightblock.Placed").getDeclaredMethod("blast", net.minecraft.server.level.ServerLevel.class, Vec3.class, double.class, double.class);
                        blast.setAccessible(true);
                        Object n = blast.invoke(null, lv, new Vec3(x - 1.0, y + 1.5, z + 0.5), dev.nightblock.NbConfig.settings.bomberBlockRadius, dev.nightblock.NbConfig.settings.bomberBlastPower);
                        StringBuilder sb = new StringBuilder("  broke " + n + "; left per layer:");
                        for (int dx = 0; dx < 3; dx++) {
                            int left = 0;
                            for (int dy = 0; dy < 3; dy++) for (int dz = -1; dz <= 1; dz++) if (!lv.getBlockState(new net.minecraft.core.BlockPos(x + dx, y + dy, z + dz)).isAir()) left++;
                            sb.append(" ").append(left);
                        }
                        log(sb.toString());
                    } catch (ReflectiveOperationException | RuntimeException ex) {
                        log("  tblast failed: " + ex);
                    }
                });
            }
            // "bigprop <name> <x> <y> <z> <facing>": puts a big prop down as the islands do (Props.placeBig).
            case "bigprop" -> {
                String[] v = arg.split(" ");
                IntegratedServer srv = mc.getSingleplayerServer();
                srv.execute(() -> {
                    try {
                        Method place = Class.forName("dev.nightblock.Props").getDeclaredMethod("placeBig", net.minecraft.server.level.ServerLevel.class,
                                net.minecraft.core.BlockPos.class, String.class, net.minecraft.core.Direction.class);
                        place.setAccessible(true);
                        log("  bigprop -> " + place.invoke(null, srv.overworld(), new net.minecraft.core.BlockPos(Integer.parseInt(v[1]), Integer.parseInt(v[2]), Integer.parseInt(v[3])),
                                v[0], net.minecraft.core.Direction.byName(v[4])));
                    } catch (ReflectiveOperationException | RuntimeException ex) {
                        log("  bigprop failed: " + ex);
                    }
                });
            }
            // "copyturn <x> <y> <z> <size> <tx> <ty> <tz> <quarter turns>": copies a size-wide cube into a structure
            // template and puts it down turned, as Destinations puts a saved build down.
            case "copyturn" -> {
                String[] v = arg.split(" ");
                IntegratedServer srv = mc.getSingleplayerServer();
                srv.execute(() -> {
                    try {
                        net.minecraft.server.level.ServerLevel lv = srv.overworld();
                        int n = Integer.parseInt(v[3]);
                        var t = new net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate();
                        t.fillFromWorld(lv, new net.minecraft.core.BlockPos(Integer.parseInt(v[0]), Integer.parseInt(v[1]), Integer.parseInt(v[2])),
                                new net.minecraft.core.Vec3i(n, n, n), false, null);
                        net.minecraft.core.BlockPos to = new net.minecraft.core.BlockPos(Integer.parseInt(v[4]), Integer.parseInt(v[5]), Integer.parseInt(v[6]));
                        t.placeInWorld(lv, to, to, new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings()
                                .setIgnoreEntities(true).setRotation(net.minecraft.world.level.block.Rotation.values()[Integer.parseInt(v[7]) & 3]), lv.random, 2);
                        log("  copyturn done");
                    } catch (RuntimeException ex) {
                        log("  copyturn failed: " + ex);
                    }
                });
            }
            // "theat <slot> [heat locked]": reads (or sets) the heat of the gun in that pocket on the server (0.117.0).
            case "theat" -> {
                String[] v = arg.split(" ");
                IntegratedServer srv = mc.getSingleplayerServer();
                java.util.UUID id = p.getUUID();
                srv.execute(() -> {
                    try {
                        net.minecraft.world.item.ItemStack st = srv.getPlayerList().getPlayer(id).getInventory().getItem(Integer.parseInt(v[0]));
                        Class<?> ig = Class.forName("com.tacz.guns.api.item.IGun");
                        Object g = ig.getMethod("getIGunOrNull", net.minecraft.world.item.ItemStack.class).invoke(null, st);
                        if (v.length > 2) {
                            ig.getMethod("setHeatAmount", net.minecraft.world.item.ItemStack.class, float.class).invoke(g, st, Float.parseFloat(v[1]));
                            ig.getMethod("setOverheatLocked", net.minecraft.world.item.ItemStack.class, boolean.class).invoke(g, st, Boolean.parseBoolean(v[2]));
                        }
                        log("  heat=" + ig.getMethod("getHeatAmount", net.minecraft.world.item.ItemStack.class).invoke(g, st)
                                + " locked=" + ig.getMethod("isOverheatLocked", net.minecraft.world.item.ItemStack.class).invoke(g, st)
                                + " hasHeat=" + ig.getMethod("hasHeatData", net.minecraft.world.item.ItemStack.class).invoke(g, st));
                    } catch (ReflectiveOperationException | RuntimeException ex) {
                        log("  theat failed: " + ex);
                    }
                });
            }
            // "perk <id>": buys that perk for this player as a perk machine does (emeralds needed) (0.117.0).
            case "perk" -> {
                IntegratedServer srv = mc.getSingleplayerServer();
                java.util.UUID id = p.getUUID();
                srv.execute(() -> {
                    try {
                        Method buy = Class.forName("dev.nightblock.Menus").getDeclaredMethod("buyPerk", net.minecraft.server.level.ServerPlayer.class, String.class);
                        buy.setAccessible(true);
                        log("  perk " + arg + " -> " + buy.invoke(null, srv.getPlayerList().getPlayer(id), arg));
                    } catch (ReflectiveOperationException | RuntimeException ex) {
                        log("  perk failed: " + ex);
                    }
                });
            }
            // "smith": opens the Gunsmith's screen for this player, as F on the bench does (0.114.0).
            case "smith" -> {
                IntegratedServer srv = mc.getSingleplayerServer();
                java.util.UUID id = p.getUUID();
                srv.execute(() -> {
                    try {
                        Method open = Class.forName("dev.nightblock.Gunsmith").getDeclaredMethod("open", net.minecraft.server.level.ServerPlayer.class);
                        open.setAccessible(true);
                        open.invoke(null, srv.getPlayerList().getPlayer(id));
                    } catch (ReflectiveOperationException | RuntimeException ex) {
                        log("  smith failed: " + ex);
                    }
                });
            }
            case "rtime" -> {
                Class<?> op = Class.forName("com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator");
                Object o = op.getMethod("fromLocalPlayer", LocalPlayer.class).invoke(null, p);
                rtimeLast = "";
                rtimeStart = System.currentTimeMillis();
                rtimeUntil = rtimeStart + (long) (Double.parseDouble(arg.isBlank() ? "6" : arg) * 1000);
                log("  rtime start, Quickhands speed for this gun=" + dev.nightblock.Quickhands.clientSpeed(p.getMainHandItem()));
                op.getMethod("reload").invoke(o);
            }
            case "tacz" -> {
                Class<?> op = Class.forName("com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator");
                Object o = op.getMethod("fromLocalPlayer", LocalPlayer.class).invoke(null, p);
                switch (arg) {
                    case "shoot" -> log("  shoot -> " + op.getMethod("shoot").invoke(o));
                    case "reload" -> op.getMethod("reload").invoke(o);
                    // What the server itself says to a shot, and why not (0.134.0).
                    case "server" -> {
                        net.minecraft.server.MinecraftServer sv = mc.getSingleplayerServer();
                        sv.execute(() -> {
                            try {
                                var sp = sv.getPlayerList().getPlayers().get(0);
                                Class<?> so = Class.forName("com.tacz.guns.api.entity.IGunOperator");
                                Object on = so.getMethod("fromLivingEntity", net.minecraft.world.entity.LivingEntity.class).invoke(null, sp);
                                java.util.function.Supplier<Float> x = sp::getXRot, y = sp::getYRot;
                                log("  server shoot -> " + so.getMethod("shoot", java.util.function.Supplier.class, java.util.function.Supplier.class).invoke(on, x, y));
                            } catch (Exception e) {
                                log("  server shoot failed: " + e + " " + e.getCause());
                            }
                        });
                    }
                    case "aim1" -> op.getMethod("aim", boolean.class).invoke(o, true);
                    case "aim0" -> op.getMethod("aim", boolean.class).invoke(o, false);
                    default -> log("  ?");
                }
            }
            case "click" -> {
                String[] v = arg.split(" ");
                mc.gameMode.handleInventoryMouseClick(p.containerMenu.containerId, Integer.parseInt(v[0]), v.length > 1 ? Integer.parseInt(v[1]) : 0, ClickType.PICKUP, p);
            }
            // Shift-click a slot of the open menu: qclick <slot>
            case "qclick" -> mc.gameMode.handleInventoryMouseClick(p.containerMenu.containerId, Integer.parseInt(arg), 0, ClickType.QUICK_MOVE, p);
            // The gear slots (0.189.0) as the player's own game sees them, and the gear's state.
            case "gear" -> {
                StringBuilder b = new StringBuilder("  gear: " + dev.nightblock.GearClient.debugState() + " | slots");
                var m = p.inventoryMenu;
                for (int i = dev.nightblock.GearSlots.FIRST; i < m.slots.size(); i++) if (m.slots.get(i).hasItem() || i < dev.nightblock.GearSlots.FIRST + 2)
                    b.append(" ").append(i).append("=").append(m.slots.get(i).getItem()).append(m.slots.get(i).isActive() ? "" : "(hidden)");
                b.append(" | hand=").append(p.getMainHandItem()).append(" hotbar0-3=");
                for (int i = 0; i < 4; i++) b.append(p.getInventory().getItem(i)).append(",");
                log(b.toString());
            }
            case "break" -> breakTicks = Integer.parseInt(arg);
            case "type" -> { for (char ch : arg.toCharArray()) if (mc.screen != null) mc.screen.charTyped(ch, 0); }
            // What is sounding at this moment (0.115.0).
            case "playing" -> {
                java.lang.reflect.Field f = net.minecraft.client.sounds.SoundManager.class.getDeclaredField("soundEngine");
                f.setAccessible(true);
                Object engine = f.get(mc.getSoundManager());
                java.lang.reflect.Field g = engine.getClass().getDeclaredField("instanceToChannel");
                g.setAccessible(true);
                List<String> now = new java.util.ArrayList<>();
                for (Object o : ((java.util.Map<?, ?>) g.get(engine)).keySet()) {
                    String name = ((net.minecraft.client.resources.sounds.SoundInstance) o).getLocation().toString();
                    if (name.equals("tacz:gun")) {                                          // which gun sound, and is there a file behind it (0.133.0)
                        for (java.lang.reflect.Field h : o.getClass().getDeclaredFields()) {
                            h.setAccessible(true);
                            if (h.get(o) instanceof net.minecraft.resources.ResourceLocation id) name = "gun:" + id.getPath();
                        }
                        for (java.lang.reflect.Method h : o.getClass().getMethods()) if (h.getName().equals("getSoundBuffer") && h.getParameterCount() == 0 && h.invoke(o) == null) name += "(NO FILE)";
                    }
                    now.add(name);
                }
                log("  playing: " + now);
            }
            case "useitem" -> log("  useitem -> " + mc.gameMode.useItem(p, InteractionHand.MAIN_HAND));
            // "useat x y z": right-click that block's top, wherever you look.
            case "useat" -> {
                String[] v = arg.split(" ");
                net.minecraft.core.BlockPos bp = new net.minecraft.core.BlockPos(Integer.parseInt(v[0]), Integer.parseInt(v[1]), Integer.parseInt(v[2]));
                log("  useat -> " + mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND,
                        new BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(bp), net.minecraft.core.Direction.UP, bp, false)));
            }
            case "use" -> {
                if (mc.hitResult instanceof BlockHitResult bhr && bhr.getType() == HitResult.Type.BLOCK) {
                    log("  use -> " + mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, bhr));
                } else if (mc.hitResult instanceof EntityHitResult ehr) {
                    log("  use entity -> " + mc.gameMode.interact(p, ehr.getEntity(), InteractionHand.MAIN_HAND));
                } else log("  not looking at a block");
            }
            case "banner" -> { String[] b = arg.split(" ", 2); mc.tell(() -> dev.nightblock.Banner.show(Integer.parseInt(b[0]), b[1])); }
            case "state" -> state(mc);
            // Frame rate, for performance checks: "uncap" lifts the frame limit and vsync, "fps" logs the last second's count.
            case "uncap" -> mc.tell(() -> {
                mc.options.framerateLimit().set(260);
                mc.options.enableVsync().set(false);
                mc.getWindow().updateVsync(false);
            });
            // Tune the first-person knife: "tune rest 0 1 2 3 4 5" or "tune arm ..." (six numbers).
            case "knifepose" -> mc.tell(dev.nightblock.KnifePose::open);
            // Presses a button on the open screen by its label, e.g. "button Save".
            case "button" -> mc.tell(() -> {
                if (mc.screen == null) return;
                for (var w : mc.screen.children()) {
                    if (w instanceof net.minecraft.client.gui.components.AbstractButton b && b.getMessage().getString().equals(arg)) {
                        b.onPress();
                        log("  pressed " + arg);
                    }
                }
            });
            case "tune" -> {
                String[] t = arg.split(" ");
                float[] to = t[0].equals("arm") ? dev.nightblock.MeleeClient.ARM : dev.nightblock.MeleeClient.REST;
                for (int k = 0; k + 1 < t.length && k < to.length; k++) to[k] = Float.parseFloat(t[k + 1]);
                log("  tuned " + arg);
            }
            // Window size for performance checks, e.g. "size 1920 1080".
            // An outfit's answer to a moment of the night, now (OutfitLife): moment night|horde|dawn|kill|low|fall.
            case "moment" -> mc.tell(() -> dev.nightblock.OutfitLife.test(arg));
            case "size" -> { String[] wh = arg.split(" "); mc.tell(() -> GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), Integer.parseInt(wh[0]), Integer.parseInt(wh[1]))); }
            case "fps" -> log("  fps=" + mc.getFps() + " " + arg);
            // A client setting for this session only, e.g. "setting groundMist 0".
            case "setting" -> {
                String[] kv = arg.split(" ", 2);
                java.lang.reflect.Field f = dev.nightblock.NbConfig.Settings.class.getField(kv[0]);
                Object v = f.getType() == double.class ? Double.parseDouble(kv[1]) : f.getType() == int.class ? Integer.parseInt(kv[1])
                        : f.getType() == boolean.class ? Boolean.parseBoolean(kv[1]) : f.getType() == float.class ? Float.parseFloat(kv[1]) : kv[1];
                f.set(dev.nightblock.NbConfig.settings, v);
                log("  " + kv[0] + "=" + f.get(dev.nightblock.NbConfig.settings));
            }
            default -> log("  unknown command");
        }
    }

    private static String item(ItemStack s) {
        if (s.isEmpty()) return "empty";
        return BuiltInRegistries.ITEM.getKey(s.getItem()) + " x" + s.getCount() + " \"" + s.getHoverName().getString() + "\"";
    }

    private static void state(Minecraft mc) {
        LocalPlayer p = mc.player;
        Screen s = mc.screen;
        log("  screen=" + (s == null ? "none" : s.getClass().getSimpleName() + " \"" + s.getTitle().getString() + "\"")
                + " windowActive=" + mc.isWindowActive() + " mouseGrabbed=" + mc.mouseHandler.isMouseGrabbed()
                + " size=" + mc.getWindow().getWidth() + "x" + mc.getWindow().getHeight() + " " + ClientHooks.debugState());
        if (p == null || mc.level == null) return;
        log(String.format(Locale.ROOT, "  player pos=%.2f,%.2f,%.2f rot=%.0f,%.0f hp=%.1f/%.1f food=%d mode=%s slot=%d dayTime=%d",
                p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot(), p.getHealth(), p.getMaxHealth(), p.getFoodData().getFoodLevel(),
                mc.gameMode.getPlayerMode().getName(), p.getInventory().selected, mc.level.getDayTime() % 24000));
        ItemStack held = p.getMainHandItem();
        log("  held=" + item(held) + (held.hasTag() ? " " + held.getTag() : ""));
        StringBuilder inv = new StringBuilder("  inventory:");
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack st = p.getInventory().getItem(i);
            if (!st.isEmpty()) inv.append(" [").append(i).append("] ").append(item(st));
        }
        log(inv.toString());
        log("  emeralds=" + p.getInventory().countItem(Items.EMERALD));
        try {
            Field f = Gui.class.getDeclaredField("overlayMessageString");
            f.setAccessible(true);
            Field t = Gui.class.getDeclaredField("overlayMessageTime");
            t.setAccessible(true);
            Component c = (Component) f.get(mc.gui);
            log("  actionbar=" + (c == null || t.getInt(mc.gui) <= 0 ? "none" : "\"" + c.getString() + "\""));
        } catch (ReflectiveOperationException ex) {
            log("  actionbar=? " + ex);
        }
        HitResult hr = mc.hitResult;
        if (hr instanceof BlockHitResult b && hr.getType() == HitResult.Type.BLOCK) {
            log("  crosshair=block " + b.getBlockPos().toShortString() + " " + BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(b.getBlockPos()).getBlock()));
        } else if (hr instanceof EntityHitResult eh) {
            log("  crosshair=entity " + eh.getEntity().getName().getString());
        } else log("  crosshair=nothing");
        Map<String, Integer> near = new TreeMap<>();
        StringBuilder items = new StringBuilder();
        for (Entity en : mc.level.entitiesForRendering()) {
            if (en == p || en.distanceToSqr(p) > 40 * 40) continue;
            if (en instanceof ItemEntity ie) {
                items.append(String.format(Locale.ROOT, " %s@%.1f,%.2f,%.1f", ie.getItem().getHoverName().getString(), ie.getX(), ie.getY(), ie.getZ()));
            } else {
                String n = en.getName().getString() + (en instanceof LivingEntity le ? String.format(Locale.ROOT, "(hp %.0f)", le.getHealth()) : "");
                near.merge(n, 1, Integer::sum);
            }
        }
        log("  entities=" + near);
        log("  itemsOnGround=" + items);
        AbstractContainerMenu menu = p.containerMenu;
        if (menu != p.inventoryMenu) {
            StringBuilder sb = new StringBuilder("  menu:");
            int top = menu.slots.size() - 36;
            for (int i = 0; i < top; i++) {
                Slot sl = menu.slots.get(i);
                if (sl.hasItem() && !sl.getItem().getHoverName().getString().isBlank()) sb.append(" [").append(i).append("] ").append(sl.getItem().getHoverName().getString());
            }
            log(sb.toString());
            log("  cursor=" + item(menu.getCarried()));
        }
    }
}
