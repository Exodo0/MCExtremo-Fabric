import com.egologic.mcextremo.config.ModConfig;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.util.LinkedHashMap;
import java.util.Map;

/** Exercises the real config code with a small heap, without launching Minecraft or shaders. */
public final class ConfigTraversalCheck {
    public static void main(String[] args) throws Exception {
        var instanceField = ModConfig.class.getDeclaredField("instance");
        instanceField.setAccessible(true);
        Object previous = instanceField.get(null);
        try {
            ModConfig config = new ModConfig();
            instanceField.set(null, config);
            Map<String, String> expected = new LinkedHashMap<>();
            flattenJson("", new Gson().toJsonTree(config).getAsJsonObject(), expected);

            // Previously even a single call included instance.instance... and exhausted this heap.
            long started = System.nanoTime();
            for (int i = 0; i < 2000; i++) {
                Map<String, String> values = ModConfig.getAllConfig();
                require(values.equals(expected), "Only serialized settings must be exported");
            }
            long elapsedMs = (System.nanoTime() - started) / 1_000_000;
            require(!expected.isEmpty() && expected.size() <= 1024, "Snapshot fits the client entry limit");
            for (var entry : expected.entrySet()) {
                String path = entry.getKey();
                require(path.length() <= 128, "Snapshot path fits the protocol: " + path);
                require(entry.getValue().length() <= 2048, "Snapshot value fits the protocol: " + path);
                require(entry.getValue().equals(ModConfig.getConfigValue(path)), "Value round trip: " + path);
                require(ModConfig.getConfigValueType(path) != null, "Editor type: " + path);
            }

            for (String path : new String[] {"instance", "instance.vidas.defaultLives", "instance.instance",
                "vidas.", "vidas..defaultLives", ".vidas.defaultLives", "unknown", "vidas"}) {
                require(ModConfig.getConfigValue(path) == null, "Internal/invalid read rejected: " + path);
                require(ModConfig.getConfigValueType(path) == null, "Internal/invalid type rejected: " + path);
                require(!ModConfig.setConfigValue(path, "3").applied(), "Internal/invalid write rejected: " + path);
            }
            require(ModConfig.setConfigValue("vidas.defaultLives", "invalid").status()
                == ModConfig.ConfigChangeStatus.INVALID_VALUE, "Invalid numeric input rejected");
            require(config.vidas.defaultLives == 3, "Rejected edits leave active config intact");

            // A future cyclic section is skipped, while a shared section is still exported at both paths.
            instanceField.set(null, new CyclicConfig());
            Map<String, String> cyclic = ModConfig.getAllConfig();
            require(cyclic.size() == 5 && "7".equals(cyclic.get("sample")), "Cyclic section terminates");
            require("3".equals(cyclic.get("left.defaultLives"))
                && "3".equals(cyclic.get("right.defaultLives")), "Shared sections retain both paths");
            require(cyclic.keySet().stream().noneMatch(path -> path.startsWith("back")
                || path.equals("hidden") || path.equals("STATIC") || path.equals("constant")),
                "Cycles and internal fields are excluded");
            System.out.println("PASS: " + expected.size() + " settings, 2000 snapshots in " + elapsedMs
                + " ms, static paths rejected and cycles bounded (64 MiB heap).");
        } finally {
            instanceField.set(null, previous);
        }
    }

    private static void flattenJson(String prefix, JsonObject object, Map<String, String> result) {
        for (var entry : object.entrySet()) {
            String path = prefix.isEmpty() ? entry.getKey() : prefix + "." + entry.getKey();
            if (entry.getValue().isJsonObject()) flattenJson(path, entry.getValue().getAsJsonObject(), result);
            else result.put(path, entry.getValue().getAsString());
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static final class CyclicConfig extends ModConfig {
        public int sample = 7;
        public ModConfig back = this;
        public Vidas left = new Vidas();
        public Vidas right = left;
        private String hidden = "internal";
        public static String STATIC = "internal";
        public final String constant = "internal";
    }
}
