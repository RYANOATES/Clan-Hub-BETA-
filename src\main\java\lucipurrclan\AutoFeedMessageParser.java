package lucipurrclan;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class AutoFeedMessageParser
{
    private static final Pattern CLUE_MILESTONE = Pattern.compile("^You have completed ([\\d,]+) (beginner|easy|medium|hard|elite|master) Treasure Trails?\\.?$", Pattern.CASE_INSENSITIVE);

    static final class Post
    {
        final String kind;
        final String message;
        Post(String kind, String message) { this.kind = kind; this.message = message; }
    }

    static Post parse(String message)
    {
        if (message == null) return null;
        String clean = message.replaceAll("<[^>]*>", "").trim();
        if (clean.startsWith("New item added to your collection log: "))
            return new Post("achievement", "Collection log: " + clean.substring(39).trim());
        if (clean.startsWith("Combat Achievement task completed: "))
            return new Post("achievement", clean);
        if (clean.startsWith("You have a funny feeling like you're being followed")
            || clean.startsWith("You have a funny feeling you would have been followed")
            || clean.startsWith("You feel something weird sneaking into your backpack"))
            return new Post("achievement", "Received a pet");
        Matcher clue = CLUE_MILESTONE.matcher(clean);
        if (clue.matches()) return new Post("clue", "Completed " + clue.group(1) + " " + clue.group(2) + " Treasure Trails");
        return null;
    }
}
