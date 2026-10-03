package dev.hbop.resizablestacks;

import dev.hbop.resizablestacks.util.ModConfig;
import dev.hbop.resizablestacks.util.StackSizeHelper;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ResizableStacks implements ModInitializer {

    public static final String MOD_ID = "balancedstacksizes";
    @SuppressWarnings("unused")
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final ModConfig CONFIG = ModConfig.load();

    @Override
    public void onInitialize() {
        StackSizeHelper.initialize(CONFIG.stackSizes());
    }

    public static Identifier identifier(String id) {
        return Identifier.fromNamespaceAndPath(MOD_ID, id);
    }

    @SuppressWarnings("unused")
    public static void log(Object object) {
        if (object == null) LOGGER.info(null);
        else LOGGER.info(object.toString());
    }
}
