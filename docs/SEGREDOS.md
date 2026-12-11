# Onde ficam os dados sensíveis

| Ficheiro | No Git? | Conteúdo |
|---|---|---|
| `backend/config/secrets.properties` | **Não** (.gitignore) | Dados da base de dados, `app.jwt-secret`, admin inicial, Cloudinary, email. Carregado automaticamente se existir (`spring.config.import`). |
| `backend/config/secrets.properties.example` | Sim | Modelo sem valores reais. |
| `.env` (raiz) | **Não** | Palavras-passe do MySQL do `docker-compose.yml`. |
| `.env.example` | Sim | Modelo do `.env`. |
| `backend/.env.example` | Sim | Lista das variáveis de ambiente de **produção** (Render/Railway). Em produção não se usa ficheiro: os valores ficam nas variáveis do serviço. |

O Spring Boot dá prioridade às variáveis de ambiente sobre o `secrets.properties`, por isso o mesmo código funciona em local e em produção.

## Se já fez commit com palavras-passe
O `.gitignore` não apaga o que já foi para o histórico. Faça:
```bash
git rm --cached backend/config/secrets.properties .env
git commit -m "Remover segredos do controlo de versões"
```
e **mude as palavras-passe** (base de dados, JWT, Cloudinary), pois as antigas continuam no histórico. Se o repositório for público, considere reescrever o histórico (git filter-repo).

## Atenção: ficheiro `config/secrets.properties` na raiz
Se existir `config/secrets.properties` na **raiz** do repositório (e não em `backend/config/`), tinha de estar no `.gitignore` (já está desde a Sprint 3). Se já foi para o Git: `git rm --cached config/secrets.properties`, faça commit e **mude todas as palavras-passe e chaves** que lá estavam (base de dados, JWT, admin, Cloudinary, email), pois continuam no histórico.

## Fotos do BI
Ficam em `backend/private-docs/` (desenvolvimento, ignorado pelo Git e nunca servido por HTTP) ou no Cloudinary com `type=authenticated` (produção). Nunca as coloque em `/uploads`. Variável opcional: `BI_RETENTION_DAYS` (por omissão 90).

## Antes de pôr em produção
- `config/secrets.properties` foi versionado: faça `git rm --cached config/secrets.properties` e **troque todas as chaves** que lá estavam (continuam no histórico do Git).
- Em produção não use ficheiros: use as variáveis de ambiente do alojamento (lista em `docs/DEPLOY.md`).
- Nunca cole palavras-passe, chaves ou tokens em conversas, issues ou capturas de ecrã. Se acontecer, considere-os comprometidos e troque-os.
- Relatórios de crash do Java (`hs_err_pid*.log`) podem conter memória do processo: não os versione nem partilhe.
