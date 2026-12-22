# Misje broni Rezonansu

Wersja testowa wymaga włączonego trybu `local-pilot` i uprawnienia `lainareforge.admin`.
U kowala (`/reforge sklep`) każda z trzech broni kosztuje 512 odłamków. Każdy egzemplarz ma własny postęp. Poprzednie bronie zaczynają na V i zachowują zaklęcia.

Trzymaj broń w głównej ręce i wpisz `/rezonans misje`. Po wykonaniu zadania otwórz to samo menu przez `/rezonans ulepsz` i kliknij kowadło. Widma treningowe nie dają postępu.

| Awans | Zadanie | Odłamki | Co zyskujesz |
|---|---|---:|---|
| I → II | Pokonaj 25 potworów tą bronią | 32 | Zaćmienie, burza kuszy lub wir kostura |
| II → III | 30 razy traf trzecim ciosem, trzecim strzałem lub implozją | 64 | Fala ognia, pieczęcie lub zapora grawitacyjna |
| III → IV | 10 razy traf falą przynajmniej 3 wrogów, strzałą z co najmniej 8 bloków lub pełną implozją po 2,1 s | 128 | Echo cięcia, przenoszenie pieczęci lub dusze |
| IV → V | Pokonaj 3 bossów. Traf każdego w ciągu ostatnich 30 sekund walki | 256 | Po naładowaniu do 100% użyj Shift + F |
| V → VI | Rozpocznij próbę u kowala. Traf trzy różne potwory trzema finałami Shift + F | 512 | Nowy wygląd i trwała specjalizacja |

Na VI wybierasz Łowcę (+25% obrażeń umiejętności końcowej przeciw bossom) lub Żniwiarza (+15% przeciw zwykłym potworom i większy obszar lub dodatkowy cel). Wybór jest trwały dla danego egzemplarza.

Do testów administrator może użyć `/rezonans bronie` (I), `/rezonans pokazowe` (V) i `/rezonans odlamki` (64 sztuki). Koszty są robocze.

## Rozwój i mistrzostwo

Kolejne stopnie to Uśpiona, Rozbudzona, Nasycona, Niestabilna, Legendarna i Boska. Od III poziomu można włączyć jedną runę, od IV dwie. Stare aktywne runy zostają. Postęp poprzednich zadań jest przeliczany przy odczycie. Na V poziomie otwórz `/rezonans misje` i kliknij zegar. Próba trwa 180 sekund. Po upływie czasu ponownie kliknij zegar, aby kontynuować od zaliczonego etapu.

Na VI poziomie pokonany potwór daje 1 PD, boss 10 PD. Jedno mistrzostwo kosztuje 10 PD. Limit wynosi 1000 PD. Postęp dotyczy egzemplarza. Na 10 zmienia się kolor nazwy, na 25 smuga, na 50 animacja dobycia, na 75 efekt pokonania wroga. Na 100 odblokujesz nowy model i `/rezonans nazwa <tekst>`. Mistrzostwo nie zwiększa obrażeń.

Do lokalnych testów użyj `/rezonans mistrzowie` (sześć broni VI o mistrzostwie 100), `/rezonans energia` (dodaje 100 energii poza blokadą po finale) i `/rezonans mistrzostwo` (menu). Przy 100% energii trzymana broń V lub VI zmienia model. Finał przywraca zwykłą postać.

## Efekty w walce

Od III poziomu Shift + PPM mieczem posyła pionową falę przez maksymalnie cztery cele. Bezpośrednie trafienie skraca odnowienie o 1,5 s. Przez 5 sekund po finale pełne cięcia podpalają i rażą pobliskich wrogów.

Od III poziomu bełt może odbić się raz od ściany. Trafienie po rykoszecie wywołuje burzę. Trzy kolejne trafione salwy w odstępach poniżej 8 sekund automatycznie ładują trzymaną kuszę, jeśli masz zwykłą strzałę i nie naciągasz już cięciwy. Podczas finału wyceluj w kolejnego wroga, by zmienić cel.

Od III poziomu kucanie przez pierwsze 1,5 sekundy pozwala prowadzić wir celownikiem. Ściągnięte potwory mogą się zderzyć. Po pochłonięciu strzał wyceluj w przeciwnika i użyj Shift + LPM przed detonacją. Pozostawione pociski może wykorzystać Serce Odlewnika. Skały w finale są tymczasowymi obiektami wizualnymi.


