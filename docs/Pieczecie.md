# Pieczęcie • klątwy, duety i muzeum

[Zobacz pięć pieczęci w animacji 3D](pieczecie.gif) · [Próby kowala](Misje-broni.md#próby-kowala)

Do testów potrzebujesz [aktualnej kompilacji pluginu](../README.md#budowanie), Paper 26.3, `local-pilot: true` i uprawnienia `lainareforge.admin`. Zainstaluj [Pieczecie-26.3.zip](../forgepack/Pieczecie-26.3.zip) nad dotychczasową paczką Rezonansu. Przy budowaniu całej paczki z nowego `forgepack/build.py` pieczęcie są już w środku. Sam ZIP zawiera modele i tekstury, mechaniki działają w pluginie.

## Klątwy • /rezonans klatwy

Weź broń V lub VI do ręki. Na dole kuźni wybierz pieczęć, sprawdź koszt i kliknij prawe kowadło. Aby usunąć klątwę, wybierz mleko i potwierdź. Zmiany są bezpłatne. Każdy egzemplarz przechowuje najwyżej jedną klątwę niezależnie od run i specjalizacji.

| Pieczęć | Efekt | Koszt |
|---|---|---|
| Krwawy Pakt | Finał ×1,2. Razem z Przeciążeniem mnożnik osiąga najwyżej 1,50 przed specjalizacją. | 4 HP (2 serca) za uruchomienie, także gdy wróg ucieknie. Przy 4 HP lub mniej albo ochronie Długu nie zużyjesz energii ani zdrowia. Przy bazowym ×1,50 pakt nie daje premii i nic nie pobiera. |
| Niestabilność | Możesz użyć Shift + F już przy 80% energii. | Po każdym finale ładowanie wraca 3 s później, nawet po zmianie broni. Miecz i kostur czekają 5,5 s, kusza 9 s. |
| Bez klątwy | Standardowy próg 100%. | Brak dodatkowego kosztu. |

Podczas sparingu klątwy są nieaktywne. Nadal obowiązują limity obrażeń na bossach. Krwawy Pakt dotyczy finału, a nie zwykłych ciosów wzmacnianych przez [Berserka](https://wiki.laina.pl/index.php?title=Berserk). Przy gotowym finale i podczas aktywacji pojawia się znak pieczęci. Dodatkowe efekty można wyciszyć przez `/rezonans efekty`.

## Duety • /rezonans duet

Dwie osoby z różnymi broniami V+ muszą w ciągu 40 ticków (2 s przy 20 TPS) trafić tego samego żywego przeciwnika PvE. Kolejność jest dowolna. Oboje muszą pozostać w promieniu 32 bloków od celu. Miecz wymaga trzeciego pełnego ciosu, kusza trafienia z 12+ bloków lub po rykoszecie, kostur pełnej implozji po 2,1 s. Ostatnie kwalifikujące się trafienie wyznacza pierwszą osobę do pary.

| Zestaw | Efekt dla obu graczy |
|---|---|
| Miecz + kusza • Łuk słoneczny | Do 15 energii. Obowiązuje zwykły limit i blokada ładowania po finale. |
| Miecz + kostur • Ognisty wir | Odnowienie fali i wiru skraca się o maksymalnie 3 s. |
| Kusza + kostur • Pole burzowe | +20% szybkości poruszania się na 4 s. Premia nie sumuje się z identycznym przyspieszeniem ekwipunku. |

Reakcja blokuje obie osoby i cel na 10 s. Nie tworzy dodatkowych trafień, PD ani obrażeń. Nie działa w sparingu, na NPC ani na widmach treningowych. Nie wymaga gildii. Pomysł na wspólną korzyść czerpie z [walki ze Szlamem Behemotem](https://wiki.laina.pl/index.php?title=Szlam_Behemot). Integracja nie zmienia nagród tego bossa.

## Muzeum • /rezonans muzeum

Kliknij lunetę, aby sprawdzić ekwipunek bez oddawania przedmiotów. Katalog czyta pary materiał + CustomModelData z `items.yml`. W tej wersji ma 1757 wpisów, w tym 858 z przypisaną stroną wiki. Więcej niż jeden wpis może wskazywać tę samą stronę. Przykład wyszukiwania to `/rezonans muzeum Sculkowy Kilof`. Kliknięcie powiązanego eksponatu wysyła do gracza link w czacie. Plugin nie pobiera stron podczas gry.

- Górny rząd wybiera kategorię. Kompas przełącza wszystkie wpisy, braki, odkrycia i przetopione przedmioty. Etykieta czyści wyszukiwanie.
- Odkrycie jest kosmetyczne. Nie potwierdza autentyczności przedmiotu ani jego wartości. Muzeum nie wydaje przedmiotów, odłamków ani praw do handlu.
- Gwiazda pokazuje tytuł w albumie. Progi to 10, 100, 500 i cały katalog. Każdy wariant materiału liczy się osobno.
- Złota pieczęć pojawia się po udanym przetopieniu zatwierdzonego przedmiotu. Podgląd, odmowa i brak miejsca na wypłatę nie dają pieczęci. Domyślne `recycling-runtime.yml` jest puste. [Zasady zatwierdzania](../INSTRUKCJA.md) pozostają bez zmian.
- Album należy do gracza i zostaje po ponownym wejściu. Klątwa podróżuje z bronią.

## Sprawdzenie na kopii świata

1. Użyj `/rezonans pokazowe`, wybierz pakt, zamknij okno bez potwierdzenia. Następnie potwierdź, przełóż broń i sprawdź zapis po ponownym wejściu. Zweryfikuj koszt finału przy 4 i 5 HP oraz z Przeciążeniem.
2. Dwie osoby z różną bronią V wchodzą przez `/rezonans arena`. Po `/rezonans start` wykonajcie duet w fazie odsłonięcia Odlewnika. Sprawdźcie ponowną próbę przed i po 10 s oraz działanie z wyłączonymi efektami.
3. Porównaj odkrycia kilofa diamentowego i netherytowego z CMD 2350341. Sprawdź powtórny skan, strony, link do wiki i próbę wyjęcia ikony przez Shift. Przy testowej zatwierdzonej wycenie porównaj odmowę wypłaty i udany przetop.
4. Osobną nakładkę odtworzysz przez `python forgepack/seals.py`. Wynik trafi do `target/rezonans/Pieczecie-26.3.zip`. Test `python -m unittest discover -s forgepack -p test_seals.py` sprawdza dołączony ZIP względem generatora.
