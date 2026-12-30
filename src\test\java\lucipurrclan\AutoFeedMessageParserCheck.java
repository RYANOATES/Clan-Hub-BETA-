package lucipurrclan;

public final class AutoFeedMessageParserCheck
{
    public static void main(String[] args)
    {
        expect("<col=ff0000>New item added to your collection log: Abyssal whip</col>", "achievement", "Collection log: Abyssal whip");
        expect("Combat Achievement task completed: Perfect Zulrah", "achievement", "Combat Achievement task completed: Perfect Zulrah");
        expect("You have a funny feeling like you're being followed.", "achievement", "Received a pet");
        expect("You have completed 25 hard Treasure Trails.", "clue", "Completed 25 hard Treasure Trails");
        if (AutoFeedMessageParser.parse("Someone says: New item added to your collection log: fake") != null)
            throw new AssertionError("Ordinary chat must not match");
        if (AutoFeedMessageParser.parse("You have completed this challenge scroll.") != null)
            throw new AssertionError("Clue steps must not be posted as completed clues");
    }

    private static void expect(String input, String kind, String message)
    {
        AutoFeedMessageParser.Post result = AutoFeedMessageParser.parse(input);
        if (result == null || !kind.equals(result.kind) || !message.equals(result.message))
            throw new AssertionError("Unexpected automatic feed post for: " + input);
    }
}