Poziom I ma prosty ślad ataku. Od II widać serię ciosów, burzę albo wir. Na III odblokowuje się lecące ostrze ognia pod PPM. Trafiony bezpośrednio przeciwnik płonie 3 s, pozostali trafieni w promieniu 3,25 bloku płoną 2 s. Fala nie podpala bloków i nie skraca dłuższego podpalenia.

Od II poziomu kusza zostawia błękitną smugę. Po drugim strzale usłyszysz sygnał. Od III trafienie drugim bełtem wyświetla krótką pieczęć nad przeciwnikiem. Trzeci strzał sprowadza piorun w miejscu trafienia. W trakcie finału mocniejsze błyski wyróżniają piąty i dziesiąty strzał salwy.

Na IV zaćmienie pojawia się po trzecim ciosie, pieczęć kuszy rośnie, a wir sygnalizuje reakcję z inną bronią. Na V finały mają własne znaki. Słońce zapowiada cięcie, pieczęć wskazuje cel salwy, a ciemny rdzeń zaznacza środek wiru. Na VI smugi Łowcy zbiegają się na celu, a Żniwiarza rozchodzą na boki.

## Serce Odlewnika i runy

Trzymaj broń w głównej ręce i otwórz `/rezonans runy`. W dolnym rzędzie kupisz Serce za 512 odłamków i runy po 128 odłamków. Każda odblokowana runa pozostaje na danym egzemplarzu. Kliknij aktywną runę, aby ją wyłączyć. Jednocześnie działają maksymalnie dwie.

Serce działa w drugiej ręce od IV poziomu. Po serii trzech pełnych cięć echo powtarza trafienia na celu ostatniego ciosu z 40% zarejestrowanych obrażeń (do 6 na powtórzenie). Kusza wywołuje dodatkowe wyładowanie po trzech trafieniach tego samego wroga bez przerwy dłuższej niż 6 sekund. Wir kostura przechwytuje do pięciu wrogich strzał i przy detonacji odsyła je jako pociski energii.

| Runa | Działanie |
|---|---|
| Echo | 20% szans na dodatkowe trafienie za połowę mocy po 0,65 s. Cel musi pozostać w zasięgu. |
| Ofiara | Koszt 2 HP za 25% więcej obrażeń umiejętności. Bez dopłaty i premii przy 2 HP lub mniej oraz podczas ochrony totemu. |
| Przeciążenie | Od V można użyć finału przy 100% albo ładować dalej, do 150% za 1,5 raza większą moc przed limitami bossa i sparingu. |
| Zemsta | Od V pęknięcie osłony Egidy daje 15 punktów energii poza blokadą ładowania po finale. |
| Wieczność | Zabicie wroga skraca o sekundę odnowienie fali, wiru, impulsu, zapory, egzekucji, deszczu i lasera. |

Echo i Ofiara dotyczą bezpośredniego trafienia falą, trzeciego strzału kuszy i implozji wiru. Ofiara może pobrać HP również przy chybieniu falą lub strzałą.

## Ewolucje VI

| Broń | Łowca | Żniwiarz |
|---|---|---|
| Pożeracz Słońc | Każdy pełny cios wywołuje dodatkowe cięcie | Zabity potwór wybucha w promieniu 4 bloków |
| Serce Burzy | Kucaj przez sekundę z nabitą kuszą. Gdy celownik się skupi, strzel, aby uzyskać +8 obrażeń bazowych. | Trzeci strzał po trafieniu wywołuje trzy fale piorunów |
| Berło Osobliwości | Po LPM prowadź laser celownikiem przez 1,7 s. Odnowienie 4 s. | Detonacja tworzy po bokach dwa połączone wiry, jeśli pozwala na to teren |

Administrator w trybie lokalnym może odebrać sześć egzemplarzy przez `/rezonans ewolucje` i Serce przez `/rezonans serce`.

## Sparing w Odlewni

Na obu kontach testowych z uprawnieniem `lainareforge.admin` ustaw tryb przetrwania lub przygody i wpisz `/rezonans pvp`. Komenda przenosi do sali. Po zgłoszeniu drugiego gracza rusza trzysekundowe odliczanie. Ponowne wpisanie tej komendy anuluje oczekiwanie albo kończy rundę. Użyj `/rezonans wyjdz`, żeby wrócić.

