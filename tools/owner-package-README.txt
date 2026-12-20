LainaReforge — instrukcja właściciela

1. Uruchom START-REVIEW.cmd i oceń itemy.
2. W panelu wybierz EXPORT DECISIONS.
3. Skopiuj pobrany recycling-decisions.yml do tego folderu.
   W pliku schema_version: 2 od razu zobaczysz material:CMD, nazwe Wiki, status i shards.
   wiki_name jest opcjonalne i moze byc wspolne dla kilku itemow; identity zawsze stanowi material+CMD.
4. Uruchom COMPILE-RUNTIME.cmd. Powinien zakończyć się komunikatem RUNTIME_READY.
5. Zatrzymaj swój serwer Paper.
6. Uruchom DEPLOY-TO-SERVER.cmd i wskaż główny folder serwera.
7. Po komunikacie DEPLOYMENT_READY uruchom serwer własnym sposobem.

Deploy tworzy backup starego JAR-a i runtime. Nie uruchamia ani nie zatrzymuje serwera.
Brak decyzji pozostaje bezpiecznie NOT_CONFIGURED.
