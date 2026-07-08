package com.miniexpansion;

import me.clip.placeholderapi.PlaceholderAPI;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.regex.Pattern;

/**
 * PlaceholderAPI expansion for MiniMessage-style formatting.
 * <p>
 * Usage: {@code %miniexpansion_<tags>_message%}
 * <p>
 * Nested placeholders must omit inner {@code %} signs — PlaceholderAPI terminates at the
 * first {@code %} inside a placeholder. Use {@code _player_name%} or {@code _{player_name}%},
 * not {@code _%%player_name%}.
 * <p>
 * Examples:
 * <ul>
 *   <li>{@code %miniexpansion_<gradient:#a8edea:#fed6e3:#ffffff>_this is a message%}</li>
 *   <li>{@code %miniexpansion_<gradient:#ff512f:#f09819:#ffd200>_player_name%}</li>
 *   <li>{@code %miniexpansion_<gradient:#f7971e:#ffd200:#fff1a8><b><u>_example message%}</li>
 * </ul>
 */
public class MiniExpansion extends PlaceholderExpansion {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();
    private static final String RESET_TAG = "<reset>";

    /** PAPI strips the opening {@code %} of nested placeholders (parses from {@code %} to {@code %}). */
    private static final Pattern TRUNCATED_OPEN_PERCENT = Pattern.compile("^[\\w.-]+%$");
    private static final Pattern TRUNCATED_CLOSE_PERCENT = Pattern.compile("^%[\\w.-]+$");

    @Override
    @NotNull
    public String getIdentifier() {
        return "miniexpansion";
    }

    @Override
    @NotNull
    public String getAuthor() {
        return "Gianluca";
    }

    @Override
    @NotNull
    public String getVersion() {
        return "1.0.3";
    }

    @Override
    @Nullable
    public String onRequest(@Nullable OfflinePlayer player, @NotNull String params) {
        ParsedInput parsed = parseParams(params);
        if (parsed == null) {
            return null;
        }

        String message = resolveNestedPlaceholders(player, parsed.message());
        String miniMessageInput = parsed.tags() + message + RESET_TAG;

        return LEGACY.serialize(MINI_MESSAGE.deserialize(miniMessageInput));
    }

    /**
     * Resolves nested PlaceholderAPI placeholders in the message segment.
     * <p>
     * PlaceholderAPI matches from {@code %} to the next {@code %}, so {@code _%player_name%} is
     * parsed as {@code _%} with {@code player_name%} left as literal text. Use {@code _player_name%}
     * or {@code _{player_name}%} instead; bare paths are auto-wrapped as {@code %path%}.
     */
    @NotNull
    static String resolveNestedPlaceholders(@Nullable OfflinePlayer player, @NotNull String message) {
        if (message.equals("%")) {
            return message;
        }

        if (!message.contains("%") && !message.contains("{") && !message.contains(" ")) {
            message = "%" + message + "%";
        } else {
            message = restoreTruncatedPercentPlaceholder(message);
        }

        message = PlaceholderAPI.setPlaceholders(player, message);
        message = PlaceholderAPI.setBracketPlaceholders(player, message);
        return message;
    }

    /**
     * Re-wraps placeholders that PlaceholderAPI truncated while parsing the outer placeholder.
     */
    @NotNull
    static String restoreTruncatedPercentPlaceholder(@NotNull String message) {
        if (TRUNCATED_OPEN_PERCENT.matcher(message).matches()) {
            return "%" + message;
        }
        if (TRUNCATED_CLOSE_PERCENT.matcher(message).matches()) {
            return message + "%";
        }
        return message;
    }

    /**
     * Splits {@code <tag1><tag2>_message} into tags and message.
     */
    @Nullable
    static ParsedInput parseParams(@NotNull String params) {
        if (params.isEmpty() || params.charAt(0) != '<') {
            return null;
        }

        int index = 0;
        StringBuilder tags = new StringBuilder();

        while (index < params.length() && params.charAt(index) == '<') {
            int close = params.indexOf('>', index);
            if (close == -1) {
                return null;
            }
            tags.append(params, index, close + 1);
            index = close + 1;
        }

        if (index >= params.length() || params.charAt(index) != '_') {
            return null;
        }

        return new ParsedInput(tags.toString(), params.substring(index + 1));
    }

    record ParsedInput(@NotNull String tags, @NotNull String message) {}
}
