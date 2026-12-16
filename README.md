# rimfrost-adapter-team

Adapter för integration med Team API.

`TeamAdapter.getIndividTeam(typId, varde)` anropar `POST /individ/team` med individen (`Idtyp { typId, varde }`) i request-bodyn, och `TeamAdapter.getTeamIndivider(teamId)` anropar `GET /team/{teamId}/individer`. Bas-URL:en sätts med `team.api.base-url`.