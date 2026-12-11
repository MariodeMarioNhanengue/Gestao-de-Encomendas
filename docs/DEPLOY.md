# Deploy em produção

Arquitetura: **Vercel** (site) → **Render ou Railway** (API em Docker) → **MySQL gerido**; fotos de produtos e do BI no **Cloudinary**; email por **SMTP** (Gmail).

> Tudo isto precisa das suas contas e é feito por si. O código está preparado e **recusa arrancar em produção** se a configuração for perigosa (veja a secção 8).

## 0. Antes de começar (obrigatório)
1. **Retire os segredos do Git:** `git rm --cached config/secrets.properties`, commit e push. O ficheiro continua no seu computador, mas deixa de ser versionado.
2. **Mude TODAS as chaves que estiveram nesse ficheiro** (palavra-passe da base de dados, JWT, admin, Cloudinary, email), porque ficam no histórico do Git. Para produção use valores **novos**, diferentes dos de desenvolvimento.
3. Gere o `JWT_SECRET` (nunca reutilize o de desenvolvimento):
   `node -e "console.log(require('crypto').randomBytes(48).toString('base64url'))"`
4. Apague a palavra-passe de app do Gmail que foi mostrada em conversas e crie outra em myaccount.google.com/apppasswords.
5. Não faça commit de `hs_err_pid*.log` (relatórios de crash do Java). Já estão no `.gitignore` (`*.log`).

## 1. Base de dados (MySQL 8 gerido)
1. Crie um MySQL **8** no fornecedor que escolher (por exemplo Railway ou Aiven). Confirme **preço, limites e se faz backups** (RNF05).
2. Crie uma base vazia `encomendas` com `utf8mb4` e um utilizador só para a app.
3. Anote o endereço, a porta, o utilizador e a palavra-passe. O `DB_URL` fica assim (SSL ligado):
   `jdbc:mysql://HOST:PORTA/encomendas?sslMode=REQUIRED&serverTimezone=Africa/Maputo`
4. Não crie tabelas à mão: o **Flyway** cria tudo no primeiro arranque (migrações V1 a V5). A base tem de estar **vazia**.

## 2. Cloudinary (fotos)
1. Crie uma conta e copie o **API Environment variable** (`cloudinary://CHAVE:SEGREDO@NUVEM`) para `CLOUDINARY_URL`.
2. As fotos de produtos ficam públicas; as fotos do BI ficam em `encomendas/bi` com `type=authenticated` e só saem pelo painel do admin.

## 3. API no Render (Docker)
1. **New → Web Service**, repositório do GitHub, **Root Directory: `backend`**, **Runtime: Docker**.
2. **Health Check Path:** `/actuator/health`.
3. Instância com pelo menos **512 MB**. O plano gratuito adormece depois de alguns minutos sem uso e demora cerca de um minuto a acordar: serve para testes, não para clientes.
4. Variáveis de ambiente (Environment):

| Variável | Valor | Notas |
|---|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | da secção 1 | |
| `JWT_SECRET` | chave gerada no passo 0 | mínimo 32 caracteres |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | o admin inicial | só são usados no **primeiro** arranque; mínimo 12 caracteres. Depois **apague** `ADMIN_PASSWORD` |
| `STORAGE` | `cloudinary` | obrigatório em produção |
| `CLOUDINARY_URL` | da secção 2 | |
| `CORS_ORIGINS` | `https://O-SEU-SITE` | só endereços https, separados por vírgula |
| `FRONTEND_URL` | `https://O-SEU-SITE` | usado nos links dos emails |
| `PUBLIC_URL` | `https://A-SUA-API` | |
| `MAIL_HOST` / `MAIL_PORT` | `smtp.gmail.com` / `587` | |
| `MAIL_USER` / `MAIL_PASSWORD` | conta Gmail / palavra-passe de app | |
| `MAIL_AUTH` / `MAIL_STARTTLS` | `true` / `true` | |
| `NOTIFY_EMAIL_TO` | email que recebe os avisos | |
| `NOTIFY_EMAIL_FROM` | igual a `MAIL_USER` | |
| `BI_RETENTION_DAYS` | `90` | dias até eliminar a foto do BI (a confirmar) |
| `ADMIN_WHATSAPP`, `CALLMEBOT_APIKEY` | opcionais | aviso por WhatsApp ao admin |
| `DB_POOL_SIZE` | `5` | opcional |

