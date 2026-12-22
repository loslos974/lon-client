package com.example.examplemod.client.building;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

/** DonutSMP auction lore, amounts and control labels. Currency is stored in cents. */
public final class AuctionText {
    private static final String SMALL_CAPS = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘʀѕꜱᴛᴜᴠᴡʏᴢ";
    private static final String PLAIN = "abcdefghijklmnoprsstuvwyz";
    private static final Pattern STYLE = Pattern.compile("§.");
    private static final Pattern SPACES = Pattern.compile("\\s+");
    private static final String MONEY = "([0-9][0-9,]*(?:\\.[0-9]+)?)\\s*([kmb])?(?![a-z0-9.,])";
    private static final Pattern DOLLARS = Pattern.compile("\\$\\s*" + MONEY);
    private static final Pattern LABELLED = Pattern.compile("\\b(?:price|cost|total)\\s*[:=]\\s*" + MONEY);
    private static final Pattern PRICE_WORDS = Pattern.compile("\\b(?:price|cost|total|buy|purchase|pay)\\b");
    private static final Pattern NON_TOTAL = Pattern.compile("\\b(?:balance|wallet|bank|each|you have|unit price|per item|per unit|per block)\\b|/\\s*(?:item|unit|block)");
    private static final Pattern AFFIRMATIVE = Pattern.compile("^(?:confirm(?: (?:purchase|buy))?|buy(?: (?:now|item))?|purchase|yes(?:,? (?:buy|purchase))?)(?:\\s*[:!✓-].*)?$");

    private AuctionText() {}

    public static String normalize(String text) {
        String normalized = Normalizer.normalize(STYLE.matcher(text).replaceAll(""), Normalizer.Form.NFKC)
            .replace('\u00a0', ' ').toLowerCase(Locale.ROOT);
        StringBuilder plain = new StringBuilder(normalized.length());
        for (int i = 0; i < normalized.length(); i++) {
            char character = normalized.charAt(i);
            int mapped = SMALL_CAPS.indexOf(character);
            plain.append(mapped < 0 ? character : PLAIN.charAt(mapped));
        }
        return SPACES.matcher(plain).replaceAll(" ").strip();
    }

    static List<String> text(ItemStack stack) {
        List<String> lines = new ArrayList<>();
        lines.add(stack.getHoverName().getString());
        lines.addAll(lore(stack));
        return lines;
    }

    public static List<String> lore(ItemStack stack) {
        var lore = stack.get(DataComponents.LORE);
        return lore == null ? List.of() : lore.lines().stream().map(line -> line.getString()).toList();
    }

    public static long listingPrice(List<String> lore) {
        return price(lore.stream().filter(line -> PRICE_WORDS.matcher(normalize(line)).find()).toList());
    }

    static long price(List<String> lines) {
        long amount = -1;
        for (String line : lines) {
            String text = normalize(line);
            if (NON_TOTAL.matcher(text).find()) continue;
            boolean priceLabel = PRICE_WORDS.matcher(text).find();
            var dollars = DOLLARS.matcher(text);
            if (dollars.find() && (priceLabel || DOLLARS.matcher(text).matches())) {
                long candidate = cents(dollars.toMatchResult());
                if (candidate < 1 || dollars.find() || (amount > 0 && candidate != amount)) return -1;
                amount = candidate;
            } else {
                var labelled = LABELLED.matcher(text);
                if (!labelled.find()) continue;
                long candidate = cents(labelled.toMatchResult());
                if (candidate < 1 || labelled.find() || (amount > 0 && candidate != amount)) return -1;
                amount = candidate;
            }
        }
        return amount;
    }

    private static long cents(MatchResult amount) {
        try {
            return new BigDecimal(amount.group(1).replace(",", "")).movePointRight(switch (amount.group(2) == null ? "" : amount.group(2)) {
                case "k" -> 5;
                case "m" -> 8;
                case "b" -> 11;
                default -> 2;
            }).setScale(0, RoundingMode.CEILING).longValueExact();
        } catch (NumberFormatException | ArithmeticException invalid) {
            return -1;
        }
    }

    public static String money(long cents) {
        return "$" + BigDecimal.valueOf(cents, 2).stripTrailingZeros().toPlainString();
    }

    static boolean confirmTitle(String title) {
        return title.contains("confirm") || title.contains("buy") || title.contains("purchase");
    }

    static boolean affirmative(String label) {
        return AFFIRMATIVE.matcher(label).matches() || label.matches("^(?:confirm(?: purchase)?|buy|purchase)\\s+(?:for\\s+)?\\$.*$");
    }
}
