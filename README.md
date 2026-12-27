> **Rami rinominati il 27 dicembre 2026:** `spring-upgrade` → `main` (predefinito), `master` → `2.0.x`.

Per allineare un clone esistente (se il remote del progetto di geosdi non si chiama `origin`, usare il suo nome; chi ha un
fork personale deve rinominare i rami anche lì):

```bash
git fetch origin --prune
git branch -m spring-upgrade main      # se il ramo c'è in locale
git branch -u origin/main main
git branch -m master 2.0.x             # se il ramo c'è in locale
git branch -u origin/2.0.x 2.0.x
git remote set-head origin -a
```

Introducing Geo Platform
========================

The fast webgis framework

Geo-Plaform is a framework to develop Rich Web GIS Application.