5. Faça deploy. No log deve ver `Successfully applied 5 migrations` e `Started EncomendasApplication`. Se aparecer **"Configuração de produção insegura ou incompleta"**, a lista diz exatamente o que corrigir.

## 4. Site na Vercel
1. **Add New → Project**, mesmo repositório, **Root Directory: `frontend`**, framework Vite.
2. Variável: `VITE_API_URL=https://A-SUA-API`.
3. O `vercel.json` já inclui os cabeçalhos de segurança (CSP, HSTS, X-Frame-Options, etc.) e cache dos ficheiros. Depois do deploy, confirme que o site e o painel (`/admin/login`) abrem.
4. Se mudar o endereço da API, mude `VITE_API_URL` e faça **Redeploy** (é lida na construção).

## 5. Domínio e HTTPS
1. Vercel → Settings → Domains → adicione o seu domínio e crie no seu fornecedor os registos DNS que a Vercel indicar. O HTTPS é automático.
2. (Opcional) um domínio para a API, ex.: `api.seudominio.com`, no Render → Custom Domains.
3. Depois de ter o domínio final, atualize `CORS_ORIGINS`, `FRONTEND_URL`, `PUBLIC_URL` e `VITE_API_URL` e volte a fazer deploy dos dois.
4. Para apertar a política de segurança do site, em `frontend/vercel.json` troque `connect-src 'self' https:` por `connect-src 'self' https://A-SUA-API`.

## 6. Backups e recuperação (RNF05)
- Ative os **backups automáticos diários** no fornecedor da base de dados e confirme por quanto tempo os guardam.
- Faça também uma cópia sua, por exemplo semanal: `mysqldump --single-transaction -h HOST -u UTILIZADOR -p encomendas > encomendas-AAAA-MM-DD.sql` (guarde fora do servidor e **cifrada**: contém dados pessoais).
- **Teste a recuperação** pelo menos uma vez, numa base vazia, antes de precisar dela.
- O Cloudinary não é copiado pela base de dados: as fotos de produtos podem ser descarregadas da consola; as fotos do BI são eliminadas ao fim do prazo (RN13).

## 7. Verificação depois do deploy (smoke test)
- [ ] `https://A-SUA-API/actuator/health` responde `{"status":"UP"}`.
- [ ] Entra em `/admin/login` com o admin; muda a palavra-passe se for a inicial. Depois **apague `ADMIN_PASSWORD`** do Render.
- [ ] Cria uma categoria e um produto **com foto**; a foto aparece no site (URL do Cloudinary).
- [ ] Faz uma encomenda de teste com a foto do BI: chega o **email** ao admin e aparece no painel.
- [ ] No painel a foto do BI abre; **sem login** o endereço da foto dá 401.
- [ ] Muda o estado: o cliente (com email) recebe o aviso; `/consultar` mostra o novo estado.
- [ ] Cancela a encomenda de teste: o stock volta.
- [ ] Outro site não consegue chamar a API pelo navegador (CORS).
- [ ] O site abre em **HTTPS** e o cadeado está válido.

## 8. O que a API verifica sozinha ao arrancar em produção
Recusa arrancar (e diz porquê) se: `STORAGE` não for `cloudinary`; `CORS_ORIGINS` ou `FRONTEND_URL` tiverem `localhost` ou `http://`; `JWT_SECRET` for curto ou de exemplo; `MAIL_HOST` não estiver configurado; `ADMIN_PASSWORD` (se definida) for curta.

## 9. Operação
- **Logs:** painel do Render. Não contêm BI, telefones nem endereços de email de clientes. Se vir um, é um erro: reporte.
- **Fotos do BI:** a eliminação corre todos os dias às 03:30 (Maputo) e ao arrancar. Veja a linha "Retenção do BI: ... eliminadas".
- **Trocar segredos:** mude a variável no Render e reinicie. Mudar o `JWT_SECRET` termina as sessões do admin.
- **Atualizar:** `git push` na branch principal faz novo deploy; a CI (testes e build do Docker) tem de estar verde.
- **Reverter:** Render → Deploys → "Rollback". Se a versão nova tiver migração de base de dados, reverter o código **não** desfaz a migração.
