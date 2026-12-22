package vn.address.text;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Bước 1 của pipeline: đưa mọi cách viết về cùng một dạng để so khớp. */
public final class VietnameseText {
    private static final Pattern MARKS = Pattern.compile("\\p{M}+");
    /** Giữ '/' và '-' vì chúng có nghĩa trong số nhà: 12/3, 45-47. */
    private static final Pattern SEPARATORS = Pattern.compile("[^a-z0-9/-]+");
    private static final Pattern SHORT_NUMBERED = Pattern.compile("([pq])(\\d{1,2})");
    private static final Pattern LEADING_ZERO = Pattern.compile("0+(\\d+)");

    private static final Map<String, String> ABBREVIATIONS = Map.of(
            "p", "phuong",
            "q", "quan",
            "tp", "thanh pho",
            "tx", "thi xa",
            "tt", "thi tran",
            "hcm", "ho chi minh",
            "tphcm", "thanh pho ho chi minh",
            "hn", "ha noi",
            "tphn", "thanh pho ha noi");

    private VietnameseText() {
    }

    public static String normalize(String input) {
        String ascii = MARKS.matcher(Normalizer.normalize(input, Normalizer.Form.NFD)).replaceAll("")
                .toLowerCase(Locale.ROOT)
                .replace('đ', 'd');

        List<String> words = new ArrayList<>();
        for (String token : SEPARATORS.split(ascii)) {
            if (token.isEmpty()) {
                continue;
            }
            Matcher numbered = SHORT_NUMBERED.matcher(token);
            if (numbered.matches()) {
                words.add(ABBREVIATIONS.get(numbered.group(1)));
                words.add(stripLeadingZeros(numbered.group(2)));
                continue;
            }
            String word = ABBREVIATIONS.getOrDefault(token, token);
            boolean afterUnitType = !words.isEmpty()
                    && (words.getLast().equals("phuong") || words.getLast().equals("quan"));
            words.add(afterUnitType ? stripLeadingZeros(word) : word);
        }
        return String.join(" ", words);
    }

    /** "Phường 05" và "Phường 5" là một. */
    private static String stripLeadingZeros(String word) {
        Matcher matcher = LEADING_ZERO.matcher(word);
        return matcher.matches() ? matcher.group(1) : word;
    }
}
