# Sprint 5: Consulta do cliente e dashboard

**Requisitos:** RF09 (consulta pelo cliente), RF18 (dashboard) e RN07 (prazo sugerido por zona). Contrato: `docs/openapi-sprint5.yaml`.

## O que foi feito

### Consulta pelo cliente (RF09)
- Página pública **`/consultar`** (também ligada no cabeçalho e na página de confirmação, que já leva o código no endereço). O cliente indica o **código** (`ENC-2026-000123`) e o **telefone** usado na encomenda.
- Mostra o estado atual, o prazo (quando existe), uma linha do tempo com a data de cada estado, os produtos, o total e o local de entrega.
- `POST /api/orders/lookup` (público). O telefone vai no corpo e não no endereço, para não ficar em históricos e logs. Por isso difere do `GET /api/orders/{code}` previsto no documento v0.3.
- **Proteção contra adivinhação.** Os códigos são sequenciais, logo o telefone é o que prova que quem pergunta é o cliente:
  - código inexistente e telefone errado dão **exatamente a mesma resposta** (404);
  - máximo de 30 consultas por IP em 10 minutos;
  - um código fica bloqueado 15 minutos depois de 5 falhas (429), mesmo que depois venha o telefone certo;
  - uma consulta certa limpa as falhas desse código.
- A resposta **nunca** inclui BI, telefone, email, nome do administrador nem notas internas (há um teste que verifica os campos).

### Dashboard (RF18)
- Página **`/admin/dashboard`** ("Resumo"), a primeira do painel e o destino do login:
  - encomendas por estado (cada cartão leva à lista já filtrada);
  - pedidos hoje e no período (7, 30 ou 90 dias), valor encomendado e valor entregue;
  - produtos mais encomendados (unidades e nº de pedidos), pedidos por zona e produtos com stock baixo.
- `GET /api/admin/dashboard?days=30` (1 a 365). Pedidos **cancelados** não contam para valores, produtos e zonas. "Stock baixo" = produtos ativos com `LOW_STOCK_THRESHOLD` (3 por omissão) ou menos.

### RN07
- Ao abrir uma encomenda sem prazo, o campo vem preenchido com o **prazo sugerido da zona** (`zona_entrega.prazo_sugerido_dias`). O admin pode mudá-lo antes de guardar.

### Email automático ao cliente
- Se o cliente indicou o **email** no formulário (é opcional), recebe um email quando o admin:
  - muda o estado (Em análise, Confirmado, Em entrega, Entregue, Cancelado);
  - carrega em "Enviar WhatsApp ao cliente" (o mesmo texto do prazo vai também por email).
- O email leva código, produto, total, local, prazo (se existir) e o link `/consultar?codigo=...`. **Nunca** leva BI, telefone nem notas internas.
- Corre depois de a alteração ficar gravada e em segundo plano. Se o envio falhar, a mudança de estado não é afetada: a falha aparece na secção **Notificações** da encomenda.
- No painel, a secção "Estado da encomenda" diz se o cliente tem email. Para desligar este envio: `CLIENT_EMAIL_ENABLED=false`.
- O aviso ao admin por email (nova encomenda) é independente: vai para `app.notify.email-to`.

## Como testar
```bash
cd backend && mvn clean verify && mvn spring-boot:run
cd frontend && npm test && npm run dev
```
1. Faça uma encomenda, abra `/consultar`, escreva o código e o telefone: deve ver "Pendente" e a linha do tempo.
2. No painel, mude o estado e volte a consultar: a cronologia acompanha.
3. Erre o telefone 5 vezes: a 6.ª tentativa dá "Demasiadas tentativas", mesmo com o telefone certo (espere 15 min ou reinicie o backend).
4. Entre no painel: o Resumo mostra os números; clique num estado para ver só essas encomendas.

## Definition of Done
- [ ] `mvn clean verify` e `npm test` + `npm run build` passam.
- [ ] Código certo + telefone certo mostra o estado; telefone errado e código inexistente dão a mesma mensagem.
- [ ] Depois de 5 falhas o código fica bloqueado.
- [ ] A resposta pública não tem BI, telefone nem notas internas.
- [ ] O Resumo bate com a lista de encomendas (os totais por estado são iguais).
- [ ] Um pedido cancelado não conta nos valores nem nos produtos mais encomendados.

## Limitações conhecidas
- **Limites em memória:** valem para uma só instância do backend e perdem-se ao reiniciar. Com várias instâncias, seria preciso Redis ou a base de dados (Sprint 6).
- **IP atrás de proxy:** em produção (Render/Railway) o IP que o servidor vê pode ser o do proxy, o que tornaria o limite por IP comum a todos. É preciso configurar o `server.forward-headers-strategy` e confirmar (Sprint 6). O bloqueio por código funciona em qualquer caso.
- Quem bloquear um código de propósito impede por 15 min a consulta legítima desse cliente: é o preço de travar a adivinhação.
- Se o cliente não indicou email, não há aviso por email (o WhatsApp continua manual).
- A consulta só mostra o estado; o cliente não pode cancelar nem alterar a encomenda.
- Dashboard sem gráficos de evolução diária e com moeda fixa MZN.
- Os restantes endpoints públicos (criar encomenda, orçamento) ainda **não têm limite de pedidos**: Sprint 6.
