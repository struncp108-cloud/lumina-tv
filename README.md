# Vistio

Nezávislá aplikace pro Google TV a telefony s Androidem, která má sjednotit český televizní obsah. Není spojena s TV Nova, Prima ani Českou televizí.

## Stav
Živé kanály ČT, Novy a Primy přes přehrávače stanic, hledání, TV program ČT (vlastní registrace), kategorie,
oblíbené, historie, ovládání ovladačem i dotykem. Archiv pořadů zatím není. Aplikaci stanice neschválily.

## Moduly
| Modul | Obsah |
|---|---|
| `app` | spuštění, navigace, diagnostika |
| `storage` | oblíbené a historie v zařízení |
| `ui` | téma, ovládací prvky, obrazovky |
| `domain` | modely a pravidla |
| `data` | repozitář obsahu |
| `providers` | moduly Nova, Prima+, iVysílání |

| `player` | zobrazení oficiální stránky stanice |

Modul `storage` přibude, až bude mít skutečný obsah.

## Sestavení
GitHub Actions (`.github/workflows/build.yml`) po každém nahrání spustí testy, sestaví APK
a zveřejní ho v Releases. Lokálně: `./gradlew :app:assembleRelease` (JDK 17, Android SDK 37).

## Podpis
Bez vlastního klíče se APK podepíše dočasným ladicím klíčem, takže novější sestavení
nepůjde nainstalovat přes starší. Trvalý klíč se nastaví přes GitHub Secrets.
