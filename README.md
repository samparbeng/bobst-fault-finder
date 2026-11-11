# BOBST Fault Finder (Android)

Take a photo (or screenshot) of a malfunction on the BOBST CUBE/HMI screen and get the
matching entry from the MasterCut 1.7 operator manuals: cause, what to check, and the full
procedure text from the related manual pages.

Covers every DEF code listed in Chapter 27 of:

| Machine | Production stops | Mechanical not in position | Technical troubles |
|---|---|---|---|
| MasterCut 1.7 | 21 | 22 | 38 |
| Loader AF | 16 | 23 | 14 |
| Breaker (Flat Track) | 6 | 1 | 10 |

151 entries total, linked to 56 procedure sections from Ch.01 Safety, Ch.21 Machine operation,
Ch.27 Display, Ch.55 Maintenance and the Breaker jam-elimination pages.

## How it works
1. **📷 Photo of HMI** (camera), **🖼 Screenshot** (gallery), or **Share** an image to the app.
2. ML Kit reads the text on-device (no internet needed on the shop floor).
3. The DEF number under the malfunction icon (e.g. `B0302008`) is matched against the manual.
   OCR slips are handled (O↔0, B↔8, I↔1, split digits); a code one digit off is offered as a
   "possible match". If no code is visible it falls back to matching the fault title text.
4. RID / FIL / GEO / FUN fields are shown when readable – give these to maintenance for electrical faults.
5. You can also type a code or words (`302008`, `guard`) and browse all codes by machine.

## Build
* **Android Studio**: File → Open → this folder → Run. (JDK 17, Android SDK 34.)
* **GitHub Actions**: push to a GitHub repo; `.github/workflows/build-apk.yml` runs the tests,
  builds `BOBST-Fault-Finder.apk` and publishes it as the `latest` release, ready to download
  on the phone (allow "Install unknown apps" for your browser).

## Updating the data
`app/src/main/assets/faults.json` is generated from the training folder PDFs by
`tools/make_data.py` + `tools/parse_codes.py` (needs `pdftotext`).
Causes are verbatim from the manuals; the "What to check" hints are operator notes derived from
those causes, not BOBST text.
