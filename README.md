# Grupp 6 – Robocode

## Lagets strategi
- Vi skjuter aldrig på lagkamrater (isTeammate).
- Alla håller sig borta från väggarna och rör sig mot mitten.
- Skottstyrkan beror på avståndet: nära = starkt, långt bort = svagt.
- Varje robot har en egen roll så att laget blir svårt att förutsäga.

## Robotar
### Ali –<Fil>.java
Roll: ...

### Zahra – ZahrasRobot.java
Roll: Rör sig över hela planen och byter riktning när den blir träffad. siktar på fienden innan den skjuter och kör sedan i sidled så att den blir svårare att träffa.Skjuter hårt när fienden är nära och sparar energi när den själv har lite energi.

### Shaima – Shaima.java 
Roll: Roboten letar efter fiender med sin radar och försöker träffa dem genom att förutse deras rörelser.
Den väljer skottstyrka beroende på avståndet och sin egen energi. Den undviker också väggar, kulor och kollisioner.
Den känner igen sina lagkamrater och skjuter aldrig på dem.


### Markos - MarkosBot.java
Roll: Roboten rör sig och undviker väggar. Den letar efter fiender med sin radar och väljer skottstyrka beroende på avståndet. Den känner igen sina lagkamrater och skjuter aldrig på dem. När den blir träffad av kulor eller kolliderar med andra robotar ändrar den sitt beteende. Den kommer också ihåg hur många gånger den har blivit träffad och anpassar sin skottstyrka.
