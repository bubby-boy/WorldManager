WorldManager source project

This is a Maven source project, not the finished plugin JAR.

Build settings:
- Java 25
- Maven
- Paper API 26.3

The compiled plugin file should be:
target/worldmanager-1.0.0.jar

After compiling, copy ONLY that compiled JAR into:
C:\workspace\Eagler-Server\plugins

Then restart Paper and check /plugins.

Commands:
- /worlds
- /worlds create <name>
- /worlds invite <player>     (stand in your own created world)
- /worlds inviteall           (stand in your own created world)
- /worlds uninvite <player>   (stand in your own created world)
- /worlds visit <worldname>
- /worlds list
- /worldadmin setlimit <player> <number>  (admin)

Important:
This is a basic starter plugin. World ownership and invitations are stored in memory
and reset when the server restarts. Since offline-mode servers do not authenticate
player identities, do not treat this plugin as secure access control for a public server.
