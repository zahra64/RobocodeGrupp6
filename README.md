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

- **Radarlås:** Radarn snurrar tills den hittar en fiende och låser sig sedan på den (`lockRadarOn`). Med flera fiender snurrar radarn medan kanonen är varm och låser sig igen strax före skottet (`shouldLockRadar`), så att roboten ser alla fiender.
- **Rörelse:** Roboten kör i 90 grader mot fienden. Om fiendens energi sjunker med 0,1 till 3 har den skjutit, och då byter roboten riktning (`enemyJustFired`).
- **Väggar:** `isNearWall()` returnerar `true` om roboten är närmare än 60 pixlar från en vägg. Då kör den mot mitten (`driveToCenter`). `onHitWall` gör samma sak om den ändå krockar.
- **Sikte:** `predictAimAngle` räknar ut var fienden kommer att vara när kulan når fram. Den räknar också med hur mycket fienden svänger per tur (`enemyTurnRate`), så den träffar robotar som kör i cirkel.
- **Skjuter bara när kanonen siktar rätt:** Tillåtet fel är `atan(18 / avstånd)`, eftersom en robot är 36 pixlar bred.
- **Byter siktmetod:** Roboten har tre siktmetoder: fienden fortsätter framåt, står still eller vänder. Efter tre missar i rad byter den till nästa metod (`onBulletMissed`). En träff nollställer räknaren (`onBulletHit`).
- **Skottstyrka:** `choosePower` väljer styrka efter avståndet: nära 3, mellan 2, långt bort 1. Med lite egen energi skjuter roboten svagt. Den skjuter aldrig starkare än vad som behövs för att döda fienden (`powerToKill`) och aldrig bort all egen energi.
- **Minne:** `moveDirection`, `lastEnemyEnergy`, `timesHit`, `aimMode` och `missesInRow`. Efter fem träffar kör roboten längre sträckor.
- **Fiendelista:** Klassen `EnemyInfo` beskriver en fiende. Roboten sparar alla fiender i en `ArrayList` och väljer den närmaste som mål.
- **Lagkamrater i vägen:** Roboten sparar var lagkamraterna är (klassen `TeammateInfo` i en `ArrayList`). Står en lagkamrat mellan roboten och fienden skjuter den inte (`isTeammateInTheWay`).

### Utvecklingslogg för Ali

Roboten testades efter varje ändring mot Robocodes exempelrobotar (800 × 600, 10 rundor om inget annat anges). Procenten är Alis andel av matchens poäng.

| Version | Ändring | Resultat |
|---------|---------|----------|
| 0 | Grundrobot: kör fram och tillbaka, skjuter med styrka 1 | Walls 5 %, 0 vinster av 10 |
| 1 | Radarlås | Walls 6 %, 0 vinster. Roboten stod still och blev träffad |
| 2 | Rörelse i sidled, undanmanöver, `isNearWall()` | Walls 70 %, SpinBot 57 %, Tracker 54 % |
| 3 | Förutsägande sikte, skottstyrka efter avstånd | Walls 94 %, SpinBot 91 %, Tracker 90 %, Crazy 97 %, 10 vinster av 10 mot alla |
| 4 | `EnemyInfo`, `ArrayList`, målval, lagmeddelanden | Vann en match med sex robotar (41 %, 9 vinster av 10). Svårast en mot en: TrackFire 79 % |
| – | Test: radarn snurrar hela tiden och roboten flyr från alla fiender | Laget fick bara 16 % mot version 4. Togs bort |
| 5 | Byter siktmetod efter tre missar i rad | 90 % mot version 4 en mot en, 63 % lag mot lag (100 rundor). TrackFire 88 %, SpinBot 77 % |
| – | Test: sikte som följer fiendens sväng, men utan att byta siktmetod | SpinBot 97 %, men bara 8 % mot version 5. Bytet av siktmetod behövdes |
| 6 | Sikte som följer fiendens sväng + byte av siktmetod, noggrannare skottvillkor, `powerToKill` | SpinBot 96 %, Crazy 96 %, MyFirstRobot 95 %, Walls 96 %, TrackFire 87 %. 50 % mot version 5 (100 rundor) |
| 7 | Radarn snurrar medan kanonen är varm och låser före skottet | Match med sex robotar (100 rundor): 31 % och 51 vinster, version 6 fick 27 % och 35 vinster. Lag mot lag: lika (49 %) |
| – | Test: glida längs väggen i stället för att köra mot mitten | Ingen skillnad mot version 7: 49 % en mot en och 52 % lag mot lag (200 rundor). Togs bort, eftersom koden blev längre utan att roboten blev bättre |
| 8 | Skjuter inte när en lagkamrat står i vägen | Lag mot lag mot version 7: 52 %, 113 vinster av 200. Mot laget med version 5: 55 % (version 7 fick 49 %) |

**Vad jag lärde mig**

- Att se fienden räcker inte. Version 1 hade bra radar men förlorade ändå, eftersom den stod still.
- Den största förbättringen kom från rörelsen och sedan från siktet.
- Varje idé måste testas. Att fly från alla fiender lät bra men gjorde laget sämre.
- En ändring kan göra roboten bättre mot en motståndare och sämre mot en annan (SpinBot gick från 92 % till 77 %).
- Därför testar jag mot flera olika motståndare. Version 6 utan byte av siktmetod slog exempelrobotarna men förlorade stort mot min egen version 5.

## Så här kör man

1. Installera Robocode i `C:\robocode`.
2. Öppna projektet i IntelliJ och bygg det (Ctrl + F9).
3. I Robocode: **Options → Preferences → Development Options** och lägg till mappen `out/production/RobocodeGrupp6`.
4. Starta en match med **Battle → New** och välj robotarna i paketet `grupp6`.
