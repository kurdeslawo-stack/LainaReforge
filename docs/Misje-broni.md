# Misje broni Rezonansu

Wersja testowa wymaga włączonego trybu `local-pilot` i uprawnienia `lainareforge.admin`.
U kowala (`/reforge sklep`) każda z trzech broni kosztuje 512 odłamków. Każdy egzemplarz ma własny postęp. Poprzednie bronie zaczynają na V i zachowują zaklęcia.

Trzymaj broń w głównej ręce i wpisz `/rezonans misje`. Po wykonaniu zadania otwórz to samo menu przez `/rezonans ulepsz` i kliknij kowadło. Widma treningowe nie dają postępu.

| Awans | Zadanie | Odłamki | Co zyskujesz |
|---|---|---:|---|
| I → II | 8 pełnych trafień mieczem, strzałą lub impulsem kostura | 32 | Zaćmienie, burza kuszy lub wir kostura |
| II → III | 4 razy traf trzecim ciosem, trzecim strzałem lub implozją | 64 | Fala ognia, pieczęcie lub zapora grawitacyjna |
| III → IV | 6 trafień falą, strzałą z co najmniej 8 bloków lub pełną implozją po 2,1 s | 128 | Echo cięcia, przenoszenie pieczęci lub dusze |
| IV → V | Pokonaj 10 potworów w ciągu 5 s od trafienia każdego z nich | 256 | Po naładowaniu do 100% użyj Shift + F |
| V → VI | 3 razy zadaj obrażenia umiejętnością Shift + F | 512 | Nowy wygląd i trwała specjalizacja |

Na VI wybierasz Łowcę (+25% obrażeń umiejętności końcowej przeciw bossom) lub Żniwiarza (+15% przeciw zwykłym potworom i większy obszar lub dodatkowy cel). Wybór jest trwały dla danego egzemplarza.

Do testów administrator może użyć `/rezonans bronie` (I), `/rezonans pokazowe` (V) i `/rezonans odlamki` (64 sztuki). Koszty są robocze.

## Efekty w walce

Poziom I ma prosty ślad ataku. Od II widać serię ciosów, burzę albo wir. Na III odblokowuje się lecące ostrze ognia pod PPM. Trafiony bezpośrednio przeciwnik płonie 3 s, pozostali trafieni w promieniu 3,25 bloku płoną 2 s. Fala nie podpala bloków i nie skraca dłuższego podpalenia.

Od II poziomu kusza zostawia błękitną smugę. Po drugim strzale usłyszysz sygnał. Od III trafienie drugim bełtem wyświetla krótką pieczęć nad przeciwnikiem. Trzeci strzał sprowadza piorun w miejscu trafienia. W trakcie finału mocniejsze błyski wyróżniają piąty i dziesiąty strzał salwy.

Na IV zaćmienie pojawia się po trzecim ciosie, pieczęć kuszy rośnie, a wir sygnalizuje reakcję z inną bronią. Na V finały mają własne znaki. Słońce zapowiada cięcie, pieczęć wskazuje cel salwy, a ciemny rdzeń zaznacza środek wiru. Na VI smugi Łowcy zbiegają się na celu, a Żniwiarza rozchodzą na boki.

## Serce Odlewnika i runy

Trzymaj broń w głównej ręce i otwórz `/rezonans runy`. W dolnym rzędzie kupisz Serce za 512 odłamków i runy po 128 odłamków. Każda odblokowana runa pozostaje na danym egzemplarzu. Kliknij aktywną runę, aby ją wyłączyć. Jednocześnie działają maksymalnie dwie.

Serce działa w drugiej ręce od IV poziomu. Po serii trzech pełnych cięć echo powtarza trafienia na celu ostatniego ciosu z 40% zarejestrowanych obrażeń. Kusza wywołuje dodatkowe wyładowanie po trzech trafieniach tego samego wroga bez przerwy dłuższej niż 6 sekund. Wir kostura przechwytuje do pięciu wrogich strzał i przy detonacji odsyła je jako pociski energii.

| Runa | Działanie |
|---|---|
| Echo | 20% szans na dodatkowe trafienie za połowę mocy po 0,65 s. Cel musi pozostać w zasięgu. |
| Ofiara | Koszt 2 HP za 25% więcej obrażeń umiejętności. Bez dopłaty i premii przy 2 HP lub mniej oraz podczas ochrony totemu. |
| Przeciążenie | Od V można użyć finału przy 100% albo ładować dalej, do 150% za 1,5 raza większą moc. |
| Zemsta | Od V pęknięcie osłony Egidy daje 15 punktów energii poza blokadą ładowania po finale. |
| Wieczność | Zabicie wroga skraca o sekundę odnowienie fali, wiru, impulsu, zapory, egzekucji, deszczu i lasera. |

Echo i Ofiara dotyczą bezpośredniego trafienia falą, trzeciego strzału kuszy i implozji wiru. Ofiara może pobrać HP również przy chybieniu falą lub strzałą.

## Ewolucje VI

| Broń | Łowca | Żniwiarz |
|---|---|---|
| Pożeracz Słońc | Każdy pełny cios wywołuje dodatkowe cięcie | Zabity potwór wybucha w promieniu 4 bloków |
| Serce Burzy | Kucaj przez sekundę z nabitą kuszą. Gdy celownik się skupi, strzel, aby uzyskać +28 obrażeń bazowych. | Trzeci strzał po trafieniu wywołuje trzy fale piorunów |
| Berło Osobliwości | Po LPM prowadź laser celownikiem przez 1,7 s. Odnowienie 4 s. | Detonacja tworzy po bokach dwa połączone wiry, jeśli pozwala na to teren |

Administrator w trybie lokalnym może odebrać sześć egzemplarzy przez `/rezonans ewolucje` i Serce przez `/rezonans serce`.

## Sparing w Odlewni

Na obu kontach testowych z uprawnieniem `lainareforge.admin` ustaw tryb przetrwania lub przygody i wpisz `/rezonans pvp`. Komenda przenosi do sali. Po zgłoszeniu drugiego gracza rusza trzysekundowe odliczanie. Ponowne wpisanie tej komendy anuluje oczekiwanie albo kończy rundę. Użyj `/rezonans wyjdz`, żeby wrócić.

W trakcie sparingu broń namierza wyłącznie rywala. Trafienia w gracza nie zaliczają misji. Śmiertelny cios kończy walkę bez śmierci i utraty ekwipunku. Obie postacie odzyskują zdrowie. Zwykła amunicja jest zużywana. Dług Śmierci w ręce działa raz na rundę bez zużywania totemu. Zadaj 10 obrażeń w ciągu 10 sekund, żeby odzyskać zdrowie i dostać sekundę ochrony. Po upływie czasu przegrywasz rundę. Efekty wymagające zabicia potwora nie uruchamiają się przy nokaucie gracza.
