package org.unitedlands.skills;

import org.bukkit.configuration.file.FileConfiguration;
import org.unitedlands.classes.AbstractConfigMessageProvider;

public class MessageProvider extends AbstractConfigMessageProvider {
    public MessageProvider(FileConfiguration cfg) {
        super(cfg);
    }

    @Override
    public String get(String key) {
        String value = config.getString(key);
        return value != null ? value : "<missing: " + key + ">";
    }
}
