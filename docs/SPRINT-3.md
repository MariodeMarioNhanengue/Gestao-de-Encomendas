# Sprint 3: Encomenda

**Objetivo:** o cliente encomenda sem conta: dados, zona, foto do BI, resumo, confirmação e código.
**Requisitos:** RF04–RF08, RF21, RF23, RF24 · **Regras:** RN01, RN03, RN04, RN05, RN06, RN09, RN12, RN14, RN16, RN17.
Contrato da API: `docs/openapi-sprint3.yaml`.

## O que está implementado

### Backend
- **Migração `V4__documento_consentimento.sql`**: coluna `documento_identificacao.consentimento_em` (RNF02). As restantes tabelas já existiam desde a V1.
- **Entidades:** `Cliente`, `DocumentoIdentificacao`, `ZonaEntrega`, `Pedido`, `ItemPedido`, `HistoricoEstadoPedido`, enum `EstadoPedido`.
- `GET /api/delivery-zones`: zonas ativas com taxa (RN04). Público.
- `GET /api/orders/quote?productId=&quantity=&zoneId=`: resumo calculado **no servidor** (RF07, RN14). Não grava nada nem reserva stock.
- `POST /api/orders` (multipart): valida, calcula, desconta stock, grava cliente + documento + pedido + item + histórico e devolve o código (RF08). Responde 201.
- **RN14:** o `PedidoForm` não tem campos de preço/total; o preço vem da BD (linha do produto bloqueada) e subtotal/taxa/total são calculados por `CalculoPedido`.
- **RN17:** `SELECT ... FOR UPDATE` no produto (`findWithLockById`) e desconto do stock na mesma transação: duas encomendas em simultâneo não vendem o mesmo stock.
- **RN16/RN09:** quantidade inteira >= 1 e <= `min(stock, limite)`; produto/categoria inativos ou sem stock dão 409; acima do limite por encomenda dá 400; acima do stock dá 409 e indica as unidades disponíveis.
- **RN04:** só zonas ativas; o erro lista as zonas disponíveis.
- **RN05/RF21:** BI `12 dígitos + 1 letra`; telefone `+258`, 9 dígitos, prefixos 82–87, com confirmação de que tem WhatsApp (RN06, MVP). Foto JPG/PNG até 5 MB, tipo deduzido do conteúdo.
- **RN01:** o cliente é identificado pelo BI; se já existe, reutiliza-se e atualizam-se nome, telefone e email.
- **RN12:** código `ENC-{ano}-{id com 6 dígitos}` (ex.: `ENC-2026-000123`).
- **RN13/RNF02:** foto em armazenamento **privado** (`DocumentStorage`): local `./private-docs` (nunca servido por HTTP) ou Cloudinary `type=authenticated`. Guarda-se `eliminar_apos` (hoje + `BI_RETENTION_DAYS`, 90 por omissão) e `consentimento_em`. Se a gravação falhar, a foto é apagada.
- `GlobalExceptionHandler`: parâmetros em falta/inválidos dão 400 e tipo de conteúdo errado dá 415 (antes davam 500).
- `SecurityConfig`: abertos só `POST /api/orders`, `GET /api/orders/quote` e `GET /api/delivery-zones`. Nenhum `GET /api/orders/{x}` fica aberto (RF09 é Sprint 5).

### Frontend
- Botão **Encomendar** no produto leva a `/encomendar/:id?qtd=N`.
- Formulário em 2 passos: dados (nome, BI, telefone, WhatsApp, email opcional, zona, bairro, referência, foto do BI com pré-visualização, consentimento) e **resumo com os valores do servidor**.
- Erros por campo (validação no cliente e `campos` do servidor), foco no primeiro erro, botão desativado durante o envio.
- `/encomenda/:codigo`: confirmação com o código e botão copiar.

## Como testar
```bash
cd backend && mvn verify && mvn spring-boot:run     # aplica a V4 ao arrancar
cd frontend && npm test && npm run dev              # http://localhost:5173
```
Teste rápido da API:
```bash
curl -s localhost:1111/api/delivery-zones
curl -s "localhost:1111/api/orders/quote?productId=1&quantity=3&zoneId=1"
curl -s -X POST localhost:1111/api/orders \
  -F produtoId=1 -F quantidade=3 -F "nomeCompleto=Maria da Silva" -F numeroBi=110100123456A \
  -F "telefone=84 123 4567" -F temWhatsapp=true -F zonaId=1 -F bairro=Polana -F consentimento=true \
  -F "fotoBi=@bi.jpg;type=image/jpeg"
```
Para testar é preciso um produto ativo com stock e foto (admin) e as zonas da V2.

## Definition of Done
- [ ] `mvn verify` passa (inclui `PedidoServiceTest`, `PedidoControllerTest`, `FormatosTest`, `CalculoPedidoTest`, `FotoBiTest`, `CatalogoServiceTest`) e `npm test` + `npm run build` passam.
- [ ] Sem foto do BI, telefone/BI inválidos ou zona inexistente: a encomenda é recusada com mensagem clara.
- [ ] Alterar o preço no navegador não muda o total gravado (RN14).
- [ ] Depois de encomendar 3 unidades, o stock do produto desce 3 (RN17).
- [ ] Mesmo BI duas vezes: 1 cliente e 2 pedidos (RN01).
- [ ] A foto do BI **não** abre em `http://localhost:1111/uploads/...` e não há BI nem telefone nos logs.
- [ ] Sem segredos no Git (ver `docs/SEGREDOS.md`).

## Limitações conhecidas (para sprints futuras)
- **Sem email nem WhatsApp ao admin e sem listagem de encomendas** (Sprint 4). Até lá o admin vê os pedidos só na base de dados.
- A leitura da foto do BI pelo admin (URL temporária/stream autenticado) e o **cancelamento com devolução de stock** (RN11/RN17) chegam na Sprint 4.
- Eliminação automática da foto após `eliminar_apos` e retenção definitiva: Sprint 6. O prazo de 90 dias e o texto de consentimento são provisórios (ponto em aberto).
- Sem limite de pedidos por IP (anti-abuso) nem idempotência: se a resposta se perder e o cliente repetir, cria-se uma 2.ª encomenda. Rever na Sprint 6.
- Nova encomenda com o mesmo BI atualiza o telefone do cliente (útil quando muda de número, mas alguém que saiba um BI alheio poderia alterá-lo). A decidir com o Product Owner.
- Taxas de entrega a 0 e prazos sugeridos são provisórios (V2).
- O Cloudinary `authenticated` e o fluxo com a V4 não foram testados contra serviços reais.
