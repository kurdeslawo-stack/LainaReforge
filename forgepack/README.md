# Dług Śmierci • Odlewnia Ciszy

W lokalnym trybie testowym administrator dostaje jedną sztukę przez `/rezonans totem` albo kupuje ją u kowala przez `/reforge sklep` za 512 odłamków. Totem jest osobno w menu `/rezonans`. Komenda `/rezonans set` wciąż wydaje 13 przedmiotów.

Trzymaj totem w drugiej ręce. Nie trzymaj drugiego zwykłego totemu w głównej dłoni. Przy śmiertelnych obrażeniach PvE Dług znika i rozpoczyna próbę. Masz jedno serce, ochronę PvE, +50% obrażeń w walce z potworami i +30% szybkości ruchu. Zabij potwora lub zadaj łącznie 100 obrażeń bossom w ciągu 10 sekund. Widmo treningowe się nie liczy. Sukces daje pełne zdrowie i 5 sekund ochrony PvE.

**Uwaga – porażka oznacza śmierć poza Odlewnią.** W Odlewni zostań do końca odliczania, wtedy porażka zakończy próbę i odeśle Cię z areny. Wylogowanie wstrzymuje licznik, po wejściu dług wraca. Totem nie chroni przed PvP, próżnią ani komendą zabijającą. Nie testuj z cennym ekwipunkiem. Dlug.webp to animowany podgląd modelu poza grą.

Użyj razem LainaReforge.jar oraz paczki Rezonans-26.3.zip. Przy własnej instalacji ustaw ją powyżej starszej paczki serwera. Na lokalnym serwerze testowym zmień JAR dopiero po zatrzymaniu Paper. Zachowaj kopię poprzedniej wersji i danych. Po wejściu przedmioty w ekwipunku przechodzą aktualizację.

Pełna Egida ma kryształowe skrzydła na warstwie napierśnika. Poruszają się razem z postacią i rozświetlają przy pochłonięciu ciosu. Nie dają możliwości latania. Dwa pierścienie i pasek pokazują reakcję osłony. W Odlewni również przed startem walki możesz otrzymywać obrażenia. Śmiertelny cios kończy próbę i odsyła uczestnika do miejsca wejścia. PvP jest wyłączone. Zwykłe zamachy mieczem w powietrzu nie odpalają cięć.

Egida.png pokazuje przód i tył na manekinie poza grą. W grze przez wizjer będzie widać twarz Twojej postaci.

Lokalny prototyp na Paper 26.3 i Java 25. Dostęp przez konto z uprawnieniem `lainareforge.admin` i lokalny tryb pilota. W pakiecie nie ma serwera, kont ani świata.

## Jak pokonać Odlewnika

- **STAŃ NA A** — masz 5 sekund od rozpoczęcia namierzania. Na środku jasnego kwadratu poczekaj na zielone **ZOSTAŃ**. To samo zrób na B przy 70% zdrowia bossa i C przy 35%.
- **UCIEKAJ** — od tej chwili młot już Cię nie śledzi. W ciągu 2,5 sekundy opuść czerwone koło i poczekaj poza nim na uderzenie. Na C omijaj też fioletowe koło z poprzedniej próby B.
- **PUDŁO** — jeżeli młot ominie kwadrat, wróć na wskazane pole. W grupie może teraz zostać wybrana inna osoba.
- **BIJ BOSSA** — od razu po rozbiciu tarczy możesz atakować. Czerwony krąg wokół samego bossa oznacza zamach. Cofnij się o kilka bloków.
- Po rozbiciu C młot nadal spada. Nie szukaj kolejnego pola. Możesz atakować z dystansu nawet podczas odliczania.

## Pierwsze pięć minut

1. Połącz się klientem Java 26.3 z `127.0.0.1:25565`. Zaakceptuj obie paczki. Do pierwszej próby wybierz zwykły renderer Minecrafta bez zewnętrznych shaderów. Przy włączonej paczce serwerowej nie dokładaj drugiej kopii ZIP.
2. Stań na otwartym terenie. `/rezonans pokaz` uruchamia krótki pokaz zaćmienia, burzy i cięć przed tobą. Sam pokaz nie zadaje obrażeń. Widać jasne rozbłyski.
3. `/rezonans bronie` wydaje miecz, kuszę i kostur na poziomie I (3 wolne miejsca). Sam kostur odbierzesz przez `/rezonans kostur`. Przy wolnym slocie obie komendy wyposażenia (bronie i set) dodają też 32 strzały. `/rezonans` otwiera kuźnię, gdzie można też wybrać pojedyncze części. `/rezonans set` potrzebuje 13 wolnych miejsc. Załóż zbroję ręcznie. `/rezonans efekty` przełącza dodatkowe animacje, zachowując mechanikę walki.
4. `/rezonans proba` stawia widmo na płaskim podłożu. Wypróbuj na nim wszystkie trzy bronie. Do sprawdzenia osłony włącz tryb przetrwania i daj się uderzyć wrogiemu mobowi.
5. `/rezonans arena` przenosi do osobnej sali. Zaproś do czterech testerów łącznie. `/rezonans start` rozpoczyna walkę. Kiedy młot wybierze Ciebie, biegnij za złotymi strzałkami. Nad paskiem przedmiotów zobaczysz kierunek i odległość. W grupie tylko wskazana osoba musi wejść na pole. `/rezonans wyjdz` wraca do miejsca wejścia.