W trakcie sparingu broń namierza wyłącznie rywala. Trafienia w gracza nie zaliczają misji. Śmiertelny cios kończy walkę bez śmierci i utraty ekwipunku. Obie postacie odzyskują zdrowie. Zwykła amunicja jest zużywana. Dług Śmierci w ręce działa raz na rundę bez zużywania totemu. Zadaj 10 obrażeń w ciągu 10 sekund, żeby odzyskać zdrowie i dostać sekundę ochrony. Po upływie czasu przegrywasz rundę. Efekty wymagające zabicia potwora nie uruchamiają się przy nokaucie gracza.

## Balans broni

To propozycja do prób na Paper 26.3. Wiki podaje statystyki serwera. Poniższe wartości Rezonansu są decyzjami projektowymi.

### Co wybrać na poziomie V

| Broń | Gdzie wygrywa | Jak naładować od zera | Moc przy 100% przed obroną |
|---|---|---|---|
| Pożeracz Słońc | Opancerzony cel, który zostanie w miejscu przez 1,6 s | Seria 10 + 10 + 14, trzy serie dają 102. Fala daje 10 tylko na trafieniu bezpośrednim | 56 na cel do 8 bloków. Puste pole oznacza stratę paska |
| Serce Burzy | Otwarty teren i lekki pancerz. Za osłoną przepadają kolejne strzały, jeśli nie ma innego celu | 14 za skuteczną salwę, 8 trafionych salw. Chybienie zużywa strzałę i przesuwa licznik burzy | 10 × 8 przez 6 s. Można wskazać inny cel trafieniem |
| Berło Osobliwości | Zbieranie eskorty i obrona przed zwykłymi łucznikami | 8 za impuls, 16 za trafioną implozję niezależnie od liczby mobów. 13 impulsów albo 11 impulsów i wir | Pięć pulsów po 4 rozdzielonych między cele i wybuch za 40 po 2,4 s. Odporność po trafieniu może pominąć część pulsów |

Wymagania dotyczą egzemplarza broni. Od I do V wykonaj cztery misje i wydaj łącznie 480 odłamków na awanse. Postać nie wymaga konkretnej rasy. Testy są dostępne dla administratora z włączonym trybem lokalnym. Komenda `/rezonans pokazowe` omija rozwój.

Energia jest wspólna. Shift + F wydaje cały pasek. PPM pozostaje przypisany do fali, naciągu i wiru. Ładowanie wraca po 2,5 s dla miecza i kostura lub 6 s dla kuszy. Liczby w tabeli zakładają brak run, zmiany broni i dodatkowych źródeł energii.

### Ograniczenia i interakcje

