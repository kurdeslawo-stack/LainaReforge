# LainaReforge

Plugin do recyklingu przedmiotów na Lainie. Gracz oddaje zatwierdzone przedmioty u kowala, dostaje odłamki i wydaje je w sklepie. Osobny tryb testowy udostępnia zestaw Rezonansu, walkę z Odlewnikiem i totem Dług Śmierci.

**Wersja do testów • Paper 26.3 • Java 25**  
Pobierz `LainaReforge-26.3.zip` z zakładki **Releases** · [Mechaniki i sterowanie](forgepack/README.md) · [Panel wycen](INSTRUKCJA.md)

## Pierwsze uruchomienie

1. Rozpakuj ZIP. Przy wyłączonym serwerze testowym umieść `LainaReforge.jar` w katalogu `plugins`. Przed aktualizacją zachowaj poprzedni JAR i dane pluginu.
2. Uruchom serwer raz, aby utworzyć konfigurację. Zatrzymaj go, w pliku `plugins/LainaReforge/resonance.yml` ustaw `local-pilot: true` i uruchom ponownie. Do testów potrzebujesz `lainareforge.admin`.
3. W kliencie Minecraft Java 26.3 włącz `Rezonans-26.3.zip` na górze listy paczek zasobów. Jeżeli serwer już wysyła aktualny dodatek, pomiń ten krok.
4. Wpisz `/rezonans`. Na początek odbierz zestaw i załóż cztery części zbroi przez Shift + klik.

| Komenda | Co sprawdzić |
| --- | --- |
| `/reforge` i `/reforge sklep` | Recykler, saldo odłamków i oferty kowala |
| `/rezonans set` | 13 przedmiotów, w tym miecz, kusza, berło, Egida i narzędzia |
| `/rezonans proba` | Widmo do testów broni. Machanie w powietrzu nie powinno ładować miecza |
| `/rezonans arena` i `/rezonans start` | Pola A, B i C, uniki przed młotem oraz walka z Odlewnikiem |
| `/rezonans wyjdz` | Powrót z areny |
| `/rezonans totem` | Jedna sztuka Długu Śmierci. W testowym sklepie kosztuje 512 odłamków |
| `/rezonans efekty` | Przełączanie dodatkowych animacji |

**Uwaga na totem.** Trzymaj go w drugiej ręce. Po śmiertelnym ciosie PvE masz 10 sekund na zabicie potwora lub zadanie bossom łącznie 100 obrażeń. Poza Odlewnią przegrana oznacza śmierć postaci. Do pierwszej próby zabierz tylko testowe wyposażenie.

## Wyceny

Otwórz lokalnie [panel wycen](generated/recycling-review-panel/index.html) po pobraniu repozytorium lub plik `Panel-wycen.html` z pakietu. Eksportuj decyzje do `recycling-decisions.yml`. Przed wgraniem zatwierdzonych wartości przejdź przez [walidację i kompilację decyzji](INSTRUKCJA.md). Przy wpisywaniu osoby oceniającej używaj neutralnego identyfikatora roli.

Dołączony rejestr zatwierdzonych wycen jest pusty. Nieznane przedmioty są blokowane. Pakiet nie zawiera danych graczy, świata ani bazy wycen działającego serwera.

## Budowanie

W katalogu projektu przy zainstalowanym JDK 25 i Mavenie uruchom `mvn -B clean package`. JAR powstaje w `target/`. Do zbudowania dodatku zasobów na Windows potrzebujesz lokalnej instalacji klienta 26.3 w standardowym katalogu oraz Pythona z Pillow. Uruchom `python forgepack/build.py`. Wynik znajdziesz w `target/rezonans/`.

Kod integracji z Hollow Kingiem wymaga osobnego pluginu bossa. Odlewnik działa w ramach LainaReforge. Matryce zaklęć służą do lokalnych prób. Konfiguracja deweloperska i balans wyposażenia wymagają osobnej weryfikacji przed wdrożeniem na serwer publiczny.