## Berło Osobliwości

Odbierz berło przez `/rezonans kostur`. Od poziomu II PPM celuje w moba lub powierzchnię do 24 bloków. Na pustym terenie wir powstaje na końcu zasięgu. Przez 2,1 s ściąga do ośmiu widocznych wrogów w promieniu 5 bloków. Bossowie Odlewni, Hollow King oraz bossowie Minecrafta pozostają na miejscu. Po 2,1 s następuje implozja za 28 obrażeń. Odnowienie trwa 8 s. Testowy Ezoteryzm skraca je do 5,6 s i wydłuża zasięg celowania do 36 bloków. Moc magiczna podnosi pełną implozję do 42 obrażeń.

- Traf wroga wewnątrz wiru mieczem lub kuszą, aby dodać 8 obrażeń do implozji. Wzmocnienie działa raz na wir. Najłatwiej zacząć od PPM berłem i od razu strzelić z kuszy.
- LPM podczas działania wiru odpala go wcześniej. Im dłużej czekasz, tym mocniejszy wybuch. Poza wirem LPM wystrzeliwuje impuls do 28 bloków za 10 obrażeń co 0,65 s. Obowiązuje zwykła chwilowa odporność mobów po ciosie.
- Shift + PPM stawia zaporę przeciw strzałom szkieletów. W ćwiczeniu zapory nadal wystarczy PPM.
- Wcześniejsze egzemplarze w ekwipunku przechodzą aktualizację po wejściu do gry lub otwarciu kuźni.

## Walka PvE

- **Pożeracz Słońc**. Od II poziomu co trzeci pełny cios w serii zyskuje 60% premii do obrażeń po redukcjach, najwyżej 9 HP. Zaćmienie rani do sześciu pobliskich wrogów za 8. Od III poziomu PPM wysyła falę do 18 bloków za 16 na wprost i 8 obszarowo. Odnowienie trwa 5 s. Zaćmienie odnawia falę.
- **Serce Burzy**. Naciągnij kuszę i strzel. Pierwszy poziom daje 11 obrażeń. Od II zwykły bełt zadaje 13, a łańcuch do dwóch pobliskich przeciwników po 5. Trzeci strzał zadaje 21 i do sześciu przeskoków po 10. Od III wtórne uderzenie zadaje 5 po 0,7 s, jeśli cel został w zasięgu 5 bloków i nie ukrył się za ścianą. Detonacja pieczęci zadaje 7 na znak i 5 sąsiednim celom.
- **Egida**. Cios lub pocisk wrogiego moba aktywuje napierśnik na maksymalnie 6 s. Osłona pochłania 60% każdego ciosu moba po redukcjach, łącznie do 6 HP lub 10 HP z pełnym zestawem. Pozostałe obrażenia przechodzą na postać. Pełny set przy rozbiciu osłony wyzwala kontrę za 16 na maksymalnie sześciu wrogów w promieniu 4,5 bloku i premię 20% szybkości na 2 s. Pasek u góry pokazuje siłę osłony, zatrzymane obrażenia i odnowienie liczone od aktywacji (12 s). Zdjęcie napierśnika kończy osłonę. Przy pełnym zestawie Zaćmienie i skuteczne bezpośrednie trafienie burzą przywracają 2 HP aktywnej osłony lub skracają jej odnowienie o 2 s, najwyżej raz na 2 s. Hełm wyświetla obrażenia i HP nad celem ataku specjalnego. Buty automatycznie ograniczają odrzut od moba o 75% na ziemi co 4 s. Nogawice dają przyspieszenie po odrzucie lub detonacji wiru z wrogami.
- Liczby dla pocisków i uderzeń obszarowych dotyczą wartości przed redukcjami celu. Przeszkody blokują lot. Specjalne ataki są przeznaczone do PvE. Bossowie mogą mieć odrębne zasady przyjmowania obrażeń.

## Pozostałe próby

