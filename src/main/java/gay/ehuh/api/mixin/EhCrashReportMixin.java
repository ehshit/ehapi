package gay.ehuh.api.mixin;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModDependency;
import net.minecraft.util.crash.CrashReport;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Mixin(CrashReport.class)
public abstract class EhCrashReportMixin {
    private static final String API_ID = "eh_api";
    private static final String API_PACKAGE = "gay.ehuh.api";

    @Unique
    private boolean ehApi$noted;

    @Inject(
        method = "addDetails(Ljava/lang/StringBuilder;)V",
        at = @At("HEAD"),
        require = 0
    )
    private void ehApi$friendlyNote(StringBuilder out, CallbackInfo ci) {
        if (ehApi$noted) {
            return;
        }
        ehApi$noted = true;
        try {
            CrashReport report = (CrashReport) (Object) this;
            Throwable boom = report.getCause();
            if (boom instanceof OutOfMemoryError) {
                return;
            }
            var section = report.addElement("Eh's API");
            section.add("note", ehApi$buildNote(boom));
        } catch (Throwable ignored) {
            // never make an existing crash worse
        }
    }

    @Unique
    private static String ehApi$buildNote(Throwable boom) {
        List<String> leaners = new ArrayList<>();
        try {
            for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
                if (mod.getMetadata().getId().equals(API_ID)) {
                    continue;
                }
                for (ModDependency dep : mod.getMetadata().getDependencies()) {
                    if (dep.getModId().equals(API_ID)) {
                        leaners.add(mod.getMetadata().getName() + " " + mod.getMetadata().getVersion().getFriendlyString());
                        break;
                    }
                }
            }
            leaners.sort(Comparator.naturalOrder());
        } catch (Throwable ignored) {
        }

        StringBuilder text = new StringBuilder();
        text.append("Hi! Something went wrong and we are, prob not suprised about it\n\n");
        text.append("Mods that lean on Eh's API:\n\n");
        if (leaners.isEmpty()) {
            text.append("- nobody, so this one is prob not ours to fix\n");
        } else {
            for (String mod : leaners) {
                text.append("- ").append(mod).append('\n');
            }
        }

        text.append("\nWhat happened on those:\n\n");
        text.append(ehApi$describe(boom)).append('\n');

        StackTraceElement apiFrame = ehApi$findApiFrame(boom);
        String modBlame = ehApi$findModBlame(boom);
        boolean touched = apiFrame != null || modBlame != null;

        String suggestion = ehApi$suggest(boom, touched);
        if (suggestion != null) {
            text.append("\nProb what's up:\n\n").append(suggestion).append('\n');
        }

        String hint = ehApi$hint(apiFrame, modBlame);
        if (hint != null) {
            text.append("\nProb forgot something like this:\n\n").append(hint).append('\n');
        }

        if (apiFrame != null) {
            text.append("\nThis one actually went through Eh's API at ")
                .append(ehApi$frame(apiFrame))
                .append('\n');
            text.append("Try updating Eh's API and the mods above so the versions match, if it still explodes after that, hand that line to the mod author.\n");
        } else if (modBlame != null) {
            text.append("\n").append(modBlame).append('\n');
            text.append("Try updating that mod and Eh's API so the versions match, if it still explodes after that, hand that line to the mod author.\n");
        }

