# Krav — Team Adapter

## Bakgrund

Adaptern kapslar in anrop till team-tjänsten och exponerar dess endpoints
som ett typat Java-API för konsumenter inom Rimfrost.

---

## Funktionella krav

### TEAM-FR-01 — Hämta team för individ

- **TEAM-FR-01.1** Adaptern ska returnera en lista med team för angiven individ när tjänsten svarar med HTTP 200.
- **TEAM-FR-01.2** Adaptern ska hämta team för en individ med `POST /individ/team` och identiteten i request-bodyn (`{"individ": {"typId": …, "varde": …}}`), så att identiteten inte syns i URL:er och åtkomstloggar. Är `typId` inte ett giltigt UUID kastas ett `TeamException` med `ErrorType.BAD_REQUEST` utan att tjänsten anropas.

### TEAM-FR-02 — Hämta individer för team

- **TEAM-FR-02.1** Adaptern ska returnera en lista med individer för angivet team när tjänsten svarar med HTTP 200.

### TEAM-FR-03 — Felhantering

- **TEAM-FR-03.1** Om tjänsten svarar med HTTP 404 ska adaptern kasta ett `TeamException` med `ErrorType.NOT_FOUND`.
- **TEAM-FR-03.2** Om tjänsten svarar med HTTP 400 ska adaptern kasta ett `TeamException` med `ErrorType.BAD_REQUEST`.
- **TEAM-FR-03.3** Om tjänsten svarar med HTTP 503 ska adaptern kasta ett `TeamException` med `ErrorType.SERVICE_UNAVAILABLE`.
- **TEAM-FR-03.4** Vid övriga HTTP-fel eller kommunikationsfel ska adaptern kasta ett `TeamException` med `ErrorType.UNEXPECTED_ERROR`.

### TEAM-FR-04 — Okända attribut i svar

- **TEAM-FR-04.1** Adaptern ska ignorera eventuella okända attribut som inkluderas med svar från tjänsten.

---

## Enhetliga fältnamn för identitet (Idtyp)

Uppgift `idtyp-namnstandard` (FKPOC-1596). Team-kontraktet ersatte `GET /individ/{idTyp}/{idVarde}/team` med `POST /individ/team` i team-openapi 0.3.0.

- **IDN-FR-07.4** adapter-team ska anropa `POST /individ/team` med team-openapi 0.3.0. `TeamAdapter.getIndividTeam(typId, varde)` behåller sina parametrar, och returtypen `PostIndividTeamResponse` har samma `getTeam()` som tidigare. Anropare behöver lyfta både adapter-team och team-openapi (om de har den som eget beroende) och byta egna WireMock-stubbar från GET-pathen till `POST /individ/team`. Samma individ ska ge samma team som tidigare. Felmeddelanden använder `typId`/`varde`.