- Na bossa przy 100% przypada maksymalnie 5% jego maksymalnego HP, do 44 obrażeń przed pancerzem z całego finału. Limit jest dzielony między uderzenia. Łowca VI może podnieść 44 do 55. Po Przeciążeniu sufit wynosi 60, również na [Szlamie Behemocie](https://wiki.laina.pl/index.php?title=Szlam_Behemot). Przy 250 HP pułap V wynosi 12,5. W sparingu każdy finał ma osobny limit 10 na rywala.
- Oznacz bossa tagiem `rezonans_boss`. Plugin rozpoznaje też nośnik Hollow Kinga, bossów Bukkit, Wardena, Prastrażnika i Iluzjonera. Inne moby od 200 maks. HP mają ochronę bez premii którejkolwiek specjalizacji. Wir ich nie przesuwa, egzekucja ich pomija, zapora i wir nie kasują ich strzał. Zwykłe trafienia broni i podpalenie są poza limitem finału. Dodatkowe ataki przez mechanizm mocy zadają takim celom 70% wartości, do 18 za trafienie.
- [Świetność V](https://wiki.laina.pl/index.php?title=Świetność) i [Berserk V](https://wiki.laina.pl/index.php?title=Berserk) są rozłączne. Testowe profile wzmacniają cios wręcz do +10% lub +40%. Trzeci cios dodaje 60% wartości po redukcjach, najwyżej 9 HP. Serce kopiuje do 6 na uderzenie. Dług Śmierci nie mnoży obrażeń mocy. [Atak](https://wiki.laina.pl/index.php?title=Atak) do +7 oraz [Insygnium](https://wiki.laina.pl/index.php?title=Insygnium_gnoma) do +24% wymagają osobnego sprawdzenia na serwerze. Nie doliczamy ich ponownie w pluginie.
- [Mnogostrzał](https://wiki.laina.pl/index.php?title=Mnogostrzał) może dołożyć trzy strzały. Zdarzenia tej samej kuszy w oknie 3 ticków mają wspólną aktywację. Dodatkowe pociski mogą zadać zwykłe obrażenia. Sprawdź na Lainie odstępy między strzałami i kolejność naliczania [Łucznictwa](https://wiki.laina.pl/index.php?title=Łucznictwo) do +8. Szybkie ładowanie III zostawia przewagę szybkości [Smoczej Kuszy](https://wiki.laina.pl/index.php?title=Smocza_Kusza).
- [Moc magiczna](https://wiki.laina.pl/index.php?title=Moc_magiczna) wzmacnia bazę implozji o 2,5% na punkt, do 42. Reakcja dodaje 8 raz po skalowaniu. [Ezoteryzm](https://wiki.laina.pl/index.php?title=Ezoteryzm) wydłuża zasięg celowania wiru z 24 do 36 bloków i skraca odnowienie z 8 do 5,6 s. Promień pozostaje równy 5. Sprawdź przez `/rezonans staty 10 20`, wróć przez `/rezonans staty 0 0`. To lokalna symulacja dla wiru. Nie przenosimy przelicznika [Ostrza Prób](https://wiki.laina.pl/index.php?title=Ostrze_Prób) na wszystkie moce. [Laska Niebios](https://wiki.laina.pl/index.php?title=Laska_Niebios) zachowuje atak wokół gracza, a kostur kontroluje wybrany obszar.

### Wyniki pojedynczego użycia mocy V na Paper 26.3

Bot dostał 100 energii przed każdym pomiarem. Liczby pokazują utratę HP, łącznie z wpływem odporności po trafieniu. Miecz miał testową Świetność V. Pozostałe bronie nie miały run ani Serca. Cel PvE to nieruchomy pustynny zombie bez ekwipunku.

| Cel | Miecz | Kusza | Kostur |
|---|---:|---:|---:|
| 120 HP, bez pancerza | 56 | 80 | 52 |
| 1000 HP, tag bossa, efektywny pancerz 30 | 29,92 | 8,80 | 13,10 |
| Sparing, bot z 250 HP | 10 | 9 | 8,67 |

Na celu opancerzonym miecz zdjął około 3% zdrowia. Kusza wygrywa na nieopancerzonym celu, kiedy może oddać całą serię. Kostur ma największą wartość przy kilku przeciwnikach. Pełny zwykły wir przy profilu 10/20 zadał 42 na nieopancerzonym mobie.

### Co sprawdzić przed dopuszczeniem na serwer

1. [Nadzorca Dusz](https://wiki.laina.pl/index.php?title=Nadzorca_Dusz) i [Mistrz Wiatru](https://wiki.laina.pl/index.php?title=Mistrz_Wiatru) mają na wiki po 1000 HP i 40 pancerza. W próbie ustawiono 40, lecz Paper zwrócił efektywne 30. Zmierz osobno obrażenia na oryginalnym pluginie. W [Więzieniu Dusz](https://wiki.laina.pl/index.php?title=Więzienie_Dusz) sprawdź udział w nagrodach i porównaj miecz ze [Sculkowym](https://wiki.laina.pl/index.php?title=Sculkowy_Miecz) przy identycznym wyposażeniu.
2. Przy [Samaelu](https://wiki.laina.pl/index.php?title=Samael,_Władca_Śmierci) sprawdź przywołania przy 75%, 50%, 25% i leczenie po ostatnim progu. Kostur powinien zebrać eskortę bez przemieszczania bossa. Sprawdź równoczesne finały grupy, bo limit jest na pojedyncze użycie.
3. Porównaj dziesięć walk każdą bronią na tych samych statystykach, z premiami i bez nich. Zapisz czas walki, liczbę finałów, udział w obrażeniach i ewentualne pominięte fazy. Jeśli jedna broń wygrywa we wszystkich sytuacjach, skoryguj jej specjalizację przed wydaniem.
