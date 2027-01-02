# gorod91.github.io

Siti e piccole app pubblicati con GitHub Pages dal ramo `main`. Ogni progetto sta in una cartella e risponde a `https://gorod91.github.io/<cartella>/`.

| Cartella | Contenuto |
| --- | --- |
| `vod-sc2` | VOD dei tornei di StarCraft II, senza spoiler |

## Aggiungere un progetto

1. Crea una cartella con il suo `index.html`. Non usare il nome di un repository che ha già Pages attivo (per esempio `PosizioneLive`): l'indirizzo sarebbe lo stesso.
2. Aggiungi il link in `index.html` e una riga nella tabella qui sopra.

Il repository è pubblico: niente password, chiavi segrete o dati personali.

## vod-sc2

Il sito e la versione TV sono in inglese, pensati in inglese e non tradotti: ogni testo che si legge (pagine, `tornei.json`, `ladder.json`) va scritto così. Il codice legge alcuni di questi testi, quindi vanno scritti esattamente così: in `info` "Best of 5 · Twitch" e "Full broadcast · Twitch", in `parte` "Qualifiers", "Groups" e "Playoffs". Le date le scrive la pagina.

- `tornei.json`: i dati, un torneo per riga. Gli `id` di tornei e partite non si cambiano, perché i link aperti sono legati a quelli. `luogo` e `cast` sono facoltativi; `cast` si può mettere anche su una giornata o una partita. Fasi dello stesso evento (qualificazioni comprese) stanno in un torneo solo: `ex` elenca gli `id` dei tornei riuniti, così i segni restano, e `c` su una giornata fissa la chiave del segno di `completo`. Nelle etichette (`fase`, `titolo` e i turni del bracket) il numero va dopo la parola: "Match 1", "Quarterfinal 1", "Semifinal 1", "Losers bracket, round 1", mai "First match". I link portano sempre a Twitch o YouTube, mai a sc2links. `?ospite` nell'indirizzo entra senza profilo, per le prove.
- `giocatori.json`: razza (`T`, `Z`, `P`) e paese (codice ISO di due lettere) di ogni giocatore, una riga per nome in ordine alfabetico, con lo stesso nome usato in `tornei.json`. Chi manca compare con il solo nome. I simboli delle razze si caricano dal sito di Blizzard, senza modificarli: la riga dei crediti in fondo alla pagina deve restare.
- `index.html`: la pagina.
- Profili, link aperti e posizione nei video stanno su Supabase, nelle tabelle `vod_profili` e `vod_aperti`. La chiave nella pagina è quella pubblica.
- Niente risultati, punteggi o nomi dopo il primo turno in file, messaggi di commit e testi.
- `tv/`: versione per la TV, con il telecomando. Legge gli stessi `tornei.json` e `giocatori.json`; profili, segni e lettore sono copiati da `index.html`: se cambiano lì vanno cambiati anche in `tv/index.html`. `tv/app.apk` è l'app per Google TV già firmata.

## app-tv

L'app per Google TV: una finestra a tutto schermo su `vod-sc2/tv/`, quindi le modifiche al sito arrivano da sole. Riaccende l'audio nei riquadri di Twitch e YouTube (`assets/audio.js`) e passa il tasto Indietro alla pagina. Quando cambia questa cartella, GitHub Actions la costruisce senza firma sul ramo `app-tv-build`; per pubblicarla si alza `versionCode`, si firma sempre con la stessa chiave (che non sta qui) e si sostituisce `vod-sc2/tv/app.apk`.
