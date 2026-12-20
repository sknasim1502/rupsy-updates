package com.myapp.autoreply;

import android.content.Context;
import java.util.List;

/** Asks the online AI (Gemini) for a reply. */
final class Brain {
    static String reply(Context c, String apiKey, String notes, boolean partner, boolean group,
                        String style, List<String[]> turns) throws Exception {
        if (apiKey.isEmpty()) throw new Exception("API key is empty");
        return Gemini.ask(apiKey, notes, partner, group, style, turns);
    }
}
