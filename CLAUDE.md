# Contexto do projeto (para agentes de IA)

App web de encomendas: React + Tailwind (frontend, Vercel) e Spring Boot 3 + MySQL 8 (backend, Docker).
Documento completo: `docs/SISTEMA.docx`. Plano atual: `docs/SPRINT-6.md` (qualidade, segurança e produção). Deploy: `docs/DEPLOY.md`.

## Arquitetura (camadas, padrão MVC)
`controller` (REST, DTOs) -> `service` (regras de negócio RN01-RN13) -> `repository` (Spring Data JPA) -> MySQL.
Pacotes: controller, service, repository, model, dto, mapper, config, exception, integration.
Nunca colocar regras de negócio em controllers nem expor entidades JPA na API (usar DTOs).

## Convenções
- Código em inglês nas classes, **tabelas e colunas em português** (ver migrações Flyway).
- Alterações à BD só por nova migração `V{n}__descricao.sql`. Nunca editar migrações já aplicadas.
- `spring.jpa.hibernate.ddl-auto=validate` (o Flyway manda no esquema).
- Segredos só por variáveis de ambiente. Nunca no repositório.
- Dados do BI são sensíveis: bucket privado, acesso só do admin, nunca em logs.
- Preço do item é copiado para `item_pedido` no momento da compra (RN03).
- Zonas de entrega iniciais: Maputo Cidade e Matola (RN04).

## Regras de trabalho do agente
- Contrato primeiro: atualizar o OpenAPI antes de implementar endpoints.
- Cada história inclui testes. Não fazer merge nem deploy sem aprovação humana.
- Definition of Done: testes a passar, regras RN cobertas, sem segredos, documentação atualizada.

## Catálogo e cálculo (v0.2)
- O admin cria produtos escolhendo a categoria, com preço, stock e foto (RF12, RN15, RN18). Fotos em armazenamento externo (Cloudinary/S3), nunca no disco do servidor.
- O cliente indica a quantidade e vê o total calculado (preço x quantidade). **O backend recalcula sempre o total** (RN14) e ignora valores vindos do navegador.
- Quantidade: inteiro >= 1 e <= stock (RN16). Stock reservado ao criar a encomenda (RN17, a confirmar).

## Decisões v0.3
- Stock descontado ao criar a encomenda e devolvido no cancelamento (RN17). Limite por encomenda: 10 por defeito (`MAX_QUANTITY_PER_ORDER`), ou `produto.quantidade_maxima` (RN16).
- Fotos no Cloudinary (`STORAGE=cloudinary`); `local` só em desenvolvimento. Sem subtipos de categoria (usar `produto.tipo_modelo`).
- Entidades com Lombok; DTOs como `record`; erros devolvidos como `{"erro": "...", "campos": {...}}`.

## Segredos
Nunca colocar palavras-passe, chaves ou URLs com credenciais em ficheiros versionados. Usar `backend/config/secrets.properties` (ignorado pelo Git) ou variáveis de ambiente. Ver `docs/SEGREDOS.md`.

## Decisões v0.4 (Sprint 3)
- Fotos do BI: armazenamento **privado** separado das fotos de produtos (`DocumentStorage`; local em `./private-docs`, nunca servida; Cloudinary com `type=authenticated`). Nunca em `/uploads`.
- O tipo da foto do BI vem dos primeiros bytes do ficheiro, não do `Content-Type` (RN05: só JPG/PNG).
- Stock: `SELECT ... FOR UPDATE` no produto (`findWithLockById`) ao criar a encomenda (RN17). O código do pedido usa o id: `ENC-{ano}-{id com 6 dígitos}` (RN12).
- BI: 12 dígitos + 1 letra. Telefone: +258, 9 dígitos, prefixos 82–87. Mesmo BI reutiliza o cliente e atualiza os contactos.
- Retenção da foto do BI: `BI_RETENTION_DAYS` (90 por omissão, provisório). A eliminação automática fica para a Sprint 6.
- Nunca registar em log BI, telefone ou foto. A resposta da encomenda não devolve BI nem telefone.

## Decisões v0.5 (Sprint 4)
- Avisos ao admin: depois do commit e em segundo plano (`@TransactionalEventListener` + `@Async`). Uma falha de email/WhatsApp nunca anula a encomenda: fica `FALHADA` na tabela `notificacao` (RF20).
- O WhatsApp automático para o admin vai por serviço de terceiros (CallMeBot): leva só código, produto, total e cidade, nunca nome, telefone, BI ou morada. O email leva os dados do cliente, mas não o BI.
- A foto do BI só sai por `GET /api/admin/orders/{id}/id-photo` (token do admin, `Cache-Control: no-store`). O frontend pede-a com `fetch` e mostra um blob; nunca há URL público.
- Estados: PENDENTE → EM_ANALISE → CONFIRMADO → EM_ENTREGA → ENTREGUE; cancelar só antes de EM_ENTREGA e devolve o stock (RN10, RN11, RN17). Regras no enum `EstadoPedido`.
- WhatsApp ao cliente (RF16): link `wa.me` aberto pelo admin, só com prazo definido (RN08).

## Decisões v0.6 (Sprint 5)
- Consulta pública (RF09): `POST /api/orders/lookup` com código + telefone no **corpo** (não `GET /api/orders/{code}?phone=`, para o telefone não ficar em endereços, históricos e logs). `GET /api/orders/{x}` continua fechado.
- Os códigos são sequenciais, por isso: mesma resposta 404 para código inexistente e telefone errado, limite de 30 consultas por IP / 10 min e bloqueio de um código após 5 falhas / 15 min (`LimitadorTentativas`, em memória: serve para 1 instância).
- A resposta da consulta nunca leva BI, telefone, email, nome do admin nem notas internas.
- Dashboard (RF18): `GET /api/admin/dashboard?days=`. Pedidos cancelados não contam para valores, produtos mais encomendados e zonas. Moeda fixa MZN.
- Prazo de entrega sugerido pela zona (RN07) vem pré-preenchido no painel; o admin pode mudar.

## Decisões v0.7 (Sprint 6)
- Perfil `prod`: `ValidarConfiguracaoProducao` recusa arrancar com storage local, CORS/FRONTEND_URL sem https público, JWT curto ou de exemplo, sem MAIL_HOST. Novas regras de produção entram em `ConfigProducao` (com teste).
- Tentativas limitadas em memória (`LimitadorTentativas`): login (IP e email), consulta pública, criar encomenda e orçamento (`LimiteTaxaFilter`). Em produção o IP vem de `server.forward-headers-strategy=native`.
- Retenção do BI (RN13): `RetencaoDocumentosService` (diária às 03:30 e ao arrancar). Mantém o registo, sem ficheiro (`eliminado_em`). Não elimina com encomendas em curso. `DocumentStorage.delete` devolve boolean.
- Imagens: Cloudinary com `f_auto,q_auto,w_*` (`lib/imagens.js`). Painel admin em `React.lazy`.
- Testes de integração com Testcontainers (`FluxoEncomendaIntegrationTest`, ignorado sem Docker). Java 21 no Dockerfile e na CI.
