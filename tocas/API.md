# API de Tocas (JSON, camelCase, errores `{"error":{code,message,details}}`)

Sesión por cookie (`POST /api/v1/auth/login`). Sin BD configurada, todo responde 503 `DATABASE_NOT_CONFIGURED` (salvo `/health`).

| Rol | Endpoints bajo `/api/v1` |
| --- | --- |
| público | `GET health`, `GET visual-config`, `POST auth/login`, `POST auth/logout`, `GET auth/me`, `POST auth/password` |
| Oficialía (X-Api-Key = `TOCAS_API_KEY`) | `GET chambers?subjectMatter&caseFileNumber&districtCode` (salas a ofrecer: la prevenida, luego las del distrito del juzgado y las más cercanas), `POST appeals` (CaseFile: `caseFileNumber`, `subjectMatter`, `court`, `plaintiff`, `defendant`, `receivedDate`, `chamberCode` o `salaId`, `documents[]`). Contrato: `contracts/tocas.yaml` |
| MAGISTRADO | `GET magistrate/tocas[?estado]`, `GET .../{id}`, `GET .../{id}/documents`, `GET/POST .../{id}/ponencias {fechaPonencia, anotacion}`, `GET/PUT .../{id}/resolution {resultando, considerando, puntosResolutivos}`, `POST .../{id}/resolution/finalize` |
| ADMIN_TOCAS | `admin/salas` (GET, POST, PUT/DELETE `/{id}`), `admin/magistrates` (GET, POST, PUT/DELETE `/{id}`, `PUT /{id}/assign {salaId}`), `GET admin/tocas`, `PUT admin/tocas/{id}/assignment {salaId, magistradoId}`, `GET admin/tocas/report` (Reporte a Oficialía) |
| ADMINISTRADOR | `system/users` (GET, POST, PUT/DELETE `/{id}`, `PUT /{id}/password`), `GET system/audit-log`, `PUT visual-config` |


> Persistencia: la API usa MySQL. Si el sistema está en Modo Respaldo (RAM) responde `503 PERSISTENCE_RAM_MODE`. `GET /api/v1/health` informa `persistence: MYSQL | RAM`.
