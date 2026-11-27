# Sprint 4: Painel de encomendas e avisos ao admin

**Requisitos:** RF13–RF17, RF19, RF20 · **Regras:** RN08, RN10, RN11, RN17. Contrato: `docs/openapi-sprint4.yaml`.
Ficam para a Sprint 5: RF09 (consulta pelo cliente) e RF18 (dashboard com totais e produtos mais encomendados).

## O que foi feito

### Avisos ao admin (RF19, RF20)
- Quando uma encomenda é gravada, o `PedidoService` publica um `PedidoCriadoEvent`. O `NotificacaoService` trata-o **depois do commit** e **em segundo plano**:
  - **Email** para `app.notify.email-to` (por omissão, o email do admin) com cliente, telefone, produto, total, local e link para o painel. Não leva o número do BI.
  - **WhatsApp** para `app.notify.admin-whatsapp` (opcional) via CallMeBot. Leva só código, produto, total, cidade e o link. Não leva nome, telefone, BI nem morada, porque passa por um serviço de terceiros.
- Cada aviso fica na tabela `notificacao` (`ENVIADA` ou `FALHADA` com o erro). Se o email ou o WhatsApp falharem, **a encomenda do cliente não é afetada**.

### Painel (frontend, `/admin/encomendas`)
- Lista com separadores por estado e contagens, filtros por zona e datas, paginação, e atualização automática a cada 30 s. Depois do login o admin entra aqui.
- Detalhe `/admin/encomendas/:id`: cliente, BI, **foto do BI** (botão "Ver foto"), produtos e valores, entrega, prazo, estado, histórico e registo de notificações.
- Estado só avança pela ordem permitida e cancelar pede confirmação (devolve o stock).
- "Enviar WhatsApp ao cliente" abre o WhatsApp com a mensagem pronta (link `wa.me`) e só fica ativo depois de definir o prazo (RN08).

### Backend
- `GET /api/admin/orders` (filtros `status`, `zoneId`, `from`, `to`, `page`, `size`), `GET .../counts`, `GET .../{id}`, `PATCH .../{id}/status`, `PATCH .../{id}/delivery-days`, `POST .../{id}/notify-whatsapp`, `GET .../{id}/id-photo`. Todos exigem o token do admin.
- Estados em `EstadoPedido`: PENDENTE → EM_ANALISE → CONFIRMADO → EM_ENTREGA → ENTREGUE; cancelar só antes de EM_ENTREGA. Cada mudança grava histórico com o admin e a nota.
- Sem migração nova: as tabelas `notificacao` e `historico_estado_pedido` já existiam.

## Configuração (em `backend/config/secrets.properties`, nunca no Git)
Veja `backend/config/secrets.properties.example`. Resumo:

**Email (Gmail):** ative a verificação em 2 passos na conta Google, crie uma "palavra-passe de app" e use-a em `spring.mail.password` (não a palavra-passe normal). Host `smtp.gmail.com`, porta 587, `mail.smtp.auth` e `starttls` a `true`.

**WhatsApp do admin (CallMeBot):**
1. Siga as instruções em callmebot.com para WhatsApp (guarda o contacto do bot e envia-lhe a frase de autorização a partir do **seu** WhatsApp; o número do bot pode mudar, por isso confirme no site).
2. O bot responde com uma `apikey`.
3. Defina `app.notify.admin-whatsapp` (o seu número, ex.: `84 123 4567`) e `app.notify.callmebot-apikey`.
4. Reinicie o backend e faça uma encomenda de teste.

Sem a chave, não há aviso por WhatsApp (e não dá erro). Sem SMTP configurado, o email fica registado como `FALHADA`.

## Como testar
```bash
cd backend && mvn clean verify && mvn spring-boot:run
cd frontend && npm test && npm run dev        # http://localhost:5173/admin/login
```
1. Faça uma encomenda como cliente. Em poucos segundos devem chegar o email e o WhatsApp.
2. Entre no painel: a encomenda aparece em "Pendente". Abra-a e confira os dados e a foto do BI.
3. Defina o prazo, clique em "Enviar WhatsApp ao cliente" e avance os estados. Tente saltar um estado: o painel não oferece esse botão.
4. Cancele uma encomenda de teste: o stock do produto volta a subir.
5. Se não chegar email/WhatsApp, veja a secção **Notificações** do detalhe: mostra o erro.

## Definition of Done
- [ ] `mvn clean verify` e `npm test` + `npm run build` passam.
- [ ] Uma encomenda nova gera email e WhatsApp ao admin, e ambos ficam no registo.
- [ ] Com o SMTP desligado a encomenda do cliente continua a funcionar (e o registo mostra a falha).
- [ ] A foto do BI só abre no painel autenticado; sem token dá 401.
- [ ] Saltar estado e cancelar depois de EM_ENTREGA são recusados; cancelar devolve o stock.
- [ ] WhatsApp ao cliente indisponível sem prazo.

## Limitações conhecidas
- **CallMeBot** é um serviço gratuito de terceiros, não oficial: pode atrasar ou mudar. A alternativa estável é a API oficial da Meta (Sprint 7). A mensagem leva dados mínimos de propósito.
- O WhatsApp ao **cliente** é manual (link `wa.me`): fica registado como enviado quando o admin o abre, sem confirmação de entrega.
- A foto do BI mostrada é a mais recente do cliente: se o mesmo cliente fizer 2 encomendas, ambas mostram a última foto. Ligar a foto ao pedido fica para uma sprint futura.
- A foto do BI em Cloudinary (`authenticated`) e o envio por SMTP/CallMeBot reais **não foram testados** pelo autor; testar em ambiente real.
- Atualização por polling (30 s), sem notificações em tempo real nem aviso sonoro no painel.
- A eliminação automática da foto (RN13) continua para a Sprint 6.