        text.append("\nIf this is related to the mod, report it to the mod's author, otherwise if it is just an OS issue you can ignore it and continue with your thingies");
        return text.toString();
    }

    @Unique
    private static String ehApi$hint(StackTraceElement apiFrame, String modBlame) {
        String id = ehApi$identifierCall();

        if (apiFrame != null) {
            String where = apiFrame.getClassName();
            if (where.contains(".window.")) {
                return "You didn't set/clear the title or icon right (null path, missing file, or broken png bytes)\n\n"
                    + "Add this:\n\n"
                    + "  GameTitle.set(\"my cool title\");\n"
                    + "  GameIcon.set(Path.of(\"icon.png\"));\n"
                    + "  GameIcon.setPng(myPngBytes); // if you already have bytes\n"
                    + "  GameTitle.clear(); // back to vanilla";
            }
            if (where.contains(".panorama.")) {
                return "You didn't register a usable panorama (folder with panorama_0.png .. panorama_5.png), or your provider returned a broken id\n\n"
                    + "Add this:\n\n"
                    + "  PanoramaApi.register(ctx -> " + id + "(\"mymod\", \"textures/gui/title/background/my_panorama/panorama\"));";
            }
            if (where.contains(".calendar.")) {
                return "You didn't register the custom event (or you hooked an id you never registered).\n\n"
                    + "Add this:\n\n"
                    + "  var party = SeasonEvent.onDatesEvent(\"mymod:party\", \"Party\", 50, MonthDay.of(12, 23));\n"
                    + "  SeasonEvent.registerEvent(party);\n"
                    + "  SeasonEvent.hookEvent(\"mymod:party\", state -> { /* stuff */ });";
            }
            if (where.contains(".cubemap.")) {
                return "You didn't give a valid cubemap face (index must be 0..5, and base_0.png .. base_5.png all have to exist)\n\n"
                    + "Add this:\n\n"
                    + "  CubemapApi.faceIds(" + id + "(\"mymod\", \"textures/gui/title/background/my_panorama\"));";
            }
        }

        if (modBlame != null) {
            return "You used stuff before registering it, or touched window/screen stuff too early\n\n"
                + "Add this in onInitializeClient, before anything reads it:\n\n"
                + "  SeasonEvent.registerEvent(myEvent);\n"
                + "  PanoramaApi.register(myProvider);\n"
                + "  GameTitle.set(\"my cool title\");";
        }

        return null;
    }

    @Unique
    private static String ehApi$identifierCall() {
        try {
            String[] parts = FabricLoader.getInstance().getRawGameVersion().split("[^0-9.]+")[0].split("\\.");
            int major = Integer.parseInt(parts[0]);
            int minor = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
            boolean modern = major > 1 || (major == 1 && minor >= 26);
            return modern ? "Identifier.fromNamespaceAndPath" : "Identifier.of";
        } catch (Throwable ignored) {
            return "Identifier.fromNamespaceAndPath";
        }
    }

    @Unique
    private static String ehApi$suggest(Throwable boom, boolean touched) {
        if (boom == null) {
            return "no throwable, no clue, honestly kind of impressive.";
        }
        String name = boom.getClass().getName();
        String message = boom.getMessage() == null ? "" : boom.getMessage().toLowerCase(Locale.ROOT);

        if (boom instanceof UnsupportedClassVersionError) {
            return "your Java is older than the thing you're running, it built fine, but the JVM said no, bump Java to version 25 and try it again";
        }

        if (boom instanceof IncompatibleClassChangeError
            || boom instanceof NoClassDefFoundError
            || boom instanceof ClassNotFoundException) {
            return "something compiled against a method or class that just isn't there at runtime, update Eh's API and the mods above to matching versions for the same Minecraft version, then try again";
        }

        if (name.contains("Mixin")
            || message.contains("mixin")
            || ehApi$touches(boom, "org.spongepowered.asm.mixin")) {
            return "This usually that means a version mismatch, or two mods fighting over the same class, check the versions match, then tell the author with this report.";
        }

        if (touched) {
            if (boom instanceof NullPointerException) {
                return "something got handed a null where it expected a thingee (or the world was still half-loaded), update first, if it keeps happening, the line below is the receipt";
            }
            if (boom instanceof ClassCastException) {
                return "the wrong kind of thing got handed over, The API and the mod were built for different Minecraft versions!";
            }
            if (boom instanceof IllegalStateException) {
                return "something was in the wrong state when it got poked (too early, already closed, or the wrong thread) update both, and if it still happens, send the line below.";
            }
        }

        return null;
    }

    @Unique
    private static StackTraceElement ehApi$findApiFrame(Throwable boom) {
        Throwable current = boom;
        int depth = 0;
        while (current != null && depth++ < 8) {
            for (StackTraceElement element : current.getStackTrace()) {
                if (element.getClassName().startsWith(API_PACKAGE)) {
                    return element;
                }
            }
            current = current.getCause();
        }
        return null;
    }

    @Unique
    private static String ehApi$findModBlame(Throwable boom) {
        Throwable current = boom;
        int depth = 0;
        int examined = 0;
        while (current != null && depth++ < 8) {
            for (StackTraceElement element : current.getStackTrace()) {
                if (++examined > 60) {
                    return null;
                }
                ModContainer owner = ehApi$ownerOf(element.getClassName());
                if (owner != null) {
                    return "This one actually went through " + owner.getMetadata().getName() + " at " + ehApi$frame(element);
                }
            }
            current = current.getCause();
        }
        return null;
    }

    @Unique
    private static ModContainer ehApi$ownerOf(String className) {
        if (className.startsWith("java.")
            || className.startsWith("javax.")
            || className.startsWith("jdk.")
            || className.startsWith("sun.")
            || className.startsWith("com.mojang.")
            || className.startsWith("com.google.")
            || className.startsWith("com.sun.")
            || className.startsWith("org.lwjgl.")
            || className.startsWith("org.slf4j.")
            || className.startsWith("org.apache.")
            || className.startsWith("org.spongepowered.")
            || className.startsWith("org.objectweb.")
            || className.startsWith("net.minecraft.")
            || className.startsWith("net.fabricmc.")
            || className.startsWith("net.java.")
            || className.startsWith("io.netty.")
            || className.startsWith("it.unimi.")
            || className.startsWith("kotlin.")
            || className.startsWith("at.yawk.")
            || className.startsWith("oshi.")) {
            return null;
        }

        String resource = className.replace('.', '/') + ".class";
        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            String id = mod.getMetadata().getId();
            if (id.equals(API_ID) || id.equals("minecraft") || id.equals("java") || id.equals("fabricloader")) {
                continue;
            }
            try {
                if (mod.findPath(resource).isPresent()) {
                    return mod;
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    @Unique
    private static String ehApi$frame(StackTraceElement element) {
        StringBuilder frame = new StringBuilder();
        frame.append(element.getClassName()).append('.').append(element.getMethodName());
        String file = element.getFileName();
        if (file != null) {
            frame.append(" (").append(file);
            int line = element.getLineNumber();
            if (line >= 0) {
                frame.append(':').append(line);
            }
            frame.append(')');
        } else {
            frame.append(" (unknown file)");
        }
        return frame.toString();
    }

    @Unique
    private static String ehApi$describe(Throwable boom) {
        if (boom == null) {
            return "no idea, the report didn't even hand us a throwable :(";
        }
        StringBuilder sb = new StringBuilder(boom.getClass().getName());
        String message = boom.getMessage();
        if (message != null && !message.isBlank()) {
            sb.append(": ").append(message);
        }
        String text = sb.toString();
        if (text.length() > 400) {
            text = text.substring(0, 400) + "... (truncated)";
        }
        return text;
    }

    @Unique
    private static boolean ehApi$touches(Throwable boom, String packagePrefix) {
        Throwable current = boom;
        int depth = 0;
        while (current != null && depth++ < 8) {
            for (StackTraceElement element : current.getStackTrace()) {
                if (element.getClassName().startsWith(packagePrefix)) {
                    return true;
                }
            }
            current = current.getCause();
        }
        return false;
    }
}