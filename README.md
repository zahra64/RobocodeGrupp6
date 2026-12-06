# RobocodeGrupp6

Grupp 6:s robotlag i Robocode. Alla robotar ärver `TeamRobot` och ligger i paketet `grupp6`.

## Lagets strategi

Vi spelar som ett lag som fokuserar på samma fiende.

- **Samma mål:** När en robot väljer en fiende skickar den fiendens namn till lagkamraterna med `broadcastMessage`. De andra tar emot namnet i `onMessageReceived` och anfaller samma fiende.
- **Aldrig eld mot egna:** Alla robotar kontrollerar `isTeammate` innan de skjuter.
- **Svåra att träffa:** Robotarna rör sig i sidled mot fienden och byter riktning när fienden skjuter.
- **Håll avstånd från väggen:** Robotarna kollar med `isNearWall()` och kör mot mitten innan de fastnar.

## Robotar

| Robot | Skriven av | Kort beskrivning |
|-------|------------|------------------|
| `Ali` | Ali Asgari | Radarlås, undanmanöver, förutsägande sikte och fiendelista |
| _(robotens namn)_ | _(namn)_ | _(beskrivning)_ |
| _(robotens namn)_ | _(namn)_ | _(beskrivning)_ |

## Ali

- **Radarlås:** Radarn snurrar tills den hittar en fiende och låser sig sedan på den (`lockRadarOn`).
- **Rörelse:** Roboten kör i 90 grader mot fienden. Om fiendens energi sjunker med 0,1 till 3 har den skjutit, och då byter roboten riktning (`enemyJustFired`).
- **Väggar:** `isNearWall()` returnerar `true` om roboten är närmare än 60 pixlar från en vägg. Då kör den mot mitten (`driveToCenter`). `onHitWall` gör samma sak om den ändå krockar.
- **Sikte:** `predictAimAngle` räknar ut var fienden kommer att vara när kulan når fram.
- **Byter siktmetod:** Roboten har tre siktmetoder: fienden fortsätter framåt, står still eller vänder. Efter tre missar i rad byter den till nästa metod (`onBulletMissed`). En träff nollställer räknaren (`onBulletHit`).
- **Skottstyrka:** `choosePower` väljer styrka efter avståndet: nära 3, mellan 2, långt bort 1. Med lite egen energi skjuter roboten svagt.
- **Minne:** `moveDirection`, `lastEnemyEnergy`, `timesHit`, `aimMode` och `missesInRow`. Efter fem träffar kör roboten längre sträckor.
- **Fiendelista:** Klassen `EnemyInfo` beskriver en fiende. Roboten sparar alla fiender i en `ArrayList` och väljer den närmaste som mål.

## Så här kör man

1. Installera Robocode i `C:\robocode`.
2. Öppna projektet i IntelliJ och bygg det (Ctrl + F9).
3. I Robocode: **Options → Preferences → Development Options** och lägg till mappen `out/production/RobocodeGrupp6`.
4. Starta en match med **Battle → New** och välj robotarna i paketet `grupp6`.
