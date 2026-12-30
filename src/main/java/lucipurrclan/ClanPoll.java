package lucipurrclan;

import java.util.List;

final class ClanPoll
{
    int id;
    String question;
    String creator;
    boolean closed;
    Integer myVote;
    List<Option> options;

    static final class Option
    {
        int id;
        String text;
        int votes;
    }
}
