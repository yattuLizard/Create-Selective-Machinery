package dev.yattu.createselectivemachinery.content;

import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.INamedIconOptions;
import com.simibubi.create.foundation.gui.AllIcons;

/**
 * How the Filtered Drill reads its filter.
 * <p>
 * {@code WHITELIST} must stay first: the mode is persisted by Create's
 * {@code ScrollValueBehaviour} as an ordinal, and drills saved before this option existed read back
 * as {@code 0}.
 */
public enum DrillFilterMode implements INamedIconOptions {
    WHITELIST(AllIcons.I_WHITELIST, "whitelist"),
    BLACKLIST(AllIcons.I_BLACKLIST, "blacklist");

    private final AllIcons icon;
    private final String translationKey;

    DrillFilterMode(AllIcons icon, String suffix) {
        this.icon = icon;
        this.translationKey = "create_selective_machinery.drill_mode." + suffix;
    }

    @Override
    public AllIcons getIcon() {
        return icon;
    }

    @Override
    public String getTranslationKey() {
        return translationKey;
    }
}
