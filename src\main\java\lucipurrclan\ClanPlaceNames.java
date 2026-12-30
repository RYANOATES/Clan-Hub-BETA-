package lucipurrclan;

final class ClanPlaceNames
{
    private static final Place[] PLACES = {
        new Place("Lumbridge", 3222, 3218, 75),
        new Place("Varrock", 3211, 3424, 100),
        new Place("Falador", 2965, 3378, 95),
        new Place("Draynor Village", 3093, 3244, 60),
        new Place("Al Kharid", 3293, 3174, 75),
        new Place("Edgeville", 3093, 3493, 65),
        new Place("Barbarian Village", 3082, 3419, 50),
        new Place("Port Sarim", 3026, 3217, 70),
        new Place("Rimmington", 2957, 3214, 55),
        new Place("Taverley", 2893, 3445, 80),
        new Place("Burthorpe", 2915, 3546, 75),
        new Place("Catherby", 2805, 3434, 70),
        new Place("Seers' Village", 2708, 3488, 75),
        new Place("Ardougne", 2657, 3307, 105),
        new Place("Yanille", 2605, 3093, 70),
        new Place("Karamja", 2905, 3100, 110),
        new Place("Brimhaven", 2779, 3185, 75),
        new Place("Shilo Village", 2869, 2954, 65),
        new Place("Canifis", 3494, 3489, 80),
        new Place("Mort'ton", 3486, 3286, 80),
        new Place("Slepe", 3693, 3318, 70),
        new Place("Prifddinas", 3257, 6073, 100),
        new Place("Fremennik Province", 2668, 3680, 120),
        new Place("Rellekka", 2661, 3650, 75),
        new Place("Kourend", 1620, 3700, 180),
        new Place("Mount Quidamortem", 1254, 3565, 90),
        new Place("Desert", 3270, 2950, 140)
    };

    private ClanPlaceNames() { }

    static String describe(ActiveParty.Member member)
    {
        return describe(member.world, member.x, member.y);
    }

    static String describe(Integer world, Integer x, Integer y)
    {
        if (x == null || y == null || world == null) return "Location not shared";
        Place nearest = null;
        long best = Long.MAX_VALUE;
        for (Place place : PLACES)
        {
            long dx = x - place.x;
            long dy = y - place.y;
            long distance = dx * dx + dy * dy;
            if (distance <= (long)place.radius * place.radius && distance < best)
            {
                nearest = place;
                best = distance;
            }
        }
        String area = nearest != null ? nearest.name : region(x, y);
        return area + " · World " + world;
    }

    private static String region(int x, int y)
    {
        if (y >= 3520 && x >= 2940 && x <= 3400) return "Wilderness";
        if (x < 2000 && y >= 3200) return "Great Kourend";
        if (x >= 3400 && y >= 3150) return "Morytania";
        if (x >= 2800 && x <= 3000 && y < 3200) return "Karamja";
        if (x >= 3150 && y < 3050) return "Kharidian Desert";
        if (x < 2800 && y >= 3200 && y < 3550) return "Kandarin";
        if (x >= 2800 && x < 3100 && y >= 3200 && y < 3550) return "Asgarnia";
        if (x >= 3100 && x < 3400 && y >= 3150 && y < 3550) return "Misthalin";
        return "Gielinor";
    }

    private static final class Place
    {
        final String name;
        final int x, y, radius;

        Place(String name, int x, int y, int radius)
        {
            this.name = name;
            this.x = x;
            this.y = y;
            this.radius = radius;
        }
    }
}
