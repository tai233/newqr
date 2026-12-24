package com.factory.andon.web;

import java.util.List;
import java.util.Locale;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Component
class Flash {
    private static final int MAX_LISTED = 8;

    private final MessageSource ms;

    Flash(MessageSource ms) {
        this.ms = ms;
    }

    void ok(RedirectAttributes ra, Locale locale, String key, Object... args) {
        ra.addFlashAttribute("flash", ms.getMessage(key, args, locale));
    }

    void error(RedirectAttributes ra, Locale locale, String key, Object... args) {
        ra.addFlashAttribute("flashErr", ms.getMessage(key, args, locale));
    }

    void bulk(RedirectAttributes ra, Locale locale, String prefix, int added, List<String> skipped) {
        if (added > 0) ok(ra, locale, prefix + ".added", added);
        if (!skipped.isEmpty()) {
            String listed = String.join(", ", skipped.subList(0, Math.min(skipped.size(), MAX_LISTED)))
                + (skipped.size() > MAX_LISTED ? ", ..." : "");
            error(ra, locale, prefix + ".skipped", skipped.size(), listed);
        } else if (added == 0) {
            error(ra, locale, prefix + ".none");
        }
    }
}