- `/rezonans rytm` wymaga dwóch finałów w 40 s na nowym widmie.
- `/rezonans zapora` uruchom z Kosturem w głównej ręce. Spójrz na szkielet. Postaw zaporę tuż przed pierwszym strzałem. Zatrzymaj minimum dwie strzały. To krótsza wersja ćwiczenia bez wózka. `/rezonans staty 3 5` ustawia testowy Ezoteryzm i Moc w zakresie 0–10 oraz 0–20.
- `/rezonans warsztat` to ćwiczenie z symulacją materiałów. Użyj na kucaku dwa razy PPM Siekierą na deskach, potem dwa razy Motyką na dojrzałym polu za sobą. `/rezonans kronika` pokazuje znaki.
- `/rezonans ksiegi` wydaje testowe książki. Trzymaj nową broń białą albo zbroję Rezonansu. `/rezonans matryca` pokazuje wymogi, `/rezonans matryca tak` przypisuje dwie książki. Kolejne użycie bez argumentu zmienia profil po 30 s bez walki. Dostęp również przez sklep Kowala.
- Poza salą wieloblokowe narzędzia są dostępne dla testera w trybie przetrwania w świecie głównym. Kucnij i kliknij PPM dwukrotnie w ten sam blok w 4 s. Podgląd wskazuje zakres. Przy zamianie drewna i zmianie uprawy trzymaj materiał w drugiej ręce. Nożyce obejmują liście. Praca na co najmniej czterech blokach skraca odnowienie narzędzia o połowę. Wędka pamięta połów na kucaku przez 30 s, maksymalnie trzy kolejne rzuty. Jeśli po 1,2 s spławik jest w wodzie do 2 bloków od śladu i nadal czeka na rybę, czas pozostały do rozpoczęcia brania spada o połowę.

## Zakres techniczny

- Tryb testowy aktywuje wpis `local-pilot: true` w istniejącym pliku resonance.yml. Nowe przedmioty można wystawić ręcznie przez istniejące `/reforge oferta`. Wyceny recyklingu oraz oferty sklepu pozostają bez zmian.
- Matryca nie jest podłączona do produkcyjnych enchantów. Matryca symuluje lokalnie Świetność, Berserk, Tarczę życia i Tarczę knura. Bez migracji oryginalnych książek. Nie przenoś tej wersji na serwer publiczny. Działki, niestandardowe bloki, handel, transfery i integracja z pozostałymi zaklęciami wymagają osobnych prób. Warsztat sprawdza zdarzenia ochrony, ale nie ma pełnego mechanizmu wycofania po przerwaniu operacji w świecie.
- Weryfikacja modeli używa lokalnego klienta 26.3. Podgląd WebP to render geometrii oraz funkcji materiału na GPU poza grą. Brak gwarancji zgodności z Iris i innymi nadpisaniami item.vsh lub item.fsh.
- Polecenie `python forgepack/build.py` z katalogu projektu buduje oddzielny dodatek z plików zainstalowanego klienta. Opcjonalnym argumentem jest istniejąca paczka pluginów. `python forgepack/verify.py` kompiluje warianty OpenGL i generuje podgląd. Pliki wynikowe trafiają do target/rezonans.


## Moce broni

Aby odtworzyć pokaz, odbierz sześć wariantów broni przez `/rezonans mistrzowie` i wybierz jeden z trzech pierwszych przedmiotów (Łowca). Wpisz `/rezonans energia`, żeby zobaczyć transformację przy 100% energii. Wyceluj i użyj Shift + F. Po użyciu finału odczekaj 6 s dla kuszy lub 2,5 s dla pozostałych broni przed następnym ładowaniem.

Od III poziomu Shift + PPM mieczem przebija do czterech celów. Pierwsze bezpośrednie trafienie fali skraca odnowienie o 1,5 s. Bełt kuszy może odbić się od ściany. Po trzech trafieniach z rzędu kusza pobiera zwykłą strzałę z ekwipunku. Przy aktywnym wirze kostura kucnij i prowadź celownik. Jeśli wir przechwycił strzałę, Shift + LPM uwolni energię w stronę wskazanego celu.

Podczas lokalnego testu odbierz trzy bronie V poziomu przez `/rezonans pokazowe`. Pasek energii jest wspólny. Przy 100% wyceluj i naciśnij Shift + F. Zwykłe F nadal zmienia rękę. Śmierć, wylogowanie lub zmiana świata zeruje energię i dusze. Obrażenia poniżej podano przed redukcją.

- **Śmierć Słońca**. Od III poziomu PPM wysyła falę ognia. Trafiony cel płonie przez 3 s, pobliscy wrogowie przez 2 s. Od IV poziomu po trzecim pełnym trafieniu następuje dodatkowe cięcie. Moc specjalna uderza po 1,6 s za 56 w promieniu 8 bloków.
- **Gniew Niebios**. Od II poziomu po drugim strzale usłyszysz sygnał. Traf trzecim bełtem, żeby wywołać burzę. Od III poziomu możesz nałożyć pieczęcie, a od IV po śmierci celu znak przeskakuje na kolejnych wrogów. Moc specjalna oddaje do 10 strzałów po 8 w ciągu 6 s. Podczas salwy możesz wskazać innego widocznego przeciwnika celownikiem.
- **Koniec Rzeczywistości**. LPM wysyła impuls. Od II poziomu PPM otwiera wir, a LPM przyspiesza implozję. Od III wir pochłania wrogie strzały. Od IV zabójstwa z kosturem w ręce gromadzą do pięciu dusz. Moc specjalna przyciąga potwory i kończy się implozją za 40 po 2,4 s. Bossowie zachowują pozycję.

Polecenie `/rezonans efekty` ogranicza oprawę wizualną. Żaden z tych ataków nie wymaga niszczenia bloków.

W trakcie próby Długu Śmierci premia 50% do obrażeń nie mnoży ponownie obrażeń umiejętności Rezonansu.
