# Clan Hub Beta

Clan Hub Beta connects RuneLite members to the clan service at `https://springgreen-dolphin-463860.hostingersite.com`.

## Current state

- Enter the clan invite code in plugin settings. The plugin registers your current player name once and stores a private member token in RuneLite settings.
- Presence and location sharing are separate opt-in settings and default off.
- The side panel shows connected members, their shared world and coordinates, and parties that can be created, joined, or left.
- While logged in, the plugin contacts the service roughly every 15 seconds. Presence is removed on logout, plugin shutdown, or when you turn it off. The server expires stale presence after 90 seconds.

The clan feed supports manual posts. **Share game events to clan feed** is off by default; enable it in plugin settings to automatically post your own valuable NPC and reward drops, clue casket openings, deaths, skill level-ups, combat achievements, collection log entries, and pet announcements. Separate settings control each kind and the minimum drop value. Reward and clue detection from chests or raids requires RuneLite's Loot Tracker plugin. Boss invites show the names and counts of members who accepted or declined. New invites can show a small flashing alert on the game screen while the client is running; **Show flashing invite alert** in settings can turn it off without hiding invites from the panel. Respond from the Invites panel.

**Drop of the week** shows the most valuable automatically recorded drops from the last seven days on the dashboard and Feed tab. The Feed tab can filter the top recorded drops by item or activity. Older manual posts do not have item values, so they are not included in the ranking.

Clan admins, creators, and developers see **Clan settings** beneath the main navigation. They can set the server-enforced minimum value for automatic drops, enable or disable automatic feed categories, choose how long boss invites last, and assign or remove the clan admin role. Party admin is separate and does not grant access to clan settings. Developer and creator roles cannot be changed from the panel. The clan threshold combines with each player's local drop threshold; the higher value applies.

Use **Preview features · local only** in the side panel to see sample invites, updates, drops, deaths, clues, and member/party details. The invite preview uses the alert setting and flashes on the game screen when enabled. Preview controls never post to the clan service.

The invite code is a shared bearer code, not proof of ownership of a RuneScape name. The first person to register a name keeps it until an administrator removes that server record. Do not enter Jagex credentials.

## Build

Use `gradlew.bat build` on Windows. The project targets Java 11 and resolves the current RuneLite client API from the official RuneLite Maven repository.
