package dev.hbop.resizablestacks.util;

import dev.hbop.resizablestacks.ResizableStacks;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class StackSizeHelper {

    public static final int MAX_STACK_SIZE = Integer.MAX_VALUE - 1;
    private static volatile CompiledConfig compiledConfig = CompiledConfig.EMPTY;

    /**
     * Compiles configuration identifiers once during mod initialization. The
     * previous implementation reparsed every tag identifier and linearly
     * scanned every configured item whenever ItemStack#getMaxStackSize ran.
     */
    public static void initialize(Map<String, Integer> stackSizes) {
        Map<String, ItemRule> itemRules = new HashMap<>();
        List<TagRule> tagRules = new ArrayList<>();
        int order = 0;

        for (Map.Entry<String, Integer> entry : stackSizes.entrySet()) {
            String id = entry.getKey();
            int stackSize = entry.getValue();

            if (id.startsWith("#")) {
                Identifier tagId = Identifier.tryParse(id.substring(1));
                if (tagId == null) {
                    ResizableStacks.LOGGER.warn("Ignoring invalid item tag '{}' in stack-size config", id);
                } else {
                    tagRules.add(new TagRule(
                            TagKey.create(Registries.ITEM, tagId),
                            stackSize,
                            order
                    ));
                }
            } else {
                itemRules.put(id, new ItemRule(stackSize, order));
            }

            order++;
        }

        compiledConfig = new CompiledConfig(
                Collections.unmodifiableMap(itemRules),
                List.copyOf(tagRules)
        );
        ResizableStacks.LOGGER.info(
                "Compiled {} item and {} tag stack-size override(s)",
                itemRules.size(),
                tagRules.size()
        );
    }
    
    public static int getModifiedStackSize(ItemStack stack) {
        int stackSize = getRawModifiedStackSize(stack);
        if (stackSize <= 0) return -1;

        // Shulker boxes may be configured like any other item, but only empty
        // boxes are safe to stack. Their color remains part of the item ID, so
        // normal item-stack matching still keeps different colors separate.
        if (isNonEmptyShulkerBox(stack)) return 1;

        return Math.min(stackSize, MAX_STACK_SIZE);
    }

    private static boolean isNonEmptyShulkerBox(ItemStack stack) {
        if (!stack.typeHolder().is(ItemTags.SHULKER_BOXES)) return false;

        // Treat unresolved loot-table contents conservatively as non-empty.
        if (stack.has(DataComponents.CONTAINER_LOOT)) return true;

        ItemContainerContents contents = stack.getOrDefault(
                DataComponents.CONTAINER,
                ItemContainerContents.EMPTY
        );
        return contents.nonEmptyItems().iterator().hasNext();
    }
    
    private static int getRawModifiedStackSize(ItemStack stack) {
        CompiledConfig config = compiledConfig;
        ItemRule itemRule = config.itemRules().get(stack.typeHolder().getRegisteredName());

        // Preserve configuration order: a matching tag written before an
        // exact item rule still wins, just as it did in the original scan.
        for (TagRule tagRule : config.tagRules()) {
            if (itemRule != null && tagRule.order() > itemRule.order()) break;
            if (stack.typeHolder().is(tagRule.tag())) return tagRule.stackSize();
        }

        return itemRule == null ? -1 : itemRule.stackSize();
    }

    private record ItemRule(int stackSize, int order) {
    }

    private record TagRule(TagKey<Item> tag, int stackSize, int order) {
    }

    private record CompiledConfig(Map<String, ItemRule> itemRules, List<TagRule> tagRules) {
        private static final CompiledConfig EMPTY = new CompiledConfig(Map.of(), List.of());
    }
}
